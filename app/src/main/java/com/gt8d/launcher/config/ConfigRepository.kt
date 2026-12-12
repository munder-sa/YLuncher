package com.gt8d.launcher.config

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.gt8d.launcher.sets.LastIndexStore
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ConfigRepository(
    private val file: File,
    private val backupWriter: (File, String) -> Unit = { f, s -> f.writeText(s) },
    private val installed: () -> Set<String>,
) : LastIndexStore {
    private val lastSetIndexStore = LastSetIndexStore(File(file.parentFile, "last_set_index.txt"))
    private val lastGood = File(file.parentFile, "config.last-good.json")

    private val dataStore: DataStore<LauncherConfig> = createDataStore()

    val config: Flow<LauncherConfig> = dataStore.data.map { it.resolve(installed()) }

    override var lastSetIndex: Int
        get() = lastSetIndexStore.lastSetIndex
        set(value) {
            lastSetIndexStore.lastSetIndex = value
        }

    suspend fun update(f: (LauncherConfig) -> LauncherConfig) {
        dataStore.updateData { current ->
            val next = f(current)
            if (next != current) {
                withContext(Dispatchers.IO) { saveLastGood(current) }
            }
            next
        }
    }

    suspend fun reset() {
        dataStore.updateData {
            val defaults = Defaults.build(installed())
            // 本体が既定値と同じ場合も、リセット前の退避から復旧させない。
            withContext(Dispatchers.IO) {
                if (!saveLastGood(defaults) && !lastGood.isDirectory) {
                    Files.deleteIfExists(lastGood.toPath())
                }
            }
            defaults
        }
    }

    private fun readLastGood(): LauncherConfig? =
        if (Files.notExists(lastGood.toPath())) null else ConfigCodec.decode(lastGood.readText())

    // DataStore の読み込み・更新の中で、resolve 前の設定だけを扱う。
    private suspend fun saveLastGood(config: LauncherConfig, seedOnly: Boolean = false): Boolean {
        return bestEffort {
            val previous = readLastGood()
            if (previous != null && (seedOnly || previous == config)) return true

            val tmp = File(file.parentFile, "config.last-good.json.tmp")
            try {
                val text = ConfigCodec.encode(config)
                tmp.outputStream().use { stream ->
                    stream.write(text.encodeToByteArray())
                    stream.fd.sync()
                }
                val written = tmp.readText()
                if (written != text || ConfigCodec.decode(written) != config) return false
                currentCoroutineContext().ensureActive()
                Files.move(tmp.toPath(), lastGood.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
                true
            } finally {
                if (tmp.isFile) tmp.delete()
            }
        } ?: false
    }

    private fun createDataStore(): DataStore<LauncherConfig> {
        val canonicalPath = file.canonicalPath
        val newJob = SupervisorJob()
        val prevJob = synchronized(activeJobs) {
            activeJobs.put(canonicalPath, newJob)
        }
        if (prevJob != null) {
            runBlocking {
                prevJob.cancelAndJoin()
            }
        }

        migrateFileIfNeeded()

        val serializer = object : Serializer<LauncherConfig> {
            override val defaultValue: LauncherConfig
                get() = Defaults.build(installed())

            override suspend fun readFrom(input: InputStream): LauncherConfig {
                val text = input.readBytes().decodeToString()
                val config = ConfigCodec.decode(text)
                if (config == null) {
                    if (bestEffort { version(text) > CONFIG_VERSION } == true) {
                        throw CorruptionException("Unsupported LauncherConfig", UnsupportedVersion())
                    }
                    throw CorruptionException("Corrupt LauncherConfig")
                }
                saveLastGood(config, seedOnly = true)
                return config
            }

            override suspend fun writeTo(t: LauncherConfig, output: OutputStream) {
                output.write(ConfigCodec.encode(t).encodeToByteArray())
            }
        }

        val corruptionHandler = ReplaceFileCorruptionHandler { error ->
            if (file.exists()) {
                val backupFile = File(file.parentFile, "config.bak.json")
                file.copyTo(backupFile, overwrite = true)
            }
            val recovered = if (error.cause is UnsupportedVersion) null else bestEffort { readLastGood() }
            recovered ?: Defaults.build(installed())
        }

        return DataStoreFactory.create(
            serializer = serializer,
            corruptionHandler = corruptionHandler,
            scope = CoroutineScope(Dispatchers.IO + newJob),
            produceFile = { file },
        )
    }

    private class UnsupportedVersion : Exception()

    private fun version(text: String): Int =
        Json.parseToJsonElement(text).jsonObject["version"]?.jsonPrimitive?.int ?: 1

    private inline fun <T> bestEffort(block: () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private fun migrateFileIfNeeded() {
        bestEffort {
            if (!file.isFile) return
            val original = file.readText()
            if (version(original) >= CONFIG_VERSION) return
            val decoded = ConfigCodec.decode(original) ?: return
            val backup = File(file.parentFile, "config-v2-backup.json")
            val validBackup = bestEffort {
                val text = backup.readText()
                ConfigCodec.decode(text) != null && version(text) < 3
            }
            if (validBackup != true) {
                val tmp = File(file.parentFile, "config-v2-backup.json.tmp")
                backupWriter(tmp, original)
                if (tmp.readText() != original || !tmp.renameTo(backup)) return
            }
            val tmp = File(file.parentFile, "config.json.tmp")
            tmp.writeText(ConfigCodec.encode(decoded))
            tmp.renameTo(file)
        }
    }

    private companion object {
        private val activeJobs = mutableMapOf<String, Job>()
    }
}

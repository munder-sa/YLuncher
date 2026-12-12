package com.gt8d.launcher.safety

import android.content.Context
import android.os.SystemClock
import android.util.AtomicFile
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files

object SafetyGuard {
    private const val FILE_NAME = "safety.json"
    private const val QUICK_CRASH_WINDOW_MS = 10_000L
    private const val FALLBACK_STREAK_COUNT = 3
    private const val MAX_CRASHES = 10

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    @Serializable
    private data class SafetyState(
        val startElapsed: Long = 0L,
        val crashes: List<Long> = emptyList(),
        val fallback: Boolean = false,
    )

    private data class CachedFallback(
        val file: File,
        val attributes: Map<String, Any>,
        val active: Boolean,
    )

    private var cachedFallback: CachedFallback? = null

    fun shouldFallback(crashTimesSinceStart: List<Long>): Boolean {
        var streak = 0
        for (ms in crashTimesSinceStart.asReversed()) {
            if (ms <= QUICK_CRASH_WINDOW_MS) {
                streak++
                if (streak >= FALLBACK_STREAK_COUNT) return true
            } else {
                break
            }
        }
        return false
    }

    @Synchronized
    fun recordStart(context: Context) {
        val current = load(context)
        val now = SystemClock.elapsedRealtime()
        val updated = current.copy(
            startElapsed = now,
            fallback = current.fallback || shouldFallback(current.crashes),
        )
        save(context, updated)
    }

    @Synchronized
    fun recordCrash(context: Context) {
        val current = load(context)
        val elapsed = (SystemClock.elapsedRealtime() - current.startElapsed).coerceAtLeast(0L)
        val crashes = (current.crashes + elapsed).takeLast(MAX_CRASHES)
        val updated = current.copy(
            crashes = crashes,
            fallback = current.fallback || shouldFallback(crashes),
        )
        save(context, updated)
    }

    @Synchronized
    fun markStable(context: Context) {
        val current = load(context)
        save(
            context,
            current.copy(
                crashes = emptyList(),
            ),
        )
    }

    @Synchronized
    fun clear(context: Context) {
        val current = load(context)
        save(
            context,
            current.copy(
                crashes = emptyList(),
                fallback = false,
            ),
        )
    }

    @Synchronized
    fun isFallbackActive(context: Context): Boolean = runCatching {
        val base = file(context)
        val before = cacheAttributes(base)
        val cached = cachedFallback
        if (cached != null && cached.file == base && cached.attributes == before) {
            return cached.active
        }

        val active = read(base).fallback
        cachedFallback = if (before != null && before == cacheAttributes(base)) {
            CachedFallback(base, before, active)
        } else {
            null
        }
        active
    }.getOrElse {
        cachedFallback = null
        false
    }

    // 復旧が必要なときや属性を確認できないときは毎回 AtomicFile に読ませる。
    private fun cacheAttributes(base: File): Map<String, Any>? = runCatching {
        if (!base.canRead()) return null
        if (!Files.notExists(File(base.path + ".bak").toPath())) return null
        if (!Files.notExists(File(base.path + ".new").toPath())) return null

        val path = base.toPath()
        val fields = "fileKey,size,lastModifiedTime,isRegularFile"
        val view = if ("unix" in path.fileSystem.supportedFileAttributeViews()) {
            "unix:$fields,ctime"
        } else {
            "basic:$fields"
        }
        Files.readAttributes(path, view).takeIf { it["isRegularFile"] == true && it["fileKey"] != null }
    }.getOrNull()

    private fun file(context: Context) = File(context.filesDir, FILE_NAME).absoluteFile

    private fun read(base: File): SafetyState =
        json.decodeFromString(SafetyState.serializer(), AtomicFile(base).readFully().toString(Charsets.UTF_8))

    private fun load(context: Context): SafetyState = runCatching {
        read(file(context))
    }.getOrDefault(SafetyState())

    private fun save(context: Context, state: SafetyState) {
        cachedFallback = null
        runCatching {
            val f = AtomicFile(file(context))
            val stream = f.startWrite()
            try {
                stream.write(json.encodeToString(SafetyState.serializer(), state).toByteArray(Charsets.UTF_8))
                f.finishWrite(stream)
            } catch (e: Exception) {
                f.failWrite(stream)
                throw e
            }
        }
    }
}

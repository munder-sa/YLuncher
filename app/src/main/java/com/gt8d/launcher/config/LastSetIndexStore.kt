package com.gt8d.launcher.config

import android.util.AtomicFile
import com.gt8d.launcher.sets.LastIndexStore
import java.io.File
import java.io.FileNotFoundException
import java.nio.file.Files

internal interface LastSetIndexIo {
    /** null means that no persisted value exists; read/parse failures may throw. */
    fun read(): Int?
    fun write(value: Int)
}

internal class LastSetIndexStore(private val io: LastSetIndexIo) : LastIndexStore {
    constructor(file: File) : this(LastSetIndexFile(file))

    private val lock = Any()
    private var loaded = false
    private var cachedValue = 0
    private var persistedValue: Int? = null

    override var lastSetIndex: Int
        get() = synchronized(lock) {
            loadIfNeeded()
            cachedValue
        }
        set(value) = synchronized(lock) {
            loadIfNeeded()
            if (persistedValue == value) return@synchronized

            // A failed write may have truncated the file, so no value is safe to skip.
            persistedValue = null
            io.write(value)
            cachedValue = value
            persistedValue = value
            loaded = true
        }

    private fun loadIfNeeded() {
        if (loaded) return
        persistedValue = try {
            io.read()
        } catch (_: NumberFormatException) {
            null
        } catch (_: Exception) {
            return
        }
        cachedValue = persistedValue ?: 0
        loaded = true
    }
}

private class LastSetIndexFile(private val file: File) : LastSetIndexIo {
    private val atomic = AtomicFile(file)

    override fun read(): Int? = try {
        atomic.readFully().toString(Charsets.UTF_8).trim().toInt()
    } catch (e: FileNotFoundException) {
        if (Files.notExists(file.toPath()) && Files.notExists(File(file.path + ".bak").toPath())) null else throw e
    }

    override fun write(value: Int) {
        val stream = atomic.startWrite()
        try {
            stream.write(value.toString().toByteArray(Charsets.UTF_8))
            atomic.finishWrite(stream)
        } catch (e: Exception) {
            atomic.failWrite(stream)
            throw e
        }
    }
}

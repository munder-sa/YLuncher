package com.gt8d.launcher.safety

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.util.AtomicFile
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.annotation.RealObject
import org.robolectric.shadow.api.Shadow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SafetyGuardTest {
    @Test
    fun threeQuickCrashes_fallback() {
        assertTrue(SafetyGuard.shouldFallback(listOf(2000L, 3000L, 9000L)))
    }

    @Test
    fun slowCrash_resetsStreak() {
        assertFalse(SafetyGuard.shouldFallback(listOf(2000L, 15000L, 3000L)))
    }

    @Test
    fun twoQuickCrashes_noFallback() {
        assertFalse(SafetyGuard.shouldFallback(listOf(2000L, 3000L)))
    }

    @Test
    fun markStable_clearsStreak_keepsFallback() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SafetyGuard.clear(context)

        repeat(2) {
            SafetyGuard.recordStart(context)
            SafetyGuard.recordCrash(context)
        }
        SafetyGuard.markStable(context)

        SafetyGuard.recordStart(context)
        SafetyGuard.recordCrash(context)

        assertFalse(SafetyGuard.isFallbackActive(context))
    }

    @Test
    fun markStable_doesNotClearActiveFallback() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SafetyGuard.clear(context)

        SafetyGuard.recordStart(context)
        repeat(3) {
            SafetyGuard.recordCrash(context)
        }
        SafetyGuard.recordStart(context)
        SafetyGuard.markStable(context)

        assertTrue(SafetyGuard.isFallbackActive(context))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, shadows = [SafetyGuardReadTest.CountingAtomicFile::class])
class SafetyGuardReadTest {
    @get:Rule val folder = TemporaryFolder()
    private val context by lazy { contextFor(folder.root) }
    private val base get() = File(folder.root, "safety.json")
    // 空白でバイト数を揃え、サイズだけでは区別できない更新も検証する。
    private val active = """{"fallback":true }"""
    private val inactive = """{"fallback":false}"""

    private fun contextFor(dir: File) = object : ContextWrapper(ApplicationProvider.getApplicationContext<Context>()) {
        override fun getFilesDir() = dir
    }

    @Before
    fun resetIo() {
        CountingAtomicFile.reads = 0
        CountingAtomicFile.failNextRead = false
        CountingAtomicFile.failNextWrite = false
    }

    @Test
    fun repeatedChecks_readOncePerUpdate_andRecordsAlwaysRead() {
        fun checkUpdate(expected: Boolean, update: () -> Unit) {
            val before = CountingAtomicFile.reads
            update()
            assertEquals(before + 1, CountingAtomicFile.reads)
            repeat(100) { assertEquals(expected, SafetyGuard.isFallbackActive(context)) }
            assertEquals(before + 2, CountingAtomicFile.reads)
        }

        checkUpdate(false) { SafetyGuard.clear(context) }
        repeat(3) { index ->
            checkUpdate(false) { SafetyGuard.recordStart(context) }
            checkUpdate(index == 2) { SafetyGuard.recordCrash(context) }
        }
        checkUpdate(true) { SafetyGuard.markStable(context) }
        checkUpdate(false) { SafetyGuard.clear(context) }
    }

    @Test
    fun failedClear_invalidatesAndRereadsCommittedValue() {
        base.writeText(active)
        assertTrue(SafetyGuard.isFallbackActive(context))
        CountingAtomicFile.failNextWrite = true
        SafetyGuard.clear(context)
        assertFalse(CountingAtomicFile.failNextWrite)
        assertEquals(active, base.readText())
        assertEquals(2, CountingAtomicFile.reads)
        repeat(2) { assertTrue(SafetyGuard.isFallbackActive(context)) }
        assertEquals(3, CountingAtomicFile.reads)
    }

    @Test
    fun transientReadFailure_retriesWithoutFileChange() {
        base.writeText(active)
        CountingAtomicFile.failNextRead = true
        assertFalse(SafetyGuard.isFallbackActive(context))
        repeat(2) { assertTrue(SafetyGuard.isFallbackActive(context)) }
        assertEquals(2, CountingAtomicFile.reads)
    }

    @Test
    fun missingAndCorruptFiles_doNotReuseOrCacheFallback() {
        base.writeText(active)
        assertTrue(SafetyGuard.isFallbackActive(context))
        assertTrue(base.delete())
        repeat(2) { assertFalse(SafetyGuard.isFallbackActive(context)) }
        assertEquals(3, CountingAtomicFile.reads)
        base.writeText(active)
        assertTrue(SafetyGuard.isFallbackActive(context))
        base.writeText("{")
        repeat(2) { assertFalse(SafetyGuard.isFallbackActive(context)) }
        assertEquals(6, CountingAtomicFile.reads)
        base.writeText(active)
        repeat(2) { assertTrue(SafetyGuard.isFallbackActive(context)) }
        assertEquals(7, CountingAtomicFile.reads)
    }

    @Test
    fun atomicRecovery_bypassesCachedBase() {
        base.writeText(inactive)
        assertFalse(SafetyGuard.isFallbackActive(context))
        val backup = File(base.path + ".bak")
        backup.writeText(active)
        assertTrue(SafetyGuard.isFallbackActive(context))
        assertFalse(backup.exists())
        assertEquals(active, base.readText())
        assertTrue(SafetyGuard.isFallbackActive(context))

        val pending = File(base.path + ".new")
        pending.writeText(inactive)
        assertTrue(SafetyGuard.isFallbackActive(context))
        assertFalse(pending.exists())
        assertTrue(base.delete())
        backup.writeText(inactive)
        assertFalse(SafetyGuard.isFallbackActive(context))
        assertEquals(inactive, base.readText())
    }

    @Test
    fun sameSizeEdits_replacementsAndOtherDirectories_areObserved() {
        base.writeText(active)
        assertTrue(SafetyGuard.isFallbackActive(context))
        base.writeText(inactive)
        assertTrue(base.setLastModified(base.lastModified() - 10_000L))
        assertFalse(SafetyGuard.isFallbackActive(context))

        val other = folder.newFolder()
        val replacement = File(other, "safety.json")
        replacement.writeText(active)
        assertEquals(base.length(), replacement.length())
        Files.setLastModifiedTime(replacement.toPath(), Files.getLastModifiedTime(base.toPath()))
        assertTrue(SafetyGuard.isFallbackActive(contextFor(other)))
        assertFalse(SafetyGuard.isFallbackActive(context))
        Files.move(replacement.toPath(), base.toPath(), StandardCopyOption.REPLACE_EXISTING)
        assertTrue(SafetyGuard.isFallbackActive(context))
    }

    @Implements(AtomicFile::class)
    class CountingAtomicFile {
        @RealObject lateinit var real: AtomicFile

        companion object {
            var reads = 0
            var failNextRead = false
            var failNextWrite = false
        }

        @Implementation
        fun readFully(): ByteArray {
            if (real.baseFile.name == "safety.json") {
                reads++
                if (failNextRead) {
                    failNextRead = false
                    throw IOException("read failed")
                }
            }
            return Shadow.directlyOn(real, AtomicFile::class.java, "readFully")
        }

        @Implementation
        fun startWrite(): FileOutputStream {
            if (real.baseFile.name == "safety.json" && failNextWrite) {
                failNextWrite = false
                throw IOException("write failed")
            }
            return Shadow.directlyOn(real, AtomicFile::class.java, "startWrite")
        }
    }
}

package com.gt8d.launcher.config

import android.app.Application
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ConfigRepositoryTest {
    @Test fun artworkColor_preservesV4SettingsAndRestoresOneGenerationWithoutRedundantWrites() = runTest {
        val original = ConfigCodec.decode(currentConfigFixture)!!.copy(boardEnabled = true,
            boardTab = BoardTab.Apps, boardLayout = BoardLayout(lowerWide = true, lowerSingle = BoardWidget.Rain))
        val fields = """"boardEnabled":true,"boardTab":"Apps","boardLayout":{"lowerWide":true,"lowerSingle":"Rain"}"""
        for (reduceMotion in listOf(false, true)) {
            val dir = tempFolder.newFolder()
            val motion = if (reduceMotion) ""","boardReduceMotion":true""" else ""
            val json = currentConfigFixture.dropLast(1) + ",$fields$motion}"
            val file = File(dir, "config.json").apply { writeText(json) }
            val backup = File(dir, "config.last-good.json")
            val previous = original.copy(boardReduceMotion = reduceMotion)
            val repo = ConfigRepository(file) { setOf("a") }
            repo.lastSetIndex = 2
            assertEquals(previous.resolve(setOf("a")), repo.config.first())
            assertEquals(json, file.readText())
            repo.update { it.copy(boardArtworkColor = true) }
            val colored = previous.copy(boardArtworkColor = true)
            assertEquals(colored, ConfigCodec.decode(file.readText()))
            assertEquals(previous, ConfigCodec.decode(backup.readText()))

            val timestamp = 1_600_000_000_000L
            assertTrue(file.setLastModified(timestamp))
            assertTrue(backup.setLastModified(timestamp))
            val reopened = ConfigRepository(file) { setOf("a", "b") }
            assertEquals(colored, reopened.config.first())
            reopened.update { it.copy(boardArtworkColor = true) }
            assertEquals(timestamp, file.lastModified())
            assertEquals(timestamp, backup.lastModified())
            assertEquals(previous, ConfigCodec.decode(backup.readText()))

            reopened.update { it.copy(boardArtworkColor = false) }
            assertEquals(previous, ConfigCodec.decode(file.readText()))
            assertEquals(colored, ConfigCodec.decode(backup.readText()))
            file.writeText("{ broken")
            val recovered = ConfigRepository(file) { setOf("a", "b") }
            assertEquals(colored, recovered.config.first())
            assertEquals(colored, ConfigCodec.decode(file.readText()))
            assertEquals(2, recovered.lastSetIndex)
            assertEquals("{ broken", File(dir, "config.bak.json").readText())
            assertFalse(File(dir, "config-v2-backup.json").exists())
        }
    }

    @Test fun invalidArtworkColor_doesNotReplaceMainSettingsWithBackupOrRewriteFiles() = runTest {
        val dir = tempFolder.newFolder()
        val json = currentConfigFixture.dropLast(1) +
            ""","boardEnabled":true,"boardReduceMotion":true,"boardArtworkColor":"true"}"""
        val file = File(dir, "config.json").apply { writeText(json) }
        val backup = File(dir, "config.last-good.json").apply { writeText(currentConfigFixture) }
        val expected = ConfigCodec.decode(currentConfigFixture)!!.copy(boardEnabled = true, boardReduceMotion = true)
        val repo = ConfigRepository(file) { setOf("a", "b") }
        assertEquals(expected, repo.config.first())
        repo.update { it.copy(boardArtworkColor = false) }
        assertEquals(json, file.readText())
        assertEquals(currentConfigFixture, backup.readText())
        assertFalse(File(dir, "config.bak.json").exists())
    }

    @Test fun fixedCurrentJson_loadSaveReload_preservesWholeWireFormat() = runTest {
        val dir = tempFolder.newFolder()
        val file = File(dir, "config.json").apply { writeText(currentConfigFixture) }
        val repo = ConfigRepository(file) { setOf("a", "b") }
        val original = repo.config.first()
        assertEquals(ConfigCodec.decode(currentConfigFixture), original)
        assertEquals(currentConfigFixture, file.readText())
        repo.update { it.copy(lyricsEnabled = false) }
        val saved = file.readText()
        val expectedJson = currentConfigFixture.replace("\"lyricsEnabled\":true", "\"lyricsEnabled\":false")
        assertEquals(kotlinx.serialization.json.Json.parseToJsonElement(expectedJson),
            kotlinx.serialization.json.Json.parseToJsonElement(saved))
        assertEquals(original.copy(lyricsEnabled = false),
            ConfigRepository(file) { setOf("a", "b") }.config.first())
        assertFalse(File(dir, "config.bak.json").exists())
        assertFalse(File(dir, "config-v2-backup.json").exists())
    }

    @Test fun boardSwitch_preservesBothTabsAndRecoversPreviousSelectionFromBackup() = runTest {
        val dir = tempFolder.newFolder()
        val file = File(dir, "config.json").apply { writeText(currentConfigFixture) }
        val original = ConfigCodec.decode(currentConfigFixture)!!
        val repo = ConfigRepository(file) { setOf("a") }
        repo.lastSetIndex = 2
        repo.update { it.copy(boardEnabled = true, boardTab = BoardTab.Apps) }
        val enabled = original.copy(boardEnabled = true, boardTab = BoardTab.Apps)
        assertEquals(enabled, ConfigCodec.decode(file.readText()))
        repo.update { it.copy(boardEnabled = false) }
        assertEquals(enabled.copy(boardEnabled = false), ConfigRepository(file) { setOf("a", "b") }.config.first())
        assertEquals(enabled, ConfigCodec.decode(File(dir, "config.last-good.json").readText()))

        file.writeText("{ broken")
        val recovered = ConfigRepository(file) { setOf("a", "b") }
        assertEquals(enabled, recovered.config.first())
        assertEquals(2, recovered.lastSetIndex)
        assertEquals("{ broken", File(dir, "config.bak.json").readText())
    }

    @Test fun unknownBoardTab_keepsMainSettingsInsteadOfRestoringBackup() = runTest {
        val dir = tempFolder.newFolder()
        val json = currentConfigFixture.dropLast(1) + ""","boardEnabled":true,"boardTab":"Future"}"""
        val file = File(dir, "config.json").apply { writeText(json) }
        val backup = File(dir, "config.last-good.json").apply { writeText(currentConfigFixture) }
        val expected = ConfigCodec.decode(currentConfigFixture)!!.copy(boardEnabled = true)
        assertEquals(expected, ConfigRepository(file) { setOf("a", "b") }.config.first())
        assertEquals(json, file.readText())
        assertEquals(currentConfigFixture, backup.readText())
        assertFalse(File(dir, "config.bak.json").exists())
    }

    @Test fun lastGood_recoversPreviousRawConfigAcrossRecreation() = runTest {
        val dir = tempFolder.newFolder()
        val file = File(dir, "config.json").apply { writeText(currentConfigFixture) }
        val backup = File(dir, "config.last-good.json")
        val original = ConfigCodec.decode(currentConfigFixture)!!
        val repo = ConfigRepository(file) { setOf("a") }
        assertEquals(listOf("a"), repo.config.first().homeApps)
        assertEquals(original, ConfigCodec.decode(backup.readText()))

        val previous = original.copy(lyricsEnabled = false)
        repo.update { it.copy(lyricsEnabled = false) }
        repo.update { it.copy(dockMode = DockMode.Auto) }
        val latest = previous.copy(dockMode = DockMode.Auto)
        assertEquals(latest, ConfigCodec.decode(file.readText()))
        assertEquals(previous, ConfigCodec.decode(backup.readText()))
        assertEquals(latest, ConfigRepository(file) { setOf("a", "b") }.config.first())

        file.writeText("{ broken")
        val recovered = ConfigRepository(file) { setOf("a") }.config.first()
        assertEquals(previous.resolve(setOf("a")), recovered)
        assertEquals("{ broken", File(dir, "config.bak.json").readText())
        assertEquals(previous, ConfigCodec.decode(file.readText()))
        assertEquals(previous, ConfigCodec.decode(backup.readText()))
        assertEquals(previous, ConfigRepository(file) { setOf("a", "b") }.config.first())
    }

    @Test fun lastGood_skipsDuplicateWritesAndNoOpUpdates() = runTest {
        val dir = tempFolder.newFolder()
        val file = File(dir, "config.json").apply { writeText(currentConfigFixture) }
        val repo = ConfigRepository(file) { setOf("a", "b") }
        val original = repo.config.first()
        val backup = File(dir, "config.last-good.json")
        val timestamp = 1_600_000_000_000L
        assertTrue(backup.setLastModified(timestamp))
        repo.update { it.copy(lyricsEnabled = false) }
        assertEquals(timestamp, backup.lastModified())

        val next = ConfigRepository(file) { setOf("a", "b") }
        assertEquals(original.copy(lyricsEnabled = false), next.config.first())
        next.update { it.copy() }
        assertEquals(original, ConfigCodec.decode(backup.readText()))
        assertEquals(timestamp, backup.lastModified())
    }

    @Test fun lastGood_writeFailureKeepsOldBackupAndAllowsUpdatesAndRetry() = runTest {
        val dir = tempFolder.newFolder()
        val file = File(dir, "config.json").apply { writeText(currentConfigFixture) }
        val backup = File(dir, "config.last-good.json")
        val tmp = File(dir, "config.last-good.json.tmp")
        assertTrue(tmp.mkdir())
        val repo = ConfigRepository(file) { setOf("a", "b") }
        val original = ConfigCodec.decode(currentConfigFixture)!!
        assertEquals(original, repo.config.first())
        assertEquals(currentConfigFixture, file.readText())
        assertFalse(backup.exists())

        val old = ConfigCodec.encode(Defaults.build(installed))
        backup.writeText(old)
        repo.update { it.copy(lyricsEnabled = false) }
        val changed = original.copy(lyricsEnabled = false)
        assertEquals(changed, ConfigCodec.decode(file.readText()))
        assertEquals(old, backup.readText())
        assertTrue(tmp.delete())
        repo.update { it.copy(dockMode = DockMode.Auto) }
        assertEquals(changed, ConfigCodec.decode(backup.readText()))
        assertFalse(tmp.exists())
    }

    @Test fun lastGood_corruptBackupFallsBackToDefaultsAndIsReseededOnHealthyRead() = runTest {
        val dir = tempFolder.newFolder()
        val file = File(dir, "config.json").apply { writeText("{ broken") }
        val backup = File(dir, "config.last-good.json").apply { writeText("{ bad backup") }
        val migration = File(dir, "config-v2-backup.json").apply { writeText(v2Json) }
        val defaults = Defaults.build(installed)
        assertEquals(defaults, ConfigRepository(file) { installed }.config.first())
        assertEquals(defaults, ConfigCodec.decode(file.readText()))
        assertEquals("{ broken", File(dir, "config.bak.json").readText())
        assertEquals(defaults, ConfigRepository(file) { installed }.config.first())
        assertEquals(defaults, ConfigCodec.decode(backup.readText()))
        assertEquals(v2Json, migration.readText())
    }

    @Test fun lastGood_missingOrFutureMainFileStillUsesDefaults() = runTest {
        val dir = tempFolder.newFolder()
        val file = File(dir, "config.json")
        val backup = File(dir, "config.last-good.json").apply { writeText(currentConfigFixture) }
        val defaults = Defaults.build(installed)
        assertEquals(defaults, ConfigRepository(file) { installed }.config.first())
        assertFalse(file.exists())
        assertFalse(File(dir, "config.bak.json").exists())
        assertEquals(currentConfigFixture, backup.readText())

        val future = ConfigCodec.encode(defaults.copy(version = CONFIG_VERSION + 1))
        file.writeText(future)
        assertEquals(defaults, ConfigRepository(file) { installed }.config.first())
        assertEquals(future, File(dir, "config.bak.json").readText())
        assertEquals(defaults, ConfigCodec.decode(file.readText()))
    }

    @Test fun reset_replacesOldBackupBeforeRecovery() = runTest {
        val dir = tempFolder.newFolder()
        val file = File(dir, "config.json").apply { writeText(currentConfigFixture) }
        val repo = ConfigRepository(file) { installed }
        repo.reset()
        val defaults = Defaults.build(installed)
        assertEquals(defaults, ConfigCodec.decode(File(dir, "config.last-good.json").readText()))
        file.writeText("{ broken")
        assertEquals(defaults, ConfigRepository(file) { installed }.config.first())
    }

    @Test fun reset_alreadyAtDefaultsDiscardsStaleBackupWhenReplacementFails() = runTest {
        val dir = tempFolder.newFolder()
        val defaults = Defaults.build(installed)
        val file = File(dir, "config.json").apply { writeText(ConfigCodec.encode(defaults)) }
        val backup = File(dir, "config.last-good.json").apply { writeText(currentConfigFixture) }
        assertTrue(File(dir, "config.last-good.json.tmp").mkdir())
        ConfigRepository(file) { installed }.reset()
        assertFalse(backup.exists())
        file.writeText("{ broken")
        assertEquals(defaults, ConfigRepository(file) { installed }.config.first())
    }

    @Test fun resetTurnsLyricsOff() = runTest {
        val repo = ConfigRepository(File(tempFolder.newFolder(), "config.json")) { installed }
        repo.update { it.copy(lyricsEnabled = true) }
        assertTrue(repo.config.first().lyricsEnabled)
        repo.reset()
        assertFalse(repo.config.first().lyricsEnabled)
    }
    private val v2Json = """{"version":2,"screenSets":[{"id":"s1","left":{"pkg":"a"},"right":{"type":"com.gt8d.launcher.config.Slot.Panel"}}],"homeApps":["a"],"panelApps":[],"dockApps":[],"idleApp":"a"}"""

    @Test fun migrateFromV2_writesBackupThenV3() = runTest {
        val dir = tempFolder.newFolder()
        val file = File(dir, "config.json").apply { writeText(v2Json) }
        val loaded = ConfigRepository(file) { setOf("a") }.config.first()
        assertEquals(3, loaded.version)
        assertEquals(listOf(ScreenSet("s1", Slot.App("a"), Slot.Panel)), loaded.screenSets)
        assertEquals(v2Json, File(dir, "config-v2-backup.json").readText())
        assertTrue(file.readText().contains("\"version\":3"))
        assertTrue(file.readText().contains("\"left\":{\"type\":\"com.gt8d.launcher.config.Slot.App\""))
        val lastGood = File(dir, "config.last-good.json")
        assertEquals(loaded, ConfigCodec.decode(lastGood.readText()))
        assertTrue(lastGood.readText().contains("\"version\":3"))
        file.writeText("{ broken")
        assertEquals(loaded, ConfigRepository(file) { setOf("a") }.config.first())
        assertEquals(v2Json, File(dir, "config-v2-backup.json").readText())
    }

    @Test fun migrate_secondLoad_keepsBackup() = runTest {
        val dir = tempFolder.newFolder()
        val file = File(dir, "config.json").apply { writeText(v2Json) }
        val first = ConfigRepository(file) { setOf("a") }.config.first()
        val backup = File(dir, "config-v2-backup.json")
        assertEquals(v2Json, backup.readText())
        assertEquals(first, ConfigRepository(file) { setOf("a") }.config.first())
        assertEquals(v2Json, backup.readText())
    }

    @Test fun migrate_backupFails_keepsV2OnDisk() = runTest {
        val dir = tempFolder.newFolder()
        val file = File(dir, "config.json").apply { writeText(v2Json) }
        val repo = ConfigRepository(file, backupWriter = { _, _ -> throw java.io.IOException("test failure") }) { setOf("a") }
        val loaded = repo.config.first()
        assertEquals(v2Json, file.readText())
        assertEquals(3, loaded.version)
        assertEquals(listOf(ScreenSet("s1", Slot.App("a"), Slot.Panel)), loaded.screenSets)
        assertFalse(File(dir, "config-v2-backup.json").exists())
    }

    @Test fun migrate_backupCancellationPropagates() {
        val file = File(tempFolder.newFolder(), "config.json").apply { writeText(v2Json) }
        val cancelled = CancellationException("cancel")
        val thrown = assertThrows(CancellationException::class.java) {
            ConfigRepository(file, backupWriter = { _, _ -> throw cancelled }) { installed }
        }
        assertSame(cancelled, thrown)
        assertEquals(v2Json, file.readText())
    }

    @Test fun migrate_corruptBackup_isRecreated() = runTest {
        val dir = tempFolder.newFolder()
        val file = File(dir, "config.json").apply { writeText(v2Json) }
        val backup = File(dir, "config-v2-backup.json").apply { writeText("{ broken") }
        assertEquals(3, ConfigRepository(file) { setOf("a") }.config.first().version)
        assertEquals(v2Json, backup.readText())
        assertTrue(file.readText().contains("\"version\":3"))
    }

    @Test fun migrate_v3Backup_isRecreated() = runTest {
        val dir = tempFolder.newFolder()
        val file = File(dir, "config.json").apply { writeText(v2Json) }
        val backup = File(dir, "config-v2-backup.json").apply {
            writeText(ConfigCodec.encode(Defaults.build(installed)))
        }
        assertEquals(3, ConfigRepository(file) { setOf("a") }.config.first().version)
        assertEquals(v2Json, backup.readText())
        assertTrue(file.readText().contains("\"version\":3"))
    }

    @Test
    fun backupFailure_preservesOriginalAndDoesNotEmitDefaults() = runTest {
        val dir = tempFolder.newFolder("backupFailure")
        val file = File(dir, "config.json").apply { writeText("{ broken json") }
        val original = file.readBytes()
        val backup = File(dir, "config.bak.json").apply { mkdir() }
        val child = File(backup, "keep").apply { writeText("keep backup") }
        val childBytes = child.readBytes()
        val repo = ConfigRepository(file) { installed }
        var failure: java.io.IOException? = null
        try {
            repo.config.first()
            org.junit.Assert.fail("Defaults must not be emitted")
        } catch (e: java.io.IOException) {
            failure = e
        }
        org.junit.Assert.assertNotNull(failure)
        org.junit.Assert.assertArrayEquals(original, file.readBytes())
        assertTrue(backup.isDirectory)
        assertEquals(listOf("keep"), backup.listFiles()!!.map { it.name })
        org.junit.Assert.assertArrayEquals(childBytes, child.readBytes())
    }

    @Test
    fun nextRepositoryAfterBackupFailure_readsAgain() = runTest {
        val dir = tempFolder.newFolder("readAgain")
        val file = File(dir, "config.json").apply { writeText("{ broken json") }
        val original = file.readBytes()
        val backup = File(dir, "config.bak.json").apply { mkdir() }
        File(backup, "keep").writeText("keep")
        val first = ConfigRepository(file) { installed }
        try {
            first.config.first()
            org.junit.Assert.fail("Defaults must not be emitted")
        } catch (_: java.io.IOException) {
            org.junit.Assert.assertArrayEquals(original, file.readBytes())
        }
        assertTrue(backup.deleteRecursively())
        val next = ConfigRepository(file) { installed }
        assertEquals(Defaults.build(installed), next.config.first())
        org.junit.Assert.assertArrayEquals(original, backup.readBytes())
    }

    @Test
    fun load_v1_nonDefaultSettings_persistsV2WithoutBackup() = runTest {
        val input = """{"version":1,"screenSets":[{"id":"s1","left":{"pkg":"a"},"right":{"type":"com.gt8d.launcher.config.Slot.Panel"}},{"id":"s2","left":{"pkg":"b"},"right":{"type":"com.gt8d.launcher.config.Slot.App","pkg":"c"}}],"homeApps":["c","a"],"panelApps":["b","c"],"dockApps":["c","b"],"idleApp":"b","link":{"mode":"Chrome","chromeDomains":["example.org","example.net"]},"gesture":{"stripWidthPx":12,"glow":false,"longPressMs":800}}"""
        val expected = LauncherConfig(
            version = 3,
            screenSets = listOf(
                ScreenSet("s1", Slot.App("a"), Slot.Panel, SplitRatio.R5_5, null),
                ScreenSet("s2", Slot.App("b"), Slot.App("c"), SplitRatio.R5_5, null),
            ),
            homeApps = listOf("c", "a"),
            panelApps = listOf("b", "c"),
            dockApps = listOf("c", "b"),
            idleApp = "b",
            link = LinkConfig(LinkMode.Chrome, listOf("example.org", "example.net")),
            gesture = GestureConfig(12, false, 800),
            boot = BootConfig(waitForCar = false),
        )
        val dir = tempFolder.newFolder("v1NonDefault")
        val file = File(dir, "config.json")
        file.writeText(input)
        val repo = ConfigRepository(file) { setOf("a", "b", "c") }
        assertEquals(expected, repo.config.first())
        assertFalse(File(dir, "config.bak.json").exists())
        repo.update { it }
        val reloaded = ConfigRepository(file) { setOf("a", "b", "c") }
        assertEquals(expected, reloaded.config.first())
        assertFalse(File(dir, "config.bak.json").exists())
    }

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val installed = setOf(
        Defaults.PKG_YOUTUBE,
        Defaults.PKG_APPLE_MUSIC,
        Defaults.PKG_CHROME,
        Defaults.PKG_MAPS,
        Defaults.PKG_NEWPIPE,
    )

    @Test
    fun load_corruptFile_fallsBackAndBacksUp() = runTest {
        // Case 1: Corrupt JSON
        val dir1 = tempFolder.newFolder("corrupt1")
        val file1 = File(dir1, "config.json")
        file1.writeText("{ broken json")

        val repo1 = ConfigRepository(file1) { installed }
        val loaded1 = repo1.config.first()
        val bak1 = File(dir1, "config.bak.json")

        assertEquals(Defaults.build(installed), loaded1)
        assertTrue(bak1.exists())
        assertEquals("{ broken json", bak1.readText())

        // Case 2: Future version ("version": 3)
        val dir2 = tempFolder.newFolder("corrupt2")
        val file2 = File(dir2, "config.json")
        val futureJson = ConfigCodec.encode(Defaults.build(installed).copy(version = CONFIG_VERSION + 1))
        file2.writeText(futureJson)

        val repo2 = ConfigRepository(file2) { installed }
        val loaded2 = repo2.config.first()
        val bak2 = File(dir2, "config.bak.json")

        assertEquals(Defaults.build(installed), loaded2)
        assertTrue(bak2.exists())
        assertEquals(futureJson, bak2.readText())
    }

    @Test
    fun load_v1File_doesNotBackUp() = runTest {
        val dir = tempFolder.newFolder("v1migrate")
        val file = File(dir, "config.json")
        val v1Json = """{"version":1,"screenSets":[{"id":"s1","left":{"pkg":"a"},"right":{"type":"com.gt8d.launcher.config.Slot.Panel"}}],"homeApps":["a","b"],"panelApps":[],"dockApps":[],"idleApp":"a","link":{"mode":"Chrome","chromeDomains":[]},"gesture":{"stripWidthPx":8,"glow":true,"longPressMs":1000}}"""
        file.writeText(v1Json)

        val repo = ConfigRepository(file) { setOf("a", "b") }
        val loaded = repo.config.first()
        val bak = File(dir, "config.bak.json")

        assertEquals(3, loaded.version)
        assertEquals(listOf("a", "b"), loaded.homeApps)
        assertEquals(
            listOf(ScreenSet("s1", Slot.App("a"), Slot.Panel, SplitRatio.R5_5)),
            loaded.screenSets,
        )
        assertFalse(bak.exists())
    }

    @Test
    fun reset_restoresDefaults_keepsLastSetIndex() = runTest {
        val dir = tempFolder.newFolder("reset")
        val file = File(dir, "config.json")
        val repo = ConfigRepository(file) { installed }

        repo.lastSetIndex = 2
        repo.update { it.copy(idleApp = Defaults.PKG_YOUTUBE, gesture = GestureConfig(stripWidthPx = 20)) }
        assertEquals(Defaults.PKG_YOUTUBE, repo.config.first().idleApp)

        repo.reset()

        assertEquals(Defaults.build(installed), repo.config.first())
        assertEquals(2, repo.lastSetIndex)
    }

    @Test
    fun update_persists() = runTest {
        val dir = tempFolder.newFolder("persist")
        val file = File(dir, "config.json")
        val repo1 = ConfigRepository(file) { installed }

        repo1.lastSetIndex = 3
        repo1.update {
            it.copy(
                homeApps = listOf(Defaults.PKG_CHROME),
                link = LinkConfig(mode = LinkMode.Chrome),
            )
        }

        val repo2 = ConfigRepository(file) { installed }
        val loaded = repo2.config.first()

        assertEquals(listOf(Defaults.PKG_CHROME), loaded.homeApps)
        assertEquals(LinkMode.Chrome, loaded.link.mode)
        assertEquals(3, repo2.lastSetIndex)
    }
}

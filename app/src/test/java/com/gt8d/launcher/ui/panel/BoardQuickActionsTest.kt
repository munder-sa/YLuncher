package com.gt8d.launcher.ui.panel

import com.gt8d.launcher.boot.BootPhase
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardTab
import com.gt8d.launcher.config.Defaults
import com.gt8d.launcher.config.LauncherConfig
import com.gt8d.launcher.media.BoardKind
import com.gt8d.launcher.media.BoardPlaybackKey
import com.gt8d.launcher.media.BoardPlaybackState
import com.gt8d.launcher.media.NowPlaying
import org.junit.Assert.*
import org.junit.Test

class BoardQuickActionsTest {
    private val config = Defaults.build(emptySet()).copy(boardEnabled = true)
    private val track = NowPlaying(
        pkg = "music", title = "Song", metaTitle = "Song", artist = "Artist",
        artwork = null, durationMs = null, playing = true, hasFavorite = false,
    )
    private val music = BoardPlaybackState(
        kind = BoardKind.Music, nowPlaying = track, key = BoardPlaybackKey(Any(), Any()),
        displayItemKey = Any(),
    )

    private fun actions(
        saved: LauncherConfig = config,
        playback: BoardPlaybackState? = music,
        mode: BoardDisplayMode? = null,
        boardVisible: Boolean = true,
    ) = BoardQuickActions(saved, playback, mode, boardVisible)

    @Test fun entryRequiresAvailablePanelAndNoLaunchOrEditing() {
        fun allowed(
            phase: BootPhase = BootPhase.Idle,
            available: Boolean = true,
            opening: Boolean = false,
            editing: Boolean = false,
            saved: LauncherConfig = config,
        ) = canOpenBoardQuickActions(saved, available, phase, opening, editing)

        assertTrue(allowed(BootPhase.Idle))
        assertTrue(allowed(BootPhase.Done))
        assertTrue(allowed(BootPhase.StayedHome))
        assertFalse(allowed(BootPhase.Countdown))
        assertFalse(allowed(BootPhase.Opening))
        assertFalse(allowed(opening = true))
        assertFalse(allowed(editing = true))
        assertFalse(allowed(available = false))
        assertFalse(allowed(saved = config.copy(boardEnabled = false)))
    }

    @Test fun homeAndExpandedSplitToggleOnlyTheSavedLyricsSelection() {
        val split = BoardDisplayMode().apply { expand(track.pkg) }
        for (mode in listOf(null, split)) {
            for (enabled in listOf(false, true)) {
                val saved = config.copy(lyricsEnabled = enabled, boardTab = BoardTab.Sets)
                val shown = actions(saved, mode = mode)
                assertEquals(enabled, shown.lyrics)
                assertEquals(false, shown.artworkColor)
                assertNull(shown.onReduceMotion(shown))
                val update = checkNotNull(shown.onLyrics(shown))
                assertEquals(saved.copy(lyricsEnabled = !enabled), update(saved))
                assertEquals(enabled, actions(saved, mode = mode).lyrics)
                assertEquals(track.pkg, split.expandedPackage)
            }
        }
    }

    @Test fun normalSplitExpandsCurrentAppWithoutTurningOffSavedLyrics() {
        val saved = config.copy(lyricsEnabled = true)
        val oldMode = BoardDisplayMode()
        val currentMode = BoardDisplayMode().apply { expand("other") }
        val shown = actions(saved, mode = oldMode)
        val current = actions(saved, mode = currentMode)
        assertEquals(false, shown.lyrics)
        assertEquals(false, current.lyrics)
        assertNull(shown.onLyrics(current))
        assertNull(oldMode.expandedPackage)
        assertEquals(track.pkg, currentMode.expandedPackage)
        assertEquals(true, actions(saved, mode = currentMode).lyrics)
    }

    @Test fun normalSplitExpandsButSelectionWaitsForSuccessfulSave() {
        val mode = BoardDisplayMode()
        val shown = actions(mode = mode)
        val update = checkNotNull(shown.onLyrics(shown))
        assertEquals(track.pkg, mode.expandedPackage)
        assertEquals(false, actions(mode = mode).lyrics)
        val saved = update(config)
        assertEquals(config.copy(lyricsEnabled = true), saved)
        assertEquals(true, actions(saved, mode = mode).lyrics)
        assertSame(saved, update(saved))
    }

    @Test fun confirmedMusicWithoutLyricsQueryKeepsOnlyColorAndSettings() {
        val saved = config.copy(lyricsEnabled = true, boardArtworkColor = true)
        for (now in listOf(track.copy(metaTitle = null), track.copy(artist = " "), track.copy(lyricsEligible = false))) {
            val current = actions(saved, music.copy(nowPlaying = now))
            assertNull(current.lyrics)
            assertNull(current.onLyrics(current))
            assertNull(actions(saved).onLyrics(current))
            assertEquals(true, current.artworkColor)
            assertEquals(saved.copy(boardArtworkColor = false), checkNotNull(current.onArtworkColor(current))(saved))
            assertNull(current.onReduceMotion(current))
        }
    }

    @Test fun otherTabsHiddenBoardIdleVideoAdAndPendingMetadataRejectMusicActions() {
        val saved = config.copy(boardArtworkColor = true, boardReduceMotion = true)
        val mode = BoardDisplayMode()
        val shown = actions(saved, mode = mode)
        // 広告・バッファ中は直前の表示と表示キーだけが残る。
        val ad = music.copy(key = null, nowPlaying = track.copy(playing = false))
        val unavailable = listOf(
            actions(saved, mode = mode, boardVisible = false),
            actions(saved, null, mode),
            actions(saved, BoardPlaybackState(), mode),
            actions(saved, music.copy(kind = BoardKind.Video), mode),
            actions(saved, ad, mode),
            actions(saved, music.copy(awaitingMetadata = true), mode),
        )
        for (current in unavailable) {
            assertNull(current.lyrics)
            assertNull(current.artworkColor)
            assertNull(shown.onLyrics(current))
            assertNull(shown.onArtworkColor(current))
            assertNull(current.onLyrics(current))
            assertNull(current.onArtworkColor(current))
            assertTrue(current.reduceMotion)
            assertEquals(saved.copy(boardReduceMotion = false), checkNotNull(current.onReduceMotion(current))(saved))
            assertNull(current.onReduceMotion(shown))
        }
        assertNull(mode.expandedPackage)
    }

    @Test fun tapsFollowDisplayIdentityAcrossPlaybackChangesButNeverAnotherTrackOrClosedMenu() {
        val mode = BoardDisplayMode()
        val shown = actions(mode = mode)
        val next = actions(playback = music.copy(displayItemKey = Any()), mode = mode)
        assertNull(shown.onLyrics(next))
        assertNull(shown.onArtworkColor(next))
        val missingKey = actions(playback = music.copy(displayItemKey = null), mode = mode)
        assertNull(missingKey.onLyrics(missingKey))
        assertNull(missingKey.onArtworkColor(missingKey))
        assertNull(shown.onLyrics(null))
        assertNull(shown.onArtworkColor(null))
        assertNull(actions(playback = null).onReduceMotion(null))
        assertNull(mode.expandedPackage)

        val paused = music.copy(key = BoardPlaybackKey(Any(), Any()), nowPlaying = track.copy(playing = false))
        val current = actions(playback = paused, mode = mode)
        assertNotNull(shown.onArtworkColor(current))
        assertNotNull(shown.onLyrics(current))
        assertEquals(track.pkg, mode.expandedPackage)
    }

    @Test fun repeatedTapsCannotInvertAnAlreadyChangedSelection() {
        val shown = actions()
        val current = actions(config.copy(lyricsEnabled = true, boardArtworkColor = true))
        assertNull(shown.onLyrics(current))
        assertNull(shown.onArtworkColor(current))
        val idle = actions(playback = null)
        assertNull(idle.onReduceMotion(actions(config.copy(boardReduceMotion = true), playback = null)))
    }

    @Test fun updatesPreserveConcurrentChangesAndIgnoreDuplicatesOrDisabledPanel() {
        val shown = actions()
        val idle = actions(playback = null)
        val latest = config.copy(
            boardTab = BoardTab.Apps, boardLayout = BoardLayout(wide = true),
            panelApps = listOf("app"), homeApps = listOf("home"),
        )
        val withLyrics = latest.copy(lyricsEnabled = true)
        val withColor = withLyrics.copy(boardArtworkColor = true)
        val reduced = withColor.copy(boardReduceMotion = true)
        val lyrics = checkNotNull(shown.onLyrics(shown))
        val color = checkNotNull(shown.onArtworkColor(shown))
        val motion = checkNotNull(idle.onReduceMotion(idle))
        assertEquals(withLyrics, lyrics(latest))
        assertEquals(withColor, color(withLyrics))
        assertEquals(reduced, motion(withColor))
        val disabled = latest.copy(boardEnabled = false)
        for (update in listOf(lyrics, color, motion)) {
            assertSame(reduced, update(reduced))
            assertSame(disabled, update(disabled))
        }
    }
}

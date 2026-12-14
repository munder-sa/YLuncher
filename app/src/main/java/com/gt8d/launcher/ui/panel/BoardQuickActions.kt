package com.gt8d.launcher.ui.panel

import com.gt8d.launcher.boot.BootPhase
import com.gt8d.launcher.config.LauncherConfig
import com.gt8d.launcher.media.BoardPlaybackState
import com.gt8d.launcher.media.lyricsQuery

internal fun canOpenBoardQuickActions(
    config: LauncherConfig,
    panelAvailable: Boolean,
    bootPhase: BootPhase,
    opening: Boolean,
    editing: Boolean,
): Boolean = config.boardEnabled && panelAvailable && !opening && !editing &&
    bootPhase != BootPhase.Countdown && bootPhase != BootPhase.Opening

internal typealias BoardQuickUpdate = (LauncherConfig) -> LauncherConfig

/**
 * 表示時の選択を保持する。タップ直前に親で入口とメニューの表示を再確認し、
 * 最新の入力で作った current（閉じていれば null）を表示時の onXxx に渡す。
 * 戻り値があるときだけ config.update に渡し、選択は保存後の設定から再計算する。
 */
internal class BoardQuickActions(
    config: LauncherConfig,
    playback: BoardPlaybackState?,
    private val displayMode: BoardDisplayMode?,
    boardVisible: Boolean,
) {
    val displayItemKey: Any?
    private val musicPackage: String?
    private val lyricsEnabled = config.lyricsEnabled
    val lyrics: Boolean?
    val artworkColor: Boolean?
    val reduceMotion = config.boardReduceMotion

    init {
        val music = playback?.takeIf {
            boardVisible && config.boardEnabled && it.confirmedMusic && it.displayItemKey != null
        }
        val now = music?.nowPlaying
        displayItemKey = music?.displayItemKey
        musicPackage = now?.pkg
        lyrics = if (now?.lyricsQuery != null) {
            lyricsEnabled && (displayMode == null || displayMode.expandedPackage == now.pkg)
        } else null
        artworkColor = if (music != null) config.boardArtworkColor else null
    }

    private fun sameMusic(current: BoardQuickActions): Boolean =
        displayItemKey != null && displayItemKey === current.displayItemKey && musicPackage == current.musicPackage

    fun onLyrics(current: BoardQuickActions?): BoardQuickUpdate? {
        val selected = lyrics ?: return null
        if (current == null || !sameMusic(current) || current.lyrics != selected) return null
        val pkg = current.musicPackage ?: return null
        // 通常の分割では、保存済みの歌詞がオンでも選択はオフ。拡大だけで済む場合がある。
        val target = !selected
        if (target) current.displayMode?.expand(pkg)
        if (current.lyricsEnabled == target) return null
        return { latest ->
            if (!latest.boardEnabled || latest.lyricsEnabled == target) latest
            else latest.copy(lyricsEnabled = target)
        }
    }

    fun onArtworkColor(current: BoardQuickActions?): BoardQuickUpdate? {
        val selected = artworkColor ?: return null
        if (current == null || !sameMusic(current) || current.artworkColor != selected) return null
        val target = !selected
        return { latest ->
            if (!latest.boardEnabled || latest.boardArtworkColor == target) latest
            else latest.copy(boardArtworkColor = target)
        }
    }

    fun onReduceMotion(current: BoardQuickActions?): BoardQuickUpdate? {
        if (current == null || artworkColor != null || current.artworkColor != null) return null
        if (current.reduceMotion != reduceMotion) return null
        val target = !reduceMotion
        return { latest ->
            if (!latest.boardEnabled || latest.boardReduceMotion == target) latest
            else latest.copy(boardReduceMotion = target)
        }
    }
}

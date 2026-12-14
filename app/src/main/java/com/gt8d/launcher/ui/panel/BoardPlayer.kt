package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gt8d.launcher.config.Defaults
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.media.lyrics.LyricsState
import com.gt8d.launcher.media.lyricsQuery
import com.gt8d.launcher.ui.home.LyricsPane
import com.gt8d.launcher.ui.home.LyricsToggle
import com.gt8d.launcher.ui.layout.MarqueeText
import com.gt8d.launcher.ui.layout.OneLineText
import com.gt8d.launcher.ui.panel.MediaAction.*
import com.gt8d.launcher.ui.theme.Dims
import java.time.LocalDateTime
import kotlin.math.roundToInt

// 伸縮中もヘッダーと操作列は実測高を確保し、余白と歌詞欄だけを伸縮させる。
private fun Modifier.playerHeight(height: Dp, resize: BoardResize?): Modifier {
    if (resize == null) return heightIn(min = height)
    return layout { measurable, constraints ->
        val min = constraints.constrainHeight(resize.height.roundToPx())
        val content = measurable.measure(constraints.copy(minHeight = min))
        layout(content.width, content.height) { content.placeRelative(0, 0) }
    }
}

private fun Modifier.lyricsHeight(target: Dp, resize: BoardResize?, plain: Boolean): Modifier {
    if (resize == null) return height(target)
    // 同期歌詞は高さが変わると表示行を計算し直す。最終寸法のまま中央の現在行から見せる。
    return clipToBounds().layout { measurable, constraints ->
        val content = measurable.measure(constraints)
        val visible = (content.height * resize.progress.value).roundToInt()
        layout(content.width, visible) {
            content.placeRelative(0, if (plain) 0 else (visible - content.height) / 2)
        }
    }.height(target)
}

// blocking は閉じる進捗が 0 になるまで続く。行の寸法と歌詞の同期を保ち、描画だけを止める。
@Composable
private fun Modifier.hideBehindQuickMenu(): Modifier =
    if (LocalBoardQuick.current?.blocking == true) drawWithContent {} else this

@Composable
internal fun BoardPlayer(
    now: NowPlaying,
    position: () -> Long,
    actions: PanelActions,
    controls: BoardControls,
    video: Boolean,
    height: Dp,
    time: LocalDateTime? = null,
    expanded: Boolean = false,
    onExpand: (() -> Unit)? = null,
    lyrics: LyricsState = LyricsState.Off,
    lyricsEnabled: Boolean = false,
    lyricsDeferred: Boolean = false,
    onEdit: () -> Unit = {},
    homeApp: AppInfo? = null,
    resize: BoardResize? = null,
    artwork: BoardArtwork? = null,
    colorItemKey: Any? = null,
) {
    val homeVideo = video && homeApp != null
    val splitVideo = video && homeApp == null
    val canToggle = expanded && (lyricsDeferred || now.lyricsQuery != null)
    val paneLyrics = if (!canToggle || !lyricsEnabled || lyricsDeferred) null else when (lyrics) {
        // 曲替わりで取得元の照合を待つ間も、歌詞欄を開いたままにする。
        LyricsState.Off -> LyricsState.Loading
        LyricsState.Loading, is LyricsState.Synced, is LyricsState.Plain -> lyrics
        LyricsState.Missing, LyricsState.Offline, LyricsState.Failed -> null
    }
    val showLyrics = paneLyrics != null
    val duration = now.durationMs?.takeIf { controls.seek && it > 0L }
    val centerAction = when {
        now.playing && controls.pause -> Pause
        !now.playing && controls.play -> Play
        else -> null
    }
    val playbackColor = rememberBoardArtworkColor(
        enabled = centerAction != null || duration != null,
        itemKey = colorItemKey,
        artwork = now.artwork,
    )
    Box(
        Modifier.fillMaxWidth().quickLine(QuickPlayerTop).clip(BoardShape).background(BoardTile)
            .testTag(if (video) "board_video" else "board_music"),
    ) {
        if (!video) {
            if (artwork != null) {
                val fade = artwork.alpha
                val layer = if (fade == null) Modifier else Modifier.graphicsLayer { alpha = fade.value }
                Image(artwork.image, null, Modifier.matchParentSize().then(layer).testTag("board_art"),
                    contentScale = ContentScale.Crop)
            }
            val shade = remember(showLyrics, expanded) {
                // 通常表示の曲名は高さの約1/3から始まる。白いジャケットでも文字の下を暗くする。
                val clear = if (showLyrics) .72f else .24f
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = .64f),
                    .16f to Color.Black.copy(alpha = .56f),
                    (if (expanded) .32f else .23f) to Color.Black.copy(alpha = clear),
                    (if (expanded) .47f else .33f) to Color.Black.copy(alpha = .68f),
                    1f to BoardBackground.copy(alpha = .98f),
                )
            }
            Spacer(Modifier.matchParentSize().background(shade))
        }
        Column(
            Modifier.fillMaxWidth().playerHeight(height, resize)
                .padding(horizontal = 16.dp, vertical = if (homeVideo) 4.dp else 8.dp),
            verticalArrangement = if (homeVideo) Arrangement.Center else Arrangement.SpaceBetween,
        ) {
            if (!homeVideo) {
                Row(Modifier.fillMaxWidth().quickLine(QuickHeaderBottom, bottom = true),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (homeApp == null) {
                        BoardClock(requireNotNull(time), Dims.MinTouch, Modifier.weight(1f), compact = true)
                    } else {
                        key(now.pkg) {
                            BoardMusicApp(homeApp, Modifier.weight(1f)) { actions.onLaunch(now.pkg) }
                        }
                    }
                    if (!expanded) BoardEditButton(onEdit)
                    if (canToggle) {
                        val description = when {
                            !lyricsEnabled -> "歌詞を表示"
                            lyricsDeferred -> "歌詞表示を保留中。押すと歌詞表示をオフ"
                            showLyrics -> "ジャケットを表示"
                            lyrics == LyricsState.Missing -> "歌詞なし。押すと歌詞表示をオフ"
                            lyrics == LyricsState.Offline -> "オフライン。押すと歌詞表示をオフ"
                            else -> "取得できません。押すと歌詞表示をオフ"
                        }
                        LyricsToggle(lyricsEnabled, !lyricsEnabled || showLyrics, description, actions.onToggleLyrics)
                    } else if (expanded && homeApp == null) {
                        // 歌詞のない曲でも編集ボタンの幅を空け、時計の文字サイズを固定する。
                        Spacer(Modifier.width(Dims.MinTouch))
                    }
                    if (video) {
                        Spacer(Modifier.width(Dims.MinTouch))
                    } else if (onExpand != null) {
                        IconButton(onClick = onExpand, modifier = Modifier.size(Dims.MinTouch).testTag("board_expand")) {
                            Icon(if (expanded) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                if (expanded) "ボードに戻る" else "音楽を拡大", Modifier.size(40.dp), tint = Color.White)
                        }
                    }
                }
                if (paneLyrics != null) {
                    // ホームでは曲名・歌手・経過時間の文字が大きくなる分を歌詞欄から引く。
                    val extra = if (homeApp != null) (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f) else 0f
                    val reserved = if (duration != null) 360.dp + 96.dp * extra else 264.dp + 72.dp * extra
                    LyricsPane(paneLyrics, now,
                        Modifier.hideBehindQuickMenu().fillMaxWidth()
                            .lyricsHeight(maxOf(120.dp, height - reserved), resize, plain = paneLyrics is LyricsState.Plain))
                }
            }
            if (splitVideo) {
                // 時計と操作部の間に置く。シークがない時はその高さを上下に分け、文字拡大時も外寸を保つ。
                val inset = if (duration == null) Dims.MinTouch / 2 else 0.dp
                Box(Modifier.padding(vertical = inset)) {
                    BoardMetadata(now, video, expanded, actions.onMediaAction, homeApp)
                }
            }
            Column(if (splitVideo) Modifier.quickLine(QuickControlsTop) else Modifier) {
                if (video && homeApp != null) {
                    OneLineText(homeApp.boardLabel, Modifier.fillMaxWidth().testTag("board_heading"),
                        color = BoardCaption, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(BoardGap))
                }
                if (!splitVideo) BoardMetadata(now, video, expanded, actions.onMediaAction, homeApp,
                    Modifier.quickLine(QuickControlsTop, bottom = true))
                if (duration != null) {
                    // 同じ曲のままでも再登録などで表示時のキーを持つ送信先が変わる。
                    // 親が持つ拡大状態はそのままに、進行中のドラッグだけを破棄する。
                    key(duration, actions.onSeek) {
                        var active by remember { mutableStateOf(true) }
                        DisposableEffect(Unit) { onDispose { active = false } }
                        SeekBar(duration, position, { if (active) actions.onSeek(it) },
                            tag = "board_seek", showTimes = !video, timesTag = "board_times",
                            activeTrackColor = playbackColor)
                    }
                } else if (!splitVideo) {
                    Spacer(Modifier.height(BoardGap))
                }
                BoardTransport(centerAction, controls, expanded, playbackColor, actions.onMediaAction)
            }
        }
    }
}

@Composable
private fun BoardMusicApp(app: AppInfo, modifier: Modifier, onClick: () -> Unit) {
    val label = app.boardLabel
    val launch = if (app.installed) {
        Modifier.clip(BoardShape).clickable(role = Role.Button, onClickLabel = "${label}を開く", onClick = onClick)
    } else Modifier
    Row(
        modifier.heightIn(min = Dims.MinTouch).testTag("board_app").then(launch),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BoardGap),
    ) {
        app.icon?.let { Image(it, null, Modifier.size(40.dp).testTag("board_app_icon")) }
        OneLineText(label, Modifier.weight(1f).testTag("board_app_name"), fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun BoardEditButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(Dims.MinTouch).testTag("board_edit")) {
        Icon(Icons.Default.Edit, "ウィジェットを編集", Modifier.size(32.dp), tint = Color.White)
    }
}

@Composable
private fun BoardMetadata(
    now: NowPlaying, video: Boolean, expanded: Boolean, onAction: (MediaAction) -> Unit, homeApp: AppInfo?,
    modifier: Modifier = Modifier,
) {
    // ホームの動画は見出しにアプリ名があるので、配信元の行には繰り返さない。
    val app = if (video && homeApp == null) videoAppName(now.pkg) else null
    val title = now.title.ifBlank { app ?: if (video) "タイトル未取得" else "曲名未取得" }
    val subtitle = (app?.takeUnless { it == title } ?: now.artist)
        ?.takeIf { it.isNotBlank() && (!video || (it != title && it != homeApp?.boardLabel)) }
    val row = if (homeApp == null && !expanded) modifier.hideBehindQuickMenu() else modifier
    Row(row.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            MarqueeText(title, Modifier.fillMaxWidth(), tag = "board_title",
                fontSize = if (expanded) 34.sp else 28.sp, fontWeight = FontWeight.Bold)
            if (subtitle != null) {
                MarqueeText(subtitle, Modifier.fillMaxWidth(), tag = "board_subtitle",
                    fontSize = 20.sp, color = Color(0xFFD4D2DB))
            }
        }
        if (now.hasFavorite) {
            Spacer(Modifier.width(BoardGap))
            BoardButton(Favorite, onAction)
        }
    }
}

// NowPlaying.title はタイトル未提供時にアプリ名になる。表示のための追加照会はしない。
private fun videoAppName(pkg: String): String? = when (pkg) {
    Defaults.PKG_YOUTUBE, "app.morphe.android.youtube" -> "YouTube"
    "com.netflix.mediaclient" -> "Netflix"
    Defaults.PKG_UNEXT -> "U-NEXT"
    Defaults.PKG_APPLE_MUSIC -> "Apple Music"
    Defaults.PKG_PRIME_VIDEO -> "Prime Video"
    Defaults.PKG_TVER -> "TVer"
    Defaults.PKG_ABEMA -> "ABEMA"
    Defaults.PKG_VLC -> "VLC"
    Defaults.PKG_NEWPIPE -> "NewPipe"
    else -> null
}

@Composable
private fun BoardTransport(
    centerAction: MediaAction?,
    controls: BoardControls,
    expanded: Boolean,
    playbackColor: Color,
    onAction: (MediaAction) -> Unit,
) {
    val size = if (expanded) 92.dp else Dims.MinTouch
    Layout(modifier = Modifier.fillMaxWidth(), content = {
        if (controls.previous) BoardButton(Prev, onAction) else Spacer(Modifier.size(Dims.MinTouch))
        if (centerAction != null) BoardButton(centerAction, onAction, size, playbackColor) else Spacer(Modifier)
        if (controls.next) BoardButton(Next, onAction) else Spacer(Modifier.size(Dims.MinTouch))
    }) { measurables, constraints ->
        // 左右16dpを除いた実幅で、円だったときのSpaceEvenlyの位置を先に決める。
        val width = constraints.maxWidth
        val height = size.roundToPx()
        val side = Dims.MinTouch.roundToPx()
        val gap = ((width - 2 * side - height) / 4f).coerceAtLeast(0f)
        // 両側の同じ余白をpxに丸めてから引き、中央だけを隣の8dp手前まで広げる。
        val inset = (side + gap + BoardGap.toPx()).roundToInt()
        val limit = (if (expanded) 148.dp else 132.dp).roundToPx()
        val playWidth = (width - 2 * inset).coerceIn(height, limit)

        // 3つの円も収まらない場合は従来のRowと同じ順に残り幅を制約にする。
        val previous = measurables[0].measure(Constraints(maxWidth = width))
        val play = measurables[1].measure(Constraints.fixed(minOf(playWidth, width - previous.width), height))
        val next = measurables[2].measure(Constraints(maxWidth = width - previous.width - play.width))
        layout(width, height) {
            val sideY = ((height - side) / 2f).roundToInt()
            previous.placeRelative(gap.roundToInt(), sideY)
            play.placeRelative(maxOf(previous.width, ((width - play.width) / 2f).roundToInt()), 0)
            next.placeRelative((width - next.width - gap).roundToInt(), sideY)
        }
    }
}

@Composable
private fun BoardButton(
    action: MediaAction,
    onAction: (MediaAction) -> Unit,
    size: Dp = Dims.MinTouch,
    playbackColor: Color = Color.White,
) {
    val (icon, label, tag) = when (action) {
        Play -> Triple(Icons.Default.PlayArrow, "再生", "board_play")
        Pause -> Triple(Icons.Default.Pause, "一時停止", "board_play")
        Prev -> Triple(Icons.Default.SkipPrevious, "前へ", "board_prev")
        Next -> Triple(Icons.Default.SkipNext, "次へ", "board_next")
        Favorite -> Triple(Icons.Default.FavoriteBorder, "お気に入り", "board_favorite")
    }
    if (action == Play || action == Pause) {
        Box(
            Modifier.testTag(tag).clip(CircleShape).background(playbackColor)
                .clickable(role = Role.Button, interactionSource = null, indication = ripple(color = BoardBackground)) {
                    onAction(action)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, label, Modifier.size(size * .65f), tint = BoardBackground)
        }
    } else {
        IconButton(onClick = { onAction(action) }, modifier = Modifier.size(size).testTag(tag)) {
            Icon(icon, label, Modifier.size(40.dp), tint = Color.White)
        }
    }
}

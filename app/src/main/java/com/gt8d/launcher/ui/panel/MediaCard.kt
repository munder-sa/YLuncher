package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.R
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.media.lyricsQuery
import com.gt8d.launcher.media.lyrics.LyricsState
import com.gt8d.launcher.ui.home.rememberLyricIndex
import com.gt8d.launcher.ui.home.rememberArtworkBackground
import com.gt8d.launcher.ui.home.artworkBackground
import com.gt8d.launcher.ui.theme.Dims
import com.gt8d.launcher.ui.theme.Palette
import com.gt8d.launcher.ui.layout.OneLineText
import com.gt8d.launcher.ui.layout.MarqueeText

val MediaControlBackground = SemanticsPropertyKey<Color>("MediaControlBackground")

private val PlaybackControlSize = 64.dp

@Composable
fun MediaCard(
    now: NowPlaying?,
    idleApp: AppInfo?,
    position: () -> Long,
    onAction: (MediaAction) -> Unit,
    onSeek: (Long) -> Unit,
    onLaunch: (String) -> Unit,
    lyrics: LyricsState = LyricsState.Off,
    lyricsEnabled: Boolean = false,
) {
    val background = rememberArtworkBackground(now)
    Surface(
        color = Palette.Panel,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth().testTag("media_card"),
    ) {
        Box(Modifier.artworkBackground(background.value)) {
            if (now == null) {
                IdleMediaContent(idleApp = idleApp, onLaunch = onLaunch)
            } else {
                ActiveMediaContent(
                    now = now,
                    position = position,
                    onAction = onAction,
                    onSeek = onSeek,
                    onLaunch = onLaunch,
                    lyrics = lyrics,
                    lyricsEnabled = lyricsEnabled,
                )
            }
        }
    }
}

@Composable
private fun IdleMediaContent(
    idleApp: AppInfo?,
    onLaunch: (String) -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        val showName = maxWidth >= 300.dp
        if (idleApp != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minWidth = Dims.MinTouch, minHeight = Dims.MinTouch)
                    .semantics { contentDescription = idleApp.label }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("idle_app"),
            ) {
                if (idleApp.icon != null) {
                    Image(
                        bitmap = idleApp.icon,
                        contentDescription = idleApp.label,
                        modifier = Modifier.size(72.dp).testTag("idle_icon"),
                    )
                } else {
                    val initial = idleApp.label.firstOrNull()?.toString() ?: "?"
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp).testTag("idle_icon")
                            .semantics { contentDescription = idleApp.label }
                            .clip(CircleShape)
                            .background(Palette.Background1),
                    ) {
                        Text(
                            text = initial,
                            fontSize = Dims.BodyText,
                            color = Color.White,
                        )
                    }
                }
                if (showName || !idleApp.installed) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        OneLineText(idleApp.label, Modifier.testTag("idle_name"))
                        OneLineText(if (idleApp.installed) "再生情報はありません" else "アプリが見つかりません",
                            Modifier.testTag("idle_status"), color = Palette.Muted)
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (idleApp.installed) {
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { onLaunch(idleApp.pkg) },
                        modifier = Modifier.sizeIn(minWidth = Dims.MinTouch, minHeight = Dims.MinTouch)
                            .semantics { contentDescription = "${idleApp.label}を開く" }.testTag("idle_open"),
                        border = BorderStroke(2.dp, Color.White),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) {
                        OneLineText("開く")
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveMediaContent(
    now: NowPlaying,
    position: () -> Long,
    onAction: (MediaAction) -> Unit,
    onSeek: (Long) -> Unit,
    onLaunch: (String) -> Unit,
    lyrics: LyricsState,
    lyricsEnabled: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(7.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            val bitmap = now.artwork
            val artModifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClickLabel = "再生中のアプリを開く") { onLaunch(now.pkg) }
                .testTag("artwork")
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = now.title,
                    modifier = artModifier,
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.artwork_placeholder),
                    contentDescription = now.title,
                    modifier = artModifier,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f).testTag("media_metadata")) {
                val restartKey = now.pkg to now.title to now.artist
                MarqueeText(
                    text = now.title,
                    fontSize = Dims.BodyText,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    tag = "title",
                    restartKey = restartKey,
                )
                if (now.artist != null) {
                    MarqueeText(
                        text = now.artist,
                        fontSize = Dims.BodyText,
                        color = Color.LightGray,
                        tag = "artist",
                        restartKey = restartKey,
                    )
                } else {
                    // Keep the metadata row height stable when the artist is missing.
                    Text("一", Modifier.clearAndSetSemantics {}, color = Color.Transparent,
                        fontSize = Dims.BodyText, maxLines = 1, softWrap = false)
                }
                if (lyricsEnabled && now.lyricsQuery != null) {
                    val line = if (lyrics is LyricsState.Synced) {
                        val index = rememberLyricIndex(now, lyrics.lines).value
                        if (index >= 0) lyrics.lines[index].text else "♪"
                    } else ""
                    Box(Modifier.fillMaxWidth().testTag("media_lyric_line")
                        .semantics(mergeDescendants = true) {}) {
                        // Keep a body-text line even when there is no lyric to draw.
                        Text("一", Modifier.clearAndSetSemantics {}, color = Color.Transparent,
                            fontSize = Dims.BodyText, maxLines = 1, softWrap = false)
                        Text(
                            text = line,
                            color = if (line == "♪") Palette.Muted else Color.White,
                            fontSize = Dims.BodyText,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (now.hasFavorite) {
                Spacer(Modifier.width(10.dp))
                MediaControl(MediaAction.Favorite, onAction)
            }
        }

        SeekBar(now.durationMs, position, onSeek, touchHeight = 88.dp)

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gap = ((maxWidth - PlaybackControlSize * 3) / 2).coerceIn(0.dp, 8.dp)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaControl(MediaAction.Prev, onAction)
                MediaControl(if (now.playing) MediaAction.Pause else MediaAction.Play, onAction)
                MediaControl(MediaAction.Next, onAction)
            }
        }
    }
}

@Composable
private fun MediaControl(action: MediaAction, onAction: (MediaAction) -> Unit) {
    val (icon, description, tag) = when (action) {
        MediaAction.Prev -> Triple(Icons.Default.SkipPrevious, "前へ", "btn_prev")
        MediaAction.Play -> Triple(Icons.Default.PlayArrow, "再生", "btn_playpause")
        MediaAction.Pause -> Triple(Icons.Default.Pause, "一時停止", "btn_playpause")
        MediaAction.Next -> Triple(Icons.Default.SkipNext, "次へ", "btn_next")
        MediaAction.Favorite -> Triple(Icons.Default.StarBorder, "お気に入り", "btn_favorite")
    }
    val isPlayPause = action == MediaAction.Play || action == MediaAction.Pause
    val background = if (isPlayPause) Palette.PanelAccent else Color.Transparent
    IconButton(onClick = { onAction(action) }, modifier = Modifier.size(PlaybackControlSize)
        .background(background, CircleShape)
        .semantics { this[MediaControlBackground] = background }.testTag(tag)) {
        Icon(icon, description, tint = if (isPlayPause) Palette.Background0 else Palette.PanelAccent,
            modifier = Modifier.size(32.dp))
    }
}

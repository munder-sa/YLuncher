package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.R
import com.gt8d.launcher.config.BoardTab

internal val BoardTab.label: String get() = when (this) {
    BoardTab.Board -> "ボード"
    BoardTab.Apps -> "アプリ"
    BoardTab.Sets -> "セット"
}

@Composable
internal fun BoardTabIcon(tab: BoardTab, tint: Color, modifier: Modifier = Modifier, compact: Boolean = false) {
    // 原図ごとの余白を含めた寸法と横倍率。凡例はモックと同じく共通サイズにする。
    val painter = when (tab) {
        BoardTab.Board -> rememberVectorPainter(Icons.Rounded.SpaceDashboard)
        BoardTab.Apps -> painterResource(R.drawable.ic_board_apps)
        BoardTab.Sets -> painterResource(R.drawable.ic_board_layers)
    }
    val size = if (compact) 26.dp else when (tab) {
        BoardTab.Board -> 43.dp
        BoardTab.Apps -> 50.dp
        BoardTab.Sets -> 55.dp
    }
    val scaleX = when (tab) {
        BoardTab.Board -> 1.34f
        BoardTab.Apps -> 1f
        BoardTab.Sets -> 1.07f
    }
    Icon(painter, contentDescription = null, modifier.size(size).scale(scaleX, 1f), tint = tint)
}

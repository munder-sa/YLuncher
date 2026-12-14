package com.gt8d.launcher.ui.panel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** 同じ分割で拡大した音楽アプリだけを記憶する。歌詞のオン・オフは共有設定に従う。 */
internal class BoardDisplayMode {
    var expandedPackage by mutableStateOf<String?>(null)
        private set

    fun expand(pkg: String) {
        expandedPackage = pkg
    }

    fun collapse() {
        expandedPackage = null
    }

    fun toggle(pkg: String) {
        if (expandedPackage == pkg) collapse() else expand(pkg)
    }
}

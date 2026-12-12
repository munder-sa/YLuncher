package com.gt8d.launcher.foreground

private fun ForegroundWatcher.readResumed(sinceMs: Long): ForegroundWatcher.ReadResult? {
    val result = prepareRead(sinceMs).read()
    return result.takeIf { commitRead(it) && it.value != null }
}

internal fun ForegroundWatcher.foregroundPkgsSince(sinceMs: Long): Set<String> {
    return readResumed(sinceMs)?.packages.orEmpty()
}

internal fun ForegroundWatcher.bothResumed(left: String, right: String, sinceMs: Long): Boolean {
    val resumed = readResumed(sinceMs)?.packages ?: return false
    return left in resumed && right in resumed
}

internal fun ForegroundWatcher.lastForegroundSince(sinceMs: Long): String? {
    return readResumed(sinceMs)?.latest
}

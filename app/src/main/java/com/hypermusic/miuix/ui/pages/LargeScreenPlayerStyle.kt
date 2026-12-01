package com.hypermusic.miuix.ui.pages

/** Resolve automatic fallbacks without changing the user's saved layout preference. */
internal fun resolveLargeScreenPlayerStyle(preferred: Int, widthToHeight: Float, carLayout: Boolean): Int = when {
    preferred == 0 && carLayout -> 2
    preferred == 1 && widthToHeight < 4f / 3f -> 0
    else -> preferred
}

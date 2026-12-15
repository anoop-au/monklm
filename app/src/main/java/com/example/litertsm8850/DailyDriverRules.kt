package com.example.litertsm8850

/**
 * Pure layout and gating helpers for the Fold daily-driver shell.
 * Cover detection is aspect-based: Fold 8 Ultra's outer display is 21:9
 * (~409dp wide), so a 360dp width cutoff misses the real cover screen.
 */
object CoverPosture {
    /** 21:9 = 2.333. Fold main is ~1.11. Band excludes 18:9 phones-as-tablets and the inner display. */
    private const val COVER_RATIO_MIN = 2.05f
    private const val COVER_RATIO_MAX = 2.60f
    private const val NARROW_SHORT_SIDE_DP = 360f

    fun isCover(widthDp: Float, heightDp: Float): Boolean {
        if (widthDp <= 0f || heightDp <= 0f) return false
        val longSide = maxOf(widthDp, heightDp)
        val shortSide = minOf(widthDp, heightDp)
        val ratio = longSide / shortSide
        return shortSide < NARROW_SHORT_SIDE_DP || ratio in COVER_RATIO_MIN..COVER_RATIO_MAX
    }
}

object ReadingEstimate {
    private const val WORDS_PER_MINUTE = 200

    fun words(text: String): Int =
        text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }

    /** At least 1 so the footer never reads "0 min read". */
    fun minutes(text: String): Int {
        val n = words(text)
        if (n == 0) return 1
        return ((n + WORDS_PER_MINUTE - 1) / WORDS_PER_MINUTE).coerceAtLeast(1)
    }
}

object ChatOcclusion {
    /**
     * How much of the chat viewport has scrolled over the ambient band.
     * Index > 0 means the top of the list (the scene) is fully gone.
     */
    fun fraction(firstVisibleIndex: Int, firstVisibleOffsetPx: Int, viewportHeightPx: Int): Float {
        if (viewportHeightPx <= 0) return 0f
        if (firstVisibleIndex > 0) return 1f
        return (firstVisibleOffsetPx.toFloat() / viewportHeightPx.toFloat()).coerceIn(0f, 1f)
    }
}

object ModelQuery {
    fun matches(query: String, name: String, fileName: String, detail: String, category: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        return name.contains(q, ignoreCase = true) ||
            fileName.contains(q, ignoreCase = true) ||
            detail.contains(q, ignoreCase = true) ||
            category.contains(q, ignoreCase = true)
    }
}

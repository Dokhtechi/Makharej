package com.example.data.model

/**
 * Represents a single authentic Iranian proverb in the offline 730-proverb collection.
 */
data class IranianProverb(
    val id: Int,
    val category: String,
    val proverb: String,
    val meaning: String,
    val usage: String,
    val originStory: String,
    val source: String
)

/**
 * UI state for the Daily Iranian Proverb module (730 offline non-repeating proverbs).
 *
 * Important consumption rule:
 * - Simply displaying or dismissing the floating popup NEVER increments [readCount] or consumes
 *   the current proverb.
 * - A proverb is marked read (added to persisted read IDs) ONLY when the user actively expands
 *   the floating popup, opens the reader dialog, or browses inside the reader.
 * - [isFloatingDismissedForSession] is kept strictly in memory so closing the popup hides it for
 *   the current session and shows it again on the next app launch.
 */
data class IranianProverbUiState(
    val currentProverb: IranianProverb? = null,
    val totalCount: Int = 730,
    val cycleNumber: Int = 1,
    val readCount: Int = 0,
    val isCurrentRead: Boolean = false,
    val bookmarkedIds: Set<Int> = emptySet(),
    val isFloatingDismissedForSession: Boolean = false,
    val isFloatingExpanded: Boolean = false,
    val isReaderDialogOpen: Boolean = false,
    val isCatalogDialogOpen: Boolean = false,
    val catalogInitialTab: ProverbCatalogTab = ProverbCatalogTab.FAVORITES
) {
    val remainingCount: Int
        get() = (totalCount - readCount).coerceAtLeast(0)

    val isCurrentBookmarked: Boolean
        get() = currentProverb?.id?.let { it in bookmarkedIds } == true
}

enum class ProverbCatalogTab(val titleFa: String) {
    FAVORITES("علاقه‌مندی‌ها"),
    ALL_PROVERBS("جستجو در ۷۳۰ مثل")
}

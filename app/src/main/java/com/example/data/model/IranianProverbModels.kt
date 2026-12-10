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
 */
data class IranianProverbUiState(
    val currentProverb: IranianProverb? = null,
    val totalCount: Int = 730,
    val cycleNumber: Int = 1,
    val seenCount: Int = 0,
    val bookmarkedIds: Set<Int> = emptySet(),
    val isReaderDialogOpen: Boolean = false,
    val isCatalogDialogOpen: Boolean = false,
    val catalogInitialTab: ProverbCatalogTab = ProverbCatalogTab.FAVORITES
) {
    val isCurrentBookmarked: Boolean
        get() = currentProverb?.id?.let { it in bookmarkedIds } == true
}

enum class ProverbCatalogTab(val titleFa: String) {
    FAVORITES("علاقه‌مندی‌ها"),
    ALL_PROVERBS("جستجو در ۷۳۰ مثل")
}

package com.example.data.model

data class TopCryptoItem(
    val rank: Int,
    val slug: String,
    val symbol: String,
    val nameFa: String,
    val nameEn: String,
    val accentHex: Long,
    val priceUsd: Double = 0.0,
    val displayPriceFormatted: String? = null,
    val changePercent: Double = 0.0,
    val changeUsd: Double = 0.0,
    val displayChangeUsdFormatted: String? = null,
    val isPositiveChange: Boolean = true,
    val isLoaded: Boolean = false
)

data class TopCryptoRatesState(
    val items: List<TopCryptoItem> = emptyList(),
    val lastUpdateTime: String = "",
    val isLoading: Boolean = false,
    val isSuccess: Boolean = true,
    val errorMessage: String? = null,
    val refreshingSlugs: Set<String> = emptySet()
) {
    val loadedCount: Int
        get() = items.count { it.isLoaded && it.priceUsd > 0.0 }

    fun isItemRefreshing(slug: String): Boolean = slug in refreshingSlugs
}

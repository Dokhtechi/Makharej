package com.example.data.network

import android.content.Context
import com.example.data.model.TopCryptoItem
import com.example.data.model.TopCryptoRatesState
import com.example.utils.PersianDateHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.squareup.moshi.Moshi
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.abs

/**
 * Extracts live USD/USDT prices for 30 major cryptocurrencies exclusively from TGJU (`tgju.org`),
 * the exact same source used for Bitcoin (`crypto-bitcoin`) and Gram (`crypto-gram`).
 *
 * Extraction pipeline:
 * 1. Primary: `https://call.tgju.org/ajax.json` (plus rotated mirrors `call1..5.tgju.org/ajax.json`)
 * 2. Secondary: `https://www.tgju.org/crypto` full cryptocurrency HTML table (both slug and table-row match)
 * 3. Tertiary: `https://api.tgju.org/v1/widget/tmp?keys=...` batched JSON query for any remaining slugs
 */
class TgjuTopCryptoService(private val context: Context) {

    private val prefs = context.getSharedPreferences("top_crypto_rates_cache", Context.MODE_PRIVATE)

    data class CryptoSpec(
        val rank: Int,
        val slug: String,
        val fallbackSlugs: List<String>,
        val symbol: String,
        val nameFa: String,
        val nameEn: String,
        val accentHex: Long,
        val minUsd: Double = 0.00000001,
        val maxUsd: Double = 1_500_000.0
    ) {
        val allSlugs: List<String>
            get() = listOf(slug) + fallbackSlugs
    }

    data class ParsedCryptoQuote(
        val priceUsd: Double,
        val changePercent: Double = 0.0,
        val changeUsd: Double = 0.0,
        val isPositive: Boolean = true
    )

    fun getCachedOrDefault(err: String? = null): TopCryptoRatesState {
        val todayTehranDay = getTehranShamsiDay(System.currentTimeMillis())
        purgePreviousDayCacheIfNeeded(todayTehranDay)
        return buildStateFromCache(errorMessage = err)
    }

    suspend fun fetchTop30Rates(): TopCryptoRatesState = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val nonce = UUID.randomUUID().toString().replace("-", "").take(12)
        val todayTehranDay = getTehranShamsiDay(now)
        purgePreviousDayCacheIfNeeded(todayTehranDay)

        val collected = mutableMapOf<String, ParsedCryptoQuote>()

        // 1. Primary: TGJU live AJAX ticker (same feed as MarketRatesService)
        val ajaxMirrors = buildList {
            val idx = ((now / 1000L) % TGJU_LIVE_AJAX_MIRRORS.size).toInt()
            add(TGJU_LIVE_AJAX_MIRRORS[idx])
            val secondaryIdx = (idx + 1) % TGJU_LIVE_AJAX_MIRRORS.size
            if (secondaryIdx != idx) add(TGJU_LIVE_AJAX_MIRRORS[secondaryIdx])
        }
        for (mirror in ajaxMirrors) {
            val json = fetchUrlText("$mirror?_t=$now&r=$nonce", timeoutMs = 10_000)
            if (!json.isNullOrBlank()) {
                val parsed = parseFromTgjuAjaxJson(json)
                parsed.forEach { (slug, quote) ->
                    collected.putIfAbsent(slug, quote)
                }
                if (collected.size >= 20) break
            }
        }

        // 2. Secondary: TGJU full crypto market HTML table (`https://www.tgju.org/crypto`)
        if (collected.size < TOP_30_SPECS.size) {
            val cryptoHtml = try {
                withTimeoutOrNull(12_000L) {
                    fetchUrlText("https://www.tgju.org/crypto?_t=$now&r=$nonce", timeoutMs = 11_000)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                null
            }
            if (!cryptoHtml.isNullOrBlank()) {
                val htmlParsed = parseFromTgjuCryptoHtml(cryptoHtml)
                htmlParsed.forEach { (slug, quote) ->
                    collected.putIfAbsent(slug, quote)
                }
            }
        }

        // 3. Tertiary: TGJU widget API for any remaining missing coins (batched)
        val missingSpecs = TOP_30_SPECS.filter { it.slug !in collected }
        if (missingSpecs.isNotEmpty()) {
            val allCandidateSlugs = missingSpecs.flatMap { it.allSlugs }.distinct()
            allCandidateSlugs.chunked(18).forEach { chunk ->
                val keysParam = chunk.joinToString(",")
                val widgetJson = try {
                    withTimeoutOrNull(8_000L) {
                        fetchUrlText(
                            "https://api.tgju.org/v1/widget/tmp?keys=$keysParam&_t=$now&r=$nonce",
                            timeoutMs = 7_500
                        )
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    null
                }
                if (!widgetJson.isNullOrBlank()) {
                    val widgetParsed = parseFromTgjuWidgetJson(widgetJson)
                    widgetParsed.forEach { (slug, quote) ->
                        collected.putIfAbsent(slug, quote)
                    }
                }
            }
        }

        if (collected.isNotEmpty()) {
            saveQuotesToCache(collected, now = now, todayTehranDay = todayTehranDay)
            return@withContext buildStateFromCache(errorMessage = null)
        }

        buildStateFromCache(
            errorMessage = "خطا در دریافت قیمت لحظه‌ای رمزارزها از tgju.org؛ اتصال اینترنت را بررسی کنید."
        )
    }

    /**
     * Refreshes a single cryptocurrency independently from TGJU (`tgju.org`) without blocking the others.
     */
    suspend fun fetchSingleCrypto(slug: String): Pair<TopCryptoRatesState, Boolean> = withContext(Dispatchers.IO) {
        val spec = TOP_30_SPECS.firstOrNull { it.slug == slug }
            ?: return@withContext buildStateFromCache(errorMessage = null) to false

        val now = System.currentTimeMillis()
        val nonce = UUID.randomUUID().toString().replace("-", "").take(12)
        val todayTehranDay = getTehranShamsiDay(now)
        purgePreviousDayCacheIfNeeded(todayTehranDay)

        var found: ParsedCryptoQuote? = null

        // 1. Fast widget endpoint for this coin's slugs
        val keysParam = spec.allSlugs.joinToString(",")
        val widgetJson = fetchUrlText(
            "https://api.tgju.org/v1/widget/tmp?keys=$keysParam&_t=$now&r=$nonce",
            timeoutMs = 8_000
        )
        if (!widgetJson.isNullOrBlank()) {
            found = parseFromTgjuWidgetJson(widgetJson)[spec.slug]
        }

        // 2. Live AJAX feed fallback
        if (found == null) {
            val mirror = TGJU_LIVE_AJAX_MIRRORS[((now / 1000L) % TGJU_LIVE_AJAX_MIRRORS.size).toInt()]
            val ajaxJson = fetchUrlText("$mirror?_t=$now&r=$nonce", timeoutMs = 9_000)
            if (!ajaxJson.isNullOrBlank()) {
                found = parseFromTgjuAjaxJson(ajaxJson)[spec.slug]
            }
        }

        // 3. Direct TGJU profile page fallback (`https://www.tgju.org/profile/<slug>`)
        if (found == null) {
            for (candidateSlug in spec.allSlugs.take(2)) {
                val html = fetchUrlText(
                    "https://www.tgju.org/profile/$candidateSlug?_t=$now&r=$nonce",
                    timeoutMs = 9_000
                )
                if (!html.isNullOrBlank()) {
                    found = parseFromTgjuProfileHtml(html, spec)
                    if (found != null) break
                }
            }
        }

        if (found != null) {
            saveQuotesToCache(mapOf(spec.slug to found), now = now, todayTehranDay = todayTehranDay)
            return@withContext buildStateFromCache(errorMessage = null) to true
        }

        buildStateFromCache(errorMessage = null) to false
    }

    private fun saveQuotesToCache(
        quotes: Map<String, ParsedCryptoQuote>,
        now: Long,
        todayTehranDay: String
    ) {
        val shamsiUpdate = MarketRatesService.formatExactRefreshTimestamp(now)
        prefs.edit().apply {
            quotes.forEach { (slug, rawQuote) ->
                val enriched = enrichFlatChangeWithDailyReference(slug, rawQuote, todayTehranDay)
                val prefix = "v1_${slug}_"
                putString("${prefix}price", enriched.priceUsd.toString())
                putString("${prefix}dp", enriched.changePercent.toString())
                putString("${prefix}d", enriched.changeUsd.toString())
                putBoolean("${prefix}pos", enriched.isPositive)
                putString("${prefix}day", todayTehranDay)

                // Store today's first observed price as daily baseline if not set yet
                val refDay = prefs.getString("${prefix}ref_day", "") ?: ""
                val existingRef = prefs.getString("${prefix}ref_price", "")?.toDoubleOrNull() ?: 0.0
                if (refDay != todayTehranDay || existingRef <= 0.0) {
                    putString("${prefix}ref_day", todayTehranDay)
                    putString("${prefix}ref_price", enriched.priceUsd.toString())
                }
            }
            putString("v1_last_update", shamsiUpdate)
            putString("v1_cache_day", todayTehranDay)
            apply()
        }
    }

    private fun enrichFlatChangeWithDailyReference(
        slug: String,
        quote: ParsedCryptoQuote,
        todayTehranDay: String
    ): ParsedCryptoQuote {
        if (quote.changePercent > 0.0 || quote.changeUsd > 0.0) return quote
        val prefix = "v1_${slug}_"
        val refDay = prefs.getString("${prefix}ref_day", "") ?: ""
        val refPrice = if (refDay == todayTehranDay) {
            prefs.getString("${prefix}ref_price", "")?.toDoubleOrNull() ?: 0.0
        } else 0.0
        val prevCachedDay = prefs.getString("${prefix}day", "") ?: ""
        val prevCachedPrice = if (prevCachedDay == todayTehranDay) {
            prefs.getString("${prefix}price", "")?.toDoubleOrNull() ?: 0.0
        } else 0.0

        val baseline = when {
            refPrice > 0.0 && abs(quote.priceUsd - refPrice) > 1e-11 -> refPrice
            prevCachedPrice > 0.0 && abs(quote.priceUsd - prevCachedPrice) > 1e-11 -> prevCachedPrice
            else -> 0.0
        }
        if (baseline <= 0.0) return quote

        val delta = quote.priceUsd - baseline
        val absDelta = abs(delta)
        val pct = (absDelta / baseline) * 100.0
        return quote.copy(
            changePercent = pct,
            changeUsd = absDelta,
            isPositive = delta >= 0.0
        )
    }

    private fun buildStateFromCache(errorMessage: String?): TopCryptoRatesState {
        val todayTehranDay = getTehranShamsiDay(System.currentTimeMillis())
        val items = TOP_30_SPECS.map { spec ->
            val prefix = "v1_${spec.slug}_"
            val savedDay = prefs.getString("${prefix}day", "") ?: ""
            val price = if (savedDay == todayTehranDay) {
                prefs.getString("${prefix}price", "")?.toDoubleOrNull() ?: 0.0
            } else 0.0

            if (price > 0.0) {
                val dp = prefs.getString("${prefix}dp", "")?.toDoubleOrNull() ?: 0.0
                val d = prefs.getString("${prefix}d", "")?.toDoubleOrNull() ?: 0.0
                val isPos = prefs.getBoolean("${prefix}pos", true)
                TopCryptoItem(
                    rank = spec.rank,
                    slug = spec.slug,
                    symbol = spec.symbol,
                    nameFa = spec.nameFa,
                    nameEn = spec.nameEn,
                    accentHex = spec.accentHex,
                    priceUsd = price,
                    displayPriceFormatted = formatUsdPrice(price),
                    changePercent = abs(dp),
                    changeUsd = abs(d),
                    displayChangeUsdFormatted = if (abs(d) > 0.0) formatUsdPrice(abs(d)) else null,
                    isPositiveChange = isPos,
                    isLoaded = true
                )
            } else {
                TopCryptoItem(
                    rank = spec.rank,
                    slug = spec.slug,
                    symbol = spec.symbol,
                    nameFa = spec.nameFa,
                    nameEn = spec.nameEn,
                    accentHex = spec.accentHex,
                    isLoaded = false
                )
            }
        }
        val lastUpdate = prefs.getString("v1_last_update", "") ?: ""
        return TopCryptoRatesState(
            items = items,
            lastUpdateTime = lastUpdate,
            isLoading = false,
            isSuccess = errorMessage == null,
            errorMessage = errorMessage
        )
    }

    private fun purgePreviousDayCacheIfNeeded(todayTehranDay: String) {
        val cachedDay = prefs.getString("v1_cache_day", "") ?: ""
        if (cachedDay.isNotBlank() && cachedDay != todayTehranDay) {
            prefs.edit().clear().putString("v1_cache_day", todayTehranDay).apply()
        }
    }

    private fun fetchUrlText(urlStr: String, timeoutMs: Int = 10_000): String? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlStr)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                useCaches = false
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                setRequestProperty("Accept", "application/json, text/html, */*;q=0.8")
                setRequestProperty("Accept-Language", "fa-IR,fa;q=0.9,en-US;q=0.8,en;q=0.7")
                setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("Referer", "https://www.tgju.org/crypto")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    companion object {
        private val TGJU_LIVE_AJAX_MIRRORS = listOf(
            "https://call.tgju.org/ajax.json",
            "https://call1.tgju.org/ajax.json",
            "https://call2.tgju.org/ajax.json",
            "https://call3.tgju.org/ajax.json",
            "https://call4.tgju.org/ajax.json",
            "https://call5.tgju.org/ajax.json"
        )

        private val HTML_TAG_REGEX = Regex("<[^>]*>")
        private val NUMBER_REGEX = Regex("""-?\d+(?:,\d{3})*(?:\.\d+)?""")
        private val PERCENT_REGEX = Regex("""(-?\d+(?:\.\d+)?)\s*%""")
        private val TR_BLOCK_REGEX = Regex("""<tr\b[\s\S]*?</tr>""", RegexOption.IGNORE_CASE)

        /**
         * Curated Top 30 Major Cryptocurrencies with TGJU (`tgju.org`) primary slugs,
         * fallback slug aliases, Persian & English names, ticker symbols, and USD sanity bounds.
         */
        val TOP_30_SPECS: List<CryptoSpec> = listOf(
            CryptoSpec(1, "crypto-bitcoin", listOf("bitcoin"), "BTC", "بیت‌کوین", "Bitcoin", 0xFFF7931A, 1_000.0, 1_500_000.0),
            CryptoSpec(2, "crypto-ethereum", listOf("ethereum"), "ETH", "اتریوم", "Ethereum", 0xFF627EEA, 50.0, 100_000.0),
            CryptoSpec(3, "crypto-tether", listOf("crypto-tether-usd", "tether"), "USDT", "تتر", "Tether", 0xFF26A17B, 0.5, 1.5),
            CryptoSpec(4, "crypto-binance-coin", listOf("crypto-bnb", "crypto-binancecoin"), "BNB", "بایننس کوین", "BNB", 0xFFF3BA2F, 5.0, 20_000.0),
            CryptoSpec(5, "crypto-solana", listOf("solana"), "SOL", "سولانا", "Solana", 0xFF9945FF, 0.5, 20_000.0),
            CryptoSpec(6, "crypto-ripple", listOf("crypto-xrp", "ripple"), "XRP", "ریپل", "XRP", 0xFF23292F, 0.01, 500.0),
            CryptoSpec(7, "crypto-usd-coin", listOf("crypto-usdc", "usd-coin"), "USDC", "یواس‌دی کوین", "USD Coin", 0xFF2775CA, 0.5, 1.5),
            CryptoSpec(8, "crypto-dogecoin", listOf("dogecoin"), "DOGE", "دوج‌کوین", "Dogecoin", 0xFFC2A633, 0.0001, 50.0),
            CryptoSpec(9, "crypto-cardano", listOf("cardano"), "ADA", "کاردانو", "Cardano", 0xFF0033AD, 0.01, 100.0),
            CryptoSpec(10, "crypto-tron", listOf("tron"), "TRX", "ترون", "TRON", 0xFFEF0027, 0.001, 50.0),
            CryptoSpec(11, "crypto-gram", listOf("crypto-toncoin", "crypto-gram-ton", "gram"), "GRAM", "گرام (تون)", "Gram / Toncoin", 0xFF0088CC, 0.00001, 100.0),
            CryptoSpec(12, "crypto-avalanche", listOf("crypto-avax", "avalanche"), "AVAX", "آوالانچ", "Avalanche", 0xFFE84142, 0.1, 5_000.0),
            CryptoSpec(13, "crypto-chainlink", listOf("chainlink"), "LINK", "چین‌لینک", "Chainlink", 0xFF2A5ADA, 0.1, 2_000.0),
            CryptoSpec(14, "crypto-shiba-inu", listOf("crypto-shiba", "shiba-inu"), "SHIB", "شیبا اینو", "Shiba Inu", 0xFFFFA409, 0.00000001, 0.5),
            CryptoSpec(15, "crypto-sui", listOf("sui"), "SUI", "سویی", "Sui", 0xFF4DA2FF, 0.01, 500.0),
            CryptoSpec(16, "crypto-stellar", listOf("crypto-xlm", "stellar"), "XLM", "استلار", "Stellar", 0xFF14B6E7, 0.001, 100.0),
            CryptoSpec(17, "crypto-bitcoin-cash", listOf("bitcoin-cash"), "BCH", "بیت‌کوین کش", "Bitcoin Cash", 0xFF0AC18E, 1.0, 50_000.0),
            CryptoSpec(18, "crypto-polkadot", listOf("polkadot"), "DOT", "پولکادات", "Polkadot", 0xFFE6007A, 0.1, 1_000.0),
            CryptoSpec(19, "crypto-litecoin", listOf("litecoin"), "LTC", "لایت‌کوین", "Litecoin", 0xFF345D9D, 1.0, 10_000.0),
            CryptoSpec(20, "crypto-hedera", listOf("crypto-hedera-hashgraph", "crypto-hbar"), "HBAR", "هدرا", "Hedera", 0xFF222222, 0.001, 100.0),
            CryptoSpec(21, "crypto-uniswap", listOf("uniswap"), "UNI", "یونی‌سوپ", "Uniswap", 0xFFFF007A, 0.1, 1_000.0),
            CryptoSpec(22, "crypto-pepe", listOf("pepe"), "PEPE", "پپه", "Pepe", 0xFF3D9C40, 0.000000001, 0.5),
            CryptoSpec(23, "crypto-near", listOf("crypto-near-protocol", "near-protocol"), "NEAR", "نیر پروتکل", "NEAR Protocol", 0xFF00C08B, 0.05, 500.0),
            CryptoSpec(24, "crypto-aptos", listOf("aptos"), "APT", "آپتوس", "Aptos", 0xFF2DD8A7, 0.1, 1_000.0),
            CryptoSpec(25, "crypto-internet-computer", listOf("crypto-icp", "internet-computer"), "ICP", "اینترنت کامپیوتر", "Internet Computer", 0xFF29ABE2, 0.1, 2_000.0),
            CryptoSpec(26, "crypto-ethereum-classic", listOf("ethereum-classic"), "ETC", "اتریوم کلاسیک", "Ethereum Classic", 0xFF328332, 0.5, 5_000.0),
            CryptoSpec(27, "crypto-polygon", listOf("crypto-matic-network", "crypto-polygon-ecosystem-token", "crypto-pol"), "POL", "پالیگان", "Polygon", 0xFF8247E5, 0.01, 200.0),
            CryptoSpec(28, "crypto-arbitrum", listOf("arbitrum"), "ARB", "آربیتروم", "Arbitrum", 0xFF28A0F0, 0.01, 200.0),
            CryptoSpec(29, "crypto-cosmos", listOf("crypto-cosmos-hub", "cosmos"), "ATOM", "کازموس", "Cosmos", 0xFF2E3148, 0.1, 1_000.0),
            CryptoSpec(30, "crypto-filecoin", listOf("filecoin"), "FIL", "فایل‌کوین", "Filecoin", 0xFF0090FF, 0.1, 2_000.0)
        )

        fun formatUsdPrice(value: Double): String {
            val absVal = abs(value)
            return when {
                absVal >= 1.0 -> "$" + String.format(Locale.US, "%,.2f", absVal)
                absVal >= 0.01 -> "$" + String.format(Locale.US, "%.4f", absVal)
                absVal >= 0.0001 -> "$" + String.format(Locale.US, "%.6f", absVal).trimEnd('0').trimEnd('.')
                absVal > 0.0 -> "$" + String.format(Locale.US, "%.8f", absVal).trimEnd('0').trimEnd('.')
                else -> "$0.00"
            }
        }

        private fun getTehranShamsiDay(epochMs: Long): String {
            val tehranTz = TimeZone.getTimeZone("Asia/Tehran")
            val cal = Calendar.getInstance(tehranTz)
            cal.timeInMillis = epochMs
            return PersianDateHelper.gregorianToJalali(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            ).format()
        }

        private val MOSHI_ANY_ADAPTER = Moshi.Builder().build().adapter(Any::class.java)

        @Suppress("UNCHECKED_CAST")
        private fun parseJsonMap(jsonStr: String): Map<String, Any?>? {
            return try {
                MOSHI_ANY_ADAPTER.fromJson(jsonStr) as? Map<String, Any?>
            } catch (_: Throwable) {
                null
            }
        }

        private fun Map<String, Any?>.optStringValue(key: String): String {
            val v = this[key] ?: return ""
            return when (v) {
                is String -> v
                is Number -> v.toString()
                else -> v.toString()
            }
        }

        /**
         * Parses TGJU live AJAX JSON (`call.tgju.org/ajax.json`) for all matching coins in [TOP_30_SPECS].
         * Strictly ignores `-irr` Rial entries and validates USD price bounds per coin.
         */
        @Suppress("UNCHECKED_CAST")
        fun parseFromTgjuAjaxJson(jsonStr: String): Map<String, ParsedCryptoQuote> {
            val result = mutableMapOf<String, ParsedCryptoQuote>()
            val root = parseJsonMap(jsonStr) ?: return result
            val current = (root["current"] as? Map<String, Any?>) ?: root

            val keyMap = mutableMapOf<String, String>()
            for (k in current.keys) {
                val low = k.lowercase(Locale.US)
                if (!low.endsWith("-irr") && !low.contains("rial") && !low.contains("toman")) {
                    keyMap[low] = k
                }
            }

            for (spec in TOP_30_SPECS) {
                val matchedKey = spec.allSlugs.firstNotNullOfOrNull { candidate ->
                    keyMap[candidate.lowercase(Locale.US)]
                } ?: continue
                val obj = current[matchedKey] as? Map<String, Any?> ?: continue
                val quote = parseTgjuItemMap(obj, spec) ?: continue
                result[spec.slug] = quote
            }
            return result
        }

        /**
         * Parses TGJU widget JSON (`api.tgju.org/v1/widget/tmp?keys=...`) supporting both:
         * - `response.indicators` JSON array of `{ "name": "crypto-...", "p": "...", ... }`
         * - Object map keyed by slug
         */
        @Suppress("UNCHECKED_CAST")
        fun parseFromTgjuWidgetJson(jsonStr: String): Map<String, ParsedCryptoQuote> {
            val result = mutableMapOf<String, ParsedCryptoQuote>()
            val root = parseJsonMap(jsonStr) ?: return result
            val responseObj = root["response"] as? Map<String, Any?>

            // Case 1: Standard TGJU widget format — response.indicators is a JSONArray
            val indicatorsList = responseObj?.get("indicators") as? List<*>
            if (indicatorsList != null) {
                val byName = mutableMapOf<String, Map<String, Any?>>()
                for (entry in indicatorsList) {
                    val item = entry as? Map<String, Any?> ?: continue
                    val name = item.optStringValue("name").trim().lowercase(Locale.US)
                    if (name.isNotBlank() && !name.endsWith("-irr") && !name.contains("rial")) {
                        byName[name] = item
                    }
                }
                for (spec in TOP_30_SPECS) {
                    val item = spec.allSlugs.firstNotNullOfOrNull { candidate ->
                        byName[candidate.lowercase(Locale.US)]
                    } ?: continue
                    val quote = parseTgjuItemMap(item, spec) ?: continue
                    result[spec.slug] = quote
                }
                return result
            }

            // Case 2: Map-keyed fallback
            val dataObj = (responseObj?.get("indicators") as? Map<String, Any?>)
                ?: (root["data"] as? Map<String, Any?>)
                ?: (root["current"] as? Map<String, Any?>)
                ?: root

            val keyMap = mutableMapOf<String, String>()
            for (k in dataObj.keys) {
                val low = k.lowercase(Locale.US)
                if (!low.endsWith("-irr") && !low.contains("rial")) {
                    keyMap[low] = k
                }
            }

            for (spec in TOP_30_SPECS) {
                val matchedKey = spec.allSlugs.firstNotNullOfOrNull { candidate ->
                    keyMap[candidate.lowercase(Locale.US)]
                } ?: continue
                val obj = dataObj[matchedKey] as? Map<String, Any?> ?: continue
                val quote = parseTgjuItemMap(obj, spec) ?: continue
                result[spec.slug] = quote
            }
            return result
        }

        private fun parseTgjuItemMap(obj: Map<String, Any?>, spec: CryptoSpec): ParsedCryptoQuote? {
            val price = parseCleanDouble(obj.optStringValue("p")) ?: return null
            if (price < spec.minUsd || price > spec.maxUsd) return null

            val dSigned = parseCleanDouble(obj.optStringValue("d"))
            val dpSigned = parseCleanDouble(obj.optStringValue("dp")) ?: 0.0
            val dt = obj.optStringValue("dt").trim()

            var isNegative = dt.equals("low", ignoreCase = true) ||
                (dSigned != null && dSigned < 0.0) ||
                dpSigned < 0.0

            var absDp = abs(dpSigned)
            var absD = abs(dSigned ?: 0.0)
            if (absD == 0.0 && absDp > 0.0) {
                absD = price * (absDp / 100.0)
            } else if (absDp == 0.0 && absD > 0.0 && price > 0.0) {
                val base = if (isNegative) price + absD else (price - absD).coerceAtLeast(1e-12)
                absDp = (absD / base) * 100.0
            }

            if (absD == 0.0 && absDp == 0.0) {
                val refPrice = listOf("pc", "prev_close", "o", "open", "c")
                    .firstNotNullOfOrNull { field ->
                        parseCleanDouble(obj.optStringValue(field))?.takeIf { it in spec.minUsd..spec.maxUsd }
                    }
                if (refPrice != null && abs(price - refPrice) > 1e-11) {
                    val rawDelta = price - refPrice
                    absD = abs(rawDelta)
                    absDp = (absD / refPrice) * 100.0
                    isNegative = rawDelta < 0.0
                }
            }

            return ParsedCryptoQuote(
                priceUsd = price,
                changePercent = absDp,
                changeUsd = absD,
                isPositive = !isNegative
            )
        }

        /**
         * Parses `https://www.tgju.org/crypto` HTML page using both:
         * 1. Direct slug markers (`data-market-row="<slug>"`, `id="l-<slug>"`, `profile/<slug>`)
         * 2. Table row (`<tr>`) scan matching ticker symbol or Persian/English name for resilience
         *    against slug renames. Strictly ignores `-irr` Rial rows.
         */
        fun parseFromTgjuCryptoHtml(html: String): Map<String, ParsedCryptoQuote> {
            val result = mutableMapOf<String, ParsedCryptoQuote>()
            if (html.isBlank()) return result

            // Pass 1: Scan all <tr> blocks once (fast & avoids duplicate regex work)
            val rows = TR_BLOCK_REGEX.findAll(html).map { it.value }.toList()
            for (row in rows) {
                // Skip IRR / Rial rows so we only extract USD / USDT prices
                if (row.contains("-irr", ignoreCase = true) ||
                    row.contains("تومان") ||
                    row.contains("ریال")
                ) {
                    continue
                }

                // Try slug attribute match first
                val rowSlugMatch = Regex(
                    """(?:data-market-row|data-market-name|id)\s*=\s*["'](?:l-)?([a-z0-9-]+)["']""",
                    RegexOption.IGNORE_CASE
                ).find(row)?.groupValues?.get(1)?.lowercase(Locale.US)
                    ?: Regex("""profile/([a-z0-9-]+)""", RegexOption.IGNORE_CASE)
                        .find(row)?.groupValues?.get(1)?.lowercase(Locale.US)

                var matchedSpec: CryptoSpec? = if (rowSlugMatch != null) {
                    TOP_30_SPECS.firstOrNull { spec ->
                        spec.slug !in result && spec.allSlugs.any { it.equals(rowSlugMatch, ignoreCase = true) }
                    }
                } else null

                // Fallback: match by ticker symbol or English/Persian name inside row text
                if (matchedSpec == null) {
                    val plainText = HTML_TAG_REGEX.replace(row, " ")
                    matchedSpec = TOP_30_SPECS.firstOrNull { spec ->
                        spec.slug !in result && matchesRowByNameOrSymbol(plainText, spec)
                    }
                }

                if (matchedSpec != null) {
                    val quote = extractQuoteFromHtmlBlock(row, matchedSpec)
                    if (quote != null) {
                        result[matchedSpec.slug] = quote
                    }
                }
            }

            // Pass 2: Direct marker search in full HTML (for <li> / ticker cards outside <table>)
            for (spec in TOP_30_SPECS) {
                if (spec.slug in result) continue
                val markers = spec.allSlugs.flatMap { s ->
                    listOf(
                        "data-market-row=\"$s\"",
                        "id=\"l-$s\"",
                        "profile/$s\""
                    )
                }
                for (marker in markers) {
                    val idx = html.indexOf(marker, ignoreCase = true)
                    if (idx < 0) continue
                    val liStart = html.lastIndexOf("<li", idx, ignoreCase = true)
                    val trStart = html.lastIndexOf("<tr", idx, ignoreCase = true)
                    val tagStart = maxOf(liStart, trStart).takeIf { it >= 0 && idx - it < 260 } ?: idx
                    val end = minOf(html.length, tagStart + 1400)
                    val block = html.substring(tagStart, end)
                    if (block.contains("-irr", ignoreCase = true)) continue
                    val quote = extractQuoteFromHtmlBlock(block, spec)
                    if (quote != null) {
                        result[spec.slug] = quote
                        break
                    }
                }
            }

            return result
        }

        /**
         * Parses a single TGJU profile page (`https://www.tgju.org/profile/crypto-...`) for single-coin refresh.
         */
        fun parseFromTgjuProfileHtml(html: String, spec: CryptoSpec): ParsedCryptoQuote? {
            if (html.isBlank()) return null
            val infoPrice = Regex(
                """class\s*=\s*["'][^"']*\binfo-price\b[^"']*["'][^>]*>\s*([^<]+)<""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.get(1)?.let { parseCleanDouble(it) }
                ?: Regex("""data-price\s*=\s*["']([\d,\.]+)["']""", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.get(1)?.let { parseCleanDouble(it) }
                ?: return null

            if (infoPrice !in spec.minUsd..spec.maxUsd) return null

            val isNegative = Regex(
                """class\s*=\s*["'][^"']*\binfo-change\b[^"']*\blow\b[^"']*["']""",
                RegexOption.IGNORE_CASE
            ).containsMatchIn(html)

            val changeBlock = Regex(
                """class\s*=\s*["'][^"']*\binfo-change\b[^"']*["'][^>]*>([\s\S]*?)</(?:span|div|td)>""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.get(1) ?: ""

            val cleanChange = PersianDateHelper.toEnglishDigits(HTML_TAG_REGEX.replace(changeBlock, " "))
                .replace("٬", ",")
                .replace("٪", "%")
                .trim()

            val pctMatch = PERCENT_REGEX.find(cleanChange)
            val pctVal = abs(pctMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0)
            val withoutPct = if (pctMatch != null) cleanChange.removeRange(pctMatch.range) else cleanChange
            val signedAmt = NUMBER_REGEX.find(withoutPct)?.value?.replace(",", "")?.toDoubleOrNull() ?: 0.0
            val negFromSign = signedAmt < 0.0 || (pctMatch?.groupValues?.get(1)?.startsWith("-") == true)

            val absAmt = if (abs(signedAmt) > 0.0) abs(signedAmt) else if (pctVal > 0.0) infoPrice * (pctVal / 100.0) else 0.0
            return ParsedCryptoQuote(
                priceUsd = infoPrice,
                changePercent = pctVal,
                changeUsd = absAmt,
                isPositive = !(isNegative || negFromSign)
            )
        }

        private fun matchesRowByNameOrSymbol(plainText: String, spec: CryptoSpec): Boolean {
            // Exact word-boundary ticker match e.g. "(BTC)" or " BTC "
            val symbolRegex = Regex("""(?:^|[\s(\[/\-])${Regex.escape(spec.symbol)}(?:$|[\s)\]/\-])""")
            if (symbolRegex.containsMatchIn(plainText)) return true
            if (plainText.contains(spec.nameEn, ignoreCase = true)) return true
            val shortFa = spec.nameFa.substringBefore(" (").trim()
            if (shortFa.length >= 3 && plainText.contains(shortFa)) return true
            return false
        }

        private fun extractQuoteFromHtmlBlock(block: String, spec: CryptoSpec): ParsedCryptoQuote? {
            val isNegative = Regex("""class\s*=\s*["'][^"']*\blow\b[^"']*["']""", RegexOption.IGNORE_CASE)
                .containsMatchIn(block) ||
                Regex("""data-dt\s*=\s*["']low["']""", RegexOption.IGNORE_CASE).containsMatchIn(block)

            val dataPrice = Regex("""data-price\s*=\s*["']([\d,\.]+)["']""", RegexOption.IGNORE_CASE)
                .find(block)?.groupValues?.get(1)
            val nfMatches = Regex(
                """class\s*=\s*["'][^"']*\b(?:info-price|nf)\b[^"']*["'][^>]*>\s*([^<]+)<""",
                RegexOption.IGNORE_CASE
            ).findAll(block).map { it.groupValues[1] }.toList()
            val dollarMatches = Regex("""\$\s*([0-9۰-۹,٬\.]+)""").findAll(block).map { it.groupValues[1] }.toList()
            val tdMatches = Regex("""<td[^>]*>\s*\$?\s*([0-9۰-۹,٬\.]+)\s*</td>""", RegexOption.IGNORE_CASE)
                .findAll(block).map { it.groupValues[1] }.toList()

            val candidates = buildList {
                if (dataPrice != null) add(dataPrice)
                addAll(dollarMatches)
                addAll(nfMatches)
                addAll(tdMatches)
            }

            val price = candidates.firstNotNullOfOrNull { raw ->
                parseCleanDouble(raw)?.takeIf { it in spec.minUsd..spec.maxUsd }
            } ?: return null

            val infoChangeRaw = Regex(
                """class\s*=\s*["'][^"']*\b(?:info-change|change)\b[^"']*["'][^>]*>([\s\S]*?)</(?:span|td|div)>""",
                RegexOption.IGNORE_CASE
            ).find(block)?.groupValues?.get(1)
                ?: Regex(
                    """<span[^>]*class\s*=\s*["'][^"']*\b(?:high|low)\b[^"']*["'][^>]*>([\s\S]*?)</span>""",
                    RegexOption.IGNORE_CASE
                ).find(block)?.groupValues?.get(1)
                ?: ""

            val cleanChange = PersianDateHelper.toEnglishDigits(HTML_TAG_REGEX.replace(infoChangeRaw, " "))
                .replace("٬", ",")
                .replace("٪", "%")
                .trim()

            val pctMatch = PERCENT_REGEX.find(cleanChange)
                ?: PERCENT_REGEX.find(PersianDateHelper.toEnglishDigits(HTML_TAG_REGEX.replace(block, " ")).replace("٪", "%"))
            val pctVal = abs(pctMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0)

            val withoutPct = if (pctMatch != null && cleanChange.contains(pctMatch.value)) {
                cleanChange.replace(pctMatch.value, "")
            } else {
                cleanChange
            }
            val signedAmt = NUMBER_REGEX.find(withoutPct)?.value?.replace(",", "")?.toDoubleOrNull() ?: 0.0
            val negFromSign = signedAmt < 0.0 || (pctMatch?.groupValues?.get(1)?.startsWith("-") == true)

            val absAmt = if (abs(signedAmt) > 0.0 && abs(signedAmt) < price * 0.99) {
                abs(signedAmt)
            } else if (pctVal > 0.0) {
                price * (pctVal / 100.0)
            } else {
                0.0
            }

            return ParsedCryptoQuote(
                priceUsd = price,
                changePercent = pctVal,
                changeUsd = absAmt,
                isPositive = !(isNegative || negFromSign)
            )
        }

        private fun parseCleanDouble(raw: String?): Double? {
            if (raw.isNullOrBlank()) return null
            val stripped = HTML_TAG_REGEX.replace(raw, " ")
            val normalized = PersianDateHelper.toEnglishDigits(stripped)
                .replace("٬", "")
                .replace(",", "")
                .replace("$", "")
                .replace("٪", "%")
                .trim()
            return NUMBER_REGEX.find(normalized)?.value?.replace(",", "")?.toDoubleOrNull()
        }
    }
}

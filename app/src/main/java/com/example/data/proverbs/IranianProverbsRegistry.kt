package com.example.data.proverbs

import com.example.data.model.IranianProverb

/**
 * Central offline registry of 730 authentic, non-repeating Iranian proverbs (IDs 1..730).
 */
object IranianProverbsRegistry {

    const val TOTAL_COUNT: Int = 730

    val allProverbs: List<IranianProverb> by lazy {
        buildList(TOTAL_COUNT) {
            addAll(ProverbsBatch01.items)
            addAll(ProverbsBatch02.items)
            addAll(ProverbsBatch03.items)
            addAll(ProverbsBatch04.items)
            addAll(ProverbsBatch05.items)
            addAll(ProverbsBatch06.items)
            addAll(ProverbsBatch07.items)
            addAll(ProverbsBatch08.items)
            addAll(ProverbsBatch09.items)
            addAll(ProverbsBatch10.items)
            addAll(ProverbsBatch11.items)
            addAll(ProverbsBatch12.items)
            addAll(ProverbsBatch13.items)
            addAll(ProverbsBatch14.items)
            addAll(ProverbsBatch15.items)
        }
    }

    private val byIdMap: Map<Int, IranianProverb> by lazy {
        allProverbs.associateBy { it.id }
    }

    val allCategories: List<String> by lazy {
        allProverbs.map { it.category }.distinct()
    }

    fun byId(id: Int): IranianProverb? = byIdMap[id]

    fun firstOrDefault(): IranianProverb = allProverbs.first()

    fun normalizePersianForSearch(input: String): String {
        return input
            .trim()
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace('ة', 'ه')
            .replace("\u200C", " ")
            .replace(Regex("\\s+"), " ")
            .lowercase()
    }

    fun search(query: String, category: String? = null): List<IranianProverb> {
        val normalizedQuery = normalizePersianForSearch(query)
        return allProverbs.filter { item ->
            val matchesCategory = category.isNullOrBlank() || item.category == category
            if (!matchesCategory) return@filter false
            if (normalizedQuery.isEmpty()) return@filter true
            normalizePersianForSearch(item.proverb).contains(normalizedQuery) ||
                normalizePersianForSearch(item.meaning).contains(normalizedQuery) ||
                normalizePersianForSearch(item.usage).contains(normalizedQuery) ||
                normalizePersianForSearch(item.originStory).contains(normalizedQuery) ||
                normalizePersianForSearch(item.category).contains(normalizedQuery) ||
                item.id.toString() == normalizedQuery
        }
    }

    fun formatForShare(proverb: IranianProverb): String {
        return buildString {
            appendLine("«${proverb.proverb}»")
            appendLine()
            appendLine("دسته: ${proverb.category} (شماره ${proverb.id} از $TOTAL_COUNT)")
            appendLine()
            appendLine("معنی و مفهوم:")
            appendLine(proverb.meaning)
            appendLine()
            appendLine("کاربرد در گفت‌وگو:")
            appendLine(proverb.usage)
            appendLine()
            appendLine("داستان و ریشه ضرب‌المثل:")
            appendLine(proverb.originStory)
            appendLine()
            append("منبع: ${proverb.source}")
        }
    }
}

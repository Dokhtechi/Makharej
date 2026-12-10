package com.example.data.proverbs

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.IranianProverb
import com.example.data.model.IranianProverbUiState

/**
 * Pure state snapshot for the non-repeating 730-proverb launch progression & bookmark engine.
 */
data class ProverbProgressSnapshot(
    val currentId: Int,
    val seenIds: Set<Int>,
    val cycleNumber: Int,
    val bookmarkedIds: Set<Int>
)

/**
 * Deterministic, JVM-testable progression engine guaranteeing all 730 proverbs appear
 * without repetition across 730 launches before resetting for the next cycle.
 */
object ProverbCycleEngine {

    fun advanceForNewLaunch(
        previous: ProverbProgressSnapshot?,
        allProverbs: List<IranianProverb> = IranianProverbsRegistry.allProverbs
    ): ProverbProgressSnapshot {
        if (allProverbs.isEmpty()) {
            return ProverbProgressSnapshot(
                currentId = 1,
                seenIds = emptySet(),
                cycleNumber = 1,
                bookmarkedIds = previous?.bookmarkedIds ?: emptySet()
            )
        }
        val validIds = allProverbs.map { it.id }.toSet()
        val preservedBookmarks = (previous?.bookmarkedIds ?: emptySet()).intersect(validIds)

        if (previous == null) {
            val firstId = allProverbs.first().id
            return ProverbProgressSnapshot(
                currentId = firstId,
                seenIds = setOf(firstId),
                cycleNumber = 1,
                bookmarkedIds = preservedBookmarks
            )
        }

        val cleanedSeen = previous.seenIds.intersect(validIds)
        val currentCycle = previous.cycleNumber.coerceAtLeast(1)

        val nextUnseen = allProverbs.firstOrNull { it.id !in cleanedSeen }
        return if (nextUnseen != null) {
            ProverbProgressSnapshot(
                currentId = nextUnseen.id,
                seenIds = cleanedSeen + nextUnseen.id,
                cycleNumber = currentCycle,
                bookmarkedIds = preservedBookmarks
            )
        } else {
            // Full 730-proverb cycle completed: start next cycle cleanly from ID 1.
            val restartId = allProverbs.first().id
            ProverbProgressSnapshot(
                currentId = restartId,
                seenIds = setOf(restartId),
                cycleNumber = currentCycle + 1,
                bookmarkedIds = preservedBookmarks
            )
        }
    }

    fun stepNext(
        snapshot: ProverbProgressSnapshot,
        allProverbs: List<IranianProverb> = IranianProverbsRegistry.allProverbs
    ): ProverbProgressSnapshot {
        if (allProverbs.isEmpty()) return snapshot
        val currentIndex = allProverbs.indexOfFirst { it.id == snapshot.currentId }.let {
            if (it >= 0) it else 0
        }
        val nextProverb = allProverbs[(currentIndex + 1) % allProverbs.size]
        return markViewed(snapshot, nextProverb.id, allProverbs.size)
    }

    fun stepPrevious(
        snapshot: ProverbProgressSnapshot,
        allProverbs: List<IranianProverb> = IranianProverbsRegistry.allProverbs
    ): ProverbProgressSnapshot {
        if (allProverbs.isEmpty()) return snapshot
        val currentIndex = allProverbs.indexOfFirst { it.id == snapshot.currentId }.let {
            if (it >= 0) it else 0
        }
        val prevIndex = if (currentIndex == 0) allProverbs.lastIndex else currentIndex - 1
        val prevProverb = allProverbs[prevIndex]
        return markViewed(snapshot, prevProverb.id, allProverbs.size)
    }

    fun selectProverb(
        snapshot: ProverbProgressSnapshot,
        proverbId: Int,
        allProverbs: List<IranianProverb> = IranianProverbsRegistry.allProverbs
    ): ProverbProgressSnapshot {
        if (allProverbs.none { it.id == proverbId }) return snapshot
        return markViewed(snapshot, proverbId, allProverbs.size)
    }

    fun toggleBookmark(snapshot: ProverbProgressSnapshot, proverbId: Int): ProverbProgressSnapshot {
        val updated = if (proverbId in snapshot.bookmarkedIds) {
            snapshot.bookmarkedIds - proverbId
        } else {
            snapshot.bookmarkedIds + proverbId
        }
        return snapshot.copy(bookmarkedIds = updated)
    }

    private fun markViewed(
        snapshot: ProverbProgressSnapshot,
        targetId: Int,
        totalSize: Int
    ): ProverbProgressSnapshot {
        val updatedSeen = snapshot.seenIds + targetId
        return if (updatedSeen.size > totalSize) {
            snapshot.copy(
                currentId = targetId,
                seenIds = setOf(targetId),
                cycleNumber = snapshot.cycleNumber + 1
            )
        } else {
            snapshot.copy(
                currentId = targetId,
                seenIds = updatedSeen
            )
        }
    }
}

/**
 * Offline persistence repository for the 730 Daily Iranian Proverbs feature using SharedPreferences.
 */
class ProverbRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cachedSnapshot: ProverbProgressSnapshot? = null

    fun advanceOnAppLaunch(): IranianProverbUiState {
        val stored = loadStoredSnapshot()
        val advanced = ProverbCycleEngine.advanceForNewLaunch(stored)
        saveSnapshot(advanced)
        return toUiState(advanced)
    }

    fun moveToNext(): IranianProverbUiState {
        val current = getOrLoadSnapshot()
        val next = ProverbCycleEngine.stepNext(current)
        saveSnapshot(next)
        return toUiState(next)
    }

    fun moveToPrevious(): IranianProverbUiState {
        val current = getOrLoadSnapshot()
        val prev = ProverbCycleEngine.stepPrevious(current)
        saveSnapshot(prev)
        return toUiState(prev)
    }

    fun selectById(proverbId: Int): IranianProverbUiState {
        val current = getOrLoadSnapshot()
        val updated = ProverbCycleEngine.selectProverb(current, proverbId)
        saveSnapshot(updated)
        return toUiState(updated)
    }

    fun toggleBookmark(proverbId: Int): IranianProverbUiState {
        val current = getOrLoadSnapshot()
        val updated = ProverbCycleEngine.toggleBookmark(current, proverbId)
        saveSnapshot(updated)
        return toUiState(updated)
    }

    private fun getOrLoadSnapshot(): ProverbProgressSnapshot {
        return cachedSnapshot ?: loadStoredSnapshot() ?: ProverbCycleEngine.advanceForNewLaunch(null).also {
            saveSnapshot(it)
        }
    }

    private fun loadStoredSnapshot(): ProverbProgressSnapshot? {
        if (!prefs.contains(KEY_CURRENT_ID)) return null
        val currentId = prefs.getInt(KEY_CURRENT_ID, 1)
        val cycleNumber = prefs.getInt(KEY_CYCLE_NUMBER, 1).coerceAtLeast(1)
        val seenIds = decodeIdSet(prefs.getString(KEY_SEEN_IDS, ""))
        val bookmarkedIds = decodeIdSet(prefs.getString(KEY_BOOKMARKED_IDS, ""))
        return ProverbProgressSnapshot(
            currentId = currentId,
            seenIds = seenIds,
            cycleNumber = cycleNumber,
            bookmarkedIds = bookmarkedIds
        ).also { cachedSnapshot = it }
    }

    private fun saveSnapshot(snapshot: ProverbProgressSnapshot) {
        cachedSnapshot = snapshot
        prefs.edit()
            .putInt(KEY_CURRENT_ID, snapshot.currentId)
            .putInt(KEY_CYCLE_NUMBER, snapshot.cycleNumber)
            .putString(KEY_SEEN_IDS, encodeIdSet(snapshot.seenIds))
            .putString(KEY_BOOKMARKED_IDS, encodeIdSet(snapshot.bookmarkedIds))
            .apply()
    }

    private fun toUiState(snapshot: ProverbProgressSnapshot): IranianProverbUiState {
        val proverb = IranianProverbsRegistry.byId(snapshot.currentId)
            ?: IranianProverbsRegistry.firstOrDefault()
        return IranianProverbUiState(
            currentProverb = proverb,
            totalCount = IranianProverbsRegistry.allProverbs.size,
            cycleNumber = snapshot.cycleNumber,
            seenCount = snapshot.seenIds.size.coerceAtMost(IranianProverbsRegistry.allProverbs.size),
            bookmarkedIds = snapshot.bookmarkedIds
        )
    }

    private fun encodeIdSet(ids: Set<Int>): String {
        if (ids.isEmpty()) return ""
        return ids.sorted().joinToString(",")
    }

    private fun decodeIdSet(raw: String?): Set<Int> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..IranianProverbsRegistry.TOTAL_COUNT }
            .toSet()
    }

    companion object {
        private const val PREFS_NAME = "iranian_proverbs_prefs"
        private const val KEY_CURRENT_ID = "current_proverb_id"
        private const val KEY_SEEN_IDS = "seen_proverb_ids"
        private const val KEY_CYCLE_NUMBER = "proverb_cycle_number"
        private const val KEY_BOOKMARKED_IDS = "bookmarked_proverb_ids"
    }
}

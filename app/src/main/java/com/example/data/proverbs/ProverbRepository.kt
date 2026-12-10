package com.example.data.proverbs

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.IranianProverb
import com.example.data.model.IranianProverbUiState

/**
 * Pure state snapshot for the offline 730-proverb read-counter, cycle, and bookmark engine.
 *
 * [readIds] strictly tracks ONLY proverbs the user actively opened/read in the current cycle.
 * [currentId] is the proverb currently presented in the floating popup. If [currentId] is NOT in
 * [readIds], relaunching the app keeps showing the exact same unread proverb without consuming it.
 */
data class ProverbProgressSnapshot(
    val currentId: Int,
    val readIds: Set<Int>,
    val cycleNumber: Int,
    val bookmarkedIds: Set<Int>
) {
    val isCurrentRead: Boolean
        get() = currentId in readIds
}

/**
 * Deterministic, JVM-testable engine guaranteeing:
 * 1. Merely displaying or closing the floating popup NEVER consumes a proverb or increments [readIds].
 * 2. Opening/expanding/reading marks the proverb as read in [readIds].
 * 3. On the next app launch, if [currentId] was already read, the engine advances to the next unread
 *    proverb (still keeping it unread until the user opens it). If [currentId] was NOT read, it stays
 *    pinned on the exact same unread proverb.
 * 4. Only after all 730 proverbs are actually read does the cycle advance to [cycleNumber] + 1.
 */
object ProverbCycleEngine {

    fun resolveForAppLaunch(
        previous: ProverbProgressSnapshot?,
        allProverbs: List<IranianProverb> = IranianProverbsRegistry.allProverbs
    ): ProverbProgressSnapshot {
        if (allProverbs.isEmpty()) {
            return ProverbProgressSnapshot(
                currentId = 1,
                readIds = emptySet(),
                cycleNumber = 1,
                bookmarkedIds = previous?.bookmarkedIds ?: emptySet()
            )
        }

        val validIds = allProverbs.map { it.id }.toSet()
        val preservedBookmarks = (previous?.bookmarkedIds ?: emptySet()).intersect(validIds)

        if (previous == null) {
            // First launch ever: present proverb #1 as UNREAD (readIds stays empty until user opens it)
            return ProverbProgressSnapshot(
                currentId = allProverbs.first().id,
                readIds = emptySet(),
                cycleNumber = 1,
                bookmarkedIds = preservedBookmarks
            )
        }

        val cleanedRead = previous.readIds.intersect(validIds)
        val currentCycle = previous.cycleNumber.coerceAtLeast(1)
        val validCurrentId = if (previous.currentId in validIds) previous.currentId else allProverbs.first().id

        // Rule: If the currently queued proverb was NOT read in the previous session,
        // keep showing the EXACT same unread proverb without consuming anything.
        if (validCurrentId !in cleanedRead) {
            return ProverbProgressSnapshot(
                currentId = validCurrentId,
                readIds = cleanedRead,
                cycleNumber = currentCycle,
                bookmarkedIds = preservedBookmarks
            )
        }

        // Previous proverb WAS read -> queue the next unread proverb (still unread until user opens it!)
        val nextUnread = allProverbs.firstOrNull { it.id !in cleanedRead }
        return if (nextUnread != null) {
            ProverbProgressSnapshot(
                currentId = nextUnread.id,
                readIds = cleanedRead,
                cycleNumber = currentCycle,
                bookmarkedIds = preservedBookmarks
            )
        } else {
            // All 730 proverbs were actually read -> begin next cycle from ID 1 as unread
            ProverbProgressSnapshot(
                currentId = allProverbs.first().id,
                readIds = emptySet(),
                cycleNumber = currentCycle + 1,
                bookmarkedIds = preservedBookmarks
            )
        }
    }

    /**
     * Marks the currently displayed proverb as read when the user explicitly expands the popup
     * or opens the reader dialog. Idempotent (opening the same proverb twice won't double-count).
     */
    fun markCurrentAsRead(
        snapshot: ProverbProgressSnapshot,
        allProverbs: List<IranianProverb> = IranianProverbsRegistry.allProverbs
    ): ProverbProgressSnapshot {
        if (allProverbs.isEmpty()) return snapshot
        if (snapshot.currentId in snapshot.readIds) return snapshot
        return snapshot.copy(readIds = snapshot.readIds + snapshot.currentId)
    }

    /**
     * Explicitly moves to the next proverb during active reading.
     * Prefers the next unread proverb in the cycle; wraps to a new cycle if all 730 are read.
     */
    fun stepNextWhileReading(
        snapshot: ProverbProgressSnapshot,
        allProverbs: List<IranianProverb> = IranianProverbsRegistry.allProverbs
    ): ProverbProgressSnapshot {
        if (allProverbs.isEmpty()) return snapshot
        val ensuredRead = snapshot.readIds + snapshot.currentId

        // If all 730 have been read, start next cycle at #1 and mark #1 read since user actively requested it
        if (ensuredRead.size >= allProverbs.size) {
            val firstId = allProverbs.first().id
            return snapshot.copy(
                currentId = firstId,
                readIds = setOf(firstId),
                cycleNumber = snapshot.cycleNumber + 1
            )
        }

        val currentIndex = allProverbs.indexOfFirst { it.id == snapshot.currentId }.coerceAtLeast(0)
        // Find next unread proverb starting after currentIndex (wrapping around)
        val total = allProverbs.size
        var chosen: IranianProverb? = null
        for (offset in 1..total) {
            val candidate = allProverbs[(currentIndex + offset) % total]
            if (candidate.id !in ensuredRead) {
                chosen = candidate
                break
            }
        }
        val target = chosen ?: allProverbs[(currentIndex + 1) % total]
        return snapshot.copy(
            currentId = target.id,
            readIds = ensuredRead + target.id
        )
    }

    /**
     * Moves to the previous proverb sequentially while actively reading and ensures it is marked read.
     */
    fun stepPreviousWhileReading(
        snapshot: ProverbProgressSnapshot,
        allProverbs: List<IranianProverb> = IranianProverbsRegistry.allProverbs
    ): ProverbProgressSnapshot {
        if (allProverbs.isEmpty()) return snapshot
        val currentIndex = allProverbs.indexOfFirst { it.id == snapshot.currentId }.coerceAtLeast(0)
        val prevIndex = if (currentIndex == 0) allProverbs.lastIndex else currentIndex - 1
        val prevProverb = allProverbs[prevIndex]
        return snapshot.copy(
            currentId = prevProverb.id,
            readIds = snapshot.readIds + prevProverb.id
        )
    }

    /**
     * Selects a specific proverb from the archive/favorites and marks it read.
     */
    fun selectProverbWhileReading(
        snapshot: ProverbProgressSnapshot,
        proverbId: Int,
        allProverbs: List<IranianProverb> = IranianProverbsRegistry.allProverbs
    ): ProverbProgressSnapshot {
        if (allProverbs.none { it.id == proverbId }) return snapshot
        return snapshot.copy(
            currentId = proverbId,
            readIds = snapshot.readIds + proverbId
        )
    }

    fun toggleBookmark(snapshot: ProverbProgressSnapshot, proverbId: Int): ProverbProgressSnapshot {
        val updated = if (proverbId in snapshot.bookmarkedIds) {
            snapshot.bookmarkedIds - proverbId
        } else {
            snapshot.bookmarkedIds + proverbId
        }
        return snapshot.copy(bookmarkedIds = updated)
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

    /**
     * Called once per app launch. Does NOT consume the displayed proverb unless/until
     * the user actively expands or opens it to read.
     */
    fun loadForAppLaunch(): IranianProverbUiState {
        val stored = loadStoredSnapshot()
        val resolved = ProverbCycleEngine.resolveForAppLaunch(stored)
        saveSnapshot(resolved)
        return toUiState(resolved)
    }

    /**
     * Called ONLY when the user expands the floating popup or opens the full reader.
     */
    fun markCurrentAsRead(): IranianProverbUiState {
        val current = getOrLoadSnapshot()
        val updated = ProverbCycleEngine.markCurrentAsRead(current)
        if (updated != current) {
            saveSnapshot(updated)
        }
        return toUiState(updated)
    }

    fun moveToNextWhileReading(): IranianProverbUiState {
        val current = getOrLoadSnapshot()
        val next = ProverbCycleEngine.stepNextWhileReading(current)
        saveSnapshot(next)
        return toUiState(next)
    }

    fun moveToPreviousWhileReading(): IranianProverbUiState {
        val current = getOrLoadSnapshot()
        val prev = ProverbCycleEngine.stepPreviousWhileReading(current)
        saveSnapshot(prev)
        return toUiState(prev)
    }

    fun selectByIdWhileReading(proverbId: Int): IranianProverbUiState {
        val current = getOrLoadSnapshot()
        val updated = ProverbCycleEngine.selectProverbWhileReading(current, proverbId)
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
        return cachedSnapshot ?: loadStoredSnapshot() ?: ProverbCycleEngine.resolveForAppLaunch(null).also {
            saveSnapshot(it)
        }
    }

    private fun loadStoredSnapshot(): ProverbProgressSnapshot? {
        if (!prefs.contains(KEY_CURRENT_ID)) return null
        val currentId = prefs.getInt(KEY_CURRENT_ID, 1)
        val cycleNumber = prefs.getInt(KEY_CYCLE_NUMBER, 1).coerceAtLeast(1)
        val readIds = decodeIdSet(prefs.getString(KEY_READ_IDS, ""))
        val bookmarkedIds = decodeIdSet(prefs.getString(KEY_BOOKMARKED_IDS, ""))
        return ProverbProgressSnapshot(
            currentId = currentId,
            readIds = readIds,
            cycleNumber = cycleNumber,
            bookmarkedIds = bookmarkedIds
        ).also { cachedSnapshot = it }
    }

    private fun saveSnapshot(snapshot: ProverbProgressSnapshot) {
        cachedSnapshot = snapshot
        prefs.edit()
            .putInt(KEY_CURRENT_ID, snapshot.currentId)
            .putInt(KEY_CYCLE_NUMBER, snapshot.cycleNumber)
            .putString(KEY_READ_IDS, encodeIdSet(snapshot.readIds))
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
            readCount = snapshot.readIds.size.coerceAtMost(IranianProverbsRegistry.allProverbs.size),
            isCurrentRead = snapshot.isCurrentRead,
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
        private const val KEY_CURRENT_ID = "current_proverb_id_v2"
        private const val KEY_READ_IDS = "read_proverb_ids_v2"
        private const val KEY_CYCLE_NUMBER = "proverb_cycle_number_v2"
        private const val KEY_BOOKMARKED_IDS = "bookmarked_proverb_ids"
    }
}

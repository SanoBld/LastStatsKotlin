package com.sanobld.laststats.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Search tabs. */
object SearchTab {
    const val ALL = -1
    const val PROFILES = 0
    const val ARTISTS = 1
    const val ALBUMS = 2
    const val TRACKS = 3

    fun pageSize(tab: Int): Int = if (tab == PROFILES) 20 else 15
}

/** One search result. [cat] is a [SearchTab] value. */
data class SearchHit(
    val cat: Int,
    val name: String,
    val artist: String = "",
    val image: String = "",
    val listeners: Long = 0,
    val plays: Long = 0,
) {
    val key: String get() = "$cat|$name|$artist"
}

/** An item opened from the results, kept for the recent carousel. [type] is "artists", "albums" or "tracks". */
@Serializable
data class RecentItem(val type: String, val name: String, val artist: String = "", val image: String = "")

object SearchEngine {
    private val json = Json { ignoreUnknownKeys = true }
    private const val MAX_RECENTS = 10
    private const val MAX_ITEMS = 12

    /** 3 exact, 2 starts with, 1 contains, 0 none. */
    fun nameScore(name: String, q: String): Int {
        val n = name.lowercase()
        val qq = q.lowercase()
        if (n.isEmpty() || qq.isEmpty()) return 0
        if (n == qq) return 3
        if (n.startsWith(qq)) return 2
        if (n.contains(qq)) return 1
        return 0
    }

    /** Categories with results, best match first. Ties go to artists, tracks, albums, profiles. */
    fun sectionOrder(all: Map<Int, List<SearchHit>>, q: String): List<Int> {
        val prior = listOf(SearchTab.ARTISTS to 0.3, SearchTab.TRACKS to 0.2, SearchTab.ALBUMS to 0.1, SearchTab.PROFILES to 0.0)
        val cats = ArrayList<Pair<Int, Double>>()
        for ((c, p) in prior) {
            val items = all[c].orEmpty()
            if (items.isEmpty()) continue
            var best = 0
            for (it in items) best = maxOf(best, nameScore(it.name, q))
            cats.add(c to best + p)
        }
        return cats.sortedByDescending { it.second }.map { it.first }
    }

    /** Up to five suggestions: matching recent searches first, then result names. */
    fun suggestions(q: String, recents: List<String>, names: List<String>): List<String> {
        val ql = q.lowercase()
        val out = ArrayList<String>()
        fun add(t: String) {
            if (t.isNotEmpty() && out.none { it.lowercase() == t.lowercase() }) out.add(t)
        }
        for (r in recents) if (r.lowercase().startsWith(ql)) add(r)
        for (n in names) add(n)
        return out.take(5)
    }

    fun addRecent(list: List<String>, q: String): List<String> {
        val out = ArrayList<String>()
        out.add(q)
        for (r in list) if (r.lowercase() != q.lowercase()) out.add(r)
        return out.take(MAX_RECENTS)
    }

    fun addRecentItem(list: List<RecentItem>, item: RecentItem): List<RecentItem> {
        val out = ArrayList<RecentItem>()
        out.add(item)
        for (e in list) if (!(e.type == item.type && e.name == item.name)) out.add(e)
        return out.take(MAX_ITEMS)
    }

    fun encodeItems(l: List<RecentItem>): List<String> = l.map { json.encodeToString(RecentItem.serializer(), it) }

    fun decodeItems(l: List<String>): List<RecentItem> = l.mapNotNull {
        try {
            json.decodeFromString(RecentItem.serializer(), it)
        } catch (_: Exception) {
            null
        }
    }

    /** Appends [more] to [base] and drops repeated keys. */
    fun mergeUnique(base: List<SearchHit>, more: List<SearchHit>): List<SearchHit> {
        val seen = HashSet<String>()
        val out = ArrayList<SearchHit>()
        for (h in base + more) if (seen.add(h.key)) out.add(h)
        return out
    }
}

package com.chinesedictionary.app.data

/**
 * Ranks dictionary search results by relevance for both CJK and Latin (English/Pinyin/Yale) queries.
 */
object SearchRanker {

    private val cjkRegex = Regex("[\\p{IsHan}\\u3400-\\u4DBF\\u4E00-\\u9FFF\\uF900-\\uFAFF]")

    fun containsCjk(query: String): Boolean = cjkRegex.containsMatchIn(query)

    fun rank(entries: List<DictionaryEntry>, rawQuery: String): List<DictionaryEntry> {
        val query = rawQuery.trim()
        if (query.isEmpty() || entries.size <= 1) return entries

        val isCjk = containsCjk(query)
        val lowerQuery = query.lowercase()

        return entries.sortedWith(
            compareBy<DictionaryEntry> { entry ->
                if (isCjk) scoreCjk(entry, query) else scoreLatin(entry, lowerQuery)
            }.thenBy { entry ->
                entry.traditional.length
            }.thenBy { entry ->
                entry.id
            }
        )
    }

    private fun scoreCjk(entry: DictionaryEntry, query: String): Int {
        return when {
            entry.traditional == query || entry.simplified == query -> 0
            entry.traditional.startsWith(query) || entry.simplified.startsWith(query) -> 1
            entry.traditional.contains(query) || entry.simplified.contains(query) -> 2
            else -> 3
        }
    }

    private fun scoreLatin(entry: DictionaryEntry, lowerQuery: String): Int {
        val lowerDefs = entry.definitions.map { it.lowercase() }
        val lowerCanto = entry.cantonese.lowercase()
        val lowerMandarin = entry.mandarin.lowercase()

        return when {
            // Exact match on any single English definition (e.g., "/hello/")
            lowerDefs.any { it == lowerQuery } -> 0
            // Exact match on Cantonese or Mandarin romanization
            lowerCanto == lowerQuery || lowerMandarin == lowerQuery -> 1
            // Definition starts with query followed by space or punctuation
            lowerDefs.any { it.startsWith("$lowerQuery ") || it.startsWith("$lowerQuery,") || it.startsWith("$lowerQuery;") || it.startsWith("$lowerQuery(") } -> 2
            // Romanization starts with query
            lowerCanto.startsWith(lowerQuery) || lowerMandarin.startsWith(lowerQuery) -> 3
            // Any definition starts with query
            lowerDefs.any { it.startsWith(lowerQuery) } -> 4
            // Whole-word match inside a definition
            lowerDefs.any { it.contains(" $lowerQuery ") || it.endsWith(" $lowerQuery") } -> 5
            // Substring match in romanization
            lowerCanto.contains(lowerQuery) || lowerMandarin.contains(lowerQuery) -> 6
            else -> 7
        }
    }
}

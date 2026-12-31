package com.chinesedictionary.app.data

data class DictionaryEntry(
    val id: Int,
    val traditional: String,
    val simplified: String,
    val cantonese: String,
    val mandarin: String,
    val definitions: List<String>,
    val rawLine: String,
) {
    val hasDistinctSimplified: Boolean
        get() = simplified.isNotEmpty() && simplified != traditional

    val meaningSummary: String
        get() = definitions.joinToString(" / ")

    val meaningBulleted: String
        get() = definitions.joinToString("\n") { "• $it" }
}

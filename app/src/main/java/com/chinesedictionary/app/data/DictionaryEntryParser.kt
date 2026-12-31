package com.chinesedictionary.app.data

/**
 * Safely parses a line from cantodict.db into a [DictionaryEntry].
 *
 * Typical line format:
 *   "一清早 一清早 [yat1 ching1 jou2] [yi1 qing1 zao3] /early in the morning/"
 *
 * Edge cases present in cantodict.db (e.g., single bracket group):
 *   "雙非 双非 [seung1 fei1] /(double negative)/a Hong Kong-born baby.../"
 *   "R頭 R头 [] /to scratch one's head/"
 */
object DictionaryEntryParser {

    fun parse(id: Int, rawLine: String): DictionaryEntry {
        val line = rawLine.trim()
        val firstBracket = line.indexOf('[')
        val firstSlash = line.indexOf('/')

        val headerEnd = when {
            firstBracket >= 0 -> firstBracket
            firstSlash >= 0 -> firstSlash
            else -> line.length
        }

        val headerTokens = line.substring(0, headerEnd)
            .trim()
            .split(' ')
            .filter { it.isNotEmpty() }

        val traditional = headerTokens.getOrElse(0) { "" }
        val simplified = headerTokens.getOrElse(1) { "" }

        // Extract up to two [...] bracket sections before the first '/'
        val pronunciations = mutableListOf<String>()
        val searchLimit = if (firstSlash >= 0) firstSlash else line.length
        var cursor = if (firstBracket >= 0) firstBracket else searchLimit
        while (cursor < searchLimit && pronunciations.size < 2) {
            val open = line.indexOf('[', cursor)
            if (open < 0 || open >= searchLimit) break
            val close = line.indexOf(']', open + 1)
            if (close < 0 || close >= searchLimit) break
            pronunciations.add(line.substring(open + 1, close).trim())
            cursor = close + 1
        }

        val cantonese = pronunciations.getOrElse(0) { "" }
        val mandarin = pronunciations.getOrElse(1) { "" }

        val definitions = if (firstSlash >= 0 && firstSlash < line.length - 1) {
            line.substring(firstSlash + 1)
                .trimEnd('/')
                .split('/')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        } else {
            emptyList()
        }

        return DictionaryEntry(
            id = id,
            traditional = traditional,
            simplified = simplified,
            cantonese = cantonese,
            mandarin = mandarin,
            definitions = definitions,
            rawLine = rawLine,
        )
    }
}

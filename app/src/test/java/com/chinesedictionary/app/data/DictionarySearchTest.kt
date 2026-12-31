package com.chinesedictionary.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DictionarySearchTest {

    @Test
    fun parse_standardEntry() {
        val raw = "一無所有 一无所有 [yat1 mou4 so2 yau5] [yi1 wu2 suo3 you3] /not having anything at all (idiom); utterly lacking/without two sticks to rub together/"
        val entry = DictionaryEntryParser.parse(1005, raw)

        assertEquals(1005, entry.id)
        assertEquals("一無所有", entry.traditional)
        assertEquals("一无所有", entry.simplified)
        assertTrue(entry.hasDistinctSimplified)
        assertEquals("yat1 mou4 so2 yau5", entry.cantonese)
        assertEquals("yi1 wu2 suo3 you3", entry.mandarin)
        assertEquals(
            listOf(
                "not having anything at all (idiom); utterly lacking",
                "without two sticks to rub together",
            ),
            entry.definitions,
        )
    }

    @Test
    fun parse_emptySecondBracket() {
        val raw = "啲 啲 [di1] [] /plural prefix/"
        val entry = DictionaryEntryParser.parse(2, raw)

        assertEquals("啲", entry.traditional)
        assertEquals("啲", entry.simplified)
        assertFalse(entry.hasDistinctSimplified)
        assertEquals("di1", entry.cantonese)
        assertEquals("", entry.mandarin)
        assertEquals(listOf("plural prefix"), entry.definitions)
    }

    @Test
    fun parse_singleBracketEdgeCase() {
        val raw = "雙非 双非 [seung1 fei1] /(double negative)/a Hong Kong-born baby/"
        val entry = DictionaryEntryParser.parse(74272, raw)

        assertEquals("雙非", entry.traditional)
        assertEquals("双非", entry.simplified)
        assertEquals("seung1 fei1", entry.cantonese)
        assertEquals("", entry.mandarin)
        assertEquals(listOf("(double negative)", "a Hong Kong-born baby"), entry.definitions)
    }

    @Test
    fun parse_emptySingleBracketEdgeCase() {
        val raw = "R頭 R头 [] /to scratch one's head/"
        val entry = DictionaryEntryParser.parse(213923, raw)

        assertEquals("R頭", entry.traditional)
        assertEquals("R头", entry.simplified)
        assertEquals("", entry.cantonese)
        assertEquals("", entry.mandarin)
        assertEquals(listOf("to scratch one's head"), entry.definitions)
    }

    @Test
    fun rank_exactEnglishMatchComesFirst() {
        val partial = DictionaryEntryParser.parse(1, "你好嗎 你好吗 [nei5 hou2 ma3] [ni3 hao3 ma5] /how are you? (hello)/")
        val exact = DictionaryEntryParser.parse(2, "你好 你好 [nei5 hou2] [ni3 hao3] /hello/hi/")
        val prefix = DictionaryEntryParser.parse(3, "打招呼 打招呼 [da2 jiu1 fu1] [da3 zhao1 hu5] /hello there/to greet/")

        val ranked = SearchRanker.rank(listOf(partial, prefix, exact), "hello")
        assertEquals(listOf(2, 3, 1), ranked.map { it.id })
    }

    @Test
    fun rank_exactCjkMatchComesFirst() {
        val longer = DictionaryEntryParser.parse(1, "你好嗎 你好吗 [nei5 hou2 ma3] [ni3 hao3 ma5] /how are you?/")
        val exact = DictionaryEntryParser.parse(2, "你好 你好 [nei5 hou2] [ni3 hao3] /hello/")
        val contains = DictionaryEntryParser.parse(3, "說你好 说你好 [syut3 nei5 hou2] [shuo1 ni3 hao3] /say hello/")

        val ranked = SearchRanker.rank(listOf(contains, longer, exact), "你好")
        assertEquals(listOf(2, 1, 3), ranked.map { it.id })
    }

    @Test
    fun buildFtsQuery_sanitizesAndAddsPrefixWildcards() {
        assertEquals("good* morning*", DictionaryDatabase.buildFtsQuery("good morning"))
        assertEquals("ngaam1*", DictionaryDatabase.buildFtsQuery("ngaam1"))
        assertEquals("don* t*", DictionaryDatabase.buildFtsQuery("don't!"))
        assertNull(DictionaryDatabase.buildFtsQuery("   ---   "))
    }
}

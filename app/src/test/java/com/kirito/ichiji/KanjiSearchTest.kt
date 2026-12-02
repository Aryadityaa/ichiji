package com.kirito.ichiji

import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.KanjiSearch
import org.junit.Assert.assertEquals
import org.junit.Test

class KanjiSearchTest {
    private val one = Kanji(
        "一", JlptLevel.N5, 1, listOf("one", "one radical (no.1)"), listOf("イチ", "イツ"), listOf("ひと-", "ひと.つ")
    )
    private val latter = Kanji(
        "乙", JlptLevel.N1, 1, listOf("the latter", "duplicate", "strange", "witty", "fishhook radical (no. 5)"),
        listOf("オツ", "イツ"), listOf("おと-", "きのと")
    )
    private val search = KanjiSearch(listOf(latter, one))

    @Test
    fun matchesLiteralAndCaseInsensitiveMeaning() {
        assertEquals(listOf(latter), search.find("乙"))
        assertEquals(listOf(latter), search.find("  LATTER  "))
        assertEquals(emptyList<Kanji>(), search.find("radical"))
        assertEquals(emptyList<Kanji>(), search.find("unknown"))
        assertEquals(emptyList<Kanji>(), search.find(" "))
    }

    @Test
    fun matchesBothKanaScriptsAndDictionaryReadingNotation() {
        assertEquals(listOf(latter), search.find("おつ"))
        assertEquals(listOf(one, latter), search.find("ｲﾂ"))
        assertEquals(listOf(one), search.find("ひとつ"))
        assertEquals(listOf(one), search.find("ヒト.ツ"))
        assertEquals(emptyList<Kanji>(), search.find("-"))
    }
}

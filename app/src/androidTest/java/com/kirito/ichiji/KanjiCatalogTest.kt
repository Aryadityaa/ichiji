package com.kirito.ichiji

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kirito.ichiji.data.KanjiDatabase
import com.kirito.ichiji.data.RoomKanjiRepository
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.Kanji
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class KanjiCatalogTest {
    @Test
    fun seedsFromAssetsFiltersAllLevelsAndReopens() = runBlocking {
        withTimeout(30_000) {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val name = "catalog-test-${UUID.randomUUID()}.db"
            try {
                val firstOpen = withDatabase(context, name) { database ->
                    val repository = RoomKanjiRepository(database.kanjiDao())
                    JlptLevel.entries.associateWith { repository.observeLevel(it).first() }
                }
                assertEquals(listOf(79, 166, 367, 367, 1232), firstOpen.values.map { it.size })
                assertEquals(listOf("一", "力", "与", "了", "乙"), firstOpen.values.map { it.first().literal })
                val literals = firstOpen.values.flatten().map(Kanji::literal)
                assertEquals(2211, literals.toSet().size)
                for (rows in firstOpen.values) {
                    assertEquals(rows.sortedWith(compareBy(Kanji::strokeCount, Kanji::literal)), rows)
                }
                assertEquals(
                    Kanji("一", JlptLevel.N5, 1, listOf("one", "one radical (no.1)"),
                        listOf("イチ", "イツ"), listOf("ひと-", "ひと.つ")),
                    firstOpen.getValue(JlptLevel.N5).first()
                )

                withDatabase(context, name) { database ->
                    val repository = RoomKanjiRepository(database.kanjiDao())
                    for ((level, rows) in firstOpen) {
                        assertEquals(rows, repository.observeLevel(level).first())
                    }
                    val sqlite = database.openHelper.readableDatabase
                    sqlite.query("SELECT COUNT(*) FROM kanji_strokes").use { cursor ->
                        assertTrue(cursor.moveToFirst())
                        assertEquals(2211, cursor.getInt(0))
                    }
                    sqlite.query("SELECT paths FROM kanji_strokes WHERE literal = ?", arrayOf("一")).use { cursor ->
                        assertTrue(cursor.moveToFirst())
                        val paths = JSONArray(cursor.getString(0))
                        assertEquals(1, paths.length())
                        assertTrue(paths.getString(0).startsWith("M11,54.25"))
                    }
                }
            } finally {
                context.deleteDatabase(name)
            }
        }
    }

    private suspend fun <T> withDatabase(
        context: Context,
        name: String,
        block: suspend (KanjiDatabase) -> T
    ): T {
        val database = KanjiDatabase.open(context, name)
        try {
            return block(database)
        } finally {
            database.close()
        }
    }
}

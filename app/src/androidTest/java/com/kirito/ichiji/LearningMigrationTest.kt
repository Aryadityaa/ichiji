package com.kirito.ichiji

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kirito.ichiji.data.KanjiDatabase
import com.kirito.ichiji.data.RoomKanjiRepository
import com.kirito.ichiji.data.StudyWrite
import com.kirito.ichiji.domain.ActiveLevelSettings
import com.kirito.ichiji.domain.DailyKanji
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.LearningStatus
import com.kirito.ichiji.domain.ReviewRating
import com.kirito.ichiji.domain.StudyLimits
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LearningMigrationTest {
    @Test
    fun roomMigratesVersionTwoWithoutBackfillingChartHistory() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "chart-migration-${UUID.randomUUID()}.db"
        val date = LocalDate.of(2026, 12, 3)
        val clock = Clock.fixed(date.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
        try {
            createVersionOne(context, name, version = 2)
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
                db.execSQL("INSERT INTO kanji_learning VALUES ('一', 'LEARNING', 2.5, 1, ?, 1)",
                    arrayOf(date.toEpochDay()))
                db.execSQL("INSERT INTO study_day VALUES (?, 1, 0)", arrayOf(date.toEpochDay()))
            }
            withDatabase(context, name) { database ->
                val dao = database.learningDao()
                assertEquals(3, database.openHelper.readableDatabase.version)
                assertEquals(1, dao.usage(date.toEpochDay())?.newCards)
                assertEquals(1, dao.state("一")?.reviewCount)
                assertEquals(emptyList<com.kirito.ichiji.data.ChartDayEntity>(), dao.observeChartDays().first())
                dao.rate("二", ReviewRating.GOOD, clock, StudyLimits())
                dao.rate("一", ReviewRating.GOOD, clock, StudyLimits())
                assertEquals(1, dao.observeChartDays().first().single().learned)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun roomMigratesExportedVersionOneSchemaAndPreservesCatalogAndStrokes() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "learning-migration-${UUID.randomUUID()}.db"
        val clock = Clock.fixed(Instant.parse("2026-12-02T00:00:00Z"), ZoneOffset.UTC)
        val today = LocalDate.now(clock)
        val limits = StudyLimits(newCards = 1, reviews = 1)
        try {
            createVersionOne(context, name)
            withDatabase(context, name) { database ->
                val repository = RoomKanjiRepository(database.kanjiDao())
                val catalog = repository.observeLevel(JlptLevel.N5).first()
                assertEquals(listOf("一", "二", "三"), catalog.map { it.literal })
                assertEquals(listOf("one", "one radical (no.1)"), catalog.first().meanings)
                val sqlite = database.openHelper.readableDatabase
                assertEquals(3, sqlite.version)
                assertEquals(emptyList<com.kirito.ichiji.data.ChartDayEntity>(), database.learningDao().observeChartDays().first())
                sqlite.query("SELECT paths FROM kanji_strokes WHERE literal = '一'").use { cursor ->
                    cursor.moveToFirst()
                    assertEquals(strokes, cursor.getString(0))
                }
                val dao = database.learningDao()
                assertEquals(0, dao.observeStates().first().size)
                assertNull(dao.usage(today.toEpochDay()))

                val settings = object : ActiveLevelSettings {
                    override val activeLevels = flowOf(setOf(JlptLevel.N5))
                    override suspend fun toggle(level: JlptLevel) = Unit
                }
                val daily = DailyKanji(repository, settings)
                val pick = requireNotNull(daily.observe(clock).first().kanji).literal
                val (other, fresh) = catalog.filter { it.literal != pick }.map { it.literal }
                assertEquals(StudyWrite.MASTERY_CHANGED, dao.markKnown(pick, today.minusDays(1)))
                assertEquals(setOf(other, fresh), repository.observeDailyPool(setOf(JlptLevel.N5))
                    .first().map { it.literal }.toSet())
                assertNotEquals(pick, daily.observe(clock).first().kanji?.literal)
                assertEquals(3, repository.observeLevel(JlptLevel.N5).first().size)

                val results = coroutineScope {
                    val first = async { dao.rate(other, ReviewRating.GOOD, clock, limits) }
                    val second = async { dao.rate(other, ReviewRating.GOOD, clock, limits) }
                    listOf(first.await(), second.await())
                }
                assertEquals(setOf(StudyWrite.SAVED, StudyWrite.SKIPPED), results.toSet())
                assertEquals(StudyWrite.SKIPPED, dao.rate(fresh, ReviewRating.GOOD, clock, limits))
                assertEquals(1, dao.usage(today.toEpochDay())?.newCards)
                assertEquals(1, dao.observeChartDays().first().single { it.day == today.toEpochDay() }.learned)
                assertEquals(0, dao.usage(today.toEpochDay())?.reviews)
            }
            withDatabase(context, name) { database ->
                val dao = database.learningDao()
                val states = dao.observeStates().first().map { it.toDomain() }
                assertEquals(1, states.count { it.status == LearningStatus.MASTERED && it.nextReview == null })
                assertEquals(1, states.count { it.reviewCount == 1 && it.nextReview == today.plusDays(1) })
                assertEquals(1, dao.usage(today.toEpochDay())?.newCards)
                assertEquals(1, dao.observeChartDays().first().single { it.day == today.toEpochDay() }.learned)
                val nextClock = Clock.offset(clock, Duration.ofDays(1))
                val reviewed = dao.observeStates().first().single { it.status == LearningStatus.LEARNING.name }
                assertEquals(StudyWrite.SAVED, dao.rate(reviewed.literal, ReviewRating.GOOD, nextClock, limits))
                assertEquals(1, dao.usage(today.plusDays(1).toEpochDay())?.reviews)
                assertEquals(0, dao.usage(today.plusDays(1).toEpochDay())?.newCards)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    private suspend fun withDatabase(context: Context, name: String, block: suspend (KanjiDatabase) -> Unit) {
        val database = KanjiDatabase.open(context, name)
        try {
            block(database)
        } finally {
            database.close()
        }
    }

    private fun createVersionOne(context: Context, name: String, version: Int = 1) {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        val schema = assets.open("com.kirito.ichiji.data.KanjiDatabase/$version.json").bufferedReader().use {
            JSONObject(it.readText()).getJSONObject("database")
        }
        val rows = context.assets.open("kanji/catalog.jsonl").bufferedReader().useLines { lines ->
            lines.map(::JSONObject).filter { it.getString("literal") in setOf("一", "二", "三") }.toList()
        }
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
            createSchema(db, schema)
            for (row in rows) {
                db.execSQL(
                    "INSERT INTO kanji VALUES (?, ?, ?, ?, ?, ?)",
                    arrayOf(
                        row.getString("literal"), row.getInt("level"), row.getInt("strokeCount"),
                        row.getJSONArray("meanings").toString(), row.getJSONArray("onReadings").toString(),
                        row.getJSONArray("kunReadings").toString()
                    )
                )
            }
            db.execSQL("INSERT INTO kanji_strokes VALUES (?, ?)", arrayOf("一", strokes))
            db.version = version
        }
    }

    private fun createSchema(db: SQLiteDatabase, schema: JSONObject) {
        val entities = schema.getJSONArray("entities")
        for (index in 0 until entities.length()) {
            val entity = entities.getJSONObject(index)
            val table = entity.getString("tableName")
            db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
            val indices = entity.optJSONArray("indices") ?: continue
            for (i in 0 until indices.length()) {
                db.execSQL(indices.getJSONObject(i).getString("createSql").replace("\${TABLE_NAME}", table))
            }
        }
        val setup = schema.getJSONArray("setupQueries")
        for (index in 0 until setup.length()) db.execSQL(setup.getString(index))
    }

    private val strokes = "[\"M11,54.25\"]"
}

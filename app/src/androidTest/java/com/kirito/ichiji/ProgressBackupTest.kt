package com.kirito.ichiji

import android.net.Uri
import android.database.sqlite.SQLiteException
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kirito.ichiji.data.InvalidProgressBackup
import com.kirito.ichiji.data.KanjiDatabase
import com.kirito.ichiji.data.ProgressBackup
import com.kirito.ichiji.data.UnsupportedProgressBackup
import com.kirito.ichiji.domain.ReviewRating
import com.kirito.ichiji.domain.StudyLimits
import com.kirito.ichiji.domain.StudyStreaks
import com.kirito.ichiji.domain.studyStreaks
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProgressBackupTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val today = LocalDate.of(2026, 12, 2)

    @Test
    fun maximumReviewCountCanBeRestoredAndRatedWithoutOverflow() = withDatabase { database, file ->
        val backup = ProgressBackup(context, database)
        val uri = Uri.fromFile(file)
        file.writeText(
            """{"version":1,"learning":[{"literal":"一","status":"REVIEW","ease":2.5,"interval":6,"nextReviewDay":0,"reviewCount":2147483647}],"studyDays":[]}"""
        )
        backup.importFrom(uri)
        database.learningDao().rate("一", ReviewRating.GOOD, clock(today), StudyLimits())
        backup.exportTo(uri)
        backup.importFrom(uri)
        assertEquals(Int.MAX_VALUE, database.learningDao().state("一")?.reviewCount)
    }

    @Test
    fun exportAndImportReplaceReviewMasteryAndStudyHistory() = withDatabase { database, file ->
        val dao = database.learningDao()
        val backup = ProgressBackup(context, database)
        val uri = Uri.fromFile(file)
        dao.rate("一", ReviewRating.GOOD, clock(today.minusDays(1)), StudyLimits())
        dao.rate("一", ReviewRating.EASY, clock(today), StudyLimits())
        dao.markKnown("七")
        val before = dao.snapshot()

        backup.exportTo(uri)
        assertTrue(file.readText().contains("""{"version":1,"""))
        dao.markKnown("一")
        dao.rate("二", ReviewRating.GOOD, clock(today.plusDays(1)), StudyLimits())

        backup.importFrom(uri)
        assertEquals(before, dao.snapshot())
        assertNull(dao.state("二"))
        assertEquals("MASTERED", dao.state("七")?.status)
        assertEquals(1, dao.usage(today.toEpochDay())?.reviews)
        assertEquals(StudyStreaks(2, 2), studyStreaks(dao.observeStudyDays().first(), today))

        file.writeText("""{"studyDays":[],"learning":[],"version":1}""")
        backup.importFrom(uri)
        assertTrue(dao.snapshot().states.isEmpty())
        assertTrue(dao.snapshot().days.isEmpty())
    }

    @Test
    fun invalidFilesAndUnsupportedVersionsLeaveAllExistingProgressIntact() = withDatabase { database, file ->
        val dao = database.learningDao()
        val backup = ProgressBackup(context, database)
        val uri = Uri.fromFile(file)
        dao.rate("一", ReviewRating.EASY, clock(today), StudyLimits())
        val before = dao.snapshot()
        val row = """{"literal":"七","status":"MASTERED","ease":2.5,"interval":0,"nextReviewDay":null,"reviewCount":0}"""
        val unknown = row.replace("七", "A")
        val day = """{"day":1,"newCards":1,"reviews":0}"""
        val invalid = listOf(
            """{"version":1,"learning":[$row],"studyDays":[$day,""",
            """{"version":1,"learning":[],"studyDays":[]} garbage""",
            """{"version":1,"learning":[$row,$row],"studyDays":[]}""",
            """{"version":1,"learning":[$row,$unknown],"studyDays":[$day]}""",
            """{"version":1,"learning":[],"studyDays":[$day,$day]}""",
            """{"version":1,"learning":[],"studyDays":[{"day":1,"newCards":-1,"reviews":0}]}""",
            """{"version":1,"learning":[],"studyDays":[{"day":1,"newCards":"1","reviews":0}]}""",
            """{"version":1,"learning":[${row.replace("2.5", "9.0")}],"studyDays":[]}""",
            """{"version":1,"version":1,"learning":[],"studyDays":[]}""",
            """{"version":1,"learning":[]}"""
        )
        for (content in invalid) {
            file.writeText(content)
            assertTrue(content, runCatching { backup.importFrom(uri) }.exceptionOrNull() is InvalidProgressBackup)
            assertEquals(before, dao.snapshot())
        }
        file.writeText("""{"version":2,"newFormat":{"states":[]}}""")
        assertTrue(runCatching { backup.importFrom(uri) }.exceptionOrNull() is UnsupportedProgressBackup)
        assertEquals(before, dao.snapshot())
    }

    @Test
    fun databaseWriteFailureRollsBackBothTables() = withDatabase { database, file ->
        val dao = database.learningDao()
        val backup = ProgressBackup(context, database)
        dao.rate("一", ReviewRating.EASY, clock(today), StudyLimits())
        val before = dao.snapshot()
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER reject_backup_day BEFORE INSERT ON study_day " +
                "BEGIN SELECT RAISE(ABORT, 'test failure'); END"
        )
        file.writeText(
            """{"version":1,"learning":[],"studyDays":[{"day":1,"newCards":1,"reviews":0}]}"""
        )
        assertTrue(runCatching { backup.importFrom(Uri.fromFile(file)) }.exceptionOrNull() is SQLiteException)
        assertEquals(before, dao.snapshot())
    }

    private fun clock(date: LocalDate): Clock =
        Clock.fixed(date.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)

    private fun withDatabase(test: suspend (KanjiDatabase, File) -> Unit) {
        runBlocking {
            withContext(Dispatchers.IO) {
                val name = "progress-backup-${UUID.randomUUID()}.db"
                val database = KanjiDatabase.open(context, name)
                val file = File.createTempFile("ichiji-progress", ".json", context.cacheDir)
                try {
                    test(database, file)
                } finally {
                    file.delete()
                    database.close()
                    context.deleteDatabase(name)
                }
            }
        }
    }
}

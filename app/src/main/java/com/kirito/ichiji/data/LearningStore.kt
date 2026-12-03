package com.kirito.ichiji.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kirito.ichiji.domain.ActiveLevelSettings
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.KanjiRepository
import com.kirito.ichiji.domain.LearningState
import com.kirito.ichiji.domain.LearningStatus
import com.kirito.ichiji.domain.ReviewRating
import com.kirito.ichiji.domain.SrsScheduler
import com.kirito.ichiji.domain.StudyLimits
import com.kirito.ichiji.domain.StudyOverview
import com.kirito.ichiji.domain.StudyUsage
import com.kirito.ichiji.domain.studyStreaks
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

@Entity(
    tableName = "kanji_learning",
    foreignKeys = [ForeignKey(
        entity = KanjiEntity::class,
        parentColumns = ["literal"],
        childColumns = ["literal"],
        onDelete = ForeignKey.CASCADE
    )]
)
internal data class LearningEntity(
    @PrimaryKey val literal: String,
    val status: String,
    val ease: Double,
    val interval: Int,
    val nextReviewDay: Long?,
    val reviewCount: Int
) {
    fun toDomain() = LearningState(
        LearningStatus.valueOf(status), ease, interval, nextReviewDay?.let(LocalDate::ofEpochDay), reviewCount
    )
}

private fun LearningState.toEntity(literal: String) =
    LearningEntity(literal, status.name, ease, interval, nextReview?.toEpochDay(), reviewCount)

@Entity(tableName = "study_day")
internal data class StudyDayEntity(@PrimaryKey val day: Long, val newCards: Int, val reviews: Int) {
    fun toDomain() = StudyUsage(newCards, reviews)
}

@Entity(tableName = "chart_day")
internal data class ChartDayEntity(@PrimaryKey val day: Long, val learned: Int)

internal enum class StudyWrite { SAVED, MASTERY_CHANGED, SKIPPED }

@Dao
internal abstract class LearningDao {
    @Query("SELECT * FROM kanji_learning")
    abstract fun observeStates(): Flow<List<LearningEntity>>

    @Query("SELECT * FROM kanji_learning WHERE literal = :literal")
    abstract suspend fun state(literal: String): LearningEntity?

    @Query("SELECT * FROM study_day WHERE day = :day")
    abstract fun observeUsage(day: Long): Flow<StudyDayEntity?>

    @Query("SELECT * FROM chart_day")
    abstract fun observeChartDays(): Flow<List<ChartDayEntity>>

    @Query("INSERT OR REPLACE INTO chart_day (day, learned) VALUES (:day, " +
        "COALESCE((SELECT learned FROM chart_day WHERE day = :day), 0) + 1)")
    protected abstract suspend fun addLearned(day: Long)

    @Query("SELECT day FROM study_day WHERE newCards > 0 OR reviews > 0")
    abstract fun observeStudyDays(): Flow<List<Long>>

    @Query("SELECT * FROM study_day WHERE day = :day")
    abstract suspend fun usage(day: Long): StudyDayEntity?

    @Upsert
    protected abstract suspend fun saveState(state: LearningEntity)

    @Upsert
    protected abstract suspend fun saveUsage(usage: StudyDayEntity)

    @Query("SELECT * FROM kanji_learning ORDER BY literal")
    protected abstract suspend fun backupStates(): List<LearningEntity>

    @Query("SELECT * FROM study_day ORDER BY day")
    protected abstract suspend fun backupDays(): List<StudyDayEntity>

    @Query("SELECT literal FROM kanji")
    protected abstract suspend fun catalogLiterals(): List<String>

    @Query("DELETE FROM kanji_learning")
    protected abstract suspend fun clearStates()

    @Query("DELETE FROM study_day")
    protected abstract suspend fun clearDays()

    @Upsert
    protected abstract suspend fun saveStates(states: List<LearningEntity>)

    @Upsert
    protected abstract suspend fun saveDays(days: List<StudyDayEntity>)

    @Transaction
    open suspend fun snapshot(): ProgressSnapshot = ProgressSnapshot(backupStates(), backupDays())

    @Transaction
    open suspend fun restore(snapshot: ProgressSnapshot) {
        val known = catalogLiterals().toHashSet()
        if (snapshot.states.any { it.literal !in known }) throw InvalidProgressBackup()
        clearStates()
        clearDays()
        saveStates(snapshot.states)
        saveDays(snapshot.days)
    }

    @Transaction
    open suspend fun rate(literal: String, rating: ReviewRating, clock: Clock, limits: StudyLimits): StudyWrite {
        val fixedClock = Clock.fixed(clock.instant(), clock.zone)
        val today = LocalDate.now(fixedClock)
        val current = state(literal)?.toDomain() ?: LearningState()
        val usage = usage(today.toEpochDay())?.toDomain() ?: StudyUsage()
        if (current.status != LearningStatus.NEW && !current.isDue(today)) return StudyWrite.SKIPPED
        if (usage.remaining(current.status, limits) == 0) return StudyWrite.SKIPPED

        val next = SrsScheduler.schedule(current, rating, fixedClock)
        val updatedUsage = usage.after(current.status)
        saveState(next.toEntity(literal))
        if (current.status == LearningStatus.NEW) addLearned(today.toEpochDay())
        saveUsage(StudyDayEntity(today.toEpochDay(), updatedUsage.newCards, updatedUsage.reviews))
        return if ((current.status == LearningStatus.MASTERED) != (next.status == LearningStatus.MASTERED)) {
            StudyWrite.MASTERY_CHANGED
        } else {
            StudyWrite.SAVED
        }
    }

    @Transaction
    open suspend fun markKnown(literal: String, today: LocalDate = LocalDate.now()): StudyWrite {
        val current = state(literal)?.toDomain() ?: LearningState()
        if (current.status == LearningStatus.MASTERED && current.nextReview == null) return StudyWrite.SKIPPED
        saveState(current.copy(status = LearningStatus.MASTERED, nextReview = null).toEntity(literal))
        if (current.status == LearningStatus.NEW) addLearned(today.toEpochDay())
        return if (current.status == LearningStatus.MASTERED) StudyWrite.SAVED else StudyWrite.MASTERY_CHANGED
    }
}

internal val Migration1To2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS kanji_learning (" +
                "literal TEXT NOT NULL PRIMARY KEY, status TEXT NOT NULL, ease REAL NOT NULL, " +
                "interval INTEGER NOT NULL, nextReviewDay INTEGER, reviewCount INTEGER NOT NULL, " +
                "FOREIGN KEY(literal) REFERENCES kanji(literal) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS study_day (" +
                "day INTEGER NOT NULL PRIMARY KEY, newCards INTEGER NOT NULL, reviews INTEGER NOT NULL)"
        )
    }
}

internal val Migration2To3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS chart_day (day INTEGER NOT NULL PRIMARY KEY, learned INTEGER NOT NULL)")
    }
}

internal class LearningStore @Inject constructor(
    database: KanjiDatabase,
    catalog: KanjiRepository,
    activeLevels: ActiveLevelSettings,
    calendar: LocalCalendar,
    @ApplicationContext context: Context,
    private val settings: AppSettings = AppSettings(context)
) {
    private val dao = database.learningDao()
    private val limits = settings.limits
    private val states = dao.observeStates().map { rows -> rows.associate { it.literal to it.toDomain() } }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dayUsage = calendar.dates.flatMapLatest { date ->
        dao.observeUsage(date.toEpochDay()).map { date to (it?.toDomain() ?: StudyUsage()) }
    }

    val overview = combine(
        catalog.observeLevels(JlptLevel.entries.toSet()), states, activeLevels.activeLevels, dayUsage, limits
    ) { cards, state, levels, (date, usage), caps ->
        StudyOverview(cards, state, levels, date, usage, caps)
    }.flowOn(Dispatchers.Default)

    val activity = combine(dao.observeStudyDays(), settings.writingDays) { graded, writing ->
        (graded + writing).distinct().map(LocalDate::ofEpochDay)
    }.flowOn(Dispatchers.Default)

    val chartHistory = dao.observeChartDays()
        .map { rows -> rows.associate { LocalDate.ofEpochDay(it.day) to it.learned } }
        .flowOn(Dispatchers.Default)

    val streaks = combine(activity, calendar.dates) { dates, today ->
        studyStreaks(dates.map(LocalDate::toEpochDay), today)
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    suspend fun recordWriting() = settings.recordWriting(LocalDate.now())

    suspend fun rate(literal: String, rating: ReviewRating): StudyWrite =
        dao.rate(literal, rating, Clock.systemDefaultZone(), limits.first())

    suspend fun markKnown(literal: String): StudyWrite = dao.markKnown(literal)

}

package com.kirito.ichiji.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject

@Entity(tableName = "kanji", indices = [Index(value = ["level", "strokeCount", "literal"])])
internal data class KanjiEntity(
    @PrimaryKey val literal: String,
    val level: Int,
    val strokeCount: Int,
    val meanings: String,
    val onReadings: String,
    val kunReadings: String
)

@Entity(
    tableName = "kanji_strokes",
    foreignKeys = [ForeignKey(
        entity = KanjiEntity::class,
        parentColumns = ["literal"],
        childColumns = ["literal"],
        onDelete = ForeignKey.CASCADE
    )]
)
internal data class KanjiStrokeEntity(
    @PrimaryKey val literal: String,
    val paths: String
)

@Dao
internal interface KanjiDao {
    @Query("SELECT * FROM kanji WHERE level = :level ORDER BY strokeCount, literal")
    fun observeLevel(level: Int): Flow<List<KanjiEntity>>

    @Query("SELECT * FROM kanji WHERE level IN (:levels)")
    fun observeLevels(levels: List<Int>): Flow<List<KanjiEntity>>

    @Query("""
        SELECT * FROM kanji WHERE level IN (:levels) AND NOT EXISTS (
            SELECT 1 FROM kanji_learning WHERE kanji_learning.literal = kanji.literal AND status = 'MASTERED'
        )
    """)
    fun observeDailyPool(levels: List<Int>): Flow<List<KanjiEntity>>

    @Query("SELECT * FROM kanji WHERE literal = :literal")
    fun observeKanji(literal: String): Flow<KanjiEntity?>

    @Query("SELECT paths FROM kanji_strokes WHERE literal = :literal")
    suspend fun strokePaths(literal: String): String?
}

@Database(
    entities = [KanjiEntity::class, KanjiStrokeEntity::class, LearningEntity::class, StudyDayEntity::class, ChartDayEntity::class],
    version = 3
)
internal abstract class KanjiDatabase : RoomDatabase() {
    abstract fun kanjiDao(): KanjiDao
    abstract fun learningDao(): LearningDao

    companion object {
        fun open(context: Context, name: String = "ichiji.db"): KanjiDatabase =
            Room.databaseBuilder(context, KanjiDatabase::class.java, name)
                .addCallback(CatalogSeed(context.applicationContext))
                .addMigrations(Migration1To2, Migration2To3)
                .build()
    }
}

// Room invokes onCreate inside the SQLiteOpenHelper creation transaction.
private class CatalogSeed(private val context: Context) : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        seedCatalog(db)
        seedStrokes(db)
    }

    private fun seedCatalog(db: SupportSQLiteDatabase) {
        db.compileStatement(
            "INSERT INTO kanji (literal, level, strokeCount, meanings, onReadings, kunReadings) " +
                "VALUES (?, ?, ?, ?, ?, ?)"
        ).use { insert ->
            context.assets.open("kanji/catalog.jsonl").bufferedReader().useLines { lines ->
                for (line in lines) {
                    val row = JSONObject(line)
                    insert.bindString(1, row.getString("literal"))
                    insert.bindLong(2, row.getLong("level"))
                    insert.bindLong(3, row.getLong("strokeCount"))
                    insert.bindString(4, row.getJSONArray("meanings").toString())
                    insert.bindString(5, row.getJSONArray("onReadings").toString())
                    insert.bindString(6, row.getJSONArray("kunReadings").toString())
                    insert.executeInsert()
                }
            }
        }
    }

    private fun seedStrokes(db: SupportSQLiteDatabase) {
        db.compileStatement("INSERT INTO kanji_strokes (literal, paths) VALUES (?, ?)").use { insert ->
            context.assets.open("kanji/strokes.jsonl").bufferedReader().useLines { lines ->
                for (line in lines) {
                    val row = JSONObject(line)
                    insert.bindString(1, row.getString("literal"))
                    insert.bindString(2, row.getJSONArray("paths").toString())
                    insert.executeInsert()
                }
            }
        }
    }
}

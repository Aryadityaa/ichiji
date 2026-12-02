package com.kirito.ichiji.data

import android.content.Context
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.KanjiRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import javax.inject.Singleton

internal class RoomKanjiRepository(private val dao: KanjiDao) : KanjiRepository {
    override fun observeLevel(level: JlptLevel) = dao.observeLevel(level.number)
        .map { rows ->
            rows.map { row ->
                Kanji(
                    literal = row.literal,
                    level = level,
                    strokeCount = row.strokeCount,
                    meanings = decodeStrings(row.meanings),
                    onReadings = decodeStrings(row.onReadings),
                    kunReadings = decodeStrings(row.kunReadings)
                )
            }
        }
        .flowOn(Dispatchers.Default)

    private fun decodeStrings(value: String): List<String> {
        val array = JSONArray(value)
        return List(array.length()) { array.getString(it) }
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal object KanjiModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): KanjiDatabase = KanjiDatabase.open(context)

    @Provides
    @Singleton
    fun repository(database: KanjiDatabase): KanjiRepository =
        RoomKanjiRepository(database.kanjiDao())
}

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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import javax.inject.Singleton

internal class RoomKanjiRepository(private val dao: KanjiDao) : KanjiRepository {
    override fun observeLevel(level: JlptLevel) = dao.observeLevel(level.number)
        .toDomain()

    override fun observeLevels(levels: Set<JlptLevel>) =
        dao.observeLevels(levels.map(JlptLevel::number)).toDomain()

    override fun observeDailyPool(levels: Set<JlptLevel>) =
        dao.observeDailyPool(levels.map(JlptLevel::number)).distinctUntilChanged().toDomain()

    override fun observeKanji(literal: String) = dao.observeKanji(literal)
        .map { it?.toKanji() }
        .flowOn(Dispatchers.Default)

    override suspend fun strokePaths(literal: String) =
        dao.strokePaths(literal)?.let(::decodeStrings).orEmpty()

    private fun Flow<List<KanjiEntity>>.toDomain() = map { rows -> rows.map { it.toKanji() } }
        .flowOn(Dispatchers.Default)

    private fun KanjiEntity.toKanji() = Kanji(
        literal = literal,
        level = JlptLevel.entries.first { it.number == level },
        strokeCount = strokeCount,
        meanings = decodeStrings(meanings),
        onReadings = decodeStrings(onReadings),
        kunReadings = decodeStrings(kunReadings)
    )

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

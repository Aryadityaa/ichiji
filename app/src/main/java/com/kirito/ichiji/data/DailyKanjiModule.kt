package com.kirito.ichiji.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kirito.ichiji.domain.ActiveLevelSettings
import com.kirito.ichiji.domain.DailyKanji
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.KanjiRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.flow.map

internal val Context.ichijiSettings by preferencesDataStore(name = "ichiji_settings")
internal val ActiveLevelsKey = stringSetPreferencesKey("active_jlpt_levels")

private class DataStoreActiveLevels(context: Context) : ActiveLevelSettings {
    private val store = context.ichijiSettings

    override val activeLevels = store.data.map { decodeLevels(it[ActiveLevelsKey]) }

    override suspend fun toggle(level: JlptLevel) {
        store.edit { preferences ->
            val current = decodeLevels(preferences[ActiveLevelsKey])
            val updated = if (level in current) current - level else current + level
            if (updated.isNotEmpty()) {
                preferences[ActiveLevelsKey] = updated.map(JlptLevel::name).toSet()
            }
        }
    }

    private fun decodeLevels(names: Set<String>?): Set<JlptLevel> =
        JlptLevel.entries.filterTo(mutableSetOf()) { names?.contains(it.name) == true }
            .ifEmpty { ActiveLevelSettings.DefaultLevels }
}

@Module
@InstallIn(SingletonComponent::class)
internal object DailyKanjiModule {
    @Provides
    @Singleton
    fun activeLevelSettings(@ApplicationContext context: Context): ActiveLevelSettings =
        DataStoreActiveLevels(context)

    @Provides
    fun dailyKanji(repository: KanjiRepository, settings: ActiveLevelSettings): DailyKanji =
        DailyKanji(repository, settings)
}

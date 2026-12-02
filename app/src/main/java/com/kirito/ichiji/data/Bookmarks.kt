package com.kirito.ichiji.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class Bookmarks @Inject constructor(@ApplicationContext context: Context) {
    private val store = context.ichijiSettings
    private val key = stringSetPreferencesKey("bookmarked_kanji")

    val literals = store.data.map { it[key].orEmpty() }.distinctUntilChanged()

    suspend fun setSaved(literal: String, saved: Boolean) {
        store.edit { preferences ->
            val current = preferences[key].orEmpty()
            preferences[key] = if (saved) current + literal else current - literal
        }
    }
}

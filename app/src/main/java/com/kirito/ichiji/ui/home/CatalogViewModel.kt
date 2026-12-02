package com.kirito.ichiji.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.KanjiRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

internal data class CatalogState(
    val level: JlptLevel,
    val entries: List<Kanji>? = null,
    val failed: Boolean = false
)

@HiltViewModel
internal class CatalogViewModel @Inject constructor(
    private val repository: KanjiRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {
    private val selectedLevel = savedState.getStateFlow("level", JlptLevel.N5.name)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state = selectedLevel
        .map(JlptLevel::valueOf)
        .flatMapLatest { level ->
            repository.observeLevel(level)
                .map { entries -> CatalogState(level, entries) }
                .onStart { emit(CatalogState(level)) }
                .catch { emit(CatalogState(level, failed = true)) }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            CatalogState(JlptLevel.valueOf(selectedLevel.value))
        )

    fun select(level: JlptLevel) {
        savedState["level"] = level.name
    }

    fun detail(literal: String) = repository.observeKanji(literal)
        .map { DetailState(kanji = it, loading = false) }
        .catch { emit(DetailState(loading = false)) }
}

internal data class DetailState(val kanji: Kanji? = null, val loading: Boolean = true)

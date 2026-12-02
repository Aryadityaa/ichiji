package com.kirito.ichiji.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kirito.ichiji.data.Bookmarks
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.KanjiRepository
import com.kirito.ichiji.domain.KanjiSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

internal data class CatalogState(
    val level: JlptLevel,
    val entries: List<Kanji>? = null,
    val failed: Boolean = false
)

@HiltViewModel
internal class CatalogViewModel @Inject constructor(
    private val repository: KanjiRepository,
    private val bookmarks: Bookmarks,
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

    val query = savedState.getStateFlow("searchQuery", "")
    private val catalog = repository.observeLevels(JlptLevel.entries.toSet()).map(::KanjiSearch)
    val searchResults = combine(catalog, query) { entries, input -> CatalogResults(entries.find(input)) }
        .flowOn(Dispatchers.Default)
        .catch { emit(CatalogResults(failed = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, 0), CatalogResults())

    val savedResults = combine(catalog, bookmarks.literals) { entries, saved ->
        CatalogResults(entries.entries.filter { it.literal in saved })
    }.flowOn(Dispatchers.Default)
        .catch { emit(CatalogResults(failed = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, 0), CatalogResults())

    private val bookmarkChange = MutableStateFlow(BookmarkChange())
    val bookmarkAction = bookmarkChange.asStateFlow()

    fun search(input: String) {
        savedState["searchQuery"] = input
    }

    fun savedStatus(literal: String) = bookmarks.literals
        .map { SavedStatus(saved = literal in it) }
        .catch { emit(SavedStatus(failed = true)) }

    fun setSaved(literal: String, saved: Boolean) {
        if (bookmarkChange.value.busy) return
        bookmarkChange.value = BookmarkChange(literal, busy = true)
        viewModelScope.launch {
            try {
                bookmarks.setSaved(literal, saved)
                bookmarkChange.value = BookmarkChange()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                bookmarkChange.value = BookmarkChange(literal, failed = true)
            }
        }
    }

    fun strokes(literal: String) = flow { emit(repository.strokePaths(literal)) }
        .catch { emit(emptyList()) }

    fun detail(literal: String) = repository.observeKanji(literal)
        .map { DetailState(kanji = it, loading = false) }
        .catch { emit(DetailState(loading = false)) }
}

internal data class DetailState(val kanji: Kanji? = null, val loading: Boolean = true)
internal data class CatalogResults(val entries: List<Kanji>? = null, val failed: Boolean = false)
internal data class SavedStatus(val saved: Boolean? = null, val failed: Boolean = false)
internal data class BookmarkChange(val literal: String? = null, val busy: Boolean = false, val failed: Boolean = false)

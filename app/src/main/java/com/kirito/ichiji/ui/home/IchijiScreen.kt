package com.kirito.ichiji.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.ui.components.GlassCard
import com.kirito.ichiji.ui.components.KanjiContent
import com.kirito.ichiji.ui.learning.KnownKanjiControl
import com.kirito.ichiji.ui.learning.ProgressScreen
import com.kirito.ichiji.ui.learning.QuizScreen
import com.kirito.ichiji.ui.learning.ReviewScreen
import com.kirito.ichiji.ui.learning.StudyViewModel
import com.kirito.ichiji.ui.learning.StudyButton
import com.kirito.ichiji.ui.settings.SettingsScreen
import com.kirito.ichiji.ui.settings.SettingsViewModel
import kotlinx.coroutines.flow.Flow

private enum class StudyRoute(val title: Int) {
    REVIEW(R.string.review_title), QUIZZES(R.string.quiz_title), PROGRESS(R.string.progress_title)
}

private enum class CatalogRoute(val title: Int) {
    BROWSE(R.string.catalog_title), SEARCH(R.string.search_title), BOOKMARKS(R.string.bookmarks_title)
}

@Composable
internal fun IchijiScreen(
    daily: DailyKanjiViewModel,
    catalog: CatalogViewModel,
    study: StudyViewModel,
    settings: SettingsViewModel,
    detailRequests: Flow<String>
) {
    var catalogRoute by rememberSaveable { mutableStateOf<CatalogRoute?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var about by rememberSaveable { mutableStateOf(false) }
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var studyRoute by rememberSaveable { mutableStateOf<StudyRoute?>(null) }
    LaunchedEffect(detailRequests) {
        detailRequests.collect { literal ->
            catalogRoute = null
            about = false
            showSettings = false
            studyRoute = null
            detail = literal
        }
    }
    val screenState = rememberSaveableStateHolder()
    val canGoBack = catalogRoute != null || showSettings || about || detail != null || studyRoute != null
    val goBack: () -> Unit = {
        when {
            detail != null -> detail = null
            about -> about = false
            showSettings -> showSettings = false
            studyRoute != null -> studyRoute = null
            else -> catalogRoute = null
        }
    }
    BackHandler(enabled = canGoBack, onBack = goBack)

    val title = when {
        detail != null -> R.string.kanji_detail_title
        about -> R.string.about_title
        showSettings -> R.string.settings_title
        else -> catalogRoute?.title ?: studyRoute?.title ?: R.string.app_name
    }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canGoBack) ScreenAction(R.string.back, goBack)
                Text(
                    stringResource(title),
                    Modifier.weight(1f).padding(horizontal = 12.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge
                )
                if (!about && !showSettings && detail == null && studyRoute == null &&
                    (catalogRoute == null || catalogRoute == CatalogRoute.BROWSE)
                ) {
                    ScreenAction(R.string.about_title) { about = true }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            val literal = detail
            val destination = catalogRoute
            when {
                literal != null -> key(literal) { DetailScreen(catalog, study, literal) }
                about -> AboutCredits()
                showSettings -> screenState.SaveableStateProvider("settings") { SettingsScreen(settings) }
                studyRoute == StudyRoute.REVIEW -> ReviewScreen(study)
                studyRoute == StudyRoute.QUIZZES -> QuizScreen(study)
                studyRoute == StudyRoute.PROGRESS -> ProgressScreen(study)
                destination != null -> screenState.SaveableStateProvider(destination.name) {
                    if (destination == CatalogRoute.BROWSE) {
                        CatalogScreen(catalog) { detail = it }
                    } else {
                        CatalogResultsScreen(catalog, destination == CatalogRoute.SEARCH) { detail = it }
                    }
                }
                else -> screenState.SaveableStateProvider("home") {
                    val load by study.load.collectAsStateWithLifecycle()
                    HomeScreen(
                        daily,
                        dueToday = load.overview?.dueToday,
                        openSettings = { showSettings = true },
                        openBrowse = { catalogRoute = CatalogRoute.BROWSE },
                        openSearch = { catalogRoute = CatalogRoute.SEARCH },
                        openBookmarks = { catalogRoute = CatalogRoute.BOOKMARKS },
                        openDetail = { detail = it },
                        openReview = { studyRoute = StudyRoute.REVIEW },
                        openQuiz = { studyRoute = StudyRoute.QUIZZES },
                        openProgress = { studyRoute = StudyRoute.PROGRESS }
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreenAction(label: Int, action: () -> Unit) {
    TextButton(onClick = action, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
        Text(stringResource(label))
    }
}

@Composable
private fun DetailScreen(viewModel: CatalogViewModel, study: StudyViewModel, literal: String) {
    val entry = remember(viewModel, literal) { viewModel.detail(literal) }
    val state by entry.collectAsStateWithLifecycle(initialValue = DetailState())
    Column(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard(Modifier.fillMaxWidth()) {
            val kanji = state.kanji
            if (kanji != null) {
                KanjiContent(kanji, large = true, modifier = Modifier.fillMaxWidth())
            } else {
                val status = if (state.loading) R.string.catalog_loading else R.string.kanji_detail_unavailable
                Text(stringResource(status), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
        if (state.kanji != null) {
            BookmarkControl(viewModel, literal)
            StrokeOrder(viewModel, literal)
            KnownKanjiControl(study, literal)
        }
    }
}

@Composable
private fun BookmarkControl(viewModel: CatalogViewModel, literal: String) {
    val savedStatus = remember(viewModel, literal) { viewModel.savedStatus(literal) }
    val status by savedStatus.collectAsStateWithLifecycle(initialValue = SavedStatus())
    val change by viewModel.bookmarkAction.collectAsStateWithLifecycle()
    val saved = status.saved
    StudyButton(
        stringResource(if (saved == true) R.string.bookmark_remove else R.string.bookmark_add),
        enabled = saved != null && !change.busy
    ) {
        if (saved != null) viewModel.setSaved(literal, !saved)
    }
    if (status.failed || (change.failed && change.literal == literal)) {
        Text(
            stringResource(if (status.failed) R.string.catalog_error else R.string.bookmark_save_failed),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
}

@Composable
private fun AboutCredits() {
    Column(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        GlassCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.about_community_levels))
                Text(stringResource(R.string.about_dictionary))
                CreditLink(R.string.about_dictionary_project, R.string.about_dictionary_project_url)
                CreditLink(R.string.about_dictionary_terms, R.string.about_dictionary_terms_url)
                Text(stringResource(R.string.about_levels_credit))
                CreditLink(R.string.about_levels_source, R.string.about_levels_source_url)
                CreditLink(R.string.about_license_4, R.string.about_license_4_url)
                Text(stringResource(R.string.about_strokes_credit))
                CreditLink(R.string.about_strokes_source, R.string.about_strokes_source_url)
                CreditLink(R.string.about_license_3, R.string.about_license_3_url)
                Text(stringResource(R.string.about_font_credit))
                CreditLink(R.string.about_font_license, R.string.about_font_license_url)
            }
        }
    }
}

@Composable
private fun CreditLink(label: Int, url: Int) {
    val destination = stringResource(url)
    val uriHandler = LocalUriHandler.current
    ScreenAction(label) { uriHandler.openUri(destination) }
}

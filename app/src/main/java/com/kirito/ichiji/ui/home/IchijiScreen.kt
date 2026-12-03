package com.kirito.ichiji.ui.home

import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kirito.ichiji.ui.motion.*

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.draw.clipToBounds
import com.kirito.ichiji.ui.components.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material3.Surface
import com.kirito.ichiji.ui.redesign.*
import com.kirito.ichiji.domain.QuizType
import com.kirito.ichiji.domain.showOnboarding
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.width
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.ui.components.PastelCard
import com.kirito.ichiji.ui.learning.KnownKanjiControl
import com.kirito.ichiji.ui.learning.ProgressScreen
import com.kirito.ichiji.ui.learning.QuizScreen
import com.kirito.ichiji.ui.learning.ReviewScreen
import com.kirito.ichiji.ui.learning.StudyViewModel
import com.kirito.ichiji.ui.learning.StudyButton
import com.kirito.ichiji.ui.settings.StudySettingsPage
import com.kirito.ichiji.ui.settings.BackupPage
import androidx.compose.ui.platform.LocalContext
import com.kirito.ichiji.ui.settings.SettingsViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

private enum class StudyRoute(val path: String, val title: Int) {
    WRITING("writing", R.string.redesign_write),
    REVIEW("review", R.string.review_title),
    QUIZZES("quizzes", R.string.quiz_title),
    PROGRESS("progress_breakdown", R.string.progress_title)
}

private enum class CatalogRoute(val path: String, val title: Int) {
    BROWSE("browse", R.string.catalog_title),
    SEARCH("search", R.string.search_title),
    BOOKMARKS("bookmarks", R.string.bookmarks_title)
}

private enum class ProfileRoute(val path: String, val title: Int) {
    STUDY("study_settings", R.string.pass3_study_settings),
    BACKUP("backup_restore", R.string.pass3_backup_restore)
}

private val MainTab.path get() = "tab/${name.lowercase(java.util.Locale.ROOT)}"
private val tabPaths = MainTab.entries.map { it.path }.toSet()
private const val AboutPath = "about"
private const val WidgetsPath = "widgets"
private const val LiteralArg = "literal"
private const val PlayArg = "play"
private const val QuizArg = "quiz"
private const val DetailPath = "detail/{$LiteralArg}?play={$PlayArg}"
private val QuizPath = "${StudyRoute.QUIZZES.path}?type={$QuizArg}"
private val immersivePaths = setOf(StudyRoute.WRITING.path, StudyRoute.REVIEW.path, QuizPath)

@Composable
internal fun IchijiScreen(
    daily: DailyKanjiViewModel,
    catalog: CatalogViewModel,
    study: StudyViewModel,
    settings: SettingsViewModel,
    detailRequests: Flow<String>
) {
    val preferences by settings.preferences.collectAsStateWithLifecycle()
    val current = preferences ?: run {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp),
            contentAlignment = Alignment.Center) { LoadingState() }
        return
    }
    if (showOnboarding(current.onboardingSeen)) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.exclude(WindowInsets.ime)),
            contentAlignment = Alignment.TopCenter) {
            Onboarding(settings, daily, current)
        }
        return
    }

    val latestPreferences by rememberUpdatedState(current)
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var tabSwitchTarget by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(entry) {
        val destination = entry ?: return@LaunchedEffect
        destination.lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
        if (tabSwitchTarget == destination.destination.route) tabSwitchTarget = null
    }
    val visibleTab = MainTab.entries.find { it.path == route } ?: selectedTab
    LaunchedEffect(visibleTab) { selectedTab = visibleTab }
    fun back() { nav.popBackStack() }
    fun detail(literal: String, play: Boolean = false) {
        nav.navigate("detail/${Uri.encode(literal)}?play=$play") { launchSingleTop = true }
    }
    fun selectTab(tab: MainTab) {
        tabSwitchTarget = tab.path
        selectedTab = tab
        nav.navigate(tab.path) {
            popUpTo(MainTab.HOME.path) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    LaunchedEffect(nav, detailRequests) {
        detailRequests.collect { literal ->
            nav.popBackStack(selectedTab.path, inclusive = false)
            detail(literal)
        }
    }
    val motion = LocalPolishMotion.current
    val travel = with(LocalDensity.current) { 30.dp.roundToPx() } *
        if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1

    ScreenScaffold(bottomBar = {
        AnimatedVisibility(
            visible = route !in immersivePaths,
            enter = if (motion) fadeIn(tween(Motion.Base)) +
                slideInVertically(tween(Motion.Route, easing = Motion.Emphasized)) { it } else EnterTransition.None,
            exit = if (motion) fadeOut(tween(Motion.Fast)) +
                slideOutVertically(tween(Motion.Route, easing = Motion.Emphasized)) { it } else ExitTransition.None
        ) {
            BottomTabs(visibleTab) {
                nav.popBackStack(visibleTab.path, inclusive = false)
                selectTab(it)
            }
        }
    }) { padding ->
        NavHost(
            navController = nav, startDestination = MainTab.HOME.path,
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).clipToBounds(),
            enterTransition = { routeEnter(motion, isTabSwitch(tabSwitchTarget), travel) },
            exitTransition = { routeExit(motion, isTabSwitch(tabSwitchTarget), travel) },
            popEnterTransition = { routeEnter(motion, isTabSwitch(tabSwitchTarget), -travel) },
            popExitTransition = { routeExit(motion, isTabSwitch(tabSwitchTarget), -travel) }
        ) {
            MainTab.entries.forEach { tab ->
                composable(tab.path) {
                    TabSurface {
                        val openReview = { study.resetReview(); nav.navigate(StudyRoute.REVIEW.path) }
                        when (tab) {
                            MainTab.HOME -> Dashboard(latestPreferences, daily, study,
                                search = { nav.navigate(CatalogRoute.SEARCH.path) },
                                bookmarks = { nav.navigate(CatalogRoute.BOOKMARKS.path) },
                                detail = { kanji, play -> detail(kanji.literal, play) },
                                review = openReview,
                                yesterdayReview = { study.reviewKanji(it); nav.navigate(StudyRoute.REVIEW.path) },
                                bookmark = { BookmarkControl(catalog, it) },
                                progress = { selectTab(MainTab.PROGRESS) })
                            MainTab.LEARN -> LearnPage(study, openReview,
                                write = { nav.navigate(StudyRoute.WRITING.path) },
                                browse = { nav.navigate(CatalogRoute.BROWSE.path) },
                                quiz = {
                                    study.resetQuiz()
                                    nav.navigate("${StudyRoute.QUIZZES.path}?type=${it?.name.orEmpty()}")
                                })
                            MainTab.WALLPAPER -> WallpaperPage(daily, settings, latestPreferences)
                            MainTab.PROGRESS -> ProgressDashboard(study) { nav.navigate(StudyRoute.PROGRESS.path) }
                            MainTab.PROFILE -> ProfilePage(latestPreferences, study, settings,
                                studySettings = { nav.navigate(ProfileRoute.STUDY.path) },
                                backup = { nav.navigate(ProfileRoute.BACKUP.path) },
                                bookmarks = { nav.navigate(CatalogRoute.BOOKMARKS.path) },
                                about = { nav.navigate(AboutPath) },
                                widgets = { nav.navigate(WidgetsPath) })
                        }
                    }
                }
            }

            CatalogRoute.entries.forEach { screen ->
                composable(screen.path) {
                    val trailing: (@Composable () -> Unit)? = if (screen == CatalogRoute.BROWSE) ({
                        IconPill(stringResource(R.string.about_title), action = { nav.navigate(AboutPath) }) {
                            MaterialSymbol(R.drawable.symbol_info)
                        }
                    }) else null
                    DestinationSurface(screen.title, ::back, trailing = trailing) {
                        if (screen == CatalogRoute.BROWSE) CatalogScreen(catalog) { detail(it) }
                        else CatalogResultsScreen(catalog, screen == CatalogRoute.SEARCH) { detail(it) }
                    }
                }
            }
            StudyRoute.entries.forEach { screen ->
                val path = if (screen == StudyRoute.QUIZZES) QuizPath else screen.path
                val arguments = if (screen == StudyRoute.QUIZZES) listOf(navArgument(QuizArg) { defaultValue = "" }) else emptyList()
                composable(path, arguments = arguments) { destination ->
                    val quiz = QuizType.entries.firstOrNull { it.name == destination.arguments?.getString(QuizArg) }
                    DestinationSurface(screen.title.takeUnless { screen == StudyRoute.WRITING }, ::back) {
                        when (screen) {
                            StudyRoute.REVIEW -> ReviewScreen(study)
                            StudyRoute.WRITING -> WritingPage(study, catalog, ::back)
                            StudyRoute.QUIZZES -> QuizScreen(study, quiz)
                            StudyRoute.PROGRESS -> ProgressScreen(study)
                        }
                    }
                }
            }

            ProfileRoute.entries.forEach { screen ->
                composable(screen.path) {
                    DestinationSurface(screen.title, ::back) {
                        when (screen) {
                            ProfileRoute.STUDY -> StudySettingsPage(settings)
                            ProfileRoute.BACKUP -> BackupPage(settings)
                        }
                    }
                }
            }
            composable(AboutPath) { DestinationSurface(R.string.about_title, ::back) { AboutCredits() } }
            composable(WidgetsPath) {
                DestinationSurface(R.string.redesign_widget_guide, ::back) { Page { WidgetGuide() } }
            }
            composable(DetailPath, arguments = listOf(
                navArgument(LiteralArg) { type = NavType.StringType },
                navArgument(PlayArg) { type = NavType.BoolType; defaultValue = false }
            )) { destination ->
                val literal = checkNotNull(destination.arguments?.getString(LiteralArg))
                val autoplay = destination.arguments?.getBoolean(PlayArg) == true
                DestinationSurface(R.string.kanji_detail_title, ::back) {
                    DetailScreen(catalog, study, daily, literal, autoplay)
                }
            }
        }
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(requestedTarget: String?): Boolean {
    val target = targetState.destination.route
    return target in tabPaths && (target == requestedTarget || initialState.destination.route in tabPaths)
}

internal fun routeEnter(motion: Boolean, tabs: Boolean, offset: Int): EnterTransition {
    if (!motion) return EnterTransition.None
    val appear = fadeIn(tween(Motion.Route - Motion.RouteFade, Motion.RouteFade, Motion.Emphasized))
    return if (tabs) appear + scaleIn(initialScale = .92f, animationSpec = tween(Motion.Route, easing = Motion.Emphasized))
    else appear + slideInHorizontally(tween(Motion.Route, easing = Motion.Emphasized)) { offset }
}

internal fun routeExit(motion: Boolean, tabs: Boolean, offset: Int): ExitTransition {
    if (!motion) return ExitTransition.None
    val disappear = fadeOut(tween(Motion.RouteFade, easing = Motion.Accelerate))
    return if (tabs) disappear
    else disappear + slideOutHorizontally(tween(Motion.Route, easing = Motion.Emphasized)) { -offset }
}

@Composable
private fun TabSurface(content: @Composable () -> Unit) {
    var visited by rememberSaveable { mutableStateOf(false) }
    val firstVisit = remember { !visited }
    SideEffect { visited = true }
    CompositionLocalProvider(LocalTabEntrance provides firstVisit) {
        DestinationSurface(content = content)
    }
}

@Composable
private fun DestinationSurface(
    title: Int? = null, back: () -> Unit = {}, trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (title != null) RouteTopBar(title, back, trailing)
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.TopCenter) { content() }
        }
    }
}

@Composable
internal fun RouteTopBar(title: Int, goBack: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    Box(Modifier.fillMaxWidth().windowInsetsPadding(
        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.TopCenter) {
        Row(Modifier.widthIn(max = 600.dp).fillMaxWidth().heightIn(min = 64.dp)
            .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(60.dp), contentAlignment = Alignment.CenterStart) {
                IconPill(stringResource(R.string.back), action = goBack) { MaterialSymbol(R.drawable.symbol_chevron_left) }
            }
            Text(stringResource(title), Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Box(Modifier.width(60.dp), contentAlignment = Alignment.CenterEnd) { trailing?.invoke() }
        }
    }
}

@Composable
private fun DetailScreen(viewModel: CatalogViewModel, study: StudyViewModel, daily: DailyKanjiViewModel, literal: String, autoplay: Boolean) {
    val entry = remember(viewModel, literal) { viewModel.detail(literal) }
    val state by entry.collectAsStateWithLifecycle(initialValue = DetailState())
    Column(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PastelCard(Modifier.fillMaxWidth()) {
            val kanji = state.kanji
            if (kanji != null) {
                DetailFacts(kanji)
            } else {
                if (state.loading) LoadingState() else EmptyState(stringResource(R.string.kanji_detail_unavailable))
            }
        }
        state.kanji?.let { kanji ->
            val busy by daily.wallpaperBusy.collectAsStateWithLifecycle()
            val message by daily.wallpaperMessage.collectAsStateWithLifecycle()
            StudyButton(stringResource(R.string.redesign_set_lockscreen), !busy) { daily.applyWallpaper(kanji) }
            message?.let { Text(stringResource(it), Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { BookmarkControl(viewModel, literal) }
                var menu by rememberSaveable { mutableStateOf(false) }
                Box {
                    SymbolButton(R.string.redesign_more, "⋮") { menu = true }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        Box(Modifier.widthIn(max = 260.dp).padding(8.dp)) { KnownKanjiControl(study, literal) }
                    }
                }
            }
            StrokeOrder(viewModel, literal, autoPlay = autoplay)
        }
    }
}

@Composable
private fun BookmarkControl(viewModel: CatalogViewModel, literal: String) {
    val savedStatus = remember(viewModel, literal) { viewModel.savedStatus(literal) }
    val status by savedStatus.collectAsStateWithLifecycle(initialValue = SavedStatus())
    val change by viewModel.bookmarkAction.collectAsStateWithLifecycle()
    val saved = status.saved
    IconPill(stringResource(if (saved == true) R.string.bookmark_remove else R.string.bookmark_add),
        enabled = saved != null && !change.busy,
        action = { if (saved != null) viewModel.setSaved(literal, !saved) }) {
        MaterialSymbol(if (saved == true) R.drawable.symbol_favorite_fill else R.drawable.symbol_favorite)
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
    val context = LocalContext.current
    val version = remember(context) { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    Column(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        PastelCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = stringResource(R.string.about_app_icon_description),
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp))
                        .background(colorResource(R.color.ic_launcher_background))
                )
                Text(stringResource(R.string.pass3_about_version, version))
                Text(stringResource(R.string.about_app_icon_credit))
                Text(stringResource(R.string.pass3_privacy))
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
                Text(stringResource(R.string.redesign_nunito_credit))
                Text(stringResource(R.string.pass2_material_credit))
                CreditLink(R.string.pass2_material_source, R.string.pass2_material_source_url)
                CreditLink(R.string.about_font_license, R.string.about_font_license_url)
            }
        }
    }
}

@Composable
private fun CreditLink(label: Int, url: Int) {
    val destination = stringResource(url)
    val uriHandler = LocalUriHandler.current
    TextButton(onClick = { uriHandler.openUri(destination) }, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(stringResource(label))
    }
}

package com.kirito.ichiji.ui.redesign

import com.kirito.ichiji.ui.motion.*

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.kirito.ichiji.data.reminders.hasNotificationPermission
import com.kirito.ichiji.domain.JlptLevel
import java.time.LocalTime
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import kotlin.math.abs
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import com.kirito.ichiji.ui.components.*
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.data.IchijiPreferences
import com.kirito.ichiji.ui.components.LevelChips
import com.kirito.ichiji.ui.home.DailyKanjiViewModel
import com.kirito.ichiji.ui.settings.SettingTimeButton
import com.kirito.ichiji.ui.settings.SettingsViewModel
import com.kirito.ichiji.ui.theme.kanjiTypography
import com.kirito.ichiji.ui.theme.pastels

@Composable
internal fun Onboarding(settings: SettingsViewModel, daily: DailyKanjiViewModel, prefs: IchijiPreferences) {
    var name by rememberSaveable { mutableStateOf(prefs.name) }
    val initial by settings.activeLevels.collectAsStateWithLifecycle()
    var choices by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    val levels = if (choices.isEmpty()) initial else choices.map(JlptLevel::valueOf).toSet()
    var reminder by rememberSaveable { mutableStateOf(false) }
    var minute by rememberSaveable { mutableIntStateOf(480) }
    val context = LocalContext.current
    fun finish() = settings.completeOnboarding(name, levels,
        LocalTime.ofSecondOfDay(minute * 60L).takeIf { reminder })
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { finish() }
    val dailyState by daily.state.collectAsStateWithLifecycle()
    OnboardingPages(
        name = name, updateName = { name = it.take(40) },
        levels = levels, selectLevel = { level ->
            choices = ArrayList((if (level in levels) levels - level else levels + level).map(JlptLevel::name))
        },
        reminder = reminder, setReminder = { reminder = it },
        minute = minute, setTime = { minute = it.toSecondOfDay() / 60 },
        glyph = dailyState.selection?.kanji?.literal.orEmpty(),
        finish = { if (reminder && !hasNotificationPermission(context)) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else finish() },
        skip = { settings.completeOnboarding() }
    )
}

internal val OnboardingTranslation = SemanticsPropertyKey<Float>("Onboarding translation fraction")

@Composable
private fun Modifier.onboardingMotion(pager: PagerState, page: Int, illustration: Boolean): Modifier {
    val motion = LocalPolishMotion.current
    fun offset(): Float = if (motion && pager.isScrollInProgress) {
        (pager.currentPage - page + pager.currentPageOffsetFraction).coerceIn(-1f, 1f)
    } else 0f
    return graphicsLayer {
        val fraction = offset()
        translationX = fraction * if (illustration) size.width * .16f else 12.dp.toPx()
        alpha = if (illustration) 1f else 1f - abs(fraction) * .38f
    }.semantics { this[OnboardingTranslation] = offset() }
}

@Composable
internal fun OnboardingPages(
    name: String,
    updateName: (String) -> Unit,
    levels: Set<JlptLevel>,
    selectLevel: (JlptLevel) -> Unit,
    reminder: Boolean,
    setReminder: (Boolean) -> Unit,
    minute: Int,
    setTime: (LocalTime) -> Unit,
    glyph: String,
    finish: () -> Unit,
    skip: () -> Unit
) {
    val pager = rememberPagerState { 4 }
    val scope = rememberCoroutineScope()
    val motion = LocalPolishMotion.current
    val haptic = rememberLightHaptic()
    val title = listOf(R.string.redesign_wordmark, R.string.redesign_intro_learn,
        R.string.redesign_intro_wallpaper, R.string.redesign_setup)
    val hint = listOf(R.string.redesign_intro_tagline, R.string.redesign_intro_learn_hint,
        R.string.redesign_intro_wallpaper_hint, R.string.redesign_setup_hint)
    BoxWithConstraints(Modifier.widthIn(max = 600.dp).fillMaxSize()) {
        val density = LocalDensity.current
        val keyboardVisible = WindowInsets.ime.getBottom(density) > 0
        val flexible = maxHeight >= 540.dp && density.fontScale <= 1.3f && !keyboardVisible
        Column(Modifier.fillMaxSize().imePadding()) {
            HorizontalPager(pager, modifier = Modifier.fillMaxWidth().weight(1f).clipToBounds()
                .testTag("onboarding_pager")) { page ->
                val scrollable = !flexible || page == 3
                val pageLayout = if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
                Column(
                    Modifier.fillMaxSize().clipToBounds().testTag("onboarding_page_$page")
                        .then(pageLayout).padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                ) {
                    if (page == 3) {
                        Text(stringResource(title[page]), Modifier.onboardingMotion(pager, page, false), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.headlineMedium)
                        Text(stringResource(hint[page]), Modifier.onboardingMotion(pager, page, false), textAlign = TextAlign.Center)
                        OutlinedTextField(name, updateName, singleLine = true,
                            modifier = Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.redesign_name)) })
                        Text(stringResource(R.string.active_levels))
                        LevelChips(levels, selectLevel, levels.singleOrNull(), loading = levels.isEmpty())
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.daily_notification_toggle), Modifier.weight(1f))
                            Switch(checked = reminder, onCheckedChange = { haptic(); setReminder(it) },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp))
                        }
                        if (reminder) SettingTimeButton(LocalTime.ofSecondOfDay(minute * 60L),
                            R.string.daily_notification_time, R.string.daily_notification_pick_time,
                            onChange = setTime)
                    } else {
                        val accents = pastels
                        val ink = MaterialTheme.colorScheme.onSurface
                        val art = if (flexible) Modifier.weight(1f) else Modifier.height(144.dp)
                        Box(art.fillMaxWidth().onboardingMotion(pager, page, true).testTag("onboarding_art_$page"),
                            contentAlignment = Alignment.Center) {
                            Canvas(Modifier.fillMaxSize()) {
                                val diameter = minOf(size.minDimension * .75f, 280.dp.toPx())
                                when (page) {
                                    0 -> {
                                        drawCircle(accents.mint, diameter * .45f, Offset(size.width * .84f, size.height * .16f))
                                        repeat(6) { petal ->
                                            rotate(petal * 60f, center) {
                                                drawCircle(accents.pink, diameter * .34f, center - Offset(0f, diameter * .27f))
                                            }
                                        }
                                    }
                                    1 -> {
                                        val origin = center - Offset(diameter * .50f, diameter * .50f)
                                        rotate(-16f) {
                                            drawRoundRect(ink, origin - Offset(diameter * .12f, 0f),
                                                Size(diameter, diameter), CornerRadius(diameter * .12f),
                                                style = Stroke(2.dp.toPx()))
                                            drawRoundRect(accents.sky, origin, Size(diameter, diameter),
                                                CornerRadius(diameter * .12f))
                                        }
                                    }
                                    else -> {
                                        drawCircle(accents.pink, diameter * .68f)
                                        val origin = center - Offset(diameter * .34f, diameter * .66f)
                                        drawRoundRect(accents.sky, origin, Size(diameter * .68f, diameter * 1.32f),
                                            CornerRadius(diameter * .13f))
                                        drawRoundRect(ink, origin, Size(diameter * .68f, diameter * 1.32f),
                                            CornerRadius(diameter * .13f), style = Stroke(2.dp.toPx()))
                                        drawPath(Path().apply {
                                            moveTo(center.x - diameter * .30f, center.y + diameter * .53f)
                                            lineTo(center.x, center.y + diameter * .28f)
                                            lineTo(center.x + diameter * .30f, center.y + diameter * .53f)
                                            close()
                                        }, accents.mint)
                                    }
                                }
                            }
                            val artGlyph = if (flexible) kanjiTypography(true) else kanjiTypography(false)
                            Text(glyph, style = artGlyph)
                        }
                        Text(stringResource(title[page]), Modifier.onboardingMotion(pager, page, false), style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
                        Text(stringResource(hint[page]), Modifier.onboardingMotion(pager, page, false), textAlign = TextAlign.Center)
                    }
                }
            }
            val page = pager.settledPage
            if (!keyboardVisible) Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                    repeat(4) { index ->
                        val width by animateDpAsState(if (page == index) 20.dp else 8.dp,
                            tween(motionMillis(Motion.Base, motion), easing = Motion.Emphasized), label = "onboarding indicator")
                        Box(Modifier.width(width).height(8.dp).background(
                            MaterialTheme.colorScheme.onSurface.copy(alpha = if (page == index) 1f else .24f), CircleShape))
                    }
                }
                val label = when (page) {
                    0 -> R.string.redesign_start
                    3 -> R.string.redesign_finish_setup
                    else -> R.string.redesign_next
                }
                PrimaryButton(stringResource(label), enabled = !pager.isScrollInProgress) {
                    when {
                        page < 3 -> scope.launch {
                            if (motion) pager.animateScrollToPage(page + 1) else pager.scrollToPage(page + 1)
                        }
                        else -> finish()
                    }
                }
                val skipSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                TextButton(onClick = skip, interactionSource = skipSource,
                    modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp).pressScale(skipSource)) {
                    Text(stringResource(R.string.redesign_skip))
                }
            }
        }
    }
}

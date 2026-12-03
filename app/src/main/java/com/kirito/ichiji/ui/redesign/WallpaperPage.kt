package com.kirito.ichiji.ui.redesign

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.data.IchijiPreferences
import com.kirito.ichiji.data.WallpaperStyle
import com.kirito.ichiji.data.wallpaper.usesLightInk
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.WallpaperButtonState
import com.kirito.ichiji.domain.WallpaperSelection
import com.kirito.ichiji.domain.wallpaperButtonState
import com.kirito.ichiji.ui.home.DailyKanjiViewModel
import com.kirito.ichiji.ui.home.WallpaperControls
import com.kirito.ichiji.ui.motion.*
import com.kirito.ichiji.ui.settings.SettingsViewModel
import com.kirito.ichiji.ui.settings.label
import com.kirito.ichiji.ui.settings.formattedLocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.abs
import kotlinx.coroutines.delay

@Composable
internal fun WallpaperPage(daily: DailyKanjiViewModel, settings: SettingsViewModel, prefs: IchijiPreferences) {
    val state by daily.state.collectAsStateWithLifecycle()
    val kanji = state.selection?.kanji
    val busy by daily.wallpaperBusy.collectAsStateWithLifecycle()
    val applied by daily.appliedWallpaper.collectAsStateWithLifecycle()
    val applying by daily.wallpaperApplying.collectAsStateWithLifecycle()
    val motion = LocalPolishMotion.current
    val styles = WallpaperStyle.entries
    val pager = rememberPagerState(initialPage = styles.size + prefs.wallpaperStyle.ordinal) { styles.size * 3 }
    var requestedPage by remember { mutableStateOf<Int?>(null) }
    val selectedPage = requestedPage ?: pager.currentPage
    val selectedIndex = selectedPage % styles.size
    val selectedStyle = styles[selectedIndex]
    val selection = state.selection?.let { day ->
        kanji?.let { WallpaperSelection(selectedStyle.name, it.literal, day.date) }
    }
    val buttonState = wallpaperButtonState(selection, applied, applying)
    val configuration = LocalConfiguration.current
    val (wallpaperWidth, wallpaperHeight) = remember(daily, configuration) { daily.wallpaperDimensions() }
    val aspect = wallpaperWidth.toFloat() / wallpaperHeight
    val now by produceState(ZonedDateTime.now()) {
        while (true) {
            value = ZonedDateTime.now()
            delay(1_000)
        }
    }
    LaunchedEffect(requestedPage, motion) {
        val page = requestedPage ?: return@LaunchedEffect
        if (motion) pager.animateScrollToPage(page, animationSpec = tween(Motion.Base, easing = Motion.Emphasized))
        else pager.scrollToPage(page)
        requestedPage = null
    }
    LaunchedEffect(pager.settledPage) {
        val style = styles[pager.settledPage % styles.size]
        if (style != prefs.wallpaperStyle) settings.setWallpaperStyle(style)
        if (pager.settledPage !in styles.size until styles.size * 2 && requestedPage == null) {
            pager.scrollToPage(styles.size + style.ordinal)
        }
    }
    fun step(delta: Int) {
        requestedPage = (selectedPage + delta).coerceIn(0, pager.pageCount - 1)
    }
    fun select(index: Int) {
        val direct = index - selectedIndex
        val wrapped = if (direct > 0) direct - styles.size else direct + styles.size
        step(if (abs(wrapped) < abs(direct)) wrapped else direct)
    }

    Page {
        Heading(stringResource(R.string.redesign_lockscreen))
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val phoneWidth = minOf(210.dp, maxWidth * .62f, 420.dp * aspect)
            HorizontalPager(
                state = pager,
                contentPadding = PaddingValues(horizontal = (maxWidth - phoneWidth) / 2),
                pageSpacing = 12.dp,
                beyondViewportPageCount = 1,
                userScrollEnabled = requestedPage == null
            ) { page ->
                val style = styles[page % styles.size]
                val preview = renderedPreview(daily, kanji, style, 360, aspect)
                val fullPreview = if (page == pager.settledPage)
                    renderedPreview(daily, kanji, style, wallpaperWidth, aspect) else null
                Box(Modifier.fillMaxWidth().aspectRatio(aspect).graphicsLayer {
                    val distance = abs(pager.currentPage - page + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                    val scale = if (motion) 1f - distance * .13f else 1f
                    scaleX = scale
                    scaleY = scale
                    alpha = if (motion) 1f - distance * .48f else 1f
                }) {
                    PhonePreview(fullPreview ?: preview, style, now, page == selectedPage)
                }
            }
            Box(Modifier.align(Alignment.CenterStart)) {
                SymbolButton(R.string.redesign_previous_style, "‹") {
                    step(-1)
                }
            }
            Box(Modifier.align(Alignment.CenterEnd)) {
                SymbolButton(R.string.redesign_next_style, "›") {
                    step(1)
                }
            }
        }
        WallpaperThumbnails(daily, kanji, selectedIndex, aspect, ::select)
        WallpaperApplyButton(buttonState, enabled = !busy && kanji != null, motion = motion) {
            daily.applyWallpaper(kanji, selectedStyle, selection?.date)
        }
        WallpaperControls(daily, prefs.wallpaperStyle)
    }
}

@Composable
private fun PhonePreview(bitmap: Bitmap?, style: WallpaperStyle, now: ZonedDateTime, selected: Boolean) {
    val shape = RoundedCornerShape(24.dp)
    Box(Modifier.fillMaxSize().clip(shape).background(MaterialTheme.colorScheme.surfaceVariant)
        .border(2.dp, MaterialTheme.colorScheme.onSurface, shape)) {
        if (bitmap != null) Image(
            bitmap.asImageBitmap(), if (selected) stringResource(R.string.redesign_preview) else null,
            Modifier.matchParentSize(), contentScale = ContentScale.FillBounds
        )
        val clockInk = if (style.usesLightInk()) Color.White else Color.Black
        val clockSemantics = if (selected) Modifier else Modifier.clearAndSetSemantics {}
        Column(clockSemantics.fillMaxWidth().fillMaxHeight(.30f).padding(top = 10.dp, start = 6.dp, end = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val date = now.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
            Text(formattedLocalTime(now.toLocalTime()), style = MaterialTheme.typography.titleLarge,
                color = clockInk, textAlign = TextAlign.Center, maxLines = 1)
            Text(date, style = MaterialTheme.typography.bodySmall, color = clockInk, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun WallpaperThumbnails(
    daily: DailyKanjiViewModel, kanji: Kanji?, selected: Int, aspect: Float, select: (Int) -> Unit
) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selected)
    val motion = LocalPolishMotion.current
    val haptic = rememberLightHaptic()
    val cardWidth = 94.dp
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        LaunchedEffect(selected, motion) {
            if (motion) state.animateScrollToItem(selected) else state.scrollToItem(selected)
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            state = state,
            contentPadding = PaddingValues(horizontal = ((maxWidth - cardWidth) / 2).coerceAtLeast(0.dp)),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(WallpaperStyle.entries, key = { it.name }) { style ->
                val active = style.ordinal == selected
                val ring by animateColorAsState(
                    if (active) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant,
                    tween(motionMillis(Motion.Fast, motion)), label = "thumbnail selection"
                )
                val bitmap = renderedPreview(daily, kanji, style, 108, aspect)
                val shape = RoundedCornerShape(16.dp)
                Column(
                    Modifier.width(cardWidth).heightIn(min = 48.dp).clip(shape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(2.dp, ring, shape)
                        .selectable(selected = active, role = Role.RadioButton) { haptic(); select(style.ordinal) }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (bitmap != null) Image(bitmap.asImageBitmap(), null,
                        Modifier.height(54.dp).aspectRatio(aspect).clip(RoundedCornerShape(5.dp)))
                    else Spacer(Modifier.height(54.dp))
                    Text(stringResource(style.label()), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun renderedPreview(
    daily: DailyKanjiViewModel, kanji: Kanji?, style: WallpaperStyle, width: Int, aspect: Float
): Bitmap? = key(kanji, style, width, aspect) {
    val bitmap by produceState<Bitmap?>(null) {
        if (kanji != null) value = daily.preview(kanji, style, width, aspect)
    }
    bitmap
}

@Composable
internal fun WallpaperApplyButton(
    state: WallpaperButtonState, enabled: Boolean, motion: Boolean, apply: () -> Unit
) {
    Crossfade(state, animationSpec = tween(motionMillis(Motion.Fast, motion)), label = "wallpaper apply") { shown ->
        Button(
            onClick = apply,
            enabled = enabled && state == WallpaperButtonState.APPLY && shown == state,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { liveRegion = LiveRegionMode.Polite },
            colors = ButtonDefaults.buttonColors(
                disabledContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                disabledContentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        ) {
            if (shown == WallpaperButtonState.APPLYING) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text(stringResource(when (shown) {
                WallpaperButtonState.APPLY -> R.string.redesign_apply
                WallpaperButtonState.APPLYING -> R.string.pass3_applying
                WallpaperButtonState.APPLIED -> R.string.pass3_applied
            }))
        }
    }
}

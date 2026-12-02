package com.kirito.ichiji.ui.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.kirito.ichiji.MainActivity
import com.kirito.ichiji.R
import com.kirito.ichiji.data.reminders.dailySurfaces
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.displayMeanings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

internal class SmallKanjiWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = SmallKanjiWidget()
}

internal class MediumKanjiWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = MediumKanjiWidget()
}

internal class WideKanjiWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WideKanjiWidget()
}

internal class SmallKanjiWidget : DailyKanjiWidget()
internal class MediumKanjiWidget : DailyKanjiWidget()
internal class WideKanjiWidget : DailyKanjiWidget()

internal abstract class DailyKanjiWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override val stateDefinition = null

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        context.dailySurfaces().widgetWork().cancelIfNoWidgets()
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entry = context.dailySurfaces()
        val kanji = entry.dailyKanji().observe(entry.calendar().dailyKanjiDates)
            .map { it.kanji }
            .catch { failure ->
                Log.w("DailyKanjiWidget", "Could not load the daily kanji", failure)
                emit(null)
            }
        val initial = kanji.first()
        try {
            entry.widgetWork().ensureScheduled()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Log.w("DailyKanjiWidget", "Could not schedule the daily widget refresh", failure)
        }
        provideContent {
            val current by kanji.collectAsState(initial)
            WidgetContent(current)
        }
    }
}

private val ink = ColorProvider(day = Color(0xFF182A45), night = Color(0xFFF0F4FF))

@Composable
private fun WidgetContent(kanji: Kanji?) {
    val context = LocalContext.current
    val size = LocalSize.current
    val horizontal = size.width >= 180.dp || size.height < 108.dp
    val wide = size.width >= 250.dp
    val meaning = kanji?.displayMeanings()?.take(if (wide) 3 else 1)
        ?.joinToString(context.getString(R.string.catalog_list_separator)).orEmpty()
        .ifEmpty { context.getString(R.string.meaning_unavailable) }
    val level = kanji?.let { context.getString(R.string.jlpt_level, it.level.number) }.orEmpty()
    val modifier = GlanceModifier.fillMaxSize()
        .background(ImageProvider(R.drawable.widget_glass))
        .padding(if (wide) 14.dp else 8.dp)
    Box(
        modifier = if (kanji == null) modifier else modifier
            .clickable(actionStartActivity(MainActivity.kanjiDetailIntent(context, kanji.literal)))
            .semantics {
                contentDescription = context.getString(R.string.widget_accessibility, kanji.literal, meaning, level)
            },
        contentAlignment = Alignment.Center
    ) {
        if (kanji == null) {
            Text(context.getString(R.string.widget_unavailable), style = TextStyle(color = ink))
        } else if (horizontal) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glyph(kanji.literal, if (wide && size.height >= 94.dp) 54 else 36)
                Spacer(GlanceModifier.width(if (wide) 14.dp else 8.dp))
                WidgetFacts(meaning, level, wide = wide, centered = false)
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Glyph(kanji.literal, 38)
                WidgetFacts(meaning, level, wide = false, centered = true)
            }
        }
    }
}

@Composable
private fun Glyph(literal: String, size: Int) {
    Text(literal, maxLines = 1, style = TextStyle(color = ink, fontSize = size.sp))
}

@Composable
private fun WidgetFacts(meaning: String, level: String, wide: Boolean, centered: Boolean) {
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start
    Column(horizontalAlignment = alignment) {
        Text(meaning, maxLines = if (wide && LocalSize.current.height >= 94.dp) 2 else 1,
            style = TextStyle(color = ink, fontSize = if (wide) 16.sp else 14.sp, textAlign = textAlign))
        Text(level, maxLines = 1,
            style = TextStyle(color = ink, fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = textAlign))
    }
}

private val widgetReceivers = listOf(
    SmallKanjiWidgetReceiver::class.java,
    MediumKanjiWidgetReceiver::class.java,
    WideKanjiWidgetReceiver::class.java
)

internal fun Context.ichijiWidgetIds(): List<Int> {
    val manager = AppWidgetManager.getInstance(this)
    return widgetReceivers.flatMap { manager.getAppWidgetIds(ComponentName(this, it)).asIterable() }
}

internal suspend fun refreshKanjiWidgets(context: Context) {
    SmallKanjiWidget().updateAll(context)
    MediumKanjiWidget().updateAll(context)
    WideKanjiWidget().updateAll(context)
}

internal fun lockScreenGuide(context: Context): Int {
    val manager = AppWidgetManager.getInstance(context)
    val placedOnKeyguard = context.ichijiWidgetIds().any { id ->
        val category = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY)
        category and AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD != 0
    }
    return when {
        placedOnKeyguard -> R.string.widget_lock_confirmed
        Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM -> R.string.widget_lock_older
        else -> R.string.widget_lock_unverified
    }
}

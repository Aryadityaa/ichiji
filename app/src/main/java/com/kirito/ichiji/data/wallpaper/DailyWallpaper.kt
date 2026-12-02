package com.kirito.ichiji.data.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.kirito.ichiji.data.AppSettings
import com.kirito.ichiji.data.WallpaperStyle
import com.kirito.ichiji.data.ichijiSettings
import com.kirito.ichiji.domain.DailyKanji
import com.kirito.ichiji.domain.WallpaperResult
import com.kirito.ichiji.domain.wallpaperApplicationKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
internal class DailyWallpaper @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dailyKanji: DailyKanji,
    private val renderer: WallpaperRenderer,
    private val appSettings: AppSettings
) {
    private val manager = WallpaperManager.getInstance(context)
    private val settings = context.ichijiSettings
    private var lastApplication: String? = null
    val automaticResult = settings.data.map { preferences ->
        preferences[LastAutomaticResult]?.let(WallpaperResult::valueOf)
    }

    fun unavailable(): WallpaperResult? = try {
        when {
            !manager.isWallpaperSupported -> WallpaperResult.UNSUPPORTED
            !manager.isSetWallpaperAllowed -> WallpaperResult.BLOCKED
            else -> null
        }
    } catch (_: SecurityException) {
        WallpaperResult.BLOCKED
    }

    suspend fun apply(date: LocalDate, automatic: Boolean): WallpaperResult = withContext(Dispatchers.IO) {
        try {
            applySelected(date, automatic)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: SecurityException) {
            WallpaperResult.BLOCKED
        } catch (failure: IOException) {
            Log.w("DailyWallpaper", "Wallpaper I/O failed", failure)
            WallpaperResult.RETRYABLE_FAILURE
        } catch (failure: SQLiteException) {
            Log.w("DailyWallpaper", "Daily kanji query failed", failure)
            WallpaperResult.RETRYABLE_FAILURE
        } catch (failure: RuntimeException) {
            Log.w("DailyWallpaper", "Wallpaper application failed", failure)
            WallpaperResult.FAILED
        }
    }

    suspend fun recordAutomaticResult(result: WallpaperResult?) {
        settings.edit {
            if (result == null) it.remove(LastAutomaticResult)
            else it[LastAutomaticResult] = result.name
        }
    }

    private suspend fun applySelected(date: LocalDate, automatic: Boolean): WallpaperResult {
        unavailable()?.let { return it }
        val kanji = dailyKanji.observe(flowOf(date)).first().kanji ?: return WallpaperResult.NO_KANJI
        val style = appSettings.preferences.first().wallpaperStyle
        val baseKey = wallpaperApplicationKey(date, kanji.literal)
        val key = if (style == WallpaperStyle.INDIGO) baseKey else "$baseKey/${style.name}"
        if (automatic && (lastApplication == key || settings.data.first()[LastApplication] == key)) {
            return WallpaperResult.ALREADY_APPLIED
        }

        val bitmap = renderer.render(kanji, style)
        val wallpaperId = try {
            currentCoroutineContext().ensureActive()
            manager.setBitmap(bitmap, null, false, WallpaperManager.FLAG_LOCK)
        } finally {
            bitmap.recycle()
        }
        if (wallpaperId <= 0) return WallpaperResult.RETRYABLE_FAILURE
        lastApplication = key
        try {
            settings.edit {
                it[LastApplication] = key
                if (!automatic) it.remove(LastAutomaticResult)
            }
        } catch (failure: IOException) {
            Log.w("DailyWallpaper", "Applied wallpaper could not be recorded", failure)
        }
        return WallpaperResult.APPLIED
    }

    private companion object {
        val LastApplication = stringPreferencesKey("last_wallpaper_application")
        val LastAutomaticResult = stringPreferencesKey("last_automatic_wallpaper_result")
    }
}

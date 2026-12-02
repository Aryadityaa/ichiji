package com.kirito.ichiji

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.data.ThemeMode
import com.kirito.ichiji.ui.home.CatalogViewModel
import com.kirito.ichiji.ui.home.DailyKanjiViewModel
import com.kirito.ichiji.ui.home.IchijiScreen
import com.kirito.ichiji.ui.learning.StudyViewModel
import com.kirito.ichiji.ui.settings.SettingsViewModel
import com.kirito.ichiji.ui.theme.IchijiTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val catalogViewModel: CatalogViewModel by viewModels()
    private val dailyViewModel: DailyKanjiViewModel by viewModels()
    private val studyViewModel: StudyViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()
    private val detailRequests = Channel<String>(Channel.CONFLATED)
    private val requestedDetails = detailRequests.receiveAsFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) openRequestedDetail(intent)
        setContent {
            val preferences by settingsViewModel.preferences.collectAsStateWithLifecycle()
            val dark = when (preferences?.theme) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                else -> isSystemInDarkTheme()
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            IchijiTheme(darkTheme = dark) {
                IchijiScreen(dailyViewModel, catalogViewModel, studyViewModel, settingsViewModel, requestedDetails)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRequestedDetail(intent)
    }

    private fun openRequestedDetail(intent: Intent) {
        val uri = intent.data ?: return
        if (intent.action != Intent.ACTION_VIEW || uri.scheme != DetailScheme || uri.host != DetailHost) return
        val literal = uri.pathSegments.singleOrNull() ?: return
        if (literal.codePointCount(0, literal.length) == 1 &&
            Character.UnicodeScript.of(literal.codePointAt(0)) == Character.UnicodeScript.HAN) {
            detailRequests.trySend(literal)
        }
    }

    internal companion object {
        private const val DetailScheme = "ichiji"
        private const val DetailHost = "kanji"

        fun kanjiDetailIntent(context: Context, literal: String): Intent =
            Intent(Intent.ACTION_VIEW, Uri.Builder().scheme(DetailScheme).authority(DetailHost)
                .appendPath(literal).build(), context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}

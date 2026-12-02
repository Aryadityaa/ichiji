package com.kirito.ichiji

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.kirito.ichiji.ui.home.CatalogViewModel
import com.kirito.ichiji.ui.home.DailyKanjiViewModel
import com.kirito.ichiji.ui.home.IchijiScreen
import com.kirito.ichiji.ui.theme.IchijiTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val catalogViewModel: CatalogViewModel by viewModels()
    private val dailyViewModel: DailyKanjiViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IchijiTheme {
                IchijiScreen(dailyViewModel, catalogViewModel)
            }
        }
    }
}

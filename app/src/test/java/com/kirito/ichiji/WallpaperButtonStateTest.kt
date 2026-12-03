package com.kirito.ichiji

import com.kirito.ichiji.domain.*
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperButtonStateTest {
    private val selected = WallpaperSelection("INK", "何", LocalDate.of(2026, 12, 3))
    private val applied = AppliedWallpaper(selected, null)

    @Test fun appliedRequiresAnExactMatch() {
        assertEquals(WallpaperButtonState.APPLIED, wallpaperButtonState(selected, applied, false))
        listOf(
            null,
            selected.copy(styleId = "PAPER"),
            selected.copy(kanjiId = "一"),
            selected.copy(date = selected.date.plusDays(1))
        ).forEach {
            assertEquals(WallpaperButtonState.APPLY, wallpaperButtonState(it, applied, false))
        }
        assertEquals(WallpaperButtonState.APPLY, wallpaperButtonState(selected, null, false))
    }

    @Test fun applyingTakesPrecedenceOverAMatch() {
        assertEquals(WallpaperButtonState.APPLYING, wallpaperButtonState(selected, applied, true))
    }
}

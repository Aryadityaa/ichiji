package com.kirito.ichiji

import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kirito.ichiji.data.KanjiDatabase
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CatalogTimingTest {
    @Test
    fun measureSeedAndWarmCatalogQueries() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "catalog-timing-${UUID.randomUUID()}.db"
        val database = KanjiDatabase.open(context, name)
        val dao = database.kanjiDao()
        val levels = (1..5).toList()
        try {
            val start = SystemClock.elapsedRealtimeNanos()
            assertEquals(2_211, dao.observeLevels(levels).first().size)
            val seedMs = (SystemClock.elapsedRealtimeNanos() - start) / 1_000_000.0
            Log.i(TAG, "Fresh database and first full query: $seedMs ms")
            measure("Full catalog") { assertEquals(2_211, dao.observeLevels(levels).first().size) }
            measure("Daily pool") { assertEquals(2_211, dao.observeDailyPool(levels).first().size) }
            measure("N1 browse") { assertEquals(1_232, dao.observeLevel(1).first().size) }
            measure("Literal and stroke lookup") {
                assertNotNull(dao.observeKanji("一").first())
                assertNotNull(dao.strokePaths("一"))
            }
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }

    private suspend fun measure(name: String, query: suspend () -> Unit) {
        repeat(3) { query() }
        val samples = List(30) {
            val start = SystemClock.elapsedRealtimeNanos()
            query()
            (SystemClock.elapsedRealtimeNanos() - start) / 1_000_000.0
        }.sorted()
        Log.i(TAG, "$name: median=${(samples[14] + samples[15]) / 2} ms, p95=${samples[28]} ms")
    }

    private companion object {
        const val TAG = "IchijiCatalogTiming"
    }
}

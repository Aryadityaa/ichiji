package com.kirito.ichiji

import android.os.StrictMode
import android.os.strictmode.Violation
import android.util.Log
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.filters.SdkSuppress
import com.kirito.ichiji.ui.home.DailyKanjiViewModel
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 28)
class MainThreadIoTest {
    @Test
    fun homeDoesNotRunAppDiskOrDatabaseOperationsOnMainThread() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        kotlinx.coroutines.runBlocking {
            com.kirito.ichiji.data.AppSettings(instrumentation.targetContext).finishOnboarding()
        }
        val violations = ConcurrentLinkedQueue<Violation>()
        lateinit var originalPolicy: StrictMode.ThreadPolicy
        instrumentation.runOnMainSync {
            originalPolicy = StrictMode.getThreadPolicy()
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder().detectDiskReads().detectDiskWrites()
                    .penaltyListener({ it.run() }) { violations.add(it) }.build()
            )
        }

        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                lateinit var model: DailyKanjiViewModel
                scenario.onActivity { model = ViewModelProvider(it)[DailyKanjiViewModel::class.java] }
                runBlocking { withTimeout(15_000) { model.state.first { it.selection != null } } }
                instrumentation.waitForIdleSync()
            }
        } finally {
            instrumentation.runOnMainSync { StrictMode.setThreadPolicy(originalPolicy) }
        }
        violations.forEach { Log.w("IchijiMainThreadIo", "Main thread disk access", it) }
        val directAppOperations = violations.filter { violation ->
            violation.stackTrace.any {
                it.className.startsWith("com.kirito.ichiji.data.") ||
                    it.className.startsWith("android.database.sqlite.")
            }
        }
        assertTrue(directAppOperations.joinToString("\n") { it.stackTraceToString() }, directAppOperations.isEmpty())
    }
}

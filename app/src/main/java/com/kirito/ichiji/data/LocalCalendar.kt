package com.kirito.ichiji.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.kirito.ichiji.domain.dailyKanjiDate
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

internal class LocalCalendar @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settings: AppSettings = AppSettings(context)
) {
    private val localTimes = callbackFlow {
        fun sendTime() {
            trySend(ZonedDateTime.now())
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = sendTime()
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        sendTime()
        awaitClose { context.unregisterReceiver(receiver) }
    }

    private val changeTimes = settings.preferences.map { it.changeTime }.distinctUntilChanged()
    val dates = localTimes.map { it.toLocalDate() }.distinctUntilChanged()
    val dailyKanjiDates = combine(localTimes, changeTimes, ::dailyKanjiDate).distinctUntilChanged()

    suspend fun changeTime() = changeTimes.first()
}

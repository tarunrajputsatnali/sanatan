package org.sanatan.app.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.SanatanApp
import java.util.concurrent.TimeUnit
import kotlin.time.Clock

/**
 * Works out about two years of festivals, month grids and Hindu month spans for the chosen city
 * in the background and stores them, so Calendar, Festivals and the year view open without waiting.
 * Runs after install, when the city changes, and weekly.
 */
class PrecomputeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as SanatanApp
        val s = app.settings.current()
        val repo = app.panchang
        repo.pruneOldVersions()
        val today = Clock.System.now().toLocalDateTime(TimeZone.of(s.place.timeZone)).date
        for (y in listOf(today.year, today.year + 1)) repo.observances(s.place, y)
        var m = kotlinx.datetime.LocalDate(today.year, today.month.number, 1)
        repeat(24) { repo.monthTithis(s.place, m.year, m.month.number); m = m.plus(DatePeriod(months = 1)) }
        for (y in listOf(today.year, today.year + 1)) repo.hinduSpans(s.place, y, s.monthSystem)
        // Festivals are now cached: the widget can show today's.
        runCatching { org.sanatan.app.widget.TodayWidget.updateAll(applicationContext) }
        return Result.success()
    }

    companion object {
        /** Starts a run now ([replace] when the city changed) and keeps the weekly run scheduled. */
        fun schedule(context: Context, replace: Boolean) {
            val wm = WorkManager.getInstance(context)
            wm.enqueueUniqueWork(
                "precompute", if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<PrecomputeWorker>().setInitialDelay(3, TimeUnit.SECONDS).build(),
            )
            wm.enqueueUniquePeriodicWork(
                "precompute-weekly", ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<PrecomputeWorker>(7, TimeUnit.DAYS).build(),
            )
        }
    }
}

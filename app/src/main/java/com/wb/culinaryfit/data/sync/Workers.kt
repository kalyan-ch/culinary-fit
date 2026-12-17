package com.wb.culinaryfit.data.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.wb.culinaryfit.MainActivity
import com.wb.culinaryfit.data.api.CulinaryApi
import com.wb.culinaryfit.data.local.SettingsStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.HttpException
import java.io.IOException
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Workers reach Hilt singletons through this rather than a custom WorkerFactory. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WorkerDeps {
    fun healthSync(): HealthSync
    fun api(): CulinaryApi
    fun settings(): SettingsStore
    fun scheduler(): WorkScheduler
}

private fun Context.deps() = EntryPointAccessors.fromApplication(applicationContext, WorkerDeps::class.java)

/** Retries when the server is unreachable; gives up when signed out or reads aren't allowed in the background. */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        applicationContext.deps().healthSync().run()
        Result.success()
    } catch (e: IOException) {
        Result.retry()
    } catch (e: HttpException) {
        if (e.code() >= 500) Result.retry() else Result.failure()
    } catch (e: SecurityException) {
        Result.failure() // background reads not granted; the Today screen still syncs while open
    }
}

/** Nudges once in the evening if no dinner is logged, then books the next evening. */
class DinnerReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val deps = applicationContext.deps()
        val loggedDinner = runCatching {
            deps.api().foodLog(LocalDate.now().toString()).any { it.mealType == "dinner" }
        }.getOrDefault(true) // offline or signed out: stay quiet rather than guess
        if (!loggedDinner) notify(applicationContext)
        deps.scheduler().scheduleReminder(deps.settings().reminderTime())
        return Result.success()
    }

    private fun notify(context: Context) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        NotificationManagerCompat.from(context).notify(1, NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle("Log your dinner")
            .setContentText("Nothing logged for dinner yet today.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build())
    }

    companion object {
        const val CHANNEL = "reminders"

        fun createChannel(context: Context) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_DEFAULT))
        }
    }
}

@Singleton
class WorkScheduler @Inject constructor(@ApplicationContext private val context: Context) {

    private val work get() = WorkManager.getInstance(context)

    /** Every few hours while online; KEEP so app launches don't reset the timer. */
    fun scheduleSync() {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(3, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        work.enqueueUniquePeriodicWork("health-sync", ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** The next [time] that's still ahead; REPLACE so a new time takes over at once. */
    fun scheduleReminder(time: LocalTime) {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(time)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val request = OneTimeWorkRequestBuilder<DinnerReminderWorker>()
            .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
            .build()
        work.enqueueUniqueWork("dinner-reminder", ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelAll() = work.cancelAllWork()
}

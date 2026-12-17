package com.wb.culinaryfit

import android.app.Application
import com.wb.culinaryfit.data.sync.DinnerReminderWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class CulinaryFitApp : Application() {
    override fun onCreate() {
        super.onCreate()
        DinnerReminderWorker.createChannel(this)
    }
}

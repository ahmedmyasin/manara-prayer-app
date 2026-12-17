package com.manara.prayer

import android.app.Application
import com.manara.prayer.notify.Notifications

class ManaraApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this, Prefs(this))
    }
}

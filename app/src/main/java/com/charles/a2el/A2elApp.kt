package com.charles.a2el

import android.app.Application

class A2elApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        IslandNotifier.ensureChannel(this)
        TimerEngine.reconcile(this)
    }
}

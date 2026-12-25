package com.widgetcraft.app

import android.app.Application
import com.widgetcraft.app.workers.WidgetRefreshWorker

class WidgetCraftApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        WidgetRefreshWorker.schedule(this)
    }
}

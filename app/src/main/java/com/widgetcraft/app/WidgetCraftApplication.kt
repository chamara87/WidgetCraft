package com.widgetcraft.app

import android.app.Application
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.UserManager
import android.provider.CalendarContract
import com.widgetcraft.app.data.DeviceInfoProvider
import com.widgetcraft.app.widgets.common.WidgetUpdater
import com.widgetcraft.app.workers.WidgetRefreshWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WidgetCraftApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var calendarObserverRegistered = false

    override fun onCreate() {
        super.onCreate()
        val userManager = getSystemService(Context.USER_SERVICE) as? UserManager
        if (userManager == null || userManager.isUserUnlocked) {
            WidgetRefreshWorker.schedule(this)
            registerCalendarObserverIfPermitted()
        }
    }

    fun registerCalendarObserverIfPermitted() {
        if (calendarObserverRegistered || !DeviceInfoProvider.hasCalendarPermission(this)) return
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                super.onChange(selfChange)
                appScope.launch {
                    WidgetUpdater.updateAllWidgets(this@WidgetCraftApplication)
                }
            }
        }
        runCatching {
            contentResolver.registerContentObserver(
                CalendarContract.Events.CONTENT_URI,
                true,
                observer
            )
            contentResolver.registerContentObserver(
                CalendarContract.Instances.CONTENT_URI,
                true,
                observer
            )
            calendarObserverRegistered = true
        }
    }
}

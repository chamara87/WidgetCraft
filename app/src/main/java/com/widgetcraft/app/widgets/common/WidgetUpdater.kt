package com.widgetcraft.app.widgets.common

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.widgetcraft.app.widgets.clock.ClockScheduleWidget
import com.widgetcraft.app.widgets.productivity.ProductivityWidget
import com.widgetcraft.app.widgets.stats.DeviceStatsWidget

object WidgetUpdater {
    suspend fun updateAllWidgets(context: Context) {
        runCatching { ClockScheduleWidget.forceRefreshAll(context) }
        runCatching { DeviceStatsWidget.forceRefreshAll(context) }
        runCatching { ProductivityWidget.forceRefreshAll(context) }
    }
}

package com.widgetcraft.app.ui

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.widgetcraft.app.data.DeviceInfoProvider
import com.widgetcraft.app.data.DeviceStatsSnapshot
import com.widgetcraft.app.data.WidgetPreferencesRepository
import com.widgetcraft.app.model.ProductivitySmallMode
import com.widgetcraft.app.model.ScheduleEvent
import com.widgetcraft.app.model.ThemePreset
import com.widgetcraft.app.model.WidgetCraftState
import com.widgetcraft.app.model.WidgetStyleConfig
import com.widgetcraft.app.model.WidgetType
import com.widgetcraft.app.widgets.clock.ClockScheduleWidgetReceiver
import com.widgetcraft.app.widgets.common.WidgetUpdater
import com.widgetcraft.app.widgets.productivity.ProductivityWidgetReceiver
import com.widgetcraft.app.widgets.stats.DeviceStatsWidgetReceiver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WidgetCraftViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = WidgetPreferencesRepository(application)

    val state: StateFlow<WidgetCraftState> = repo.stateFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WidgetCraftState()
    )

    private val _deviceStats = MutableStateFlow(DeviceInfoProvider.readDeviceStats(application))
    val deviceStats: StateFlow<DeviceStatsSnapshot> = _deviceStats.asStateFlow()

    private val _hasCalendarPermission = MutableStateFlow(
        DeviceInfoProvider.hasCalendarPermission(application)
    )
    val hasCalendarPermission: StateFlow<Boolean> = _hasCalendarPermission.asStateFlow()

    fun refreshTelemetry() {
        val ctx = getApplication<Application>()
        _deviceStats.value = DeviceInfoProvider.readDeviceStats(ctx)
        _hasCalendarPermission.value = DeviceInfoProvider.hasCalendarPermission(ctx)
        viewModelScope.launch {
            WidgetUpdater.updateAllWidgets(ctx)
        }
    }

    fun onCalendarPermissionChanged() {
        refreshTelemetry()
    }

    fun getUpcomingEventsPreview(customEvents: List<ScheduleEvent>, use24h: Boolean): List<ScheduleEvent> {
        return DeviceInfoProvider.readUpcomingEvents(
            context = getApplication(),
            customEvents = customEvents,
            use24HourFormat = use24h,
            maxCount = 5
        )
    }

    fun setSyncStyleGlobally(sync: Boolean, activeWidget: WidgetType) {
        viewModelScope.launch {
            repo.setSyncStyleGlobally(sync, activeWidget)
            WidgetUpdater.updateAllWidgets(getApplication())
        }
    }

    fun applyPreset(target: WidgetType, preset: ThemePreset) {
        viewModelScope.launch {
            repo.updateStyle(target) { current ->
                preset.style.copy(
                    use24HourFormat = current.use24HourFormat,
                    fontScale = current.fontScale
                )
            }
            WidgetUpdater.updateAllWidgets(getApplication())
        }
    }

    fun updateStyle(target: WidgetType, transform: (WidgetStyleConfig) -> WidgetStyleConfig) {
        viewModelScope.launch {
            repo.updateStyle(target, transform)
            WidgetUpdater.updateAllWidgets(getApplication())
        }
    }

    fun addTodo(title: String) {
        viewModelScope.launch {
            repo.addTodo(title)
            WidgetUpdater.updateAllWidgets(getApplication())
        }
    }

    fun toggleTodo(id: String) {
        viewModelScope.launch {
            repo.toggleTodo(id)
            WidgetUpdater.updateAllWidgets(getApplication())
        }
    }

    fun deleteTodo(id: String) {
        viewModelScope.launch {
            repo.deleteTodo(id)
            WidgetUpdater.updateAllWidgets(getApplication())
        }
    }

    fun clearCompletedTodos() {
        viewModelScope.launch {
            repo.clearCompletedTodos()
            WidgetUpdater.updateAllWidgets(getApplication())
        }
    }

    fun updateQuickNote(note: String) {
        viewModelScope.launch {
            repo.updateQuickNote(note)
            WidgetUpdater.updateAllWidgets(getApplication())
        }
    }

    fun shuffleQuote() {
        viewModelScope.launch {
            repo.shuffleQuote()
            WidgetUpdater.updateAllWidgets(getApplication())
        }
    }

    fun updateCustomQuote(quote: String, author: String) {
        viewModelScope.launch {
            repo.updateCustomQuote(quote, author)
            WidgetUpdater.updateAllWidgets(getApplication())
        }
    }

    fun setProductivitySmallMode(mode: ProductivitySmallMode) {
        viewModelScope.launch {
            repo.setProductivitySmallMode(mode)
            WidgetUpdater.updateAllWidgets(getApplication())
        }
    }

    fun addScheduleEvent(title: String, timeLabel: String, location: String) {
        viewModelScope.launch {
            repo.addScheduleEvent(title, timeLabel, location)
            WidgetUpdater.updateAllWidgets(getApplication())
        }
    }

    fun deleteScheduleEvent(id: String) {
        viewModelScope.launch {
            repo.deleteScheduleEvent(id)
            WidgetUpdater.updateAllWidgets(getApplication())
        }
    }

    fun toggleFlashlightFromPreview() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val desired = !state.value.isFlashlightOn
            val result = DeviceInfoProvider.toggleFlashlight(ctx, desired)
            repo.setFlashlightState(result)
            WidgetUpdater.updateAllWidgets(ctx)
        }
    }

    /**
     * Prompts the Android launcher to pin the selected widget directly to the user's home screen.
     * Returns a user-friendly status message.
     */
    fun pinWidgetToHomeScreen(context: Context, widgetType: WidgetType): String {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        if (!appWidgetManager.isRequestPinAppWidgetSupported) {
            return "Long-press your home screen → Widgets → WidgetCraft to add it."
        }
        val receiverClass = when (widgetType) {
            WidgetType.CLOCK_SCHEDULE -> ClockScheduleWidgetReceiver::class.java
            WidgetType.DEVICE_STATS -> DeviceStatsWidgetReceiver::class.java
            WidgetType.PRODUCTIVITY -> ProductivityWidgetReceiver::class.java
        }
        val provider = ComponentName(context, receiverClass)
        val requested = runCatching {
            appWidgetManager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)

        return if (requested) {
            "Confirm the system prompt to place ${widgetType.label} on your home screen."
        } else {
            "Long-press your home screen → Widgets → WidgetCraft to add ${widgetType.label}."
        }
    }
}

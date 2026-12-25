package com.widgetcraft.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.widgetcraft.app.model.ProductivitySmallMode
import com.widgetcraft.app.model.ScheduleEvent
import com.widgetcraft.app.model.TodoItem
import com.widgetcraft.app.model.WidgetCraftState
import com.widgetcraft.app.model.WidgetStyleConfig
import com.widgetcraft.app.model.WidgetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private val Context.widgetCraftDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "widgetcraft_preferences"
)

class WidgetPreferencesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val stateKey = stringPreferencesKey("widget_craft_state_v1")

    val stateFlow: Flow<WidgetCraftState> = context.widgetCraftDataStore.data.map { prefs ->
        decodeState(prefs[stateKey])
    }

    suspend fun getState(): WidgetCraftState {
        return decodeState(context.widgetCraftDataStore.data.first()[stateKey])
    }

    private fun decodeState(raw: String?): WidgetCraftState {
        if (raw.isNullOrBlank()) return WidgetCraftState()
        return runCatching { json.decodeFromString<WidgetCraftState>(raw) }
            .getOrDefault(WidgetCraftState())
    }

    suspend fun updateState(transform: (WidgetCraftState) -> WidgetCraftState): WidgetCraftState {
        var updated = WidgetCraftState()
        context.widgetCraftDataStore.edit { prefs ->
            val current = decodeState(prefs[stateKey])
            updated = transform(current)
            prefs[stateKey] = json.encodeToString(updated)
        }
        return updated
    }

    suspend fun updateStyle(
        target: WidgetType,
        transform: (WidgetStyleConfig) -> WidgetStyleConfig
    ): WidgetCraftState = updateState { current ->
        if (current.syncStyleGlobally) {
            val next = transform(current.styleFor(target))
            current.copy(
                clockStyle = next,
                statsStyle = next,
                productivityStyle = next
            )
        } else {
            when (target) {
                WidgetType.CLOCK_SCHEDULE -> current.copy(clockStyle = transform(current.clockStyle))
                WidgetType.DEVICE_STATS -> current.copy(statsStyle = transform(current.statsStyle))
                WidgetType.PRODUCTIVITY -> current.copy(productivityStyle = transform(current.productivityStyle))
            }
        }
    }

    suspend fun setSyncStyleGlobally(sync: Boolean, activeWidget: WidgetType): WidgetCraftState =
        updateState { current ->
            if (sync) {
                val base = current.styleFor(activeWidget)
                current.copy(
                    syncStyleGlobally = true,
                    clockStyle = base,
                    statsStyle = base,
                    productivityStyle = base
                )
            } else {
                current.copy(syncStyleGlobally = false)
            }
        }

    suspend fun addTodo(title: String): WidgetCraftState {
        val clean = title.trim()
        if (clean.isEmpty()) return getState()
        val item = TodoItem(id = UUID.randomUUID().toString(), title = clean, isCompleted = false)
        return updateState { current ->
            current.copy(todos = listOf(item) + current.todos)
        }
    }

    suspend fun toggleTodo(id: String): WidgetCraftState = updateState { current ->
        current.copy(
            todos = current.todos.map { item ->
                if (item.id == id) item.copy(isCompleted = !item.isCompleted) else item
            }
        )
    }

    suspend fun deleteTodo(id: String): WidgetCraftState = updateState { current ->
        current.copy(todos = current.todos.filterNot { it.id == id })
    }

    suspend fun clearCompletedTodos(): WidgetCraftState = updateState { current ->
        current.copy(todos = current.todos.filterNot { it.isCompleted })
    }

    suspend fun updateQuickNote(note: String): WidgetCraftState = updateState { current ->
        current.copy(quickNote = note)
    }

    suspend fun shuffleQuote(): WidgetCraftState = updateState { current ->
        current.copy(
            quoteIndex = current.quoteIndex + 1,
            customQuote = ""
        )
    }

    suspend fun updateCustomQuote(quote: String, author: String): WidgetCraftState = updateState { current ->
        current.copy(
            customQuote = quote,
            customQuoteAuthor = author
        )
    }

    suspend fun setProductivitySmallMode(mode: ProductivitySmallMode): WidgetCraftState =
        updateState { current -> current.copy(productivitySmallMode = mode) }

    suspend fun addScheduleEvent(title: String, timeLabel: String, location: String): WidgetCraftState {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return getState()
        val event = ScheduleEvent(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            timeLabel = timeLabel.trim().ifBlank { "Today" },
            location = location.trim(),
            isFromSystemCalendar = false
        )
        return updateState { current ->
            current.copy(customEvents = (current.customEvents + event).sortedBy { it.timeLabel })
        }
    }

    suspend fun deleteScheduleEvent(id: String): WidgetCraftState = updateState { current ->
        current.copy(customEvents = current.customEvents.filterNot { it.id == id })
    }

    suspend fun setFlashlightState(isOn: Boolean): WidgetCraftState = updateState { current ->
        current.copy(isFlashlightOn = isOn)
    }
}

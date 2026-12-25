package com.widgetcraft.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class WidgetType(val label: String, val shortLabel: String) {
    CLOCK_SCHEDULE("Clock & Schedule", "Clock"),
    DEVICE_STATS("Device Stats & Toggles", "Stats"),
    PRODUCTIVITY("Tasks, Notes & Quote", "Tasks")
}

@Serializable
enum class WidgetFontStyle(val label: String) {
    SANS("Modern Sans"),
    SERIF("Editorial Serif"),
    MONO("Tech Mono")
}

@Serializable
enum class ProductivitySmallMode(val label: String) {
    TODOS("To-Do List"),
    NOTE("Quick Note"),
    QUOTE("Daily Quote")
}

@Serializable
data class WidgetStyleConfig(
    val presetId: String = "obsidian_glass",
    val backgroundHex: String = "#0F172A",
    val surfaceHex: String = "#1E293B",
    val accentHex: String = "#38BDF8",
    val textHex: String = "#F8FAFC",
    val secondaryTextHex: String = "#94A3B8",
    val opacity: Float = 0.86f,
    val cornerRadiusDp: Float = 22f,
    val fontStyle: WidgetFontStyle = WidgetFontStyle.SANS,
    val fontScale: Float = 1.0f,
    val showBorder: Boolean = true,
    val use24HourFormat: Boolean = false,
    val useDynamicColor: Boolean = false
)

@Serializable
data class TodoItem(
    val id: String,
    val title: String,
    val isCompleted: Boolean = false
)

@Serializable
data class ScheduleEvent(
    val id: String,
    val title: String,
    val timeLabel: String,
    val location: String = "",
    val isFromSystemCalendar: Boolean = false
)

@Serializable
data class QuoteItem(
    val text: String,
    val author: String
)

@Serializable
data class WidgetCraftState(
    val syncStyleGlobally: Boolean = true,
    val clockStyle: WidgetStyleConfig = ThemePresets.OBSIDIAN_GLASS.style,
    val statsStyle: WidgetStyleConfig = ThemePresets.OBSIDIAN_GLASS.style,
    val productivityStyle: WidgetStyleConfig = ThemePresets.OBSIDIAN_GLASS.style,
    val todos: List<TodoItem> = DefaultContent.defaultTodos,
    val quickNote: String = DefaultContent.DEFAULT_NOTE,
    val quoteIndex: Int = 0,
    val customQuote: String = "",
    val customQuoteAuthor: String = "",
    val customEvents: List<ScheduleEvent> = DefaultContent.defaultEvents,
    val productivitySmallMode: ProductivitySmallMode = ProductivitySmallMode.TODOS,
    val isFlashlightOn: Boolean = false
) {
    fun styleFor(type: WidgetType): WidgetStyleConfig = when (type) {
        WidgetType.CLOCK_SCHEDULE -> clockStyle
        WidgetType.DEVICE_STATS -> statsStyle
        WidgetType.PRODUCTIVITY -> productivityStyle
    }

    fun activeQuote(): QuoteItem {
        if (customQuote.isNotBlank()) {
            return QuoteItem(
                text = customQuote.trim(),
                author = customQuoteAuthor.trim().ifBlank { "Personal Note" }
            )
        }
        val quotes = DefaultContent.curatedQuotes
        val safeIndex = ((quoteIndex % quotes.size) + quotes.size) % quotes.size
        return quotes[safeIndex]
    }
}

data class ThemePreset(
    val id: String,
    val name: String,
    val tagline: String,
    val style: WidgetStyleConfig
)

object ThemePresets {
    val OBSIDIAN_GLASS = ThemePreset(
        id = "obsidian_glass",
        name = "Obsidian Glass",
        tagline = "Translucent slate & electric cyan",
        style = WidgetStyleConfig(
            presetId = "obsidian_glass",
            backgroundHex = "#0F172A",
            surfaceHex = "#1E293B",
            accentHex = "#38BDF8",
            textHex = "#F8FAFC",
            secondaryTextHex = "#94A3B8",
            opacity = 0.86f,
            cornerRadiusDp = 22f,
            fontStyle = WidgetFontStyle.SANS,
            showBorder = true
        )
    )

    val AURORA_NEON = ThemePreset(
        id = "aurora_neon",
        name = "Aurora Neon",
        tagline = "Deep violet & luminous pink",
        style = WidgetStyleConfig(
            presetId = "aurora_neon",
            backgroundHex = "#170B2B",
            surfaceHex = "#2A154A",
            accentHex = "#F472B6",
            textHex = "#FDF4FF",
            secondaryTextHex = "#C4B5FD",
            opacity = 0.88f,
            cornerRadiusDp = 26f,
            fontStyle = WidgetFontStyle.SANS,
            showBorder = true
        )
    )

    val PURE_AMOLED = ThemePreset(
        id = "pure_amoled",
        name = "Pure AMOLED",
        tagline = "True black & vivid emerald",
        style = WidgetStyleConfig(
            presetId = "pure_amoled",
            backgroundHex = "#000000",
            surfaceHex = "#121212",
            accentHex = "#34D399",
            textHex = "#FFFFFF",
            secondaryTextHex = "#9CA3AF",
            opacity = 0.96f,
            cornerRadiusDp = 20f,
            fontStyle = WidgetFontStyle.MONO,
            showBorder = true
        )
    )

    val NORDIC_FROST = ThemePreset(
        id = "nordic_frost",
        name = "Nordic Frost",
        tagline = "Airy frosted white & cobalt",
        style = WidgetStyleConfig(
            presetId = "nordic_frost",
            backgroundHex = "#F8FAFC",
            surfaceHex = "#E2E8F0",
            accentHex = "#2563EB",
            textHex = "#0F172A",
            secondaryTextHex = "#475569",
            opacity = 0.86f,
            cornerRadiusDp = 24f,
            fontStyle = WidgetFontStyle.SANS,
            showBorder = true
        )
    )

    val WARM_TERRACOTTA = ThemePreset(
        id = "warm_terracotta",
        name = "Warm Espresso",
        tagline = "Editorial dark sand & amber",
        style = WidgetStyleConfig(
            presetId = "warm_terracotta",
            backgroundHex = "#1C1412",
            surfaceHex = "#2E211D",
            accentHex = "#F59E0B",
            textHex = "#FEF3C7",
            secondaryTextHex = "#D6B7A4",
            opacity = 0.90f,
            cornerRadiusDp = 18f,
            fontStyle = WidgetFontStyle.SERIF,
            showBorder = true
        )
    )

    val MATERIAL_DYNAMIC = ThemePreset(
        id = "material_dynamic",
        name = "Material You",
        tagline = "Adapts to wallpaper colors",
        style = WidgetStyleConfig(
            presetId = "material_dynamic",
            backgroundHex = "#1B1B22",
            surfaceHex = "#2C2C38",
            accentHex = "#A78BFA",
            textHex = "#F5F3FF",
            secondaryTextHex = "#C4B5FD",
            opacity = 0.90f,
            cornerRadiusDp = 24f,
            fontStyle = WidgetFontStyle.SANS,
            showBorder = false,
            useDynamicColor = true
        )
    )

    val ALL = listOf(
        OBSIDIAN_GLASS,
        AURORA_NEON,
        PURE_AMOLED,
        NORDIC_FROST,
        WARM_TERRACOTTA,
        MATERIAL_DYNAMIC
    )
}

object DefaultContent {
    const val DEFAULT_NOTE = "Pick up coffee beans, review weekend itinerary, and back up photos."

    val defaultTodos = listOf(
        TodoItem("todo_1", "Review morning priorities", false),
        TodoItem("todo_2", "Hydrate & take a 10 min walk", false),
        TodoItem("todo_3", "Reply to team messages", true),
        TodoItem("todo_4", "Plan tomorrow's focus block", false)
    )

    val defaultEvents = listOf(
        ScheduleEvent("evt_1", "Morning Focus Session", "09:30", "Desk"),
        ScheduleEvent("evt_2", "Design Sync", "14:00", "Meet"),
        ScheduleEvent("evt_3", "Evening Workout", "18:30", "Gym")
    )

    val curatedQuotes = listOf(
        QuoteItem("Simplicity is the ultimate sophistication.", "Leonardo da Vinci"),
        QuoteItem("Small daily improvements over time lead to stunning results.", "Robin Sharma"),
        QuoteItem("Focus on being productive instead of busy.", "Tim Ferriss"),
        QuoteItem("What you do every day matters more than what you do once in a while.", "Gretchen Rubin"),
        QuoteItem("Design is not just what it looks like. Design is how it works.", "Steve Jobs"),
        QuoteItem("The secret of getting ahead is getting started.", "Mark Twain"),
        QuoteItem("Action is the foundational key to all success.", "Pablo Picasso"),
        QuoteItem("Make each day your masterpiece.", "John Wooden")
    )
}

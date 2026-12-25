package com.widgetcraft.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class WidgetType(val label: String, val shortLabel: String) {
    CLOCK_SCHEDULE("Clock & Calendar", "Calendar"),
    DEVICE_STATS("Device Status", "Status"),
    PRODUCTIVITY("Tasks & Briefing", "Tasks")
}

@Serializable
enum class WidgetFontStyle(val label: String) {
    SANS("Clean Sans"),
    SERIF("Executive Serif"),
    MONO("Precision Mono")
}

@Serializable
enum class ProductivitySmallMode(val label: String) {
    TODOS("Tasks"),
    NOTE("Note"),
    QUOTE("Briefing")
}

@Serializable
data class WidgetStyleConfig(
    val presetId: String = "executive_slate",
    val backgroundHex: String = "#0E131B",
    val surfaceHex: String = "#171F2C",
    val accentHex: String = "#60A5FA",
    val textHex: String = "#F8FAFC",
    val secondaryTextHex: String = "#94A3B8",
    val opacity: Float = 0.90f,
    val cornerRadiusDp: Float = 18f,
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
    val isFromSystemCalendar: Boolean = false,
    val isInProgress: Boolean = false
)

@Serializable
data class QuoteItem(
    val text: String,
    val author: String
)

@Serializable
data class WidgetCraftState(
    val syncStyleGlobally: Boolean = true,
    val clockStyle: WidgetStyleConfig = ThemePresets.EXECUTIVE_SLATE.style,
    val statsStyle: WidgetStyleConfig = ThemePresets.EXECUTIVE_SLATE.style,
    val productivityStyle: WidgetStyleConfig = ThemePresets.EXECUTIVE_SLATE.style,
    val todos: List<TodoItem> = DefaultContent.defaultTodos,
    val quickNote: String = DefaultContent.DEFAULT_NOTE,
    val quoteIndex: Int = 0,
    val customQuote: String = "",
    val customQuoteAuthor: String = "",
    val customEvents: List<ScheduleEvent> = emptyList(),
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
                author = customQuoteAuthor.trim().ifBlank { "Executive Note" }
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
    val EXECUTIVE_SLATE = ThemePreset(
        id = "executive_slate",
        name = "Executive Slate",
        tagline = "Charcoal slate & steel blue",
        style = WidgetStyleConfig(
            presetId = "executive_slate",
            backgroundHex = "#0E131B",
            surfaceHex = "#171F2C",
            accentHex = "#60A5FA",
            textHex = "#F8FAFC",
            secondaryTextHex = "#94A3B8",
            opacity = 0.90f,
            cornerRadiusDp = 18f,
            fontStyle = WidgetFontStyle.SANS,
            showBorder = true
        )
    )

    val OBSIDIAN_CARBON = ThemePreset(
        id = "obsidian_carbon",
        name = "Obsidian Gold",
        tagline = "Deep carbon & muted gold",
        style = WidgetStyleConfig(
            presetId = "obsidian_carbon",
            backgroundHex = "#0A0B0E",
            surfaceHex = "#15171C",
            accentHex = "#D4AF37",
            textHex = "#FFFFFF",
            secondaryTextHex = "#9CA3AF",
            opacity = 0.94f,
            cornerRadiusDp = 16f,
            fontStyle = WidgetFontStyle.SANS,
            showBorder = true
        )
    )

    val BOARDROOM_NAVY = ThemePreset(
        id = "boardroom_navy",
        name = "Boardroom Navy",
        tagline = "Midnight navy & crisp ice",
        style = WidgetStyleConfig(
            presetId = "boardroom_navy",
            backgroundHex = "#0B1526",
            surfaceHex = "#13223A",
            accentHex = "#93C5FD",
            textHex = "#F8FAFC",
            secondaryTextHex = "#94A3B8",
            opacity = 0.92f,
            cornerRadiusDp = 18f,
            fontStyle = WidgetFontStyle.SERIF,
            showBorder = true
        )
    )

    val SWISS_PAPER = ThemePreset(
        id = "swiss_paper",
        name = "Swiss Light",
        tagline = "Minimal alabaster & charcoal",
        style = WidgetStyleConfig(
            presetId = "swiss_paper",
            backgroundHex = "#F8FAFC",
            surfaceHex = "#E9EEF5",
            accentHex = "#1E3A5F",
            textHex = "#0F172A",
            secondaryTextHex = "#475569",
            opacity = 0.92f,
            cornerRadiusDp = 18f,
            fontStyle = WidgetFontStyle.SANS,
            showBorder = true
        )
    )

    val MONOCHROME_PRO = ThemePreset(
        id = "monochrome_pro",
        name = "Monochrome",
        tagline = "Pure matte black & platinum",
        style = WidgetStyleConfig(
            presetId = "monochrome_pro",
            backgroundHex = "#0D0D0F",
            surfaceHex = "#191A1E",
            accentHex = "#E2E8F0",
            textHex = "#FFFFFF",
            secondaryTextHex = "#8E94A0",
            opacity = 0.94f,
            cornerRadiusDp = 16f,
            fontStyle = WidgetFontStyle.MONO,
            showBorder = true
        )
    )

    val ALL = listOf(
        EXECUTIVE_SLATE,
        OBSIDIAN_CARBON,
        BOARDROOM_NAVY,
        SWISS_PAPER,
        MONOCHROME_PRO
    )
}

object DefaultContent {
    const val DEFAULT_NOTE = "Prepare quarterly key metrics and confirm client agenda."

    val defaultTodos = listOf(
        TodoItem("todo_1", "Review morning executive priorities", false),
        TodoItem("todo_2", "Follow up on key client emails", false),
        TodoItem("todo_3", "Finalize weekly status brief", true)
    )

    val curatedQuotes = listOf(
        QuoteItem("Efficiency is doing things right; effectiveness is doing the right things.", "Peter Drucker"),
        QuoteItem("Simplicity is the ultimate sophistication.", "Leonardo da Vinci"),
        QuoteItem("Plans are nothing; planning is everything.", "Dwight D. Eisenhower"),
        QuoteItem("Focus is a matter of deciding what things you're not going to do.", "John Carmack"),
        QuoteItem("The key is not to prioritize what's on your schedule, but to schedule your priorities.", "Stephen Covey"),
        QuoteItem("Quality means doing it right when no one is looking.", "Henry Ford"),
        QuoteItem("Clarity precedes mastery.", "Robin Sharma"),
        QuoteItem("Discipline equals freedom.", "Jocko Willink")
    )
}

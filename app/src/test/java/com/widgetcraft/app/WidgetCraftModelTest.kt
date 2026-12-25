package com.widgetcraft.app

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.widgetcraft.app.model.DefaultContent
import com.widgetcraft.app.model.ThemePresets
import com.widgetcraft.app.model.WidgetCraftState
import com.widgetcraft.app.model.WidgetType
import com.widgetcraft.app.widgets.common.WidgetSizeClass
import com.widgetcraft.app.widgets.common.classifyWidgetSize
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetCraftModelTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun stateRoundTripsThroughJson() {
        val original = WidgetCraftState(
            syncStyleGlobally = false,
            clockStyle = ThemePresets.OBSIDIAN_CARBON.style,
            statsStyle = ThemePresets.BOARDROOM_NAVY.style,
            productivityStyle = ThemePresets.SWISS_PAPER.style,
            quickNote = "Prepare Q4 client review",
            quoteIndex = 2
        )
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<WidgetCraftState>(encoded)
        assertEquals(original, decoded)
        assertEquals(ThemePresets.OBSIDIAN_CARBON.style, decoded.styleFor(WidgetType.CLOCK_SCHEDULE))
        assertEquals(ThemePresets.BOARDROOM_NAVY.style, decoded.styleFor(WidgetType.DEVICE_STATS))
        assertEquals(ThemePresets.SWISS_PAPER.style, decoded.styleFor(WidgetType.PRODUCTIVITY))
        assertTrue(decoded.customEvents.isEmpty())
    }

    @Test
    fun activeQuoteCyclesSafelyAndSupportsCustomOverride() {
        val negativeIndex = WidgetCraftState(quoteIndex = -1)
        assertNotNull(negativeIndex.activeQuote().text)

        val overflowIndex = WidgetCraftState(quoteIndex = DefaultContent.curatedQuotes.size + 1)
        assertEquals(DefaultContent.curatedQuotes[1], overflowIndex.activeQuote())

        val custom = WidgetCraftState(customQuote = "Clarity drives execution", customQuoteAuthor = "Executive")
        assertEquals("Clarity drives execution", custom.activeQuote().text)
        assertEquals("Executive", custom.activeQuote().author)
    }

    @Test
    fun widgetBreakpointsClassifySmallMediumLarge() {
        assertEquals(WidgetSizeClass.SMALL, classifyWidgetSize(DpSize(110.dp, 110.dp)))
        assertEquals(WidgetSizeClass.SMALL, classifyWidgetSize(DpSize(160.dp, 160.dp)))
        assertEquals(WidgetSizeClass.MEDIUM, classifyWidgetSize(DpSize(250.dp, 110.dp)))
        assertEquals(WidgetSizeClass.MEDIUM, classifyWidgetSize(DpSize(300.dp, 150.dp)))
        assertEquals(WidgetSizeClass.LARGE, classifyWidgetSize(DpSize(250.dp, 250.dp)))
        assertEquals(WidgetSizeClass.LARGE, classifyWidgetSize(DpSize(340.dp, 320.dp)))
    }
}

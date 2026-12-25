package com.widgetcraft.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.widgetcraft.app.data.CalendarSyncSnapshot
import com.widgetcraft.app.data.DeviceStatsSnapshot
import com.widgetcraft.app.model.ProductivitySmallMode
import com.widgetcraft.app.model.TodoItem
import com.widgetcraft.app.model.WidgetCraftState
import com.widgetcraft.app.model.WidgetFontStyle
import com.widgetcraft.app.model.WidgetStyleConfig
import com.widgetcraft.app.model.WidgetType
import com.widgetcraft.app.widgets.common.ResolvedWidgetColors
import com.widgetcraft.app.widgets.common.WidgetSizeClass
import com.widgetcraft.app.widgets.common.WidgetStyleResolver
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class PreviewBackdrop(val label: String, val colors: List<Color>) {
    SLATE("Slate", listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF0F2942))),
    CARBON("Carbon", listOf(Color(0xFF090A0D), Color(0xFF181A20), Color(0xFF111318))),
    NAVY("Navy", listOf(Color(0xFF091326), Color(0xFF14284B), Color(0xFF0E1D36))),
    ALABASTER("Light", listOf(Color(0xFFE2E8F0), Color(0xFFCBD5E1), Color(0xFFF1F5F9)))
}

@Composable
fun WidgetPreviewCanvas(
    widgetType: WidgetType,
    sizeClass: WidgetSizeClass,
    backdrop: PreviewBackdrop,
    state: WidgetCraftState,
    stats: DeviceStatsSnapshot,
    calendar: CalendarSyncSnapshot,
    onToggleTodo: (String) -> Unit,
    onShuffleQuote: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onConnectCalendarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val style = state.styleFor(widgetType)
    val colors = WidgetStyleResolver.resolveColors(context, style)

    val previewWidth = when (sizeClass) {
        WidgetSizeClass.SMALL -> 166.dp
        WidgetSizeClass.MEDIUM -> 316.dp
        WidgetSizeClass.LARGE -> 316.dp
    }
    val previewHeight = when (sizeClass) {
        WidgetSizeClass.SMALL -> 166.dp
        WidgetSizeClass.MEDIUM -> 160.dp
        WidgetSizeClass.LARGE -> 304.dp
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(backdrop.colors))
            .padding(vertical = 20.dp, horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        val cardShape = RoundedCornerShape(style.cornerRadiusDp.dp)
        val clampedOpacity = style.opacity.coerceIn(0.15f, 1f)

        Box(
            modifier = Modifier
                .width(previewWidth)
                .height(previewHeight)
                .clip(cardShape)
                .background(colors.background.copy(alpha = clampedOpacity))
                .then(
                    if (style.showBorder) {
                        Modifier.border(1.dp, colors.border, cardShape)
                    } else {
                        Modifier
                    }
                )
                .padding(14.dp)
        ) {
            when (widgetType) {
                WidgetType.CLOCK_SCHEDULE -> ClockPreviewBody(
                    sizeClass = sizeClass,
                    style = style,
                    colors = colors,
                    calendar = calendar,
                    onConnectCalendarClick = onConnectCalendarClick
                )
                WidgetType.DEVICE_STATS -> StatsPreviewBody(
                    sizeClass = sizeClass,
                    style = style,
                    colors = colors,
                    stats = stats,
                    isFlashlightOn = state.isFlashlightOn,
                    onToggleFlashlight = onToggleFlashlight
                )
                WidgetType.PRODUCTIVITY -> ProductivityPreviewBody(
                    sizeClass = sizeClass,
                    state = state,
                    style = style,
                    colors = colors,
                    onToggleTodo = onToggleTodo,
                    onShuffleQuote = onShuffleQuote
                )
            }
        }
    }
}

private fun composeFontFamily(fontStyle: WidgetFontStyle): FontFamily = when (fontStyle) {
    WidgetFontStyle.SANS -> FontFamily.SansSerif
    WidgetFontStyle.SERIF -> FontFamily.Serif
    WidgetFontStyle.MONO -> FontFamily.Monospace
}

@Composable
private fun ClockPreviewBody(
    sizeClass: WidgetSizeClass,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    calendar: CalendarSyncSnapshot,
    onConnectCalendarClick: () -> Unit
) {
    val fontFamily = composeFontFamily(style.fontStyle)
    val now = Date()
    val timeText = SimpleDateFormat(
        if (style.use24HourFormat) "HH:mm" else "h:mm",
        Locale.getDefault()
    ).format(now)
    val shortDate = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now)
    val dayOfWeek = SimpleDateFormat("EEEE", Locale.getDefault()).format(now)
    val monthDay = SimpleDateFormat("MMM d", Locale.getDefault()).format(now)
    val fullDate = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(now)

    when (sizeClass) {
        WidgetSizeClass.SMALL -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = shortDate.uppercase(Locale.getDefault()),
                        color = colors.accent,
                        fontSize = (9.5f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                        maxLines = 1
                    )
                    Text(
                        text = timeText,
                        color = colors.text,
                        fontSize = (31f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                        maxLines = 1
                    )
                }
                val evt = calendar.events.firstOrNull()
                when {
                    evt != null -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(colors.surface.copy(alpha = 0.80f))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = evt.timeLabel,
                                color = colors.accent,
                                fontSize = (10f * style.fontScale).sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = evt.title,
                                color = colors.text,
                                fontSize = (10f * style.fontScale).sp,
                                fontFamily = fontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    !calendar.hasPermission -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(colors.surface.copy(alpha = 0.80f))
                                .clickable { onConnectCalendarClick() }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Connect Calendar",
                                color = colors.accent,
                                fontSize = (10f * style.fontScale).sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = fontFamily
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = "No upcoming events",
                            color = colors.secondaryText,
                            fontSize = (10.5f * style.fontScale).sp,
                            fontFamily = fontFamily
                        )
                    }
                }
            }
        }

        WidgetSizeClass.MEDIUM -> {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.width(114.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = dayOfWeek.uppercase(Locale.getDefault()),
                        color = colors.accent,
                        fontSize = (9.5f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                        maxLines = 1
                    )
                    Text(
                        text = timeText,
                        color = colors.text,
                        fontSize = (34f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                        maxLines = 1
                    )
                    Text(
                        text = monthDay,
                        color = colors.secondaryText,
                        fontSize = (12f * style.fontScale).sp,
                        fontFamily = fontFamily,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "AGENDA",
                            color = colors.secondaryText,
                            fontSize = (9.5f * style.fontScale).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    when {
                        calendar.events.isNotEmpty() -> {
                            calendar.events.take(2).forEachIndexed { i, evt ->
                                if (i > 0) Spacer(Modifier.height(5.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(colors.surface.copy(alpha = 0.78f))
                                        .padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = evt.timeLabel,
                                        color = colors.accent,
                                        fontSize = (10f * style.fontScale).sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = fontFamily
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = evt.title,
                                        color = colors.text,
                                        fontSize = (11f * style.fontScale).sp,
                                        fontFamily = fontFamily,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        !calendar.hasPermission -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(colors.surface.copy(alpha = 0.78f))
                                    .clickable { onConnectCalendarClick() }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Tap to sync Phone Calendar",
                                    color = colors.accent,
                                    fontSize = (11f * style.fontScale).sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = fontFamily
                                )
                            }
                        }
                        else -> {
                            Text(
                                text = "Clear schedule · Next 7 days",
                                color = colors.secondaryText,
                                fontSize = (11f * style.fontScale).sp,
                                fontFamily = fontFamily
                            )
                        }
                    }
                }
            }
        }

        WidgetSizeClass.LARGE -> {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = timeText,
                            color = colors.text,
                            fontSize = (38f * style.fontScale).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        )
                        Text(
                            text = fullDate,
                            color = colors.secondaryText,
                            fontSize = (12f * style.fontScale).sp,
                            fontFamily = fontFamily
                        )
                    }
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                val todayCal = Calendar.getInstance()
                val todayDoy = todayCal.get(Calendar.DAY_OF_YEAR)
                val startCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -2) }
                val letterFmt = SimpleDateFormat("EEEEE", Locale.getDefault())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (i in 0 until 7) {
                        val c = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }
                        val isToday = c.get(Calendar.DAY_OF_YEAR) == todayDoy
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (isToday) colors.accent else colors.surface.copy(alpha = 0.50f)
                                )
                                .padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = letterFmt.format(c.time),
                                color = if (isToday) colors.onAccent else colors.secondaryText,
                                fontSize = (9.5f * style.fontScale).sp,
                                fontFamily = fontFamily
                            )
                            Text(
                                text = c.get(Calendar.DAY_OF_MONTH).toString(),
                                color = if (isToday) colors.onAccent else colors.text,
                                fontSize = (11.5f * style.fontScale).sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (calendar.hasPermission) "UPCOMING · CALENDAR SYNCED" else "UPCOMING",
                    color = colors.secondaryText,
                    fontSize = (9.5f * style.fontScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                )
                Spacer(Modifier.height(6.dp))
                when {
                    calendar.events.isNotEmpty() -> {
                        calendar.events.take(3).forEachIndexed { i, evt ->
                            if (i > 0) Spacer(Modifier.height(5.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(colors.surface.copy(alpha = 0.78f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = evt.timeLabel,
                                    color = colors.accent,
                                    fontSize = (10.5f * style.fontScale).sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = fontFamily
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = evt.title,
                                    color = colors.text,
                                    fontSize = (12f * style.fontScale).sp,
                                    fontFamily = fontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    !calendar.hasPermission -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(colors.surface.copy(alpha = 0.78f))
                                .clickable { onConnectCalendarClick() }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Tap to connect your Phone Calendar",
                                color = colors.accent,
                                fontSize = (11.5f * style.fontScale).sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = fontFamily
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = "No upcoming meetings in the next 7 days.",
                            color = colors.secondaryText,
                            fontSize = (11.5f * style.fontScale).sp,
                            fontFamily = fontFamily
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsPreviewBody(
    sizeClass: WidgetSizeClass,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    stats: DeviceStatsSnapshot,
    isFlashlightOn: Boolean,
    onToggleFlashlight: () -> Unit
) {
    val fontFamily = composeFontFamily(style.fontStyle)
    when (sizeClass) {
        WidgetSizeClass.SMALL -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (stats.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${stats.batteryPercent}%",
                            color = colors.text,
                            fontSize = (22f * style.fontScale).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    PreviewProgressBar(stats.batteryPercent / 100f, colors.surface, colors.accent)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "Disk ${stats.storageUsedPercent}% · RAM ${stats.ramUsedPercent}%",
                        color = colors.secondaryText,
                        fontSize = (10f * style.fontScale).sp,
                        fontFamily = fontFamily,
                        maxLines = 1
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PreviewToggleTile(
                        icon = Icons.Rounded.FlashlightOn,
                        label = if (isFlashlightOn) "ON" else "Torch",
                        active = isFlashlightOn,
                        colors = colors,
                        fontFamily = fontFamily,
                        fontScale = style.fontScale,
                        onClick = onToggleFlashlight,
                        modifier = Modifier.weight(1f)
                    )
                    PreviewToggleTile(
                        icon = Icons.Rounded.Wifi,
                        label = stats.networkLabel,
                        active = stats.isWifiConnected,
                        colors = colors,
                        fontFamily = fontFamily,
                        fontScale = style.fontScale,
                        onClick = {},
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        WidgetSizeClass.MEDIUM -> {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "DEVICE",
                        color = colors.accent,
                        fontSize = (10f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    )
                    PreviewMetricRow("Battery", "${stats.batteryPercent}%", stats.batteryPercent / 100f, style, colors)
                    PreviewMetricRow("Storage", "${stats.storageUsedPercent}%", stats.storageUsedPercent / 100f, style, colors)
                    PreviewMetricRow("Memory", "${stats.ramUsedPercent}%", stats.ramUsedPercent / 100f, style, colors)
                }
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.width(126.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PreviewToggleTile(
                            Icons.Rounded.FlashlightOn,
                            if (isFlashlightOn) "ON" else "Torch",
                            isFlashlightOn,
                            colors,
                            fontFamily,
                            style.fontScale,
                            onToggleFlashlight,
                            Modifier.weight(1f)
                        )
                        PreviewToggleTile(
                            Icons.Rounded.Wifi,
                            "Wi-Fi",
                            stats.isWifiConnected,
                            colors,
                            fontFamily,
                            style.fontScale,
                            {},
                            Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PreviewToggleTile(
                            Icons.Rounded.Bluetooth,
                            "BT",
                            false,
                            colors,
                            fontFamily,
                            style.fontScale,
                            {},
                            Modifier.weight(1f)
                        )
                        PreviewToggleTile(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            "Sound",
                            false,
                            colors,
                            fontFamily,
                            style.fontScale,
                            {},
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        WidgetSizeClass.LARGE -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONTROL CENTER",
                        color = colors.accent,
                        fontSize = (10.5f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    )
                    Text(
                        text = stats.networkLabel,
                        color = colors.secondaryText,
                        fontSize = (11f * style.fontScale).sp,
                        fontFamily = fontFamily
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface.copy(alpha = 0.72f))
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (stats.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${stats.batteryPercent}%",
                            color = colors.text,
                            fontSize = (22f * style.fontScale).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (stats.isCharging) "Charging" else stats.batteryHealthLabel,
                            color = colors.secondaryText,
                            fontSize = (11f * style.fontScale).sp,
                            fontFamily = fontFamily,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f°C", stats.batteryTempC),
                            color = colors.secondaryText,
                            fontSize = (11f * style.fontScale).sp,
                            fontFamily = fontFamily
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    PreviewProgressBar(stats.batteryPercent / 100f, colors.background, colors.accent)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface.copy(alpha = 0.72f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PreviewMetricRow(
                        "Storage",
                        String.format(Locale.US, "%.0f / %.0f GB", stats.storageUsedGb, stats.storageTotalGb),
                        stats.storageUsedPercent / 100f,
                        style,
                        colors
                    )
                    PreviewMetricRow(
                        "RAM",
                        String.format(Locale.US, "%.1f / %.1f GB", stats.ramUsedGb, stats.ramTotalGb),
                        stats.ramUsedPercent / 100f,
                        style,
                        colors
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PreviewToggleTile(
                        Icons.Rounded.FlashlightOn,
                        if (isFlashlightOn) "ON" else "Torch",
                        isFlashlightOn,
                        colors,
                        fontFamily,
                        style.fontScale,
                        onToggleFlashlight,
                        Modifier.weight(1f)
                    )
                    PreviewToggleTile(
                        Icons.Rounded.Wifi,
                        "Wi-Fi",
                        stats.isWifiConnected,
                        colors,
                        fontFamily,
                        style.fontScale,
                        {},
                        Modifier.weight(1f)
                    )
                    PreviewToggleTile(
                        Icons.Rounded.Bluetooth,
                        "BT",
                        false,
                        colors,
                        fontFamily,
                        style.fontScale,
                        {},
                        Modifier.weight(1f)
                    )
                    PreviewToggleTile(
                        Icons.AutoMirrored.Rounded.VolumeUp,
                        "Sound",
                        false,
                        colors,
                        fontFamily,
                        style.fontScale,
                        {},
                        Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductivityPreviewBody(
    sizeClass: WidgetSizeClass,
    state: WidgetCraftState,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    onToggleTodo: (String) -> Unit,
    onShuffleQuote: () -> Unit
) {
    val fontFamily = composeFontFamily(style.fontStyle)
    val doneCount = state.todos.count { it.isCompleted }
    val quote = state.activeQuote()

    when (sizeClass) {
        WidgetSizeClass.SMALL -> {
            when (state.productivitySmallMode) {
                ProductivitySmallMode.TODOS -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TASKS $doneCount/${state.todos.size}",
                                color = colors.accent,
                                fontSize = (9.5f * style.fontScale).sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily
                            )
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        state.todos.take(3).forEachIndexed { idx, item ->
                            if (idx > 0) Spacer(Modifier.height(5.dp))
                            PreviewTodoRow(item, style, colors, true) { onToggleTodo(item.id) }
                        }
                    }
                }
                ProductivitySmallMode.NOTE -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "QUICK NOTE",
                            color = colors.accent,
                            fontSize = (9.5f * style.fontScale).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = state.quickNote.ifBlank { "Tap to write a note..." },
                            color = colors.text,
                            fontSize = (11.5f * style.fontScale).sp,
                            fontFamily = fontFamily,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                ProductivitySmallMode.QUOTE -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "BRIEFING",
                                    color = colors.accent,
                                    fontSize = (9.5f * style.fontScale).sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = fontFamily
                                )
                                Icon(
                                    Icons.Rounded.Shuffle,
                                    contentDescription = "Shuffle",
                                    tint = colors.secondaryText,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onShuffleQuote() }
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "“${quote.text}”",
                                color = colors.text,
                                fontSize = (11f * style.fontScale).sp,
                                fontStyle = FontStyle.Italic,
                                fontFamily = fontFamily,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "— ${quote.author}",
                            color = colors.secondaryText,
                            fontSize = (10f * style.fontScale).sp,
                            fontFamily = fontFamily,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        WidgetSizeClass.MEDIUM -> {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Text(
                        text = "TASKS · $doneCount/${state.todos.size}",
                        color = colors.accent,
                        fontSize = (9.5f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    )
                    Spacer(Modifier.height(6.dp))
                    state.todos.take(3).forEachIndexed { idx, item ->
                        if (idx > 0) Spacer(Modifier.height(5.dp))
                        PreviewTodoRow(item, style, colors, true) { onToggleTodo(item.id) }
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .width(126.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface.copy(alpha = 0.72f))
                        .padding(9.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "QUOTE",
                                color = colors.accent,
                                fontSize = (9.5f * style.fontScale).sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily
                            )
                            Icon(
                                Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                tint = colors.secondaryText,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onShuffleQuote() }
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "“${quote.text}”",
                            color = colors.text,
                            fontSize = (10.5f * style.fontScale).sp,
                            fontStyle = FontStyle.Italic,
                            fontFamily = fontFamily,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "— ${quote.author}",
                        color = colors.secondaryText,
                        fontSize = (9.5f * style.fontScale).sp,
                        fontFamily = fontFamily,
                        maxLines = 1
                    )
                }
            }
        }

        WidgetSizeClass.LARGE -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "FOCUS BOARD · $doneCount/${state.todos.size} DONE",
                        color = colors.accent,
                        fontSize = (10f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    )
                    Spacer(Modifier.height(6.dp))
                    state.todos.take(4).forEachIndexed { idx, item ->
                        if (idx > 0) Spacer(Modifier.height(4.dp))
                        PreviewTodoRow(item, style, colors, false) { onToggleTodo(item.id) }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "QUICK NOTE",
                        color = colors.accent,
                        fontSize = (9.5f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    )
                    Text(
                        text = state.quickNote.ifBlank { "Tap to pin a note..." },
                        color = colors.text,
                        fontSize = (11f * style.fontScale).sp,
                        fontFamily = fontFamily,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "“${quote.text}”",
                            color = colors.text,
                            fontSize = (10.5f * style.fontScale).sp,
                            fontStyle = FontStyle.Italic,
                            fontFamily = fontFamily,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "— ${quote.author}",
                            color = colors.secondaryText,
                            fontSize = (9.5f * style.fontScale).sp,
                            fontFamily = fontFamily,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = "Next quote",
                        tint = colors.accent,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onShuffleQuote() }
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewTodoRow(
    item: TodoItem,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    compact: Boolean,
    onClick: () -> Unit
) {
    val fontFamily = composeFontFamily(style.fontStyle)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(colors.surface.copy(alpha = if (item.isCompleted) 0.42f else 0.72f))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (item.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (item.isCompleted) colors.accent else colors.secondaryText,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = item.title,
            color = if (item.isCompleted) colors.secondaryText else colors.text,
            fontSize = ((if (compact) 10.5f else 11.5f) * style.fontScale).sp,
            textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
            fontFamily = fontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PreviewMetricRow(
    label: String,
    value: String,
    fraction: Float,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors
) {
    val fontFamily = composeFontFamily(style.fontStyle)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = colors.text,
                fontSize = (10f * style.fontScale).sp,
                fontFamily = fontFamily
            )
            Text(
                text = value,
                color = colors.secondaryText,
                fontSize = (10f * style.fontScale).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            )
        }
        Spacer(Modifier.height(3.dp))
        PreviewProgressBar(fraction, colors.surface, colors.accent)
    }
}

@Composable
private fun PreviewProgressBar(fraction: Float, trackColor: Color, fillColor: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor.copy(alpha = 0.85f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0.05f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(fillColor)
        )
    }
}

@Composable
private fun PreviewToggleTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    colors: ResolvedWidgetColors,
    fontFamily: FontFamily,
    fontScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = if (active) colors.onAccent else colors.text
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) colors.accent else colors.surface.copy(alpha = 0.78f))
            .clickable { onClick() }
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(16.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = (9.5f * fontScale).sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontFamily,
            maxLines = 1
        )
    }
}

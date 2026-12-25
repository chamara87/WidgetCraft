package com.widgetcraft.app.widgets.stats

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.widgetcraft.app.MainActivity
import com.widgetcraft.app.R
import com.widgetcraft.app.data.DeviceInfoProvider
import com.widgetcraft.app.data.DeviceStatsSnapshot
import com.widgetcraft.app.data.WidgetPreferencesRepository
import com.widgetcraft.app.model.WidgetStyleConfig
import com.widgetcraft.app.widgets.common.ResolvedWidgetColors
import com.widgetcraft.app.widgets.common.WidgetBreakpoints
import com.widgetcraft.app.widgets.common.WidgetSizeClass
import com.widgetcraft.app.widgets.common.WidgetStyleResolver
import com.widgetcraft.app.widgets.common.classifyWidgetSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

private val STATS_REFRESH_KEY = longPreferencesKey("stats_refresh_tick")

class DeviceStatsWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Responsive(WidgetBreakpoints.ALL)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = WidgetPreferencesRepository(context)
        val initialState = repo.getState()

        provideContent {
            val state by repo.stateFlow.collectAsState(initial = initialState)
            @Suppress("UNUSED_VARIABLE")
            val refreshTick = currentState(STATS_REFRESH_KEY) ?: 0L

            val size = LocalSize.current
            val style = state.statsStyle
            val colors = WidgetStyleResolver.resolveColors(context, style)
            val stats = DeviceInfoProvider.readDeviceStats(context)

            DeviceStatsContent(
                size = size,
                style = style,
                colors = colors,
                stats = stats,
                isFlashlightOn = state.isFlashlightOn
            )
        }
    }

    companion object {
        suspend fun forceRefreshAll(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(DeviceStatsWidget::class.java)
            val now = System.currentTimeMillis()
            ids.forEach { id ->
                updateAppWidgetState(context, id) { prefs ->
                    prefs[STATS_REFRESH_KEY] = now
                }
                DeviceStatsWidget().update(context, id)
            }
        }
    }
}

@Composable
private fun DeviceStatsContent(
    size: DpSize,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    stats: DeviceStatsSnapshot,
    isFlashlightOn: Boolean
) {
    val sizeClass = classifyWidgetSize(size)
    val bgBitmap = WidgetStyleResolver.createRoundedCardBitmap(
        widthDp = size.width.value,
        heightDp = size.height.value,
        backgroundColor = colors.background,
        accentColor = colors.accent,
        borderColor = colors.border,
        opacity = style.opacity,
        cornerRadiusDp = style.cornerRadiusDp,
        showBorder = style.showBorder
    )

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(bgBitmap), contentScale = ContentScale.FillBounds)
            .clickable(actionStartActivity<MainActivity>())
            .padding(14.dp)
    ) {
        when (sizeClass) {
            WidgetSizeClass.SMALL -> SmallStatsLayout(style, colors, stats, isFlashlightOn)
            WidgetSizeClass.MEDIUM -> MediumStatsLayout(style, colors, stats, isFlashlightOn)
            WidgetSizeClass.LARGE -> LargeStatsLayout(style, colors, stats, isFlashlightOn)
        }
    }
}

@Composable
private fun SmallStatsLayout(
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    stats: DeviceStatsSnapshot,
    isFlashlightOn: Boolean
) {
    val fontFamily = WidgetStyleResolver.glanceFontFamily(style.fontStyle)
    val barBitmap = WidgetStyleResolver.createProgressBarBitmap(
        progressFraction = stats.batteryPercent / 100f,
        trackColor = colors.surface,
        fillColor = colors.accent
    )

    Column(modifier = GlanceModifier.fillMaxSize()) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Image(
                provider = ImageProvider(if (stats.isCharging) R.drawable.ic_bolt else R.drawable.ic_battery),
                contentDescription = "Battery",
                colorFilter = ColorFilter.tint(ColorProvider(colors.accent)),
                modifier = GlanceModifier.size(16.dp)
            )
            Spacer(GlanceModifier.width(4.dp))
            Text(
                text = "${stats.batteryPercent}%",
                style = TextStyle(
                    color = ColorProvider(colors.text),
                    fontSize = (22f * style.fontScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Image(
                provider = ImageProvider(R.drawable.ic_refresh),
                contentDescription = "Refresh",
                colorFilter = ColorFilter.tint(ColorProvider(colors.secondaryText)),
                modifier = GlanceModifier
                    .size(16.dp)
                    .clickable(actionRunCallback<RefreshStatsAction>())
            )
        }

        Spacer(GlanceModifier.height(6.dp))
        Image(
            provider = ImageProvider(barBitmap),
            contentDescription = "Battery bar",
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxWidth().height(7.dp)
        )
        Spacer(GlanceModifier.height(5.dp))
        Text(
            text = "Disk ${stats.storageUsedPercent}% · RAM ${stats.ramUsedPercent}%",
            style = TextStyle(
                color = ColorProvider(colors.secondaryText),
                fontSize = (10f * style.fontScale).sp,
                fontFamily = fontFamily
            ),
            maxLines = 1
        )
        Spacer(GlanceModifier.defaultWeight())

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            QuickTogglePill(
                iconRes = R.drawable.ic_flashlight,
                label = if (isFlashlightOn) "ON" else "Torch",
                isActive = isFlashlightOn,
                style = style,
                colors = colors,
                action = actionRunCallback<ToggleFlashlightAction>(),
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(GlanceModifier.width(6.dp))
            QuickTogglePill(
                iconRes = R.drawable.ic_wifi,
                label = stats.networkLabel,
                isActive = stats.isWifiConnected,
                style = style,
                colors = colors,
                action = actionRunCallback<OpenWifiPanelAction>(),
                modifier = GlanceModifier.defaultWeight()
            )
        }
    }
}

@Composable
private fun MediumStatsLayout(
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    stats: DeviceStatsSnapshot,
    isFlashlightOn: Boolean
) {
    val fontFamily = WidgetStyleResolver.glanceFontFamily(style.fontStyle)

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        // Left: Live Metrics
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = "DEVICE",
                    style = TextStyle(
                        color = ColorProvider(colors.accent),
                        fontSize = (10f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Image(
                    provider = ImageProvider(R.drawable.ic_refresh),
                    contentDescription = "Refresh",
                    colorFilter = ColorFilter.tint(ColorProvider(colors.secondaryText)),
                    modifier = GlanceModifier
                        .size(15.dp)
                        .clickable(actionRunCallback<RefreshStatsAction>())
                )
            }
            Spacer(GlanceModifier.height(6.dp))
            MetricBarRow(
                label = if (stats.isCharging) "Battery (Chg)" else "Battery",
                valueLabel = "${stats.batteryPercent}%",
                fraction = stats.batteryPercent / 100f,
                style = style,
                colors = colors
            )
            Spacer(GlanceModifier.height(6.dp))
            MetricBarRow(
                label = "Storage",
                valueLabel = "${stats.storageUsedPercent}%",
                fraction = stats.storageUsedPercent / 100f,
                style = style,
                colors = colors
            )
            Spacer(GlanceModifier.height(6.dp))
            MetricBarRow(
                label = "Memory",
                valueLabel = "${stats.ramUsedPercent}%",
                fraction = stats.ramUsedPercent / 100f,
                style = style,
                colors = colors
            )
        }

        Spacer(GlanceModifier.width(12.dp))

        // Right: 2x2 Quick Toggles
        Column(
            modifier = GlanceModifier
                .width(134.dp)
                .fillMaxHeight(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                QuickTogglePill(
                    iconRes = R.drawable.ic_flashlight,
                    label = if (isFlashlightOn) "ON" else "Torch",
                    isActive = isFlashlightOn,
                    style = style,
                    colors = colors,
                    action = actionRunCallback<ToggleFlashlightAction>(),
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(GlanceModifier.width(6.dp))
                QuickTogglePill(
                    iconRes = R.drawable.ic_wifi,
                    label = "Wi-Fi",
                    isActive = stats.isWifiConnected,
                    style = style,
                    colors = colors,
                    action = actionRunCallback<OpenWifiPanelAction>(),
                    modifier = GlanceModifier.defaultWeight()
                )
            }
            Spacer(GlanceModifier.height(6.dp))
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                QuickTogglePill(
                    iconRes = R.drawable.ic_bluetooth,
                    label = "BT",
                    isActive = false,
                    style = style,
                    colors = colors,
                    action = actionRunCallback<OpenBluetoothSettingsAction>(),
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(GlanceModifier.width(6.dp))
                QuickTogglePill(
                    iconRes = R.drawable.ic_volume,
                    label = "Sound",
                    isActive = false,
                    style = style,
                    colors = colors,
                    action = actionRunCallback<OpenVolumePanelAction>(),
                    modifier = GlanceModifier.defaultWeight()
                )
            }
        }
    }
}

@Composable
private fun LargeStatsLayout(
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    stats: DeviceStatsSnapshot,
    isFlashlightOn: Boolean
) {
    val fontFamily = WidgetStyleResolver.glanceFontFamily(style.fontStyle)
    val cardBg = WidgetStyleResolver.createPillBitmap(
        widthPx = 420,
        heightPx = 120,
        fillColor = colors.surface,
        alpha = 0.72f,
        cornerRadiusPx = 22f
    )

    Column(modifier = GlanceModifier.fillMaxSize()) {
        // Header
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = "CONTROL CENTER",
                style = TextStyle(
                    color = ColorProvider(colors.accent),
                    fontSize = (11f * style.fontScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = stats.networkLabel,
                style = TextStyle(
                    color = ColorProvider(colors.secondaryText),
                    fontSize = (11f * style.fontScale).sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily
                )
            )
            Spacer(GlanceModifier.width(8.dp))
            Image(
                provider = ImageProvider(R.drawable.ic_refresh),
                contentDescription = "Refresh",
                colorFilter = ColorFilter.tint(ColorProvider(colors.secondaryText)),
                modifier = GlanceModifier
                    .size(18.dp)
                    .clickable(actionRunCallback<RefreshStatsAction>())
            )
        }

        Spacer(GlanceModifier.height(10.dp))

        // Battery Hero Card
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ImageProvider(cardBg), contentScale = ContentScale.FillBounds)
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(if (stats.isCharging) R.drawable.ic_bolt else R.drawable.ic_battery),
                    contentDescription = "Battery",
                    colorFilter = ColorFilter.tint(ColorProvider(colors.accent)),
                    modifier = GlanceModifier.size(18.dp)
                )
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    text = "${stats.batteryPercent}%",
                    style = TextStyle(
                        color = ColorProvider(colors.text),
                        fontSize = (22f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    )
                )
                Spacer(GlanceModifier.width(8.dp))
                Text(
                    text = if (stats.isCharging) "Charging" else stats.batteryHealthLabel,
                    style = TextStyle(
                        color = ColorProvider(colors.secondaryText),
                        fontSize = (11f * style.fontScale).sp,
                        fontFamily = fontFamily
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = String.format(Locale.US, "%.1f°C", stats.batteryTempC),
                    style = TextStyle(
                        color = ColorProvider(colors.secondaryText),
                        fontSize = (11f * style.fontScale).sp,
                        fontFamily = fontFamily
                    )
                )
            }
            Spacer(GlanceModifier.height(6.dp))
            val batteryBar = WidgetStyleResolver.createProgressBarBitmap(
                progressFraction = stats.batteryPercent / 100f,
                trackColor = colors.background,
                fillColor = colors.accent
            )
            Image(
                provider = ImageProvider(batteryBar),
                contentDescription = "Battery meter",
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxWidth().height(8.dp)
            )
        }

        Spacer(GlanceModifier.height(8.dp))

        // Storage & RAM Card
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ImageProvider(cardBg), contentScale = ContentScale.FillBounds)
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            MetricBarRow(
                label = "Storage",
                valueLabel = String.format(
                    Locale.US,
                    "%.0f / %.0f GB",
                    stats.storageUsedGb,
                    stats.storageTotalGb
                ),
                fraction = stats.storageUsedPercent / 100f,
                style = style,
                colors = colors
            )
            Spacer(GlanceModifier.height(8.dp))
            MetricBarRow(
                label = "RAM",
                valueLabel = String.format(
                    Locale.US,
                    "%.1f / %.1f GB",
                    stats.ramUsedGb,
                    stats.ramTotalGb
                ),
                fraction = stats.ramUsedPercent / 100f,
                style = style,
                colors = colors
            )
        }

        Spacer(GlanceModifier.defaultWeight())

        // Quick Toggles Row
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            QuickTogglePill(
                iconRes = R.drawable.ic_flashlight,
                label = if (isFlashlightOn) "ON" else "Torch",
                isActive = isFlashlightOn,
                style = style,
                colors = colors,
                action = actionRunCallback<ToggleFlashlightAction>(),
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(GlanceModifier.width(6.dp))
            QuickTogglePill(
                iconRes = R.drawable.ic_wifi,
                label = "Wi-Fi",
                isActive = stats.isWifiConnected,
                style = style,
                colors = colors,
                action = actionRunCallback<OpenWifiPanelAction>(),
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(GlanceModifier.width(6.dp))
            QuickTogglePill(
                iconRes = R.drawable.ic_bluetooth,
                label = "BT",
                isActive = false,
                style = style,
                colors = colors,
                action = actionRunCallback<OpenBluetoothSettingsAction>(),
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(GlanceModifier.width(6.dp))
            QuickTogglePill(
                iconRes = R.drawable.ic_volume,
                label = "Sound",
                isActive = false,
                style = style,
                colors = colors,
                action = actionRunCallback<OpenVolumePanelAction>(),
                modifier = GlanceModifier.defaultWeight()
            )
        }
    }
}

@Composable
private fun MetricBarRow(
    label: String,
    valueLabel: String,
    fraction: Float,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors
) {
    val fontFamily = WidgetStyleResolver.glanceFontFamily(style.fontStyle)
    val barBitmap = WidgetStyleResolver.createProgressBarBitmap(
        progressFraction = fraction,
        trackColor = colors.surface.copy(alpha = 0.9f),
        fillColor = colors.accent
    )

    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text(
                text = label,
                style = TextStyle(
                    color = ColorProvider(colors.text),
                    fontSize = (10.5f * style.fontScale).sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = valueLabel,
                style = TextStyle(
                    color = ColorProvider(colors.secondaryText),
                    fontSize = (10.5f * style.fontScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                )
            )
        }
        Spacer(GlanceModifier.height(3.dp))
        Image(
            provider = ImageProvider(barBitmap),
            contentDescription = label,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxWidth().height(6.dp)
        )
    }
}

@Composable
private fun QuickTogglePill(
    iconRes: Int,
    label: String,
    isActive: Boolean,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    action: Action,
    modifier: GlanceModifier = GlanceModifier
) {
    val fontFamily = WidgetStyleResolver.glanceFontFamily(style.fontStyle)
    val pillBg = WidgetStyleResolver.createPillBitmap(
        widthPx = 140,
        heightPx = 92,
        fillColor = if (isActive) colors.accent else colors.surface,
        alpha = if (isActive) 0.95f else 0.78f,
        cornerRadiusPx = 24f
    )
    val contentColor = if (isActive) colors.onAccent else colors.text

    Column(
        modifier = modifier
            .background(ImageProvider(pillBg), contentScale = ContentScale.FillBounds)
            .clickable(action)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = label,
            colorFilter = ColorFilter.tint(ColorProvider(contentColor)),
            modifier = GlanceModifier.size(16.dp)
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = label,
            style = TextStyle(
                color = ColorProvider(contentColor),
                fontSize = (9.5f * style.fontScale).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            ),
            maxLines = 1
        )
    }
}

class ToggleFlashlightAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val repo = WidgetPreferencesRepository(context)
        val current = repo.getState().isFlashlightOn
        val newState = DeviceInfoProvider.toggleFlashlight(context, !current)
        repo.setFlashlightState(newState)
        DeviceStatsWidget.forceRefreshAll(context)
    }
}

class OpenWifiPanelAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Settings.Panel.ACTION_INTERNET_CONNECTIVITY
        } else {
            Settings.ACTION_WIFI_SETTINGS
        }
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}

class OpenBluetoothSettingsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}

class OpenVolumePanelAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Settings.Panel.ACTION_VOLUME
        } else {
            Settings.ACTION_SOUND_SETTINGS
        }
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}

class RefreshStatsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        DeviceStatsWidget.forceRefreshAll(context)
    }
}

class DeviceStatsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DeviceStatsWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action == Intent.ACTION_POWER_CONNECTED ||
            action == Intent.ACTION_POWER_DISCONNECTED ||
            action == Intent.ACTION_BATTERY_LOW ||
            action == Intent.ACTION_BATTERY_OKAY
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                DeviceStatsWidget.forceRefreshAll(context)
            }
        }
    }
}

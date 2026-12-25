package com.widgetcraft.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.widgetcraft.app.data.CalendarSyncSnapshot
import com.widgetcraft.app.data.DeviceStatsSnapshot
import com.widgetcraft.app.data.UpdateCheckState
import com.widgetcraft.app.model.ProductivitySmallMode
import com.widgetcraft.app.model.ThemePreset
import com.widgetcraft.app.model.ThemePresets
import com.widgetcraft.app.model.WidgetCraftState
import com.widgetcraft.app.model.WidgetFontStyle
import com.widgetcraft.app.model.WidgetType
import com.widgetcraft.app.ui.components.PreviewBackdrop
import com.widgetcraft.app.ui.components.WidgetPreviewCanvas
import com.widgetcraft.app.widgets.common.WidgetSizeClass
import com.widgetcraft.app.widgets.common.WidgetStyleResolver
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class StudioTab(val label: String) {
    SETUP("Setup"),
    BRIEFING("Briefing")
}

// Curated executive business color swatches only
private val BUSINESS_BG_SWATCHES = listOf("#0E131B", "#0A0B0E", "#0B1526", "#111827", "#141923", "#F8FAFC")
private val BUSINESS_ACCENT_SWATCHES = listOf("#60A5FA", "#D4AF37", "#93C5FD", "#34D399", "#E2E8F0", "#1E3A5F")
private val BUSINESS_TEXT_SWATCHES = listOf("#F8FAFC", "#FFFFFF", "#E2E8F0", "#0F172A", "#1E293B")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetCraftStudioScreen(
    viewModel: WidgetCraftViewModel,
    onRequestCalendarPermission: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val state by viewModel.state.collectAsState()
    val stats by viewModel.deviceStats.collectAsState()
    val calendar by viewModel.calendarSnapshot.collectAsState()
    val updateState by viewModel.updateState.collectAsState()

    var currentTab by remember { mutableStateOf(StudioTab.SETUP) }
    var selectedWidget by remember { mutableStateOf(WidgetType.CLOCK_SCHEDULE) }
    var previewSize by remember { mutableStateOf(WidgetSizeClass.MEDIUM) }
    var previewBackdrop by remember { mutableStateOf(PreviewBackdrop.SLATE) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "WidgetCraft",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.3).sp
                        )
                        Text(
                            text = "Executive Minimalist Widgets · v${viewModel.currentVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.refreshTelemetry()
                        scope.launch {
                            snackbarHostState.showSnackbar("Calendar and widgets synced.")
                        }
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Sync widgets")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                NavigationBarItem(
                    selected = currentTab == StudioTab.SETUP,
                    onClick = { currentTab = StudioTab.SETUP },
                    icon = { Icon(Icons.Rounded.Widgets, contentDescription = null) },
                    label = { Text(StudioTab.SETUP.label) }
                )
                NavigationBarItem(
                    selected = currentTab == StudioTab.BRIEFING,
                    onClick = { currentTab = StudioTab.BRIEFING },
                    icon = { Icon(Icons.Rounded.EditNote, contentDescription = null) },
                    label = { Text(StudioTab.BRIEFING.label) }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        when (currentTab) {
            StudioTab.SETUP -> MinimalistSetupTab(
                state = state,
                stats = stats,
                calendar = calendar,
                updateState = updateState,
                selectedWidget = selectedWidget,
                onSelectWidget = { selectedWidget = it },
                previewSize = previewSize,
                onSelectPreviewSize = { previewSize = it },
                previewBackdrop = previewBackdrop,
                onSelectBackdrop = { previewBackdrop = it },
                viewModel = viewModel,
                onRequestCalendarPermission = onRequestCalendarPermission,
                onPinWidget = { type ->
                    val msg = viewModel.pinWidgetToHomeScreen(context, type)
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
                onShowMessage = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
                modifier = Modifier.padding(innerPadding)
            )

            StudioTab.BRIEFING -> ExecutiveBriefingTab(
                state = state,
                calendar = calendar,
                onRequestCalendarPermission = onRequestCalendarPermission,
                onSyncNow = {
                    viewModel.refreshTelemetry()
                    scope.launch { snackbarHostState.showSnackbar("Phone calendar refreshed.") }
                },
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
private fun MinimalistSetupTab(
    state: WidgetCraftState,
    stats: DeviceStatsSnapshot,
    calendar: CalendarSyncSnapshot,
    updateState: UpdateCheckState,
    selectedWidget: WidgetType,
    onSelectWidget: (WidgetType) -> Unit,
    previewSize: WidgetSizeClass,
    onSelectPreviewSize: (WidgetSizeClass) -> Unit,
    previewBackdrop: PreviewBackdrop,
    onSelectBackdrop: (PreviewBackdrop) -> Unit,
    viewModel: WidgetCraftViewModel,
    onRequestCalendarPermission: () -> Unit,
    onPinWidget: (WidgetType) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStyle = state.styleFor(selectedWidget)
    var showFineTune by remember { mutableStateOf(false) }
    var hexDialogTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    if (hexDialogTarget != null) {
        val (fieldLabel, initialHex) = hexDialogTarget!!
        HexColorDialog(
            title = "Custom $fieldLabel Color",
            initialHex = initialHex,
            onDismiss = { hexDialogTarget = null },
            onConfirm = { newHex ->
                viewModel.updateStyle(selectedWidget) { s ->
                    when (fieldLabel) {
                        "Background" -> s.copy(backgroundHex = newHex, useDynamicColor = false, presetId = "custom")
                        "Accent" -> s.copy(accentHex = newHex, useDynamicColor = false, presetId = "custom")
                        else -> s.copy(textHex = newHex, useDynamicColor = false, presetId = "custom")
                    }
                }
                hexDialogTarget = null
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Step 1: Phone Calendar Sync Banner (Effortless 1-tap connect)
        item {
            ExecutiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (calendar.hasPermission) {
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (calendar.hasPermission) Icons.Rounded.CheckCircle else Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = if (calendar.hasPermission) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (calendar.hasPermission) "Phone Calendar Synced" else "Sync Phone Calendar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (calendar.hasPermission) {
                                val count = calendar.systemEventCount
                                if (count == 0) "Connected · Clear for next 7 days"
                                else "$count upcoming ${if (count == 1) "event" else "events"} synced automatically"
                            } else {
                                "Show upcoming meetings live on your widget"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!calendar.hasPermission) {
                        Button(
                            onClick = onRequestCalendarPermission,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Connect", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        IconButton(onClick = { viewModel.refreshTelemetry() }) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Refresh calendar",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Step 2: Select Widget, Live Preview & One-Tap Add
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedWidget == type,
                            onClick = { onSelectWidget(type) },
                            label = {
                                Text(
                                    text = type.shortLabel,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                WidgetPreviewCanvas(
                    widgetType = selectedWidget,
                    sizeClass = previewSize,
                    backdrop = previewBackdrop,
                    state = state,
                    stats = stats,
                    calendar = calendar,
                    onToggleTodo = { viewModel.toggleTodo(it) },
                    onShuffleQuote = { viewModel.shuffleQuote() },
                    onToggleFlashlight = { viewModel.toggleFlashlightFromPreview() },
                    onConnectCalendarClick = onRequestCalendarPermission
                )

                // Compact size & backdrop strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            WidgetSizeClass.SMALL to "2×2",
                            WidgetSizeClass.MEDIUM to "4×2",
                            WidgetSizeClass.LARGE to "4×4"
                        ).forEach { (sizeClass, label) ->
                            FilterChip(
                                selected = previewSize == sizeClass,
                                onClick = { onSelectPreviewSize(sizeClass) },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PreviewBackdrop.entries.forEach { bg ->
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(bg.colors.last())
                                    .border(
                                        width = if (previewBackdrop == bg) 2.dp else 1.dp,
                                        color = if (previewBackdrop == bg) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.White.copy(alpha = 0.22f)
                                        },
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectBackdrop(bg) }
                            )
                        }
                    }
                }

                Button(
                    onClick = { onPinWidget(selectedWidget) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Add ${selectedWidget.label} to Home Screen",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Step 3: Business Theme Presets (always professional)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Business Theme",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ThemePresets.ALL) { preset ->
                        BusinessPresetTile(
                            preset = preset,
                            selected = activeStyle.presetId == preset.id,
                            onClick = { viewModel.applyPreset(selectedWidget, preset) }
                        )
                    }
                }
            }
        }

        // Optional Minimalist Fine-Tune Drawer (Collapsed by default for clean simplicity)
        item {
            ExecutiveCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFineTune = !showFineTune },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Fine-Tune Style", fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Opacity, corners, typography, 24h time & colors",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = if (showFineTune) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(visible = showFineTune) {
                    Column(
                        modifier = Modifier.padding(top = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Apply Theme to All Widgets", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = state.syncStyleGlobally,
                                onCheckedChange = { viewModel.setSyncStyleGlobally(it, selectedWidget) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("24-Hour Clock", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = activeStyle.use24HourFormat,
                                onCheckedChange = { use24 ->
                                    viewModel.updateStyle(selectedWidget) { it.copy(use24HourFormat = use24) }
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Hairline Border", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = activeStyle.showBorder,
                                onCheckedChange = { show ->
                                    viewModel.updateStyle(selectedWidget) { it.copy(showBorder = show) }
                                }
                            )
                        }

                        LabeledSlider(
                            label = "Opacity",
                            valueLabel = "${(activeStyle.opacity * 100).roundToInt()}%",
                            value = activeStyle.opacity,
                            valueRange = 0.25f..1.0f,
                            onValueChange = { opacity ->
                                viewModel.updateStyle(selectedWidget) { it.copy(opacity = opacity) }
                            }
                        )

                        LabeledSlider(
                            label = "Corner Radius",
                            valueLabel = "${activeStyle.cornerRadiusDp.roundToInt()} dp",
                            value = activeStyle.cornerRadiusDp,
                            valueRange = 0f..28f,
                            onValueChange = { radius ->
                                viewModel.updateStyle(selectedWidget) { it.copy(cornerRadiusDp = radius) }
                            }
                        )

                        LabeledSlider(
                            label = "Text Size",
                            valueLabel = "${(activeStyle.fontScale * 100).roundToInt()}%",
                            value = activeStyle.fontScale,
                            valueRange = 0.85f..1.20f,
                            onValueChange = { scale ->
                                viewModel.updateStyle(selectedWidget) { it.copy(fontScale = scale) }
                            }
                        )

                        Text("Typography", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WidgetFontStyle.entries.forEach { font ->
                                FilterChip(
                                    selected = activeStyle.fontStyle == font,
                                    onClick = {
                                        viewModel.updateStyle(selectedWidget) { it.copy(fontStyle = font) }
                                    },
                                    label = { Text(font.label.substringAfter(" "), fontSize = 12.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        ColorSwatchRow(
                            label = "Background",
                            selectedHex = activeStyle.backgroundHex,
                            swatches = BUSINESS_BG_SWATCHES,
                            onSelect = { hex ->
                                val isLight = hex.equals("#F8FAFC", true)
                                viewModel.updateStyle(selectedWidget) {
                                    it.copy(
                                        backgroundHex = hex,
                                        surfaceHex = if (isLight) "#E9EEF5" else "#171F2C",
                                        textHex = if (isLight) "#0F172A" else "#F8FAFC",
                                        secondaryTextHex = if (isLight) "#475569" else "#94A3B8",
                                        useDynamicColor = false,
                                        presetId = "custom"
                                    )
                                }
                            },
                            onCustomHexClick = { hexDialogTarget = "Background" to activeStyle.backgroundHex }
                        )

                        ColorSwatchRow(
                            label = "Accent",
                            selectedHex = activeStyle.accentHex,
                            swatches = BUSINESS_ACCENT_SWATCHES,
                            onSelect = { hex ->
                                viewModel.updateStyle(selectedWidget) {
                                    it.copy(accentHex = hex, useDynamicColor = false, presetId = "custom")
                                }
                            },
                            onCustomHexClick = { hexDialogTarget = "Accent" to activeStyle.accentHex }
                        )

                        ColorSwatchRow(
                            label = "Text",
                            selectedHex = activeStyle.textHex,
                            swatches = BUSINESS_TEXT_SWATCHES,
                            onSelect = { hex ->
                                viewModel.updateStyle(selectedWidget) {
                                    it.copy(textHex = hex, useDynamicColor = false, presetId = "custom")
                                }
                            },
                            onCustomHexClick = { hexDialogTarget = "Text" to activeStyle.textHex }
                        )
                    }
                }
            }
        }

        // App Updates (Manual GitHub Release check)
        item {
            val context = LocalContext.current
            AppUpdatesCard(
                currentVersion = viewModel.currentVersion,
                updateState = updateState,
                onCheckUpdates = { viewModel.checkForUpdates() },
                onDownloadAndInstall = {
                    viewModel.downloadAndInstallUpdate(context, onShowMessage)
                },
                onOpenGitHub = { url -> viewModel.openReleasePage(context, url) }
            )
        }

        // Concise resize tip footer
        item {
            Text(
                text = "Tip: Long-press any placed widget on your home screen to resize between 2×2, 4×2, and 4×4.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun AppUpdatesCard(
    currentVersion: String,
    updateState: UpdateCheckState,
    onCheckUpdates: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onOpenGitHub: (String) -> Unit
) {
    ExecutiveCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "App Updates",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = when (updateState) {
                        is UpdateCheckState.Idle -> "Installed v$currentVersion · GitHub Releases"
                        is UpdateCheckState.Checking -> "Checking GitHub for updates..."
                        is UpdateCheckState.UpToDate -> "Up to date · v${updateState.currentVersion}"
                        is UpdateCheckState.UpdateAvailable -> "v${updateState.release.versionName} available"
                        is UpdateCheckState.Error -> updateState.message
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = when (updateState) {
                        is UpdateCheckState.UpToDate -> MaterialTheme.colorScheme.tertiary
                        is UpdateCheckState.UpdateAvailable -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            when (updateState) {
                is UpdateCheckState.Checking -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp
                    )
                }
                else -> {
                    FilledTonalButton(
                        onClick = onCheckUpdates,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Check", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (updateState is UpdateCheckState.UpdateAvailable) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(Modifier.height(10.dp))
            Text(
                text = updateState.release.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = updateState.release.releaseNotes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (updateState.isDownloading) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { updateState.downloadProgress },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Downloading APK... ${(updateState.downloadProgress * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onDownloadAndInstall,
                    enabled = !updateState.isDownloading,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = when {
                            updateState.isDownloading -> "Downloading..."
                            updateState.downloadedApk != null -> "Install Update"
                            else -> "Download & Install"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedButton(
                    onClick = { onOpenGitHub(updateState.release.releasePageUrl) },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("GitHub")
                }
            }
        }
    }
}

@Composable
private fun ExecutiveBriefingTab(
    state: WidgetCraftState,
    calendar: CalendarSyncSnapshot,
    onRequestCalendarPermission: () -> Unit,
    onSyncNow: () -> Unit,
    viewModel: WidgetCraftViewModel,
    modifier: Modifier = Modifier
) {
    var newTaskText by remember { mutableStateOf("") }
    var noteDraft by remember(state.quickNote) { mutableStateOf(state.quickNote) }
    var customQuoteDraft by remember(state.customQuote) { mutableStateOf(state.customQuote) }
    var customAuthorDraft by remember(state.customQuoteAuthor) { mutableStateOf(state.customQuoteAuthor) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Synced Phone Calendar Agenda
        item {
            ExecutiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Phone Calendar · Upcoming",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (calendar.hasPermission) {
                        TextButton(onClick = onSyncNow) {
                            Text("Sync Now", fontSize = 12.sp)
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                when {
                    !calendar.hasPermission -> {
                        Text(
                            text = "Grant calendar read access to automatically mirror upcoming meetings on your Clock & Calendar widget.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onRequestCalendarPermission,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Connect Phone Calendar")
                        }
                    }
                    calendar.events.isEmpty() -> {
                        Text(
                            text = "Synced with your phone calendar. No upcoming meetings in the next 7 days.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {
                        calendar.events.forEachIndexed { idx, evt ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = evt.timeLabel,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(78.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = evt.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (evt.location.isNotBlank()) {
                                        Text(
                                            text = evt.location,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Minimalist Tasks
        item {
            ExecutiveCard(title = "Action Items") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTaskText,
                        onValueChange = { newTaskText = it },
                        placeholder = { Text("Add priority task...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            if (newTaskText.isNotBlank()) {
                                viewModel.addTodo(newTaskText)
                                newTaskText = ""
                            }
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add task")
                    }
                }
                Spacer(Modifier.height(8.dp))
                state.todos.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.toggleTodo(item.id) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (item.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (item.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = item.title,
                            textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (item.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.deleteTodo(item.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (state.todos.any { it.isCompleted }) {
                    TextButton(
                        onClick = { viewModel.clearCompletedTodos() },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Clear Completed")
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "2×2 Compact Widget Focus",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProductivitySmallMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.productivitySmallMode == mode,
                            onClick = { viewModel.setProductivitySmallMode(mode) },
                            label = { Text(mode.label, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Pinned Executive Note
        item {
            ExecutiveCard(title = "Pinned Note") {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    placeholder = { Text("Brief reminder pinned to your widget...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.updateQuickNote(noteDraft) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Save Note")
                }
            }
        }

        // Executive Daily Quote
        item {
            val activeQuote = state.activeQuote()
            ExecutiveCard(title = "Daily Quote") {
                Text(
                    text = "“${activeQuote.text}”",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "— ${activeQuote.author}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { viewModel.shuffleQuote() },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Next Executive Quote")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customQuoteDraft,
                    onValueChange = { customQuoteDraft = it },
                    label = { Text("Custom quote or motto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customAuthorDraft,
                        onValueChange = { customAuthorDraft = it },
                        label = { Text("Author") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { viewModel.updateCustomQuote(customQuoteDraft, customAuthorDraft) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Apply")
                    }
                }
            }
        }
    }
}

@Composable
private fun ExecutiveCard(
    title: String? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))
            }
            content()
        }
    }
}

@Composable
private fun BusinessPresetTile(
    preset: ThemePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = WidgetStyleResolver.parseHexColor(preset.style.backgroundHex, Color(0xFF0E131B))
    val accent = WidgetStyleResolver.parseHexColor(preset.style.accentHex, Color(0xFF60A5FA))
    val text = WidgetStyleResolver.parseHexColor(preset.style.textHex, Color.White)

    Column(
        modifier = Modifier
            .width(132.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(accent))
                Box(Modifier.size(10.dp).clip(CircleShape).background(text.copy(alpha = 0.8f)))
            }
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = preset.name,
            color = text,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            maxLines = 1
        )
        Text(
            text = preset.tagline,
            color = text.copy(alpha = 0.68f),
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    selectedHex: String,
    swatches: List<String>,
    onSelect: (String) -> Unit,
    onCustomHexClick: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            TextButton(onClick = onCustomHexClick, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text(selectedHex.uppercase(), fontSize = 11.5.sp)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            swatches.forEach { hex ->
                val color = WidgetStyleResolver.parseHexColor(hex, Color.Gray)
                val isSelected = selectedHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.24f),
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}

@Composable
private fun HexColorDialog(
    title: String,
    initialHex: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var input by remember { mutableStateOf(initialHex.removePrefix("#")) }
    val normalized = "#${input.trim().removePrefix("#")}"
    val isValid = normalized.matches(Regex("^#[0-9A-Fa-f]{6}$"))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 7) input = it },
                    label = { Text("HEX code (e.g. 0E131B)") },
                    prefix = { Text("#") },
                    singleLine = true,
                    isError = !isValid
                )
                if (isValid) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(WidgetStyleResolver.parseHexColor(normalized, Color.Gray))
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = isValid,
                onClick = { onConfirm(normalized.uppercase()) }
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

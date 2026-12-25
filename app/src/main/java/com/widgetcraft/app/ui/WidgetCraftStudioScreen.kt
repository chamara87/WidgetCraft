package com.widgetcraft.app.ui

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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.widgetcraft.app.model.ProductivitySmallMode
import com.widgetcraft.app.model.ThemePreset
import com.widgetcraft.app.model.ThemePresets
import com.widgetcraft.app.model.WidgetCraftState
import com.widgetcraft.app.model.WidgetFontStyle
import com.widgetcraft.app.model.WidgetStyleConfig
import com.widgetcraft.app.model.WidgetType
import com.widgetcraft.app.ui.components.PreviewBackdrop
import com.widgetcraft.app.ui.components.WidgetPreviewCanvas
import com.widgetcraft.app.widgets.common.WidgetSizeClass
import com.widgetcraft.app.widgets.common.WidgetStyleResolver
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class StudioTab(val label: String) {
    STUDIO("Studio"),
    CONTENT("Content"),
    WIDGETS("Add")
}

private val BG_SWATCHES = listOf("#0F172A", "#000000", "#170B2B", "#1C1412", "#062C2B", "#1E1B4B", "#F8FAFC", "#FFFBEB")
private val ACCENT_SWATCHES = listOf("#38BDF8", "#34D399", "#F472B6", "#F59E0B", "#A78BFA", "#FB7185", "#2563EB", "#22D3EE")
private val TEXT_SWATCHES = listOf("#F8FAFC", "#FFFFFF", "#FEF3C7", "#E0F2FE", "#0F172A", "#1E293B")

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
    val hasCalendarPermission by viewModel.hasCalendarPermission.collectAsState()

    var currentTab by remember { mutableStateOf(StudioTab.STUDIO) }
    var selectedWidget by remember { mutableStateOf(WidgetType.CLOCK_SCHEDULE) }
    var previewSize by remember { mutableStateOf(WidgetSizeClass.MEDIUM) }
    var previewBackdrop by remember { mutableStateOf(PreviewBackdrop.AURORA) }

    val events = remember(state.customEvents, state.clockStyle.use24HourFormat, hasCalendarPermission) {
        viewModel.getUpcomingEventsPreview(state.customEvents, state.clockStyle.use24HourFormat)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "WidgetCraft Studio",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Custom Android Home Screen Widgets",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.refreshTelemetry()
                        scope.launch {
                            snackbarHostState.showSnackbar("All home screen widgets synced.")
                        }
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Sync all widgets")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = currentTab == StudioTab.STUDIO,
                    onClick = { currentTab = StudioTab.STUDIO },
                    icon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                    label = { Text(StudioTab.STUDIO.label) }
                )
                NavigationBarItem(
                    selected = currentTab == StudioTab.CONTENT,
                    onClick = { currentTab = StudioTab.CONTENT },
                    icon = { Icon(Icons.Rounded.EditNote, contentDescription = null) },
                    label = { Text(StudioTab.CONTENT.label) }
                )
                NavigationBarItem(
                    selected = currentTab == StudioTab.WIDGETS,
                    onClick = { currentTab = StudioTab.WIDGETS },
                    icon = { Icon(Icons.Rounded.Widgets, contentDescription = null) },
                    label = { Text(StudioTab.WIDGETS.label) }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        when (currentTab) {
            StudioTab.STUDIO -> StudioCustomizerTab(
                state = state,
                selectedWidget = selectedWidget,
                onSelectWidget = { selectedWidget = it },
                previewSize = previewSize,
                onSelectPreviewSize = { previewSize = it },
                previewBackdrop = previewBackdrop,
                onSelectBackdrop = { previewBackdrop = it },
                stats = stats,
                events = events,
                viewModel = viewModel,
                onPinWidget = { type ->
                    val msg = viewModel.pinWidgetToHomeScreen(context, type)
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
                modifier = Modifier.padding(innerPadding)
            )

            StudioTab.CONTENT -> ContentManagerTab(
                state = state,
                hasCalendarPermission = hasCalendarPermission,
                onRequestCalendarPermission = onRequestCalendarPermission,
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )

            StudioTab.WIDGETS -> WidgetGalleryTab(
                onPinWidget = { type ->
                    val msg = viewModel.pinWidgetToHomeScreen(context, type)
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
                onSyncAll = {
                    viewModel.refreshTelemetry()
                    scope.launch { snackbarHostState.showSnackbar("Synced all widgets.") }
                },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
private fun StudioCustomizerTab(
    state: WidgetCraftState,
    selectedWidget: WidgetType,
    onSelectWidget: (WidgetType) -> Unit,
    previewSize: WidgetSizeClass,
    onSelectPreviewSize: (WidgetSizeClass) -> Unit,
    previewBackdrop: PreviewBackdrop,
    onSelectBackdrop: (PreviewBackdrop) -> Unit,
    stats: com.widgetcraft.app.data.DeviceStatsSnapshot,
    events: List<com.widgetcraft.app.model.ScheduleEvent>,
    viewModel: WidgetCraftViewModel,
    onPinWidget: (WidgetType) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStyle = state.styleFor(selectedWidget)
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
        // Widget Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedWidget == type,
                        onClick = { onSelectWidget(type) },
                        label = { Text(type.shortLabel, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Live Interactive Preview
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WidgetPreviewCanvas(
                    widgetType = selectedWidget,
                    sizeClass = previewSize,
                    backdrop = previewBackdrop,
                    state = state,
                    stats = stats,
                    events = events,
                    onToggleTodo = { viewModel.toggleTodo(it) },
                    onShuffleQuote = { viewModel.shuffleQuote() },
                    onToggleFlashlight = { viewModel.toggleFlashlightFromPreview() }
                )

                // Preview size & wallpaper controls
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
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(bg.colors.last())
                                    .border(
                                        width = if (previewBackdrop == bg) 2.5.dp else 1.dp,
                                        color = if (previewBackdrop == bg) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectBackdrop(bg) }
                            )
                        }
                    }
                }

                // Direct Pin CTA
                Button(
                    onClick = { onPinWidget(selectedWidget) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add ${selectedWidget.label} to Home Screen", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Sync Global Switch
        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sync Style Across All Widgets", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (state.syncStyleGlobally) {
                                "Edits apply to Clock, Stats, and Tasks together"
                            } else {
                                "Customizing ${selectedWidget.label} independently"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.syncStyleGlobally,
                        onCheckedChange = { viewModel.setSyncStyleGlobally(it, selectedWidget) }
                    )
                }
            }
        }

        // Curated Theme Presets
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Theme Presets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ThemePresets.ALL) { preset ->
                        ThemePresetCard(
                            preset = preset,
                            selected = activeStyle.presetId == preset.id,
                            onClick = { viewModel.applyPreset(selectedWidget, preset) }
                        )
                    }
                }
            }
        }

        // Color Palette Section
        item {
            StudioCard(title = "Colors") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Material You Dynamic Color", fontWeight = FontWeight.Medium)
                        Text(
                            text = "Auto-match your wallpaper palette (Android 12+)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = activeStyle.useDynamicColor,
                        onCheckedChange = { enabled ->
                            viewModel.updateStyle(selectedWidget) {
                                it.copy(useDynamicColor = enabled, presetId = if (enabled) "material_dynamic" else "custom")
                            }
                        }
                    )
                }

                if (!activeStyle.useDynamicColor) {
                    Spacer(Modifier.height(10.dp))
                    ColorSwatchRow(
                        label = "Background",
                        selectedHex = activeStyle.backgroundHex,
                        swatches = BG_SWATCHES,
                        onSelect = { hex ->
                            val isLight = hex.equals("#F8FAFC", true) || hex.equals("#FFFBEB", true)
                            viewModel.updateStyle(selectedWidget) {
                                it.copy(
                                    backgroundHex = hex,
                                    surfaceHex = if (isLight) "#E2E8F0" else "#1E293B",
                                    textHex = if (isLight) "#0F172A" else "#F8FAFC",
                                    secondaryTextHex = if (isLight) "#475569" else "#94A3B8",
                                    presetId = "custom"
                                )
                            }
                        },
                        onCustomHexClick = { hexDialogTarget = "Background" to activeStyle.backgroundHex }
                    )
                    Spacer(Modifier.height(10.dp))
                    ColorSwatchRow(
                        label = "Accent",
                        selectedHex = activeStyle.accentHex,
                        swatches = ACCENT_SWATCHES,
                        onSelect = { hex ->
                            viewModel.updateStyle(selectedWidget) {
                                it.copy(accentHex = hex, presetId = "custom")
                            }
                        },
                        onCustomHexClick = { hexDialogTarget = "Accent" to activeStyle.accentHex }
                    )
                    Spacer(Modifier.height(10.dp))
                    ColorSwatchRow(
                        label = "Text",
                        selectedHex = activeStyle.textHex,
                        swatches = TEXT_SWATCHES,
                        onSelect = { hex ->
                            viewModel.updateStyle(selectedWidget) {
                                it.copy(textHex = hex, presetId = "custom")
                            }
                        },
                        onCustomHexClick = { hexDialogTarget = "Text" to activeStyle.textHex }
                    )
                }
            }
        }

        // Geometry & Transparency
        item {
            StudioCard(title = "Glass, Corners & Typography") {
                LabeledSlider(
                    label = "Background Opacity",
                    valueLabel = "${(activeStyle.opacity * 100).roundToInt()}%",
                    value = activeStyle.opacity,
                    valueRange = 0.15f..1.0f,
                    onValueChange = { opacity ->
                        viewModel.updateStyle(selectedWidget) { it.copy(opacity = opacity) }
                    }
                )
                Spacer(Modifier.height(6.dp))
                LabeledSlider(
                    label = "Corner Radius",
                    valueLabel = "${activeStyle.cornerRadiusDp.roundToInt()} dp",
                    value = activeStyle.cornerRadiusDp,
                    valueRange = 0f..32f,
                    onValueChange = { radius ->
                        viewModel.updateStyle(selectedWidget) { it.copy(cornerRadiusDp = radius) }
                    }
                )
                Spacer(Modifier.height(6.dp))
                LabeledSlider(
                    label = "Font Scale",
                    valueLabel = "${(activeStyle.fontScale * 100).roundToInt()}%",
                    value = activeStyle.fontScale,
                    valueRange = 0.85f..1.25f,
                    onValueChange = { scale ->
                        viewModel.updateStyle(selectedWidget) { it.copy(fontScale = scale) }
                    }
                )

                Spacer(Modifier.height(10.dp))
                Text("Font Family", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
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
                            label = { Text(font.label, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Subtle Glass Border", fontWeight = FontWeight.Medium)
                    Switch(
                        checked = activeStyle.showBorder,
                        onCheckedChange = { show ->
                            viewModel.updateStyle(selectedWidget) { it.copy(showBorder = show) }
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("24-Hour Clock Format", fontWeight = FontWeight.Medium)
                    Switch(
                        checked = activeStyle.use24HourFormat,
                        onCheckedChange = { use24 ->
                            viewModel.updateStyle(selectedWidget) { it.copy(use24HourFormat = use24) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContentManagerTab(
    state: WidgetCraftState,
    hasCalendarPermission: Boolean,
    onRequestCalendarPermission: () -> Unit,
    viewModel: WidgetCraftViewModel,
    modifier: Modifier = Modifier
) {
    var newTaskText by remember { mutableStateOf("") }
    var noteDraft by remember(state.quickNote) { mutableStateOf(state.quickNote) }
    var customQuoteDraft by remember(state.customQuote) { mutableStateOf(state.customQuote) }
    var customAuthorDraft by remember(state.customQuoteAuthor) { mutableStateOf(state.customQuoteAuthor) }
    var eventTitle by remember { mutableStateOf("") }
    var eventTime by remember { mutableStateOf("") }
    var eventLocation by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // To-Do Manager
        item {
            StudioCard(title = "To-Do Checklist (Interactive on Home Screen)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTaskText,
                        onValueChange = { newTaskText = it },
                        placeholder = { Text("Add a new task...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            if (newTaskText.isNotBlank()) {
                                viewModel.addTodo(newTaskText)
                                newTaskText = ""
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add")
                    }
                }
                Spacer(Modifier.height(10.dp))
                state.todos.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { viewModel.toggleTodo(item.id) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (item.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (item.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = item.title,
                            textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (item.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.deleteTodo(item.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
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

                Spacer(Modifier.height(6.dp))
                Text("Small 2×2 Widget Display Mode", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProductivitySmallMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.productivitySmallMode == mode,
                            onClick = { viewModel.setProductivitySmallMode(mode) },
                            label = { Text(mode.label, fontSize = 11.5.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Quick Note Editor
        item {
            StudioCard(title = "Pinned Quick Note") {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    placeholder = { Text("Write a reminder or quick note...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.updateQuickNote(noteDraft) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Save Note to Widget")
                }
            }
        }

        // Daily Quote
        item {
            val activeQuote = state.activeQuote()
            StudioCard(title = "Daily Quote") {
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
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Shuffle Built-in Quote")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customQuoteDraft,
                    onValueChange = { customQuoteDraft = it },
                    label = { Text("Or write your own quote") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = customAuthorDraft,
                    onValueChange = { customAuthorDraft = it },
                    label = { Text("Author (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.updateCustomQuote(customQuoteDraft, customAuthorDraft) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Apply Custom Quote")
                }
            }
        }

        // Schedule & Calendar Sync
        item {
            StudioCard(title = "Calendar & Upcoming Schedule") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Phone Calendar Sync", fontWeight = FontWeight.Medium)
                        Text(
                            text = if (hasCalendarPermission) {
                                "Connected — upcoming events appear automatically"
                            } else {
                                "Optional: grant read access to show phone calendar events"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!hasCalendarPermission) {
                        FilledTonalButton(onClick = onRequestCalendarPermission) {
                            Text("Enable")
                        }
                    } else {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "Connected",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Custom Schedule Events", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = eventTime,
                        onValueChange = { eventTime = it },
                        label = { Text("Time") },
                        placeholder = { Text("15:30") },
                        singleLine = true,
                        modifier = Modifier.width(96.dp)
                    )
                    OutlinedTextField(
                        value = eventTitle,
                        onValueChange = { eventTitle = it },
                        label = { Text("Event title") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = eventLocation,
                        onValueChange = { eventLocation = it },
                        label = { Text("Location (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(onClick = {
                        if (eventTitle.isNotBlank()) {
                            viewModel.addScheduleEvent(eventTitle, eventTime, eventLocation)
                            eventTitle = ""
                            eventTime = ""
                            eventLocation = ""
                        }
                    }) {
                        Icon(Icons.Rounded.Event, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }

                Spacer(Modifier.height(8.dp))
                state.customEvents.forEach { evt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = evt.timeLabel,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(64.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(evt.title, fontWeight = FontWeight.Medium)
                            if (evt.location.isNotBlank()) {
                                Text(
                                    evt.location,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.deleteScheduleEvent(evt.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetGalleryTab(
    onPinWidget: (WidgetType) -> Unit,
    onSyncAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Place Widgets on Home Screen",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Every widget adapts automatically when you resize it between 2×2 (Small), 4×2 (Medium), and 4×4 (Large).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        val items = listOf(
            Triple(
                WidgetType.CLOCK_SCHEDULE,
                "Live Clock, Date & Schedule",
                "Zero-lag live digital clock, greeting, 7-day mini calendar strip, and synced upcoming agenda."
            ),
            Triple(
                WidgetType.DEVICE_STATS,
                "Device Stats & Quick Toggles",
                "Real-time battery %, temperature, storage & RAM progress bars, plus interactive Flashlight, Wi-Fi, Bluetooth & Volume controls."
            ),
            Triple(
                WidgetType.PRODUCTIVITY,
                "To-Do List, Quick Notes & Daily Quote",
                "Check off tasks directly from your home screen, view pinned notes, and shuffle daily quotes with one tap."
            )
        )

        items(items) { (type, title, desc) ->
            StudioCard {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onPinWidget(type) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Pin to Home Screen")
                }
            }
        }

        item {
            StudioCard(title = "Manual Launcher Instructions") {
                Text(
                    text = "1. Long-press any empty space on your phone's home screen.\n" +
                        "2. Tap Widgets → scroll to WidgetCraft.\n" +
                        "3. Drag any widget onto your home screen.\n" +
                        "4. Long-press the placed widget to resize between 2×2, 4×2, and 4×4.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onSyncAll,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Force Refresh All Widgets")
                }
            }
        }
    }
}

@Composable
private fun StudioCard(
    title: String? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
            }
            content()
        }
    }
}

@Composable
private fun ThemePresetCard(
    preset: ThemePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = WidgetStyleResolver.parseHexColor(preset.style.backgroundHex, Color(0xFF0F172A))
    val accent = WidgetStyleResolver.parseHexColor(preset.style.accentHex, Color(0xFF38BDF8))
    val text = WidgetStyleResolver.parseHexColor(preset.style.textHex, Color.White)

    Column(
        modifier = Modifier
            .width(138.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(16.dp)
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
                Box(Modifier.size(12.dp).clip(CircleShape).background(accent))
                Box(Modifier.size(12.dp).clip(CircleShape).background(text.copy(alpha = 0.85f)))
            }
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = preset.name,
            color = text,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1
        )
        Text(
            text = preset.tagline,
            color = text.copy(alpha = 0.7f),
            fontSize = 10.5.sp,
            maxLines = 2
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
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
            TextButton(onClick = onCustomHexClick, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text(selectedHex.uppercase(), fontSize = 12.sp)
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
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f),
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
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                valueLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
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
                    label = { Text("HEX code (e.g. 0F172A)") },
                    prefix = { Text("#") },
                    singleLine = true,
                    isError = !isValid
                )
                if (isValid) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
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

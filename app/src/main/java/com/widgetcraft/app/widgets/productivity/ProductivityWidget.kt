package com.widgetcraft.app.widgets.productivity

import android.content.Context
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
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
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
import androidx.glance.text.FontStyle
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.widgetcraft.app.MainActivity
import com.widgetcraft.app.R
import com.widgetcraft.app.data.WidgetPreferencesRepository
import com.widgetcraft.app.model.ProductivitySmallMode
import com.widgetcraft.app.model.TodoItem
import com.widgetcraft.app.model.WidgetCraftState
import com.widgetcraft.app.model.WidgetStyleConfig
import com.widgetcraft.app.widgets.common.ResolvedWidgetColors
import com.widgetcraft.app.widgets.common.WidgetBreakpoints
import com.widgetcraft.app.widgets.common.WidgetSizeClass
import com.widgetcraft.app.widgets.common.WidgetStyleResolver
import com.widgetcraft.app.widgets.common.classifyWidgetSize

private val PROD_REFRESH_KEY = longPreferencesKey("prod_refresh_tick")
private val TODO_ID_KEY = ActionParameters.Key<String>("todo_id")

class ProductivityWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Responsive(WidgetBreakpoints.ALL)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = WidgetPreferencesRepository(context)
        val initialState = repo.getState()

        provideContent {
            val state by repo.stateFlow.collectAsState(initial = initialState)
            @Suppress("UNUSED_VARIABLE")
            val refreshTick = currentState(PROD_REFRESH_KEY) ?: 0L

            val size = LocalSize.current
            val style = state.productivityStyle
            val colors = WidgetStyleResolver.resolveColors(context, style)

            ProductivityContent(
                size = size,
                state = state,
                style = style,
                colors = colors
            )
        }
    }

    companion object {
        suspend fun forceRefreshAll(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(ProductivityWidget::class.java)
            val now = System.currentTimeMillis()
            ids.forEach { id ->
                updateAppWidgetState(context, id) { prefs ->
                    prefs[PROD_REFRESH_KEY] = now
                }
                ProductivityWidget().update(context, id)
            }
        }
    }
}

@Composable
private fun ProductivityContent(
    size: DpSize,
    state: WidgetCraftState,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors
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
            WidgetSizeClass.SMALL -> SmallProductivityLayout(state, style, colors)
            WidgetSizeClass.MEDIUM -> MediumProductivityLayout(state, style, colors)
            WidgetSizeClass.LARGE -> LargeProductivityLayout(state, style, colors)
        }
    }
}

@Composable
private fun SmallProductivityLayout(
    state: WidgetCraftState,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors
) {
    val fontFamily = WidgetStyleResolver.glanceFontFamily(style.fontStyle)
    when (state.productivitySmallMode) {
        ProductivitySmallMode.TODOS -> {
            val doneCount = state.todos.count { it.isCompleted }
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = "TASKS $doneCount/${state.todos.size}",
                        style = TextStyle(
                            color = ColorProvider(colors.accent),
                            fontSize = (10f * style.fontScale).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Image(
                        provider = ImageProvider(R.drawable.ic_add),
                        contentDescription = "Add task",
                        colorFilter = ColorFilter.tint(ColorProvider(colors.accent)),
                        modifier = GlanceModifier
                            .size(16.dp)
                            .clickable(actionStartActivity<MainActivity>())
                    )
                }
                Spacer(GlanceModifier.height(6.dp))
                val visible = state.todos.take(3)
                if (visible.isEmpty()) {
                    Text(
                        text = "All caught up!",
                        style = TextStyle(
                            color = ColorProvider(colors.secondaryText),
                            fontSize = (11.5f * style.fontScale).sp,
                            fontFamily = fontFamily
                        )
                    )
                } else {
                    visible.forEachIndexed { idx, item ->
                        if (idx > 0) Spacer(GlanceModifier.height(5.dp))
                        TodoRowItem(item = item, style = style, colors = colors, compact = true)
                    }
                }
            }
        }

        ProductivitySmallMode.NOTE -> {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Text(
                    text = "QUICK NOTE",
                    style = TextStyle(
                        color = ColorProvider(colors.accent),
                        fontSize = (10f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    )
                )
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = state.quickNote.ifBlank { "Tap to write a quick note..." },
                    style = TextStyle(
                        color = ColorProvider(colors.text),
                        fontSize = (12f * style.fontScale).sp,
                        fontFamily = fontFamily
                    ),
                    maxLines = 5
                )
            }
        }

        ProductivitySmallMode.QUOTE -> {
            val quote = state.activeQuote()
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = "DAILY QUOTE",
                        style = TextStyle(
                            color = ColorProvider(colors.accent),
                            fontSize = (10f * style.fontScale).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Image(
                        provider = ImageProvider(R.drawable.ic_shuffle),
                        contentDescription = "Next quote",
                        colorFilter = ColorFilter.tint(ColorProvider(colors.secondaryText)),
                        modifier = GlanceModifier
                            .size(16.dp)
                            .clickable(actionRunCallback<ShuffleQuoteAction>())
                    )
                }
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = "“${quote.text}”",
                    style = TextStyle(
                        color = ColorProvider(colors.text),
                        fontSize = (11.5f * style.fontScale).sp,
                        fontStyle = FontStyle.Italic,
                        fontFamily = fontFamily
                    ),
                    maxLines = 4
                )
                Spacer(GlanceModifier.defaultWeight())
                Text(
                    text = "— ${quote.author}",
                    style = TextStyle(
                        color = ColorProvider(colors.secondaryText),
                        fontSize = (10f * style.fontScale).sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MediumProductivityLayout(
    state: WidgetCraftState,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors
) {
    val fontFamily = WidgetStyleResolver.glanceFontFamily(style.fontStyle)
    val doneCount = state.todos.count { it.isCompleted }
    val quote = state.activeQuote()
    val cardBg = WidgetStyleResolver.createPillBitmap(
        widthPx = 280,
        heightPx = 150,
        fillColor = colors.surface,
        alpha = 0.72f,
        cornerRadiusPx = 22f
    )

    Row(modifier = GlanceModifier.fillMaxSize()) {
        // Left: Interactive To-Do Checklist
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight()
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = "TASKS · $doneCount/${state.todos.size}",
                    style = TextStyle(
                        color = ColorProvider(colors.accent),
                        fontSize = (10f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Image(
                    provider = ImageProvider(R.drawable.ic_add),
                    contentDescription = "Add",
                    colorFilter = ColorFilter.tint(ColorProvider(colors.accent)),
                    modifier = GlanceModifier
                        .size(16.dp)
                        .clickable(actionStartActivity<MainActivity>())
                )
            }
            Spacer(GlanceModifier.height(6.dp))
            val visible = state.todos.take(3)
            if (visible.isEmpty()) {
                Text(
                    text = "No tasks yet. Tap + to add.",
                    style = TextStyle(
                        color = ColorProvider(colors.secondaryText),
                        fontSize = (11f * style.fontScale).sp,
                        fontFamily = fontFamily
                    )
                )
            } else {
                visible.forEachIndexed { idx, item ->
                    if (idx > 0) Spacer(GlanceModifier.height(5.dp))
                    TodoRowItem(item = item, style = style, colors = colors, compact = true)
                }
            }
        }

        Spacer(GlanceModifier.width(10.dp))

        // Right: Note + Daily Quote Card
        Column(
            modifier = GlanceModifier
                .width(136.dp)
                .fillMaxHeight()
                .background(ImageProvider(cardBg), contentScale = ContentScale.FillBounds)
                .padding(9.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = "QUOTE",
                    style = TextStyle(
                        color = ColorProvider(colors.accent),
                        fontSize = (9.5f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Image(
                    provider = ImageProvider(R.drawable.ic_shuffle),
                    contentDescription = "Shuffle quote",
                    colorFilter = ColorFilter.tint(ColorProvider(colors.secondaryText)),
                    modifier = GlanceModifier
                        .size(15.dp)
                        .clickable(actionRunCallback<ShuffleQuoteAction>())
                )
            }
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = "“${quote.text}”",
                style = TextStyle(
                    color = ColorProvider(colors.text),
                    fontSize = (10.5f * style.fontScale).sp,
                    fontStyle = FontStyle.Italic,
                    fontFamily = fontFamily
                ),
                maxLines = 3
            )
            Spacer(GlanceModifier.defaultWeight())
            Text(
                text = "— ${quote.author}",
                style = TextStyle(
                    color = ColorProvider(colors.secondaryText),
                    fontSize = (9.5f * style.fontScale).sp,
                    fontFamily = fontFamily
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LargeProductivityLayout(
    state: WidgetCraftState,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors
) {
    val fontFamily = WidgetStyleResolver.glanceFontFamily(style.fontStyle)
    val doneCount = state.todos.count { it.isCompleted }
    val quote = state.activeQuote()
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
                text = "FOCUS BOARD · $doneCount/${state.todos.size} DONE",
                style = TextStyle(
                    color = ColorProvider(colors.accent),
                    fontSize = (11f * style.fontScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Image(
                provider = ImageProvider(R.drawable.ic_add),
                contentDescription = "Manage tasks",
                colorFilter = ColorFilter.tint(ColorProvider(colors.accent)),
                modifier = GlanceModifier
                    .size(18.dp)
                    .clickable(actionStartActivity<MainActivity>())
            )
        }

        Spacer(GlanceModifier.height(8.dp))

        // Interactive To-Do Items
        val visible = state.todos.take(4)
        if (visible.isEmpty()) {
            Text(
                text = "All tasks completed! Tap + to add new ones.",
                style = TextStyle(
                    color = ColorProvider(colors.secondaryText),
                    fontSize = (12f * style.fontScale).sp,
                    fontFamily = fontFamily
                )
            )
        } else {
            visible.forEachIndexed { idx, item ->
                if (idx > 0) Spacer(GlanceModifier.height(5.dp))
                TodoRowItem(item = item, style = style, colors = colors, compact = false)
            }
        }

        Spacer(GlanceModifier.height(10.dp))

        // Pinned Quick Note Card
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ImageProvider(cardBg), contentScale = ContentScale.FillBounds)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = "QUICK NOTE",
                style = TextStyle(
                    color = ColorProvider(colors.accent),
                    fontSize = (9.5f * style.fontScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                )
            )
            Spacer(GlanceModifier.height(3.dp))
            Text(
                text = state.quickNote.ifBlank { "Tap to pin a note here..." },
                style = TextStyle(
                    color = ColorProvider(colors.text),
                    fontSize = (11.5f * style.fontScale).sp,
                    fontFamily = fontFamily
                ),
                maxLines = 2
            )
        }

        Spacer(GlanceModifier.defaultWeight())

        // Daily Quote Banner
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ImageProvider(cardBg), contentScale = ContentScale.FillBounds)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "“${quote.text}”",
                    style = TextStyle(
                        color = ColorProvider(colors.text),
                        fontSize = (11f * style.fontScale).sp,
                        fontStyle = FontStyle.Italic,
                        fontFamily = fontFamily
                    ),
                    maxLines = 2
                )
                Text(
                    text = "— ${quote.author}",
                    style = TextStyle(
                        color = ColorProvider(colors.secondaryText),
                        fontSize = (9.5f * style.fontScale).sp,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1
                )
            }
            Spacer(GlanceModifier.width(8.dp))
            Image(
                provider = ImageProvider(R.drawable.ic_shuffle),
                contentDescription = "Next quote",
                colorFilter = ColorFilter.tint(ColorProvider(colors.accent)),
                modifier = GlanceModifier
                    .size(18.dp)
                    .clickable(actionRunCallback<ShuffleQuoteAction>())
            )
        }
    }
}

@Composable
private fun TodoRowItem(
    item: TodoItem,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    compact: Boolean
) {
    val fontFamily = WidgetStyleResolver.glanceFontFamily(style.fontStyle)
    val rowBg = WidgetStyleResolver.createPillBitmap(
        widthPx = 320,
        heightPx = 64,
        fillColor = colors.surface,
        alpha = if (item.isCompleted) 0.42f else 0.72f,
        cornerRadiusPx = 18f
    )
    val textColor = if (item.isCompleted) colors.secondaryText else colors.text

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(ImageProvider(rowBg), contentScale = ContentScale.FillBounds)
            .clickable(
                actionRunCallback<ToggleTodoAction>(
                    actionParametersOf(TODO_ID_KEY to item.id)
                )
            )
            .padding(horizontal = 8.dp, vertical = if (compact) 5.dp else 6.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Image(
            provider = ImageProvider(if (item.isCompleted) R.drawable.ic_check_on else R.drawable.ic_check_off),
            contentDescription = if (item.isCompleted) "Completed" else "Incomplete",
            colorFilter = ColorFilter.tint(
                ColorProvider(if (item.isCompleted) colors.accent else colors.secondaryText)
            ),
            modifier = GlanceModifier.size(if (compact) 15.dp else 17.dp)
        )
        Spacer(GlanceModifier.width(7.dp))
        Text(
            text = item.title,
            style = TextStyle(
                color = ColorProvider(textColor),
                fontSize = ((if (compact) 11f else 12f) * style.fontScale).sp,
                fontWeight = if (item.isCompleted) FontWeight.Normal else FontWeight.Medium,
                textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                fontFamily = fontFamily
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
    }
}

class ToggleTodoAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val todoId = parameters[TODO_ID_KEY] ?: return
        val repo = WidgetPreferencesRepository(context)
        repo.toggleTodo(todoId)
        ProductivityWidget.forceRefreshAll(context)
    }
}

class ShuffleQuoteAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val repo = WidgetPreferencesRepository(context)
        repo.shuffleQuote()
        ProductivityWidget.forceRefreshAll(context)
    }
}

class ProductivityWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ProductivityWidget()
}

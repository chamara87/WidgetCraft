package com.widgetcraft.app.widgets.clock

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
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
import com.widgetcraft.app.data.CalendarSyncSnapshot
import com.widgetcraft.app.data.DeviceInfoProvider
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val CLOCK_REFRESH_KEY = longPreferencesKey("clock_refresh_tick")

class ClockScheduleWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Responsive(WidgetBreakpoints.ALL)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = WidgetPreferencesRepository(context)
        val initialState = repo.getState()

        provideContent {
            val state by repo.stateFlow.collectAsState(initial = initialState)
            @Suppress("UNUSED_VARIABLE")
            val refreshTick = currentState(CLOCK_REFRESH_KEY) ?: 0L

            val size = LocalSize.current
            val style = state.clockStyle
            val colors = WidgetStyleResolver.resolveColors(context, style)
            val calendarSnapshot = DeviceInfoProvider.readCalendarSyncSnapshot(
                context = context,
                customEvents = state.customEvents,
                use24HourFormat = style.use24HourFormat,
                maxCount = 5
            )

            ClockScheduleContent(
                size = size,
                style = style,
                colors = colors,
                calendar = calendarSnapshot
            )
        }
    }

    companion object {
        suspend fun forceRefreshAll(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(ClockScheduleWidget::class.java)
            val now = System.currentTimeMillis()
            ids.forEach { id ->
                updateAppWidgetState(context, id) { prefs ->
                    prefs[CLOCK_REFRESH_KEY] = now
                }
                ClockScheduleWidget().update(context, id)
            }
        }
    }
}

@Composable
private fun ClockScheduleContent(
    size: DpSize,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    calendar: CalendarSyncSnapshot
) {
    val context = LocalContext.current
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
            WidgetSizeClass.SMALL -> SmallClockLayout(context, style, colors, calendar)
            WidgetSizeClass.MEDIUM -> MediumClockLayout(context, style, colors, calendar)
            WidgetSizeClass.LARGE -> LargeClockLayout(context, style, colors, calendar)
        }
    }
}

@Composable
private fun LiveTextClock(
    context: Context,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    textSizeSp: Float
) {
    val remoteViews = RemoteViews(context.packageName, WidgetStyleResolver.clockLayoutRes(style.fontStyle))
    val format = if (style.use24HourFormat) "HH:mm" else "h:mm"
    remoteViews.setCharSequence(R.id.widget_text_clock, "setFormat12Hour", format)
    remoteViews.setCharSequence(R.id.widget_text_clock, "setFormat24Hour", format)
    remoteViews.setTextColor(R.id.widget_text_clock, colors.text.toArgb())
    remoteViews.setTextViewTextSize(
        R.id.widget_text_clock,
        TypedValue.COMPLEX_UNIT_SP,
        textSizeSp * style.fontScale
    )
    AndroidRemoteViews(remoteViews = remoteViews)
}

@Composable
private fun SmallClockLayout(
    context: Context,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    calendar: CalendarSyncSnapshot
) {
    val fontFamily = WidgetStyleResolver.glanceFontFamily(style.fontStyle)
    val dateLabel = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())
    val nextEvent = calendar.events.firstOrNull()
    val pillBitmap = WidgetStyleResolver.createPillBitmap(
        fillColor = colors.surface,
        alpha = 0.80f,
        cornerRadiusPx = 16f
    )

    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = dateLabel.uppercase(Locale.getDefault()),
            style = TextStyle(
                color = ColorProvider(colors.accent),
                fontSize = (9.5f * style.fontScale).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            ),
            maxLines = 1
        )
        Spacer(GlanceModifier.height(2.dp))
        LiveTextClock(context = context, style = style, colors = colors, textSizeSp = 31f)
        Spacer(GlanceModifier.defaultWeight())

        when {
            nextEvent != null -> {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ImageProvider(pillBitmap), contentScale = ContentScale.FillBounds)
                        .clickable(actionRunCallback<OpenCalendarAppAction>())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = nextEvent.timeLabel,
                        style = TextStyle(
                            color = ColorProvider(colors.accent),
                            fontSize = (10f * style.fontScale).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        ),
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.width(5.dp))
                    Text(
                        text = nextEvent.title,
                        style = TextStyle(
                            color = ColorProvider(colors.text),
                            fontSize = (10f * style.fontScale).sp,
                            fontFamily = fontFamily
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                }
            }
            !calendar.hasPermission -> {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ImageProvider(pillBitmap), contentScale = ContentScale.FillBounds)
                        .clickable(actionStartActivity<MainActivity>())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = "Connect Calendar",
                        style = TextStyle(
                            color = ColorProvider(colors.accent),
                            fontSize = (10f * style.fontScale).sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = fontFamily
                        ),
                        maxLines = 1
                    )
                }
            }
            else -> {
                Text(
                    text = "No upcoming events",
                    style = TextStyle(
                        color = ColorProvider(colors.secondaryText),
                        fontSize = (10.5f * style.fontScale).sp,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MediumClockLayout(
    context: Context,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    calendar: CalendarSyncSnapshot
) {
    val fontFamily = WidgetStyleResolver.glanceFontFamily(style.fontStyle)
    val dayOfWeek = SimpleDateFormat("EEEE", Locale.getDefault()).format(Date())
    val monthDay = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date())

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxHeight()
                .width(118.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = dayOfWeek.uppercase(Locale.getDefault()),
                style = TextStyle(
                    color = ColorProvider(colors.accent),
                    fontSize = (9.5f * style.fontScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                ),
                maxLines = 1
            )
            Spacer(GlanceModifier.height(2.dp))
            LiveTextClock(context = context, style = style, colors = colors, textSizeSp = 34f)
            Spacer(GlanceModifier.height(2.dp))
            Text(
                text = monthDay,
                style = TextStyle(
                    color = ColorProvider(colors.secondaryText),
                    fontSize = (12f * style.fontScale).sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily
                ),
                maxLines = 1
            )
        }

        Spacer(GlanceModifier.width(12.dp))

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
                Image(
                    provider = ImageProvider(R.drawable.ic_calendar),
                    contentDescription = "Calendar",
                    colorFilter = ColorFilter.tint(ColorProvider(colors.accent)),
                    modifier = GlanceModifier.size(13.dp)
                )
                Spacer(GlanceModifier.width(5.dp))
                Text(
                    text = "AGENDA",
                    style = TextStyle(
                        color = ColorProvider(colors.secondaryText),
                        fontSize = (9.5f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Image(
                    provider = ImageProvider(R.drawable.ic_refresh),
                    contentDescription = "Sync calendar",
                    colorFilter = ColorFilter.tint(ColorProvider(colors.secondaryText)),
                    modifier = GlanceModifier
                        .size(15.dp)
                        .clickable(actionRunCallback<RefreshClockAction>())
                )
            }
            Spacer(GlanceModifier.height(6.dp))

            val pillBitmap = WidgetStyleResolver.createPillBitmap(
                fillColor = colors.surface,
                alpha = 0.78f,
                cornerRadiusPx = 16f
            )

            when {
                calendar.events.isNotEmpty() -> {
                    calendar.events.take(2).forEachIndexed { idx, event ->
                        if (idx > 0) Spacer(GlanceModifier.height(5.dp))
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(ImageProvider(pillBitmap), contentScale = ContentScale.FillBounds)
                                .clickable(actionRunCallback<OpenCalendarAppAction>())
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Vertical.CenterVertically
                        ) {
                            Text(
                                text = event.timeLabel,
                                style = TextStyle(
                                    color = ColorProvider(colors.accent),
                                    fontSize = (10f * style.fontScale).sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = fontFamily
                                ),
                                maxLines = 1
                            )
                            Spacer(GlanceModifier.width(7.dp))
                            Text(
                                text = event.title,
                                style = TextStyle(
                                    color = ColorProvider(colors.text),
                                    fontSize = (11f * style.fontScale).sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = fontFamily
                                ),
                                maxLines = 1,
                                modifier = GlanceModifier.defaultWeight()
                            )
                        }
                    }
                }
                !calendar.hasPermission -> {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(ImageProvider(pillBitmap), contentScale = ContentScale.FillBounds)
                            .clickable(actionStartActivity<MainActivity>())
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        Text(
                            text = "Tap to sync Phone Calendar",
                            style = TextStyle(
                                color = ColorProvider(colors.accent),
                                fontSize = (11f * style.fontScale).sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = fontFamily
                            ),
                            maxLines = 1
                        )
                    }
                }
                else -> {
                    Text(
                        text = "Clear schedule · Next 7 days",
                        style = TextStyle(
                            color = ColorProvider(colors.secondaryText),
                            fontSize = (11f * style.fontScale).sp,
                            fontFamily = fontFamily
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LargeClockLayout(
    context: Context,
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors,
    calendar: CalendarSyncSnapshot
) {
    val fontFamily = WidgetStyleResolver.glanceFontFamily(style.fontStyle)
    val fullDate = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())

    Column(modifier = GlanceModifier.fillMaxSize()) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.Top
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                LiveTextClock(context = context, style = style, colors = colors, textSizeSp = 38f)
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = fullDate,
                    style = TextStyle(
                        color = ColorProvider(colors.secondaryText),
                        fontSize = (12.5f * style.fontScale).sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1
                )
            }
            Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                Image(
                    provider = ImageProvider(R.drawable.ic_refresh),
                    contentDescription = "Sync calendar",
                    colorFilter = ColorFilter.tint(ColorProvider(colors.secondaryText)),
                    modifier = GlanceModifier
                        .size(19.dp)
                        .clickable(actionRunCallback<RefreshClockAction>())
                )
                Spacer(GlanceModifier.width(8.dp))
                Image(
                    provider = ImageProvider(R.drawable.ic_settings),
                    contentDescription = "Settings",
                    colorFilter = ColorFilter.tint(ColorProvider(colors.secondaryText)),
                    modifier = GlanceModifier
                        .size(18.dp)
                        .clickable(actionStartActivity<MainActivity>())
                )
            }
        }

        Spacer(GlanceModifier.height(10.dp))
        WeekCalendarStrip(style = style, colors = colors)
        Spacer(GlanceModifier.height(10.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_calendar),
                contentDescription = "Agenda",
                colorFilter = ColorFilter.tint(ColorProvider(colors.accent)),
                modifier = GlanceModifier.size(13.dp)
            )
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = if (calendar.hasPermission) "UPCOMING · CALENDAR SYNCED" else "UPCOMING",
                style = TextStyle(
                    color = ColorProvider(colors.secondaryText),
                    fontSize = (9.5f * style.fontScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                )
            )
        }
        Spacer(GlanceModifier.height(6.dp))

        val rowBitmap = WidgetStyleResolver.createPillBitmap(
            fillColor = colors.surface,
            alpha = 0.78f,
            cornerRadiusPx = 18f
        )

        when {
            calendar.events.isNotEmpty() -> {
                calendar.events.take(3).forEachIndexed { idx, event ->
                    if (idx > 0) Spacer(GlanceModifier.height(6.dp))
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(ImageProvider(rowBitmap), contentScale = ContentScale.FillBounds)
                            .clickable(actionRunCallback<OpenCalendarAppAction>())
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        Text(
                            text = event.timeLabel,
                            style = TextStyle(
                                color = ColorProvider(colors.accent),
                                fontSize = (10.5f * style.fontScale).sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily
                            ),
                            maxLines = 1
                        )
                        Spacer(GlanceModifier.width(9.dp))
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = event.title,
                                style = TextStyle(
                                    color = ColorProvider(colors.text),
                                    fontSize = (12f * style.fontScale).sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = fontFamily
                                ),
                                maxLines = 1
                            )
                            if (event.location.isNotBlank()) {
                                Text(
                                    text = event.location,
                                    style = TextStyle(
                                        color = ColorProvider(colors.secondaryText),
                                        fontSize = (10f * style.fontScale).sp,
                                        fontFamily = fontFamily
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            !calendar.hasPermission -> {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ImageProvider(rowBitmap), contentScale = ContentScale.FillBounds)
                        .clickable(actionStartActivity<MainActivity>())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = "Tap to connect your Phone Calendar",
                        style = TextStyle(
                            color = ColorProvider(colors.accent),
                            fontSize = (11.5f * style.fontScale).sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = fontFamily
                        )
                    )
                }
            }
            else -> {
                Text(
                    text = "No upcoming meetings in the next 7 days.",
                    style = TextStyle(
                        color = ColorProvider(colors.secondaryText),
                        fontSize = (11.5f * style.fontScale).sp,
                        fontFamily = fontFamily
                    )
                )
            }
        }
    }
}

@Composable
private fun WeekCalendarStrip(
    style: WidgetStyleConfig,
    colors: ResolvedWidgetColors
) {
    val fontFamily = WidgetStyleResolver.glanceFontFamily(style.fontStyle)
    val todayCal = Calendar.getInstance()
    val todayDayOfYear = todayCal.get(Calendar.DAY_OF_YEAR)
    val startCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -2) }
    val dayLetterFormat = SimpleDateFormat("EEEEE", Locale.getDefault())
    val activeBg = WidgetStyleResolver.createPillBitmap(
        widthPx = 80,
        heightPx = 100,
        fillColor = colors.accent,
        alpha = 0.95f,
        cornerRadiusPx = 18f
    )
    val inactiveBg = WidgetStyleResolver.createPillBitmap(
        widthPx = 80,
        heightPx = 100,
        fillColor = colors.surface,
        alpha = 0.50f,
        cornerRadiusPx = 18f
    )

    Row(modifier = GlanceModifier.fillMaxWidth()) {
        for (i in 0 until 7) {
            val dayCal = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }
            val isToday = dayCal.get(Calendar.DAY_OF_YEAR) == todayDayOfYear
            val dayLetter = dayLetterFormat.format(dayCal.time)
            val dayNum = dayCal.get(Calendar.DAY_OF_MONTH).toString()

            if (i > 0) Spacer(GlanceModifier.width(4.dp))
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .background(
                        ImageProvider(if (isToday) activeBg else inactiveBg),
                        contentScale = ContentScale.FillBounds
                    )
                    .padding(vertical = 5.dp),
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally
            ) {
                Text(
                    text = dayLetter,
                    style = TextStyle(
                        color = ColorProvider(if (isToday) colors.onAccent else colors.secondaryText),
                        fontSize = (9.5f * style.fontScale).sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily
                    )
                )
                Text(
                    text = dayNum,
                    style = TextStyle(
                        color = ColorProvider(if (isToday) colors.onAccent else colors.text),
                        fontSize = (11.5f * style.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    )
                )
            }
        }
    }
}

class RefreshClockAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        ClockScheduleWidget.forceRefreshAll(context)
    }
}

class OpenCalendarAppAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
        ContentUris.appendId(builder, System.currentTimeMillis())
        val intent = Intent(Intent.ACTION_VIEW)
            .setData(builder.build())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching { context.startActivity(intent) }.isSuccess
        if (!launched) {
            val fallback = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(fallback) }
        }
    }
}

class ClockScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockScheduleWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_PROVIDER_CHANGED
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                ClockScheduleWidget.forceRefreshAll(context)
            }
        }
    }
}

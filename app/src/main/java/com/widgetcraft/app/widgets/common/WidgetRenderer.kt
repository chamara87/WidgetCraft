package com.widgetcraft.app.widgets.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.glance.text.FontFamily
import com.widgetcraft.app.R
import com.widgetcraft.app.model.WidgetFontStyle
import com.widgetcraft.app.model.WidgetStyleConfig
import kotlin.math.roundToInt

object WidgetBreakpoints {
    val SMALL = DpSize(110.dp, 110.dp)
    val MEDIUM = DpSize(240.dp, 110.dp)
    val LARGE = DpSize(240.dp, 240.dp)

    val ALL = setOf(SMALL, MEDIUM, LARGE)
}

enum class WidgetSizeClass {
    SMALL, MEDIUM, LARGE
}

fun classifyWidgetSize(size: DpSize): WidgetSizeClass {
    return when {
        size.width >= 220.dp && size.height >= 210.dp -> WidgetSizeClass.LARGE
        size.width >= 200.dp -> WidgetSizeClass.MEDIUM
        else -> WidgetSizeClass.SMALL
    }
}

data class ResolvedWidgetColors(
    val background: Color,
    val surface: Color,
    val accent: Color,
    val onAccent: Color,
    val text: Color,
    val secondaryText: Color,
    val border: Color
)

object WidgetStyleResolver {

    fun parseHexColor(hex: String, fallback: Color): Color {
        return runCatching {
            val normalized = if (hex.startsWith("#")) hex else "#$hex"
            Color(android.graphics.Color.parseColor(normalized))
        }.getOrDefault(fallback)
    }

    fun resolveColors(context: Context, style: WidgetStyleConfig): ResolvedWidgetColors {
        val bgBase: Color
        val surfaceBase: Color
        val accentBase: Color
        val textBase: Color
        val secondaryBase: Color

        if (style.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val isNight = (context.resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
            bgBase = Color(
                context.getColor(
                    if (isNight) android.R.color.system_neutral1_900 else android.R.color.system_neutral1_50
                )
            )
            surfaceBase = Color(
                context.getColor(
                    if (isNight) android.R.color.system_neutral2_800 else android.R.color.system_neutral2_100
                )
            )
            accentBase = Color(
                context.getColor(
                    if (isNight) android.R.color.system_accent1_200 else android.R.color.system_accent1_600
                )
            )
            textBase = Color(
                context.getColor(
                    if (isNight) android.R.color.system_neutral1_50 else android.R.color.system_neutral1_900
                )
            )
            secondaryBase = Color(
                context.getColor(
                    if (isNight) android.R.color.system_neutral2_300 else android.R.color.system_neutral2_600
                )
            )
        } else {
            bgBase = parseHexColor(style.backgroundHex, Color(0xFF0F172A))
            surfaceBase = parseHexColor(style.surfaceHex, Color(0xFF1E293B))
            accentBase = parseHexColor(style.accentHex, Color(0xFF38BDF8))
            textBase = parseHexColor(style.textHex, Color(0xFFF8FAFC))
            secondaryBase = parseHexColor(style.secondaryTextHex, Color(0xFF94A3B8))
        }

        val accentLuminance = ColorUtils.calculateLuminance(accentBase.toArgb())
        val onAccent = if (accentLuminance > 0.45) Color(0xFF090D16) else Color(0xFFFFFFFF)

        val bgLuminance = ColorUtils.calculateLuminance(bgBase.toArgb())
        val borderColor = if (bgLuminance > 0.5) {
            Color(0xFF0F172A).copy(alpha = 0.14f)
        } else {
            Color(0xFFFFFFFF).copy(alpha = 0.16f)
        }

        return ResolvedWidgetColors(
            background = bgBase,
            surface = surfaceBase,
            accent = accentBase,
            onAccent = onAccent,
            text = textBase,
            secondaryText = secondaryBase,
            border = borderColor
        )
    }

    fun glanceFontFamily(fontStyle: WidgetFontStyle): FontFamily = when (fontStyle) {
        WidgetFontStyle.SANS -> FontFamily.SansSerif
        WidgetFontStyle.SERIF -> FontFamily.Serif
        WidgetFontStyle.MONO -> FontFamily.Monospace
    }

    fun clockLayoutRes(fontStyle: WidgetFontStyle): Int = when (fontStyle) {
        WidgetFontStyle.SANS -> R.layout.widget_clock_sans
        WidgetFontStyle.SERIF -> R.layout.widget_clock_serif
        WidgetFontStyle.MONO -> R.layout.widget_clock_mono
    }

    /**
     * Generates a crisp rounded card bitmap matching the widget's exact aspect ratio,
     * custom corner radius, transparency, subtle glass sheen, and optional border.
     * Works identically on Android 8 (API 26) through Android 15 (API 35).
     */
    fun createRoundedCardBitmap(
        widthDp: Float,
        heightDp: Float,
        backgroundColor: Color,
        accentColor: Color,
        borderColor: Color,
        opacity: Float,
        cornerRadiusDp: Float,
        showBorder: Boolean
    ): Bitmap {
        val scale = 2.0f
        val w = (widthDp.coerceAtLeast(60f) * scale).roundToInt().coerceIn(120, 760)
        val h = (heightDp.coerceAtLeast(60f) * scale).roundToInt().coerceIn(120, 760)
        val radiusPx = (cornerRadiusDp.coerceIn(0f, 36f) * scale)
            .coerceAtMost(minOf(w, h) / 2f)

        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val clampedAlpha = (opacity.coerceIn(0.15f, 1.0f) * 255).roundToInt()
        val baseArgb = ColorUtils.setAlphaComponent(backgroundColor.toArgb(), clampedAlpha)
        val tintedTop = ColorUtils.blendARGB(baseArgb, accentColor.toArgb(), 0.04f)
        val topArgb = ColorUtils.setAlphaComponent(tintedTop, clampedAlpha)

        val rect = RectF(1f, 1f, w - 1f, h - 1f)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                topArgb,
                baseArgb,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radiusPx, radiusPx, fillPaint)

        if (showBorder) {
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.8f
                color = borderColor.toArgb()
            }
            val inset = 1.2f
            canvas.drawRoundRect(
                RectF(inset, inset, w - inset, h - inset),
                radiusPx,
                radiusPx,
                strokePaint
            )
        }
        return bitmap
    }

    /**
     * Generates a sleek rounded pill/tile background bitmap for inner widget cards and buttons.
     */
    fun createPillBitmap(
        widthPx: Int = 240,
        heightPx: Int = 72,
        fillColor: Color,
        alpha: Float = 0.85f,
        cornerRadiusPx: Float = 24f
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val argb = ColorUtils.setAlphaComponent(fillColor.toArgb(), (alpha.coerceIn(0f, 1f) * 255).roundToInt())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = argb
        }
        canvas.drawRoundRect(
            RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()),
            cornerRadiusPx,
            cornerRadiusPx,
            paint
        )
        return bitmap
    }

    /**
     * Generates a clean horizontal progress bar bitmap for battery, storage, and RAM meters.
     */
    fun createProgressBarBitmap(
        progressFraction: Float,
        trackColor: Color,
        fillColor: Color,
        widthPx: Int = 320,
        heightPx: Int = 18
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = heightPx / 2f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = trackColor.toArgb()
        }
        canvas.drawRoundRect(RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()), radius, radius, trackPaint)

        val clamped = progressFraction.coerceIn(0.03f, 1f)
        val fillWidth = (widthPx * clamped).coerceAtLeast(heightPx.toFloat())
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = fillColor.toArgb()
        }
        canvas.drawRoundRect(RectF(0f, 0f, fillWidth, heightPx.toFloat()), radius, radius, fillPaint)
        return bitmap
    }
}

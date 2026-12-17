package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.engine.BoardState
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.SumBreakPalette
import com.example.ui.theme.tilePaletteFor

data class AppIconVisualSpec(
    val bgStartArgb: Int,
    val bgEndArgb: Int,
    val trayFillArgb: Int,
    val tileTopLeftArgb: Int,
    val tileTopRightArgb: Int,
    val tileBottomLeftArgb: Int,
    val tileBottomRightArgb: Int,
    val glyphTopLeftArgb: Int,
    val glyphTopRightArgb: Int,
    val glyphBottomLeftArgb: Int,
    val glyphBottomRightArgb: Int,
)

object WidgetThemeRenderer {

    private const val MAX_PANEL_DENSITY = 1.0f
    private const val MAX_DETAIL_DENSITY = 2.0f

    fun iconVisualSpec(iconTheme: AppThemeOption): AppIconVisualSpec = when (iconTheme) {
        AppThemeOption.OBSIDIAN -> AppIconVisualSpec(
            bgStartArgb = 0xFF06183D.toInt(),
            bgEndArgb = 0xFF0E56A8.toInt(),
            trayFillArgb = 0x85041024.toInt(),
            tileTopLeftArgb = 0xFF38BDF8.toInt(),
            tileTopRightArgb = 0xFF0EA5E9.toInt(),
            tileBottomLeftArgb = 0xFF2563EB.toInt(),
            tileBottomRightArgb = 0xFFFBBF24.toInt(),
            glyphTopLeftArgb = 0xFFFFFFFF.toInt(),
            glyphTopRightArgb = 0xFFFFFFFF.toInt(),
            glyphBottomLeftArgb = 0xFFFFFFFF.toInt(),
            glyphBottomRightArgb = 0xFF1F1200.toInt(),
        )
        AppThemeOption.TWILIGHT -> AppIconVisualSpec(
            bgStartArgb = 0xFF0C1036.toInt(),
            bgEndArgb = 0xFF155E75.toInt(),
            trayFillArgb = 0x8A05081A.toInt(),
            tileTopLeftArgb = 0xFF22D3EE.toInt(),
            tileTopRightArgb = 0xFF6366F1.toInt(),
            tileBottomLeftArgb = 0xFF0891B2.toInt(),
            tileBottomRightArgb = 0xFFA78BFA.toInt(),
            glyphTopLeftArgb = 0xFF041C24.toInt(),
            glyphTopRightArgb = 0xFFFFFFFF.toInt(),
            glyphBottomLeftArgb = 0xFFFFFFFF.toInt(),
            glyphBottomRightArgb = 0xFF1B0E38.toInt(),
        )
        AppThemeOption.GRAPHITE -> AppIconVisualSpec(
            bgStartArgb = 0xFF1C1C22.toInt(),
            bgEndArgb = 0xFF5C3E0E.toInt(),
            trayFillArgb = 0x8F111114.toInt(),
            tileTopLeftArgb = 0xFFF59E0B.toInt(),
            tileTopRightArgb = 0xFF52525B.toInt(),
            tileBottomLeftArgb = 0xFF3F3F46.toInt(),
            tileBottomRightArgb = 0xFFFACC15.toInt(),
            glyphTopLeftArgb = 0xFF1F1200.toInt(),
            glyphTopRightArgb = 0xFFFFFFFF.toInt(),
            glyphBottomLeftArgb = 0xFFFBBF24.toInt(),
            glyphBottomRightArgb = 0xFF1F1200.toInt(),
        )
        AppThemeOption.EMERALD -> AppIconVisualSpec(
            bgStartArgb = 0xFF04261C.toInt(),
            bgEndArgb = 0xFF0D704E.toInt(),
            trayFillArgb = 0x8A031A13.toInt(),
            tileTopLeftArgb = 0xFF34D399.toInt(),
            tileTopRightArgb = 0xFF059669.toInt(),
            tileBottomLeftArgb = 0xFF14B8A6.toInt(),
            tileBottomRightArgb = 0xFFA3E635.toInt(),
            glyphTopLeftArgb = 0xFF032117.toInt(),
            glyphTopRightArgb = 0xFFFFFFFF.toInt(),
            glyphBottomLeftArgb = 0xFFFFFFFF.toInt(),
            glyphBottomRightArgb = 0xFF0E2400.toInt(),
        )
        AppThemeOption.CRIMSON -> AppIconVisualSpec(
            bgStartArgb = 0xFF2E0816.toInt(),
            bgEndArgb = 0xFF9E1745.toInt(),
            trayFillArgb = 0x8A200510.toInt(),
            tileTopLeftArgb = 0xFFFB7185.toInt(),
            tileTopRightArgb = 0xFFE11D48.toInt(),
            tileBottomLeftArgb = 0xFFF43F5E.toInt(),
            tileBottomRightArgb = 0xFFFBBF24.toInt(),
            glyphTopLeftArgb = 0xFFFFFFFF.toInt(),
            glyphTopRightArgb = 0xFFFFFFFF.toInt(),
            glyphBottomLeftArgb = 0xFFFFFFFF.toInt(),
            glyphBottomRightArgb = 0xFF2B0610.toInt(),
        )
        AppThemeOption.AMETHYST -> AppIconVisualSpec(
            bgStartArgb = 0xFF1A0C40.toInt(),
            bgEndArgb = 0xFF5B2BB8.toInt(),
            trayFillArgb = 0x8A11072A.toInt(),
            tileTopLeftArgb = 0xFFA78BFA.toInt(),
            tileTopRightArgb = 0xFF7C3AED.toInt(),
            tileBottomLeftArgb = 0xFFC084FC.toInt(),
            tileBottomRightArgb = 0xFFF472B6.toInt(),
            glyphTopLeftArgb = 0xFF1B0E38.toInt(),
            glyphTopRightArgb = 0xFFFFFFFF.toInt(),
            glyphBottomLeftArgb = 0xFF1B0E38.toInt(),
            glyphBottomRightArgb = 0xFFFFFFFF.toInt(),
        )
        AppThemeOption.SUNSET -> AppIconVisualSpec(
            bgStartArgb = 0xFF2E1306.toInt(),
            bgEndArgb = 0xFFB8490B.toInt(),
            trayFillArgb = 0x8A220D03.toInt(),
            tileTopLeftArgb = 0xFFFB923C.toInt(),
            tileTopRightArgb = 0xFFEA580C.toInt(),
            tileBottomLeftArgb = 0xFFFB7185.toInt(),
            tileBottomRightArgb = 0xFFFACC15.toInt(),
            glyphTopLeftArgb = 0xFF291100.toInt(),
            glyphTopRightArgb = 0xFFFFFFFF.toInt(),
            glyphBottomLeftArgb = 0xFFFFFFFF.toInt(),
            glyphBottomRightArgb = 0xFF291100.toInt(),
        )
        AppThemeOption.MONOCHROME -> AppIconVisualSpec(
            bgStartArgb = 0xFF0A0A0D.toInt(),
            bgEndArgb = 0xFF2E2E36.toInt(),
            trayFillArgb = 0x9909090B.toInt(),
            tileTopLeftArgb = 0xFFE4E4E7.toInt(),
            tileTopRightArgb = 0xFF71717A.toInt(),
            tileBottomLeftArgb = 0xFF3F3F46.toInt(),
            tileBottomRightArgb = 0xFFFFFFFF.toInt(),
            glyphTopLeftArgb = 0xFF09090B.toInt(),
            glyphTopRightArgb = 0xFFFFFFFF.toInt(),
            glyphBottomLeftArgb = 0xFFF4F4F5.toInt(),
            glyphBottomRightArgb = 0xFF09090B.toInt(),
        )
    }

    private fun panelPx(context: Context, dp: Float): Float =
        dp * context.resources.displayMetrics.density.coerceAtMost(MAX_PANEL_DENSITY)

    private fun detailPx(context: Context, dp: Float): Float =
        dp * context.resources.displayMetrics.density.coerceAtMost(MAX_DETAIL_DENSITY)

    fun renderRoundedPanelBitmap(
        context: Context,
        widthDp: Int,
        heightDp: Int,
        cornerRadiusDp: Float,
        topColor: Color,
        bottomColor: Color,
        borderColor: Color,
        borderWidthDp: Float = 1f,
    ): Bitmap {
        val w = panelPx(context, widthDp.toFloat()).toInt().coerceAtLeast(32)
        val h = panelPx(context, heightDp.toFloat()).toInt().coerceAtLeast(32)
        val r = panelPx(context, cornerRadiusDp)
        val stroke = panelPx(context, borderWidthDp)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(stroke / 2f, stroke / 2f, w - stroke / 2f, h - stroke / 2f)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                0f,
                h.toFloat(),
                topColor.toArgb(),
                bottomColor.toArgb(),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(rect, r, r, fillPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            color = borderColor.toArgb()
        }
        canvas.drawRoundRect(rect, r, r, borderPaint)
        return bmp
    }

    fun renderPillBitmap(
        context: Context,
        widthDp: Int,
        heightDp: Int,
        cornerRadiusDp: Float,
        fillColor: Color,
        borderColor: Color? = null,
    ): Bitmap {
        val w = panelPx(context, widthDp.toFloat()).toInt().coerceAtLeast(24)
        val h = panelPx(context, heightDp.toFloat()).toInt().coerceAtLeast(24)
        val r = panelPx(context, cornerRadiusDp)
        val stroke = panelPx(context, 1f)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(stroke / 2f, stroke / 2f, w - stroke / 2f, h - stroke / 2f)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor.toArgb()
        }
        canvas.drawRoundRect(rect, r, r, fillPaint)

        if (borderColor != null) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                color = borderColor.toArgb()
            }
            canvas.drawRoundRect(rect, r, r, borderPaint)
        }
        return bmp
    }

    fun renderProgressBarBitmap(
        context: Context,
        widthDp: Int,
        heightDp: Int,
        progress: Float,
        trackColor: Color,
        fillColor: Color,
    ): Bitmap {
        val w = panelPx(context, widthDp.toFloat()).toInt().coerceAtLeast(48)
        val h = panelPx(context, heightDp.toFloat()).toInt().coerceAtLeast(6)
        val r = h / 2f
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor.toArgb()
        }
        canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, trackPaint)

        val clamped = progress.coerceIn(0f, 1f)
        if (clamped > 0.01f) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fillColor.toArgb()
            }
            val fillW = (w * clamped).coerceAtLeast(h.toFloat())
            canvas.drawRoundRect(RectF(0f, 0f, fillW, h.toFloat()), r, r, fillPaint)
        }
        return bmp
    }

    fun renderThemedAppIconBitmap(
        context: Context,
        iconTheme: AppThemeOption,
        sizeDp: Int = 32,
    ): Bitmap {
        val sizePx = detailPx(context, sizeDp.toFloat()).toInt().coerceIn(48, 96)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val s = sizePx.toFloat()
        val radius = s * 0.25f
        val spec = iconVisualSpec(iconTheme)

        val clipPath = Path().apply {
            addRoundRect(RectF(0f, 0f, s, s), radius, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                s,
                s,
                spec.bgStartArgb,
                spec.bgEndArgb,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, s, s, bgPaint)

        // Inner tray
        val trayInset = s * 0.12f
        val trayRect = RectF(trayInset, trayInset, s - trayInset, s - trayInset)
        val trayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = spec.trayFillArgb }
        canvas.drawRoundRect(trayRect, s * 0.14f, s * 0.14f, trayPaint)

        // 2x2 crisp tiles matching our launcher vector art
        val gap = s * 0.06f
        val pad = s * 0.17f
        val tileSize = (s - pad * 2f - gap) / 2f
        val tileRadius = tileSize * 0.26f

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
            textSize = tileSize * 0.62f
        }
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x42FFFFFF }
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66000000 }

        data class MiniTile(val col: Int, val row: Int, val fill: Int, val glyphColor: Int, val glyph: String)
        val miniTiles = listOf(
            MiniTile(0, 0, spec.tileTopLeftArgb, spec.glyphTopLeftArgb, "2"),
            MiniTile(1, 0, spec.tileTopRightArgb, spec.glyphTopRightArgb, "2"),
            MiniTile(0, 1, spec.tileBottomLeftArgb, spec.glyphBottomLeftArgb, "+"),
            MiniTile(1, 1, spec.tileBottomRightArgb, spec.glyphBottomRightArgb, "4"),
        )
        miniTiles.forEach { t ->
            val left = pad + t.col * (tileSize + gap)
            val top = pad + t.row * (tileSize + gap)
            val shadowRect = RectF(left, top + s * 0.02f, left + tileSize, top + tileSize + s * 0.02f)
            canvas.drawRoundRect(shadowRect, tileRadius, tileRadius, shadowPaint)

            val rect = RectF(left, top, left + tileSize, top + tileSize)
            val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = t.fill }
            canvas.drawRoundRect(rect, tileRadius, tileRadius, tilePaint)

            val sheenRect = RectF(left + 1f, top + 1f, left + tileSize - 1f, top + tileSize * 0.34f)
            canvas.drawRoundRect(sheenRect, tileRadius * 0.8f, tileRadius * 0.5f, sheenPaint)

            textPaint.color = t.glyphColor
            val cy = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(t.glyph, rect.centerX(), cy, textPaint)
        }

        // Central fusion diamond spark
        val cx = s * 0.5f
        val cy = s * 0.5f
        val arm = s * 0.095f
        val waist = s * 0.032f
        val sparkPath = Path().apply {
            moveTo(cx, cy - arm)
            lineTo(cx + waist, cy - waist)
            lineTo(cx + arm, cy)
            lineTo(cx + waist, cy + waist)
            lineTo(cx, cy + arm)
            lineTo(cx - waist, cy + waist)
            lineTo(cx - arm, cy)
            lineTo(cx - waist, cy - waist)
            close()
        }
        canvas.drawPath(sparkPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })

        canvas.restore()

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (s * 0.028f).coerceAtLeast(1.2f)
            color = 0x38FFFFFF
        }
        canvas.drawRoundRect(
            RectF(0.6f, 0.6f, s - 0.6f, s - 0.6f),
            radius,
            radius,
            borderPaint,
        )
        return bmp
    }

    fun renderMiniBoardBitmap(
        context: Context,
        rows: Int,
        cols: Int,
        cells: IntArray,
        palette: SumBreakPalette,
        sizeDp: Int = 54,
    ): Bitmap {
        val sizePx = detailPx(context, sizeDp.toFloat()).toInt().coerceIn(72, 128)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val boardRect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val outerR = sizePx * 0.18f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                0f,
                sizePx.toFloat(),
                palette.boardSurfaceTop.toArgb(),
                palette.boardSurfaceBottom.toArgb(),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(boardRect, outerR, outerR, bgPaint)

        val pad = sizePx * 0.08f
        val innerW = sizePx - pad * 2f
        val innerH = sizePx - pad * 2f
        val cellW = innerW / cols.coerceAtLeast(1)
        val cellH = innerH / rows.coerceAtLeast(1)
        val gap = (minOf(cellW, cellH) * 0.14f).coerceAtLeast(1.5f)
        val cellR = (minOf(cellW, cellH) * 0.24f).coerceAtLeast(3f)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
            textSize = (minOf(cellW, cellH) * 0.44f).coerceIn(8f, 18f)
        }

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val left = pad + c * cellW + gap / 2f
                val top = pad + r * cellH + gap / 2f
                val right = left + cellW - gap
                val bottom = top + cellH - gap
                val cellRect = RectF(left, top, right, bottom)
                val v = cells.getOrElse(r * cols + c) { BoardState.EMPTY }
                if (v == BoardState.EMPTY) {
                    val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.emptySocket.toArgb()
                    }
                    canvas.drawRoundRect(cellRect, cellR, cellR, emptyPaint)
                } else {
                    val isWild = v == BoardState.WILDCARD_X2
                    val tp = tilePaletteFor(v, isWild)
                    val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            left,
                            top,
                            left,
                            bottom,
                            tp.topColor.toArgb(),
                            tp.bottomColor.toArgb(),
                            Shader.TileMode.CLAMP,
                        )
                    }
                    canvas.drawRoundRect(cellRect, cellR, cellR, tilePaint)
                    textPaint.color = tp.contentColor.toArgb()
                    val label = if (isWild) "×2" else v.toString()
                    val cy = cellRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
                    canvas.drawText(label, cellRect.centerX(), cy, textPaint)
                }
            }
        }
        return bmp
    }
}

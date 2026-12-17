package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.R
import com.example.engine.BoardState
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.SumBreakPalette
import com.example.ui.theme.tilePaletteFor

object WidgetThemeRenderer {

    private fun dpToPx(context: Context, dp: Float): Float =
        dp * context.resources.displayMetrics.density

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
        val w = dpToPx(context, widthDp.toFloat()).toInt().coerceAtLeast(32)
        val h = dpToPx(context, heightDp.toFloat()).toInt().coerceAtLeast(32)
        val r = dpToPx(context, cornerRadiusDp)
        val stroke = dpToPx(context, borderWidthDp)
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
        val w = dpToPx(context, widthDp.toFloat()).toInt().coerceAtLeast(24)
        val h = dpToPx(context, heightDp.toFloat()).toInt().coerceAtLeast(24)
        val r = dpToPx(context, cornerRadiusDp)
        val stroke = dpToPx(context, 1f)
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
        val w = dpToPx(context, widthDp.toFloat()).toInt().coerceAtLeast(48)
        val h = dpToPx(context, heightDp.toFloat()).toInt().coerceAtLeast(6)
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
        val sizePx = dpToPx(context, sizeDp.toFloat()).toInt().coerceAtLeast(48)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val radius = sizePx * 0.26f

        val (startArgb, endArgb, fgRes) = when (iconTheme) {
            AppThemeOption.OBSIDIAN -> Triple(0xFF060A15.toInt(), 0xFF0F2A4D.toInt(), R.drawable.ic_launcher_fg_art)
            AppThemeOption.TWILIGHT -> Triple(0xFF070B19.toInt(), 0xFF0D314F.toInt(), R.drawable.ic_launcher_fg_art)
            AppThemeOption.GRAPHITE -> Triple(0xFF121215.toInt(), 0xFF382509.toInt(), R.drawable.ic_launcher_fg_art)
            AppThemeOption.EMERALD -> Triple(0xFF05120E.toInt(), 0xFF0B3B2B.toInt(), R.drawable.ic_launcher_fg_art)
            AppThemeOption.CRIMSON -> Triple(0xFF14070C.toInt(), 0xFF471026.toInt(), R.drawable.ic_launcher_fg_art)
            AppThemeOption.AMETHYST -> Triple(0xFF0D091A.toInt(), 0xFF311C61.toInt(), R.drawable.ic_launcher_fg_art)
            AppThemeOption.SUNSET -> Triple(0xFF140C07.toInt(), 0xFF4A240C.toInt(), R.drawable.ic_launcher_fg_art)
            AppThemeOption.MONOCHROME -> Triple(0xFF09090B.toInt(), 0xFF27272E.toInt(), R.drawable.ic_launcher_fg_ink)
        }

        val clipPath = Path().apply {
            addRoundRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), radius, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                sizePx.toFloat(),
                sizePx.toFloat(),
                startArgb,
                endArgb,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), bgPaint)

        val fgSrc = runCatching { BitmapFactory.decodeResource(context.resources, fgRes) }.getOrNull()
        if (fgSrc != null) {
            val inset = sizePx * 0.14f
            val dst = RectF(inset, inset, sizePx - inset, sizePx - inset)
            canvas.drawBitmap(fgSrc, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            fgSrc.recycle()
        }
        canvas.restore()

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dpToPx(context, 1f)
            color = 0x33FFFFFF
        }
        canvas.drawRoundRect(
            RectF(0.5f, 0.5f, sizePx - 0.5f, sizePx - 0.5f),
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
        sizeDp: Int = 64,
    ): Bitmap {
        val sizePx = dpToPx(context, sizeDp.toFloat()).toInt().coerceAtLeast(72)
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
            textSize = (minOf(cellW, cellH) * 0.44f).coerceIn(8f, 20f)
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

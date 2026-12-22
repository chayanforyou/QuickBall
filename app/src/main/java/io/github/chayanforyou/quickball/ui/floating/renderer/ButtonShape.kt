package io.github.chayanforyou.quickball.ui.floating.renderer

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import io.github.chayanforyou.quickball.domain.models.MenuStyle
import io.github.chayanforyou.quickball.ui.floating.layout.HoneycombLayout
import io.github.chayanforyou.quickball.ui.floating.layout.PanelLayout
import io.github.chayanforyou.quickball.utils.DensityUtils

fun createButtonShape(style: String, color: Int, borderColor: Int, borderWidth: Int): Drawable {
    when (style) {
        MenuStyle.CYBER.name -> return PathDrawable(color, borderColor, borderWidth.toFloat(), ::cutCornerPath)
        MenuStyle.HONEYCOMB.name -> return PathDrawable(color, borderColor, borderWidth.toFloat(), ::hexagonPath)
    }
    return GradientDrawable().apply {
        if (style == MenuStyle.RETRO.name || style == MenuStyle.LIST.name) {
            cornerRadius = DensityUtils.dp2px(PanelLayout.CORNER_DP).toFloat()
        } else {
            shape = GradientDrawable.OVAL
        }
        setColor(color)
        if (borderWidth > 0) setStroke(borderWidth, borderColor)
    }
}

// Length cut from each side of a cyber button, relative to the size
private const val CUT_RATIO = 0.25f

fun cutCornerPath(centerX: Float, centerY: Float, size: Float): Path {
    val half = size / 2f
    val cut = size * CUT_RATIO
    return Path().apply {
        moveTo(centerX - half, centerY - half)
        lineTo(centerX + half - cut, centerY - half)
        lineTo(centerX + half, centerY - half + cut)
        lineTo(centerX + half, centerY + half)
        lineTo(centerX - half + cut, centerY + half)
        lineTo(centerX - half, centerY + half - cut)
        close()
    }
}

fun hexagonPath(centerX: Float, centerY: Float, size: Float): Path {
    val half = size / 2f
    val halfHeight = half * HoneycombLayout.HEIGHT_RATIO
    return Path().apply {
        moveTo(centerX - half, centerY)
        lineTo(centerX - half / 2f, centerY - halfHeight)
        lineTo(centerX + half / 2f, centerY - halfHeight)
        lineTo(centerX + half, centerY)
        lineTo(centerX + half / 2f, centerY + halfHeight)
        lineTo(centerX - half / 2f, centerY + halfHeight)
        close()
    }
}

private class PathDrawable(
    color: Int,
    borderColor: Int,
    private val borderWidth: Float,
    private val path: (centerX: Float, centerY: Float, size: Float) -> Path
) : Drawable() {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = borderColor
        style = Paint.Style.STROKE
        strokeWidth = borderWidth
    }

    override fun draw(canvas: Canvas) {
        val size = bounds.width() - borderWidth
        val shape = path(bounds.exactCenterX(), bounds.exactCenterY(), size)
        canvas.drawPath(shape, fillPaint)
        if (borderWidth > 0f) canvas.drawPath(shape, borderPaint)
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

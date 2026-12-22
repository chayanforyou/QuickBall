package io.github.chayanforyou.quickball.ui.floating.renderer

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.withScale
import androidx.core.graphics.withTranslation
import io.github.chayanforyou.quickball.ui.floating.layout.DialLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class PieRenderer(
    private val layout: DialLayout,
    private val paints: PanelPaints,
    cornerRadius: Float,
    pressedColor: Int = Color.TRANSPARENT
) {
    private val inner = layout.hubRadius + paints.borderWidth / 2f
    private val outer = layout.discRadius - paints.borderWidth / 2f
    private val panel = createPanel(cornerRadius)
    private val slice = Path()
    private val pressedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pressedColor }

    fun draw(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        scale: Float = 1f,
        isOnRight: Boolean = true,
        rotation: Float = 0f,
        opacity: Float = 1f,
        pressedItem: Int? = null
    ) {
        paints.setOpacity(opacity)
        val slots = layout.slots(rotation)

        canvas.withTranslation(centerX, centerY) {
            withScale(if (isOnRight) scale else -scale, scale) {
                drawPath(panel, paints.fill)
                if (pressedItem != null) drawPressedSlice(this, slots[pressedItem])
                slots.map { it + 0.5f }.filter { abs(it) < layout.edgeSlot }.forEach { drawLine(this, it) }
                if (paints.borderWidth > 0f) drawPath(panel, paints.border)
            }
        }
    }

    private fun drawLine(canvas: Canvas, slot: Float) {
        val angle = slot * layout.stepRad
        val x = -cos(angle).toFloat()
        val y = sin(angle).toFloat()
        canvas.drawLine(x * inner, y * inner, x * outer, y * outer, paints.line)
    }

    private fun drawPressedSlice(canvas: Canvas, slot: Float) {
        val step = Math.toDegrees(layout.stepRad).toFloat()
        slice.rewind()
        slice.arcTo(circle(0f, 0f, outer), 180f - (slot + 0.5f) * step, step)
        slice.lineTo(0f, 0f)
        slice.close()
        slice.op(panel, Path.Op.INTERSECT)
        canvas.drawPath(slice, pressedPaint)
    }

    private fun createPanel(corner: Float) = Path().apply {
        val right = -paints.borderWidth / 2f
        val cornerX = right - corner

        // Where the corners touch the two arcs, measured from the straight side
        val outerAngle = asin(-cornerX / (outer - corner))
        val innerAngle = asin(-cornerX / (inner + corner))
        val outerY = sqrt((outer - corner) * (outer - corner) - cornerX * cornerX)
        val innerY = sqrt((inner + corner) * (inner + corner) - cornerX * cornerX)
        val outerDegrees = outerAngle * DEGREES
        val innerDegrees = innerAngle * DEGREES

        arcTo(circle(0f, 0f, outer), 90f + outerDegrees, 180f - 2 * outerDegrees)
        arcTo(circle(cornerX, -outerY, corner), 270f - outerDegrees, 90f + outerDegrees)
        arcTo(circle(cornerX, -innerY, corner), 0f, 90f - innerDegrees)
        arcTo(circle(0f, 0f, inner), 270f - innerDegrees, -180f + 2 * innerDegrees)
        arcTo(circle(cornerX, innerY, corner), 270f + innerDegrees, 90f - innerDegrees)
        arcTo(circle(cornerX, outerY, corner), 0f, 90f + outerDegrees)
        close()
    }

    private fun circle(x: Float, y: Float, radius: Float) = RectF(x - radius, y - radius, x + radius, y + radius)

    private companion object {
        const val DEGREES = (180 / PI).toFloat()
    }
}

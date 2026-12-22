package io.github.chayanforyou.quickball.ui.floating.renderer

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class BlobRenderer(
    color: Int,
    borderColor: Int = 0,
    private val borderWidth: Float = 0f
) {
    class Circle(val x: Float, val y: Float, val radius: Float)

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = borderColor
        style = Paint.Style.STROKE
        strokeWidth = borderWidth
    }
    private val blob = Path()
    private val part = Path()

    fun draw(canvas: Canvas, circles: List<Circle>) {
        // One merged outline, so a translucent color does not get darker where parts overlap
        blob.rewind()
        circles.forEach { circle ->
            part.rewind()
            part.addCircle(circle.x, circle.y, circle.radius, Path.Direction.CW)
            blob.op(part, Path.Op.UNION)
        }
        circles.zipWithNext { from, to ->
            if (buildNeck(from, to)) blob.op(part, Path.Op.UNION)
        }

        canvas.drawPath(blob, fillPaint)
        if (borderWidth > 0f) canvas.drawPath(blob, borderPaint)
    }

    private fun buildNeck(from: Circle, to: Circle): Boolean {
        val length = hypot(to.x - from.x, to.y - from.y) - (from.radius + to.radius) * cos(JOINT_ANGLE)
        if (length <= 0f) return false

        val axis = atan2(to.y - from.y, to.x - from.x)
        val back = axis + PI
        val handle = length * HANDLE_RATIO

        part.rewind()
        part.moveTo(from.jointX(axis + JOINT_ANGLE), from.jointY(axis + JOINT_ANGLE))
        curve(from, axis + JOINT_ANGLE, to, back - JOINT_ANGLE, -HALF_PI, handle)
        part.lineTo(to.jointX(back + JOINT_ANGLE), to.jointY(back + JOINT_ANGLE))
        curve(to, back + JOINT_ANGLE, from, axis - JOINT_ANGLE, -HALF_PI, handle)
        part.close()
        return true
    }

    private fun curve(start: Circle, startAngle: Float, end: Circle, endAngle: Float, turn: Float, handle: Float) {
        val startX = start.jointX(startAngle)
        val startY = start.jointY(startAngle)
        val endX = end.jointX(endAngle)
        val endY = end.jointY(endAngle)
        part.cubicTo(
            startX + cos(startAngle + turn) * handle, startY + sin(startAngle + turn) * handle,
            endX + cos(endAngle - turn) * handle, endY + sin(endAngle - turn) * handle,
            endX, endY
        )
    }

    private fun Circle.jointX(angle: Float) = x + cos(angle) * radius
    private fun Circle.jointY(angle: Float) = y + sin(angle) * radius

    private companion object {
        const val PI = Math.PI.toFloat()
        const val HALF_PI = PI / 2f

        // Where a neck leaves a circle, measured from the line between the two centers
        const val JOINT_ANGLE = PI * 0.3f

        // How far a neck follows the circle, relative to its length: more makes it thinner
        const val HANDLE_RATIO = 0.4f
    }
}

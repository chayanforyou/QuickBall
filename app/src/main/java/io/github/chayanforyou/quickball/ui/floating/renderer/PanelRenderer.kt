package io.github.chayanforyou.quickball.ui.floating.renderer

import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.withScale
import androidx.core.graphics.withTranslation
import io.github.chayanforyou.quickball.ui.floating.layout.PanelLayout

class PanelRenderer(
    private val layout: PanelLayout,
    private val paints: PanelPaints,
    private val cornerRadius: Float,
    hasLines: Boolean
) {
    private val panel = RectF(
        layout.left, layout.top, layout.left + layout.width, layout.top + layout.height
    ).apply { inset(paints.borderWidth / 2f, paints.borderWidth / 2f) }
    private val lines = if (hasLines) createLines() else null

    fun draw(canvas: Canvas, centerX: Float, centerY: Float, scale: Float = 1f, opacity: Float = 1f) {
        paints.setOpacity(opacity)

        canvas.withTranslation(centerX, centerY) {
            withScale(scale, scale) {
                drawRoundRect(panel, cornerRadius, cornerRadius, paints.fill)
                if (lines != null) drawPath(lines, paints.line)
                if (paints.borderWidth > 0f) drawRoundRect(panel, cornerRadius, cornerRadius, paints.border)
            }
        }
    }

    private fun createLines() = Path().apply {
        val inside = RectF(panel).apply { inset(paints.borderWidth / 2f, paints.borderWidth / 2f) }
        val halfLine = paints.lineWidth / 2f

        for (row in 1 until layout.rows) {
            val y = layout.top + row * layout.cellHeight
            addRect(inside.left, y - halfLine, inside.right, y + halfLine, Path.Direction.CW)
        }

        // Not through a single item in the last row
        val fullRows = layout.offsets.size / layout.columns
        val bottom = minOf(layout.top + fullRows * layout.cellHeight, inside.bottom)
        for (column in 1 until layout.columns) {
            val x = layout.left + column * layout.cellWidth
            addRect(x - halfLine, inside.top, x + halfLine, bottom, Path.Direction.CW)
        }
    }
}

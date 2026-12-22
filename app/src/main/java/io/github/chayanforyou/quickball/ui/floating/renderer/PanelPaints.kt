package io.github.chayanforyou.quickball.ui.floating.renderer

import android.graphics.Paint
import kotlin.math.roundToInt

class PanelPaints(
    private val color: Int,
    private val lineColor: Int,
    val borderWidth: Float,
    val lineWidth: Float
) {
    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = lineWidth }
    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = borderWidth
    }

    init {
        setOpacity(1f)
    }

    fun setOpacity(opacity: Float) {
        fill.color = color.withOpacity(opacity)
        line.color = lineColor.withOpacity(opacity)
        border.color = lineColor.withOpacity(opacity)
    }

    private fun Int.withOpacity(opacity: Float): Int {
        val alpha = ((this ushr 24) * opacity.coerceIn(0f, 1f)).roundToInt()
        return (this and 0x00FFFFFF) or (alpha shl 24)
    }
}

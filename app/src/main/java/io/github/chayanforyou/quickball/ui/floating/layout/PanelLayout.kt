package io.github.chayanforyou.quickball.ui.floating.layout

import kotlin.math.max

class PanelLayout(
    private val count: Int,
    val columns: Int,
    val cellWidth: Float,
    val cellHeight: Float,
    edgeDistance: Float,
    isOnRight: Boolean
) {
    val rows = (count + columns - 1) / columns

    val width = columns * cellWidth
    val height = rows * cellHeight
    val left = if (isOnRight) -edgeDistance - width else edgeDistance
    val top = -height / 2f

    val offsets: List<Pair<Float, Float>> = List(count) { index ->
        val x = if (isFullRow(index)) width / 2f else (index % columns + 0.5f) * cellWidth
        Pair(left + x, top + (index / columns + 0.5f) * cellHeight)
    }

    fun isFullRow(index: Int): Boolean = columns > 1 && index == count - 1 && count % columns == 1

    companion object {
        const val CORNER_DP = 8f

        // Smallest space between the FAB and the panel
        const val GAP_DP = 4f

        // Distance from the FAB to the center of a square cell, relative to the menu radius setting:
        // beside a straight edge the full radius looks too wide
        private const val RADIUS_TO_DISTANCE = 0.75f

        fun columnsToFit(count: Int, cellHeight: Float, maxHeight: Float): Int {
            return if (count * cellHeight <= maxHeight) 1 else 2
        }

        fun compute(
            count: Int,
            columns: Int,
            cellWidth: Float,
            cellHeight: Float,
            radius: Float,
            halfFab: Float,
            density: Float,
            isOnRight: Boolean = true
        ): PanelLayout {
            val edgeDistance = max(radius * RADIUS_TO_DISTANCE - cellHeight / 2f, halfFab + GAP_DP * density)
            return PanelLayout(count, columns, cellWidth, cellHeight, edgeDistance, isOnRight)
        }
    }
}

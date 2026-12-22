package io.github.chayanforyou.quickball.ui.floating.layout

import kotlin.math.max
import kotlin.math.min

class GridLayout(val offsets: List<Pair<Float, Float>>) {
    companion object {
        const val ROWS = 3

        // Distance between two items, relative to the menu radius setting
        private const val RADIUS_TO_PITCH = 0.7f

        // Smallest space between two items, and between the FAB and the items
        private const val GAP_DP = 4f

        fun compute(
            count: Int,
            buttonSize: Float,
            radius: Float,
            halfFab: Float,
            density: Float,
            spaceAbove: Float = Float.MAX_VALUE,
            spaceBelow: Float = Float.MAX_VALUE,
            spaceInwards: Float = Float.MAX_VALUE
        ): GridLayout {
            // The FAB takes one place of the first column
            val columns = List(count + 1) { it }.chunked(ROWS).map { it.size }

            val gap = GAP_DP * density
            val minPitch = max(buttonSize, halfFab + buttonSize / 2f) + gap
            val maxPitch = min((spaceAbove + spaceBelow) / ROWS, spaceInwards / (columns.size - 1))
            val pitch = max(minPitch, min(radius * RADIUS_TO_PITCH, maxPitch))

            // Near the top or bottom of the screen the FAB takes the first or last row
            val middleRow = when {
                spaceAbove < pitch -> 1
                spaceBelow < pitch -> -1
                else -> 0
            }

            val offsets = columns.flatMapIndexed { column, size ->
                val rows = if (column == 0) {
                    (middleRow - 1..middleRow + 1).filter { it != 0 }.map { it.toFloat() }
                } else {
                    List(size) { middleRow + it - (size - 1) / 2f }
                }
                rows.map { row -> Pair(-column * pitch, row * pitch) }
            }
            return GridLayout(offsets)
        }
    }
}

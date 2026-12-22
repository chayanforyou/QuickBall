package io.github.chayanforyou.quickball.ui.floating.layout

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sqrt

class HoneycombLayout(val offsets: List<Pair<Float, Float>>) {
    companion object {
        // Height of a hexagon with a flat top, relative to its width
        val HEIGHT_RATIO = sqrt(3f) / 2f

        // Distance between two items, relative to the menu radius setting
        private const val RADIUS_TO_PITCH = 0.6f

        // Smallest space between two cells
        private const val GAP_DP = 2f

        // Cells as (column from the screen edge, row), every second column is half a row lower
        private val INNER = listOf(1 to -0.5f, 1 to 0.5f)
        private val RING = INNER + listOf(0 to -1f, 0 to 1f)
        private val TIP = listOf(2 to 0f)
        private val WIDE = RING + listOf(1 to -1.5f, 1 to 1.5f)

        // Cells for each item count. They grow inwards rather than along the screen edge, and look the
        // same above and below the FAB, except for 8 items: that would leave a hole
        private val SHAPES = mapOf(
            2 to INNER,
            3 to INNER + TIP,
            4 to RING,
            5 to RING + TIP,
            6 to WIDE,
            7 to WIDE + TIP,
            8 to WIDE + TIP + listOf(2 to 1f),
            9 to WIDE + TIP + listOf(2 to -1f, 2 to 1f)
        )

        fun compute(
            count: Int,
            buttonSize: Float,
            radius: Float,
            halfFab: Float,
            density: Float,
            spaceAbove: Float = Float.MAX_VALUE,
            spaceBelow: Float = Float.MAX_VALUE,
            spaceInwards: Float = Float.MAX_VALUE
        ): HoneycombLayout {
            val minPitch = max(buttonSize, halfFab + buttonSize / 2f) * HEIGHT_RATIO + GAP_DP * density
            val pitch = max(minPitch, radius * RADIUS_TO_PITCH)

            fun offset(cell: Pair<Int, Float>) = Pair(-cell.first * pitch * HEIGHT_RATIO, cell.second * pitch)
            fun fits(offset: Pair<Float, Float>): Boolean {
                return offset.second in -spaceAbove..spaceBelow && -offset.first <= spaceInwards
            }

            val shape = SHAPES[count]?.map { offset(it) }?.takeIf { offsets -> offsets.all { fits(it) } }
            val offsets = shape ?: allCells(count)
                .map { offset(it) }
                .filter { fits(it) }
                .sortedBy { (x, y) -> hypot(x, y) }
                .take(count)
            return HoneycombLayout(offsets.sortedWith(compareBy({ it.second }, { it.first })))
        }

        private fun allCells(reach: Int): List<Pair<Int, Float>> {
            return (0..reach).flatMap { column ->
                (-reach..reach).map { row -> column to if (column % 2 == 0) row.toFloat() else row + 0.5f }
            } - (0 to 0f)
        }
    }
}

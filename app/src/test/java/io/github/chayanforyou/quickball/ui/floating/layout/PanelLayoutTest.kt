package io.github.chayanforyou.quickball.ui.floating.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PanelLayoutTest {

    private fun table(count: Int, columns: Int, radius: Float = 80f, button: Float = 48f, isOnRight: Boolean = true) =
        PanelLayout.compute(count, columns, button, button, radius, halfFab = 22.5f, density = 1f, isOnRight = isOnRight)

    @Test
    fun rowsReadFromLeftToRightOnBothSides() {
        for (isOnRight in listOf(true, false)) {
            val offsets = table(6, columns = 2, isOnRight = isOnRight).offsets
            offsets.chunked(2).forEach { (left, right) ->
                assertEquals(left.second, right.second, 0f)
                assertEquals(48f, right.first - left.first, 0.01f)
            }
            assertTrue(offsets.all { if (isOnRight) it.first < 0f else it.first > 0f })
            assertEquals(0f, offsets.map { it.second }.average().toFloat(), 0.01f)
        }
    }

    @Test
    fun nearestColumnFollowsTheRadius() {
        for ((radius, distance) in listOf(80f to 60f, 100f to 75f, 120f to 90f)) {
            assertEquals(-distance, table(6, columns = 2, radius = radius).offsets.maxOf { it.first }, 0.01f)
            assertEquals(-distance, table(4, columns = 1, radius = radius).offsets.maxOf { it.first }, 0.01f)
        }
    }

    @Test
    fun lastItemFillsItsRowOnlyWhenAlone() {
        val odd = table(5, columns = 2)
        assertTrue(odd.isFullRow(4))
        assertEquals(odd.left + odd.width / 2f, odd.offsets.last().first, 0.01f)
        assertFalse(table(6, columns = 2).isFullRow(5))
        assertFalse(table(5, columns = 1).isFullRow(4))
    }

    @Test
    fun panelNeverTouchesTheBallAndFitsTheScreen() {
        // The available height in landscape on a small phone
        val maxHeight = 344f
        for (count in 3..9) for (button in listOf(40f, 48f, 56f)) for (radius in listOf(60f, 80f, 120f)) {
            val columns = PanelLayout.columnsToFit(count, button, maxHeight)
            val panel = table(count, columns, radius, button)
            assertTrue(-panel.left - panel.width >= 22.5f + PanelLayout.GAP_DP)
            assertTrue(panel.height <= maxHeight)
            assertEquals(count, panel.offsets.size)
            assertTrue(panel.offsets.all { abs(it.second) + button / 2f <= panel.height / 2f + 0.01f })
        }
    }
}

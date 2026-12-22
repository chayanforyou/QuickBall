package io.github.chayanforyou.quickball.ui.floating.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max

class GridLayoutTest {

    private fun assertApart(offsets: List<Pair<Float, Float>>, button: Float, halfFab: Float) {
        offsets.forEachIndexed { index, a ->
            assertTrue(max(abs(a.first), abs(a.second)) >= halfFab + button / 2f)
            offsets.drop(index + 1).forEach { b ->
                assertTrue(max(abs(a.first - b.first), abs(a.second - b.second)) >= button)
            }
        }
    }

    @Test
    fun fiveItemsSurroundTheBall() {
        val offsets = GridLayout.compute(5, 48f, 80f, 22.5f, 1f).offsets
        assertEquals(
            listOf(0f to -56f, 0f to 56f, -56f to -56f, -56f to 0f, -56f to 56f),
            offsets.map { (x, y) -> x + 0f to y + 0f }
        )
    }

    @Test
    fun itemsNeverOverlapAndStayOnScreen() {
        // Phone upright and in landscape, ball anywhere along the edge
        for ((width, height) in listOf(360f to 800f, 800f to 360f, 640f to 320f)) {
            for (count in 3..9) for (button in listOf(40f, 48f, 56f)) for (radius in listOf(60f, 90f, 120f)) {
                val halfFab = 30f
                val margin = 8f + button / 2f
                for (ballY in 36..(height - 36f).toInt()) {
                    val offsets = GridLayout.compute(
                        count, button, radius, halfFab, 1f,
                        spaceAbove = ballY - margin,
                        spaceBelow = height - margin - ballY,
                        spaceInwards = width - 36f - margin
                    ).offsets
                    assertEquals(count, offsets.size)
                    assertApart(offsets, button, halfFab)
                    offsets.forEach { (x, y) ->
                        assertTrue(ballY + y >= margin - 0.01f && ballY + y <= height - margin + 0.01f)
                        assertTrue(-x <= width - 36f - margin + 0.01f)
                    }
                }
            }
        }
    }
}

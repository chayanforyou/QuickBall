package io.github.chayanforyou.quickball.ui.floating.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class HoneycombLayoutTest {

    @Test
    fun combLooksTheSameAboveAndBelowTheBall() {
        for (count in listOf(2, 3, 4, 5, 6, 7, 9)) {
            val offsets = HoneycombLayout.compute(count, 48f, 80f, 22.5f, 1f).offsets
            assertEquals(count, offsets.size)
            assertEquals(0f, offsets.sumOf { it.second.toDouble() }.toFloat(), 0.01f)
        }
    }

    @Test
    fun combGrowsInwardsInsteadOfAlongTheEdge() {
        fun height(count: Int) = HoneycombLayout.compute(count, 48f, 80f, 22.5f, 1f).offsets.let { offsets ->
            offsets.maxOf { it.second } - offsets.minOf { it.second }
        }
        for (count in 7..9) assertEquals(height(6), height(count), 0.01f)
    }

    @Test
    fun cellsNeverOverlapAndStayOnScreen() {
        // Phone upright and in landscape, ball anywhere along the edge
        for ((width, height) in listOf(360f to 800f, 800f to 360f, 640f to 320f)) {
            for (count in 3..9) for (button in listOf(40f, 48f, 56f)) for (radius in listOf(60f, 80f, 120f)) {
                val halfFab = 30f
                val margin = 8f + button / 2f
                for (ballY in 36..(height - 36f).toInt()) {
                    val offsets = HoneycombLayout.compute(
                        count, button, radius, halfFab, 1f,
                        spaceAbove = ballY - margin,
                        spaceBelow = height - margin - ballY,
                        spaceInwards = width - 36f - margin
                    ).offsets
                    assertEquals(count, offsets.size)
                    offsets.forEachIndexed { index, (x, y) ->
                        assertTrue(ballY + y >= margin - 0.01f && ballY + y <= height - margin + 0.01f)
                        assertTrue(-x <= width - 36f - margin + 0.01f)

                        // Neighbours face each other with their flat sides
                        val ratio = HoneycombLayout.HEIGHT_RATIO
                        assertTrue(hypot(x, y) >= (halfFab + button / 2f) * ratio)
                        offsets.drop(index + 1).forEach { (otherX, otherY) ->
                            assertTrue(hypot(x - otherX, y - otherY) >= button * ratio)
                        }
                    }
                }
            }
        }
    }
}

package io.github.chayanforyou.quickball.ui.floating.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DialLayoutTest {

    private fun dial(count: Int) =
        DialLayout.compute(count, buttonSize = 48f, radius = 90f, halfFab = 22.5f, density = 1f)

    @Test
    fun restingDialMatchesTheFan() {
        for (count in 3..5) {
            val dial = dial(count)
            val fan = FanLayout.compute(count, 48f, 90f, 22.5f, 1f)

            assertFalse(dial.canRotate)
            dial.slots(0f).map { dial.offset(it) }.zip(fan.offsets).forEach { (actual, expected) ->
                assertEquals(expected.first, actual.first, 0.01f)
                assertEquals(expected.second, actual.second, 0.01f)
            }
        }
    }

    @Test
    fun onlyFiveItemsAreVisibleAtEveryRestingPosition() {
        for (count in 6..9) {
            val dial = dial(count)
            for (rotation in 0..count - 5) {
                val visible = dial.slots(rotation.toFloat()).filter { dial.alpha(it) > 0f }
                assertEquals(listOf(-2f, -1f, 0f, 1f, 2f), visible.sorted())
                visible.forEach { assertEquals(1f, dial.alpha(it), 0f) }
            }
        }
    }

    @Test
    fun nextItemPeeksOnlyOnSidesWithMoreItems() {
        val dial = DialLayout.compute(7, buttonSize = 48f, radius = 90f, halfFab = 22.5f, density = 1f, hasPeek = true)
        fun itemsWhere(rotation: Float, matches: (Float) -> Boolean) =
            dial.slots(rotation).withIndex().filter { matches(dial.alpha(it.value)) }.map { it.index }

        assertEquals(listOf(0, 1, 2, 3, 4), itemsWhere(0f) { it == 1f })
        assertEquals(listOf(5), itemsWhere(0f) { it > 0f && it < 1f })
        assertEquals(listOf(0, 6), itemsWhere(1f) { it > 0f && it < 1f })
        assertEquals(listOf(1), itemsWhere(2f) { it > 0f && it < 1f })
    }

    @Test
    fun dialStopsAtTheFirstAndLastItem() {
        val dial = dial(8)
        assertEquals(0f, dial.limit(-0.5f), 0f)
        assertEquals(1.5f, dial.limit(1.5f), 0f)
        assertEquals(3f, dial.limit(7f), 0f)

        // First item in the top slot, last item in the bottom slot
        assertEquals(-2f, dial.slots(0f).first(), 0f)
        assertEquals(2f, dial.slots(3f).last(), 0f)

        // Nothing to turn when every item is visible
        assertEquals(0f, dial(4).limit(2f), 0f)
    }

    @Test
    fun connectorsBendLikeInTheFan() {
        for (count in 3..5) {
            val fan = FanLayout.compute(count, 48f, 90f, 22.5f, 1f)
            val dial = dial(count)
            dial.slots(0f).map { dial.curveBend(it) }.zip(FanLayout.curveBends(fan.offsets)).forEach { (actual, expected) ->
                assertEquals(expected, actual, 0.01f)
            }
        }
    }

    @Test
    fun itemsFollowTheFinger() {
        val dial = dial(8)
        // Finger on the left side of the disc, moving up: items move up, so the rotation grows
        assertTrue(dial.rotationDelta(-90f, 0f, 0f, -10f) > 0f)
        assertTrue(dial.rotationDelta(-90f, 0f, 0f, 10f) < 0f)
        // Moving straight away from the center does not turn the dial
        assertEquals(0f, dial.rotationDelta(-90f, 0f, -10f, 0f), 0f)
    }

    @Test
    fun releasedDialRestsOnASlot() {
        val dial = dial(8)
        assertEquals(1, dial.restRotation(1.4f, 0f))
        assertEquals(2, dial.restRotation(1.6f, 0f))
        assertEquals(3, dial.restRotation(1f, 14f))
        assertEquals(0, dial.restRotation(1f, -1000f))
        assertEquals(3, dial.restRotation(1f, 1000f))
    }

    @Test
    fun pieSlicesFindTheirItem() {
        for (count in 3..9) for (radius in listOf(60f, 80f, 120f)) {
            val pie = DialLayout.computePie(count, buttonSize = 48f, radius = radius, halfFab = 22.5f, density = 1f)
            for (rotation in 0..(count - 5).coerceAtLeast(0)) {
                pie.slots(rotation.toFloat()).forEachIndexed { index, slot ->
                    val (x, y) = pie.offset(slot)
                    if (pie.alpha(slot) == 1f) assertEquals(index, pie.itemAt(x, y, rotation.toFloat()))
                }
            }
            // The ball, the far side and the space around the pie belong to no item
            assertEquals(null, pie.itemAt(-22f, 0f, 0f))
            assertEquals(null, pie.itemAt(radius, 0f, 0f))
            assertEquals(null, pie.itemAt(-pie.discRadius - 1f, 0f, 0f))
        }
    }

    @Test
    fun pieItemsKeepTheDistanceAndSitInTheMiddle() {
        for (button in listOf(40f, 48f, 56f)) for (radius in listOf(70f, 80f, 120f)) {
            val pie = DialLayout.computePie(5, button, radius, halfFab = 30f, density = 1f)
            assertEquals(-radius, pie.offset(0f).first, 0.01f)
            assertEquals(radius, (pie.hubRadius + pie.discRadius) / 2f, 0.01f)
        }
    }
}

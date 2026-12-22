package io.github.chayanforyou.quickball.ui.floating.layout

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

class DialLayout(
    private val itemCount: Int,
    private val ringRadius: Float,
    val stepRad: Double,
    val hubRadius: Float,
    val discRadius: Float,
    private val fadeSlots: Float = 1f
) {
    // Rotation that shows the last item in the bottom slot
    private val maxRotation = itemCount - visibleCount(itemCount)
    val canRotate = maxRotation > 0

    // Position of the middle slot, counted from the top one
    private val middleSlot = (visibleCount(itemCount) - 1) / 2f

    val edgeSlot = middleSlot + 0.5f

    fun slots(rotation: Float): List<Float> {
        return List(itemCount) { index -> index - middleSlot - rotation }
    }

    fun limit(rotation: Float): Float = rotation.coerceIn(0f, maxRotation.toFloat())

    fun offset(slot: Float): Pair<Float, Float> {
        val angle = slot * stepRad
        return Pair((-cos(angle) * ringRadius).toFloat(), (sin(angle) * ringRadius).toFloat())
    }

    fun alpha(slot: Float): Float {
        return ((EDGE_SLOT - abs(slot)) / fadeSlots + 1f).coerceIn(0f, 1f)
    }

    fun itemAt(x: Float, y: Float, rotation: Float): Int? {
        if (x > 0f || hypot(x, y) !in hubRadius..discRadius) return null
        val slot = (atan2(y, -x) / stepRad).toFloat()
        return (slot + middleSlot + rotation).roundToInt().takeIf { it in 0 until itemCount }
    }

    fun curveBend(slot: Float): Float = (-slot / middleSlot).coerceIn(-1f, 1f)

    fun rotationDelta(x: Float, y: Float, dx: Float, dy: Float): Float {
        // Points near the center would turn the dial far too fast
        val radius = max(hypot(x, y), hubRadius)
        return ((x * dy - y * dx) / (radius * radius) / stepRad).toFloat()
    }

    fun restRotation(rotation: Float, slotsPerSecond: Float): Int {
        val glide = (slotsPerSecond * GLIDE_SECONDS).coerceIn(-MAX_GLIDE_SLOTS, MAX_GLIDE_SLOTS)
        return limit(rotation + glide).roundToInt()
    }

    companion object {
        const val VISIBLE_ITEMS = 5

        private const val EDGE_SLOT = (VISIBLE_ITEMS - 1) / 2f

        private const val DISC_PADDING_DP = 8f
        // Space between the FAB and the slices of a pie
        const val PIE_GAP_DP = 8f
        private const val PIE_FADE_SLOTS = 0.5f

        // Space between a button and the inner and outer edge of its slice
        private const val PIE_PADDING_DP = 4f

        private const val GLIDE_SECONDS = 0.15f
        private const val MAX_GLIDE_SLOTS = 5f

        fun visibleCount(itemCount: Int): Int = minOf(itemCount, VISIBLE_ITEMS)

        fun compute(
            count: Int,
            buttonSize: Float,
            radius: Float,
            halfFab: Float,
            density: Float,
            maxHalfSpan: Float = Float.MAX_VALUE
        ): DialLayout {
            val visibleCount = visibleCount(count)
            val fan = FanLayout.compute(visibleCount, buttonSize, radius, halfFab, density, maxHalfSpan)
            val ringRadius = fan.offsets.first().let { (x, y) -> hypot(x, y) }

            return DialLayout(
                itemCount = count,
                ringRadius = ringRadius,
                stepRad = fan.arcEdgeAngle * PI / 180 * 2 / (visibleCount - 1),
                hubRadius = fan.arcRadius,
                discRadius = ringRadius + buttonSize / 2f + DISC_PADDING_DP * density
            )
        }

        fun computePie(count: Int, buttonSize: Float, radius: Float, halfFab: Float, density: Float): DialLayout {
            val halfWidth = buttonSize / 2f + PIE_PADDING_DP * density
            val ringRadius = max(radius, halfFab + PIE_GAP_DP * density + halfWidth)

            return DialLayout(
                itemCount = count,
                ringRadius = ringRadius,
                stepRad = PI / visibleCount(count),
                hubRadius = ringRadius - halfWidth,
                discRadius = ringRadius + halfWidth,
                fadeSlots = PIE_FADE_SLOTS
            )
        }
    }
}

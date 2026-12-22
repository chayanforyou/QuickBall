package io.github.chayanforyou.quickball.ui.floating.gesture

import android.animation.ValueAnimator
import android.content.Context
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import io.github.chayanforyou.quickball.ui.floating.layout.DialLayout
import io.github.chayanforyou.quickball.utils.performHapticFeedback
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

class DialRotator(
    private val context: Context,
    private val layout: DialLayout,
    private val centerX: Float,
    private val centerY: Float,
    private val isOnRight: Boolean,
    startRotation: Int,
    private val onRotate: () -> Unit,
    private val onRest: (Int) -> Unit
) {
    var rotation = layout.limit(startRotation.toFloat())
        private set

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var velocityTracker: VelocityTracker? = null
    private var animator: ValueAnimator? = null
    private var isTracking = false
    private var isDragging = false
    private var pointerId = MotionEvent.INVALID_POINTER_ID
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f

    fun isOnDisc(event: MotionEvent): Boolean {
        val distance = hypot(event.x - centerX, event.y - centerY)
        return distance in layout.hubRadius..layout.discRadius
    }

    fun itemAt(event: MotionEvent): Int? {
        val x = event.x - centerX
        return layout.itemAt(if (isOnRight) x else -x, event.y - centerY, rotation)
    }

    fun onTouch(event: MotionEvent): Boolean {
        if (!layout.canRotate) return false

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> startTracking(event)
            MotionEvent.ACTION_MOVE -> if (isTracking) drag(event)
            MotionEvent.ACTION_POINTER_UP -> if (isTracking) switchPointer(event)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val wasDragging = isDragging
                if (isTracking) release(event)
                return wasDragging
            }
        }
        return isDragging
    }

    fun settle() {
        animator?.cancel()
        rotation = rotation.roundToInt().toFloat()
    }

    fun stop() {
        animator?.cancel()
        stopTracking()
    }

    private fun startTracking(event: MotionEvent) {
        stopTracking()
        if (!isOnDisc(event)) return

        animator?.cancel()
        isTracking = true
        followPointer(event, event.actionIndex)
        velocityTracker = VelocityTracker.obtain().apply { addMovement(event) }
    }

    private fun switchPointer(event: MotionEvent) {
        if (event.getPointerId(event.actionIndex) != pointerId) return
        followPointer(event, if (event.actionIndex == 0) 1 else 0)
    }

    private fun followPointer(event: MotionEvent, index: Int) {
        pointerId = event.getPointerId(index)
        downX = event.getX(index)
        downY = event.getY(index)
        lastX = downX
        lastY = downY
    }

    private fun drag(event: MotionEvent) {
        velocityTracker?.addMovement(event)
        val index = event.findPointerIndex(pointerId)
        if (index < 0) return
        val x = event.getX(index)
        val y = event.getY(index)

        if (!isDragging) {
            if (hypot(x - downX, y - downY) < touchSlop) return
            isDragging = true
        } else {
            val delta = rotationDelta(x - lastX, y - lastY)
            rotateTo(layout.limit(rotation + delta), withTicks = true)
        }
        lastX = x
        lastY = y
    }

    private fun release(event: MotionEvent) {
        var speed = 0f
        velocityTracker?.takeIf { isDragging && event.actionMasked == MotionEvent.ACTION_UP }?.let {
            it.computeCurrentVelocity(1000)
            speed = rotationDelta(it.getXVelocity(pointerId), it.getYVelocity(pointerId))
        }
        stopTracking()

        val target = layout.restRotation(rotation, speed)
        onRest(target)
        animateTo(target.toFloat())
    }

    private fun stopTracking() {
        isTracking = false
        isDragging = false
        velocityTracker?.recycle()
        velocityTracker = null
    }

    private fun animateTo(target: Float) {
        val distance = abs(target - rotation)
        if (distance == 0f) return

        animator = ValueAnimator.ofFloat(rotation, target).apply {
            duration = SNAP_DURATION + (distance * GLIDE_DURATION_PER_SLOT).toLong()
            interpolator = DecelerateInterpolator()
            addUpdateListener { rotateTo(it.animatedValue as Float, withTicks = true) }
            start()
        }
    }

    private fun rotateTo(value: Float, withTicks: Boolean = false) {
        if (withTicks && value.roundToInt() != rotation.roundToInt()) context.performHapticFeedback()
        rotation = value
        onRotate()
    }

    private fun rotationDelta(dx: Float, dy: Float): Float {
        val delta = layout.rotationDelta(lastX - centerX, lastY - centerY, dx, dy)
        return if (isOnRight) delta else -delta
    }

    private companion object {
        const val SNAP_DURATION = 150L
        const val GLIDE_DURATION_PER_SLOT = 90f
    }
}

package io.github.chayanforyou.quickball.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class SafeCoerceInTest {

    @Test
    fun keepsValueInsideRange() {
        assertEquals(50, 50.safeCoerceIn(10, 100))
        assertEquals(10, 5.safeCoerceIn(10, 100))
        assertEquals(100, 500.safeCoerceIn(10, 100))
    }

    @Test
    fun returnsMinWhenRangeIsEmpty() {
        // Screen size 0: the bottom limit ends up above the top one
        assertEquals(300, 0.safeCoerceIn(300, -426))
        assertEquals(0, 40.safeCoerceIn(0, -126))
    }
}

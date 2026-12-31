package com.edvan.falat.ime

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HoldToRepeatHandlerTest {

    @Test
    fun singleShortTapDeletesExactlyOneCharacter() {
        val dispatcher = StandardTestDispatcher()
        val scope = TestScope(dispatcher)
        val handler = HoldToRepeatHandler()
        var deletes = 0

        handler.start(scope) { deletes++ }
        runCurrentWithAdvance(scope, 120L)
        handler.stop()
        runCurrentWithAdvance(scope, 600L)

        assertEquals(1, deletes)
        assertFalse(handler.isRepeating)
    }

    @Test
    fun continuousHoldRepeatsSmoothlyAcceleratesAndStopsOnRelease() {
        val dispatcher = StandardTestDispatcher()
        val scope = TestScope(dispatcher)
        val handler = HoldToRepeatHandler()
        val steps = ArrayList<Int>()

        assertEquals(55L, handler.intervalForStep(0))
        assertTrue(handler.intervalForStep(5) < handler.intervalForStep(0))
        assertEquals(28L, handler.intervalForStep(10))
        assertEquals(28L, handler.intervalForStep(25))

        handler.start(scope) { step -> steps.add(step) }
        assertEquals(listOf(0), steps)

        // Before 300ms initial delay ends, still only 1 deletion
        runCurrentWithAdvance(scope, 290L)
        assertEquals(1, steps.size)

        // Past initial delay + 700ms continuous hold -> continuous accelerating repeats
        runCurrentWithAdvance(scope, 700L)
        val countOnHold = steps.size
        assertTrue("Expected continuous repeat deletions, got $countOnHold", countOnHold >= 12)

        // Releasing stops immediately with zero trailing deletions
        handler.stop()
        assertFalse(handler.isRepeating)
        runCurrentWithAdvance(scope, 500L)
        assertEquals(countOnHold, steps.size)
    }

    private fun runCurrentWithAdvance(scope: TestScope, ms: Long) {
        scope.advanceTimeBy(ms)
        scope.runCurrent()
    }
}

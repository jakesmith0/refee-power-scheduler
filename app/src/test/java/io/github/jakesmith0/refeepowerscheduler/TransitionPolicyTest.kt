package io.github.jakesmith0.refeepowerscheduler

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransitionPolicyTest {
    private val planned = 1_000_000L

    @Test
    fun offExecutesInsideItsWindowWhenStateIsOff() {
        assertTrue(TransitionPolicy.shouldExecute(
            TransitionType.OFF, planned, planned + 30_000L, DesiredState.OFF
        ))
    }

    @Test
    fun lateOffIsSkipped() {
        assertFalse(TransitionPolicy.shouldExecute(
            TransitionType.OFF, planned, planned + 120_001L, DesiredState.OFF
        ))
    }

    @Test
    fun offNeverExecutesWhenCurrentStateIsOn() {
        assertFalse(TransitionPolicy.shouldExecute(
            TransitionType.OFF, planned, planned + 1_000L, DesiredState.ON
        ))
    }

    @Test
    fun excessivelyEarlyOffIsSkipped() {
        assertFalse(TransitionPolicy.shouldExecute(
            TransitionType.OFF, planned, planned - 5_001L, DesiredState.OFF
        ))
    }

    @Test
    fun missedOnCanCatchUpWhileCurrentStateIsOn() {
        assertTrue(TransitionPolicy.shouldExecute(
            TransitionType.ON, planned, planned + 3_600_000L, DesiredState.ON
        ))
    }

    @Test
    fun staleOnIsSkippedOnceCurrentStateIsOff() {
        assertFalse(TransitionPolicy.shouldExecute(
            TransitionType.ON, planned, planned + 12_000_000L, DesiredState.OFF
        ))
    }
}

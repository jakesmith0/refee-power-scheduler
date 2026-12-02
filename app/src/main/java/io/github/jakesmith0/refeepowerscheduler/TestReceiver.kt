package io.github.jakesmith0.refeepowerscheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import java.time.Instant

class TestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        Thread {
            try { execute(context, intent) } finally { pending.finish() }
        }.start()
    }

    private fun execute(context: Context, intent: Intent) {
        val repo = TestRepository(context)
        var state = repo.load()
        if (!state.active) return
        if (System.currentTimeMillis() > state.expiresEpochMs) {
            TestCoordinator.recoverInterrupted(context, "expired")
            return
        }

        when (intent.getStringExtra(TestCoordinator.EXTRA_PHASE)) {
            "OFF" -> {
                val ok = PowerExecutor.ensureOff(context, "self-test OFF")
                state = state.copy(offOk = ok, result = if (ok) "OFF verified; waiting for ON" else "OFF failed; ON recovery still armed")
                repo.save(state)
            }
            "ON" -> {
                val ok = PowerExecutor.ensureOn(context, "self-test ON")
                state = state.copy(onOk = ok, result = if (ok) "ON verified; final check pending" else "ON verification failed")
                repo.save(state)
            }
            "VERIFY" -> finishTest(context, state)
        }
    }

    private fun finishTest(context: Context, state: TestState) {
        PowerExecutor.ensureOn(context, "self-test final recovery")
        val currentOn = Hardware.controller().readState() == PowerState.ON
        val sameBoot = SystemClock.elapsedRealtime() >= state.startedUptimeMs
        val passed = state.offOk && state.onOk && currentOn && sameBoot
        val result = if (passed) {
            "PASS: OFF verified, ON verified, Android uptime continuous"
        } else {
            "FAIL: off=${state.offOk}, on=${state.onOk}, finalOn=$currentOn, continuousUptime=$sameBoot"
        }
        TestCoordinator.cancelAlarms(context)
        TestRepository(context).save(TestState(active = false, lastPassed = passed, result = result))
        EventLogRepository(context).add("Self-test result: $result")
        val schedule = ScheduleRepository(context).load()
        if (ScheduleEngine.safeRecoveryAction(schedule, Instant.now()) == TransitionType.ON) {
            PowerExecutor.ensureOn(context, "post-test schedule recovery")
        }
        AlarmCoordinator.scheduleNext(context, schedule, Instant.now())
    }
}

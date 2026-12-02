package io.github.jakesmith0.refeepowerscheduler

import android.content.Context

object PowerExecutor {
    fun ensureOn(context: Context, reason: String, attempts: Int = 2): Boolean {
        val controller = Hardware.controller()
        if (controller.readState() == PowerState.ON) return true
        repeat(attempts) { attempt ->
            if (controller.turnOn()) {
                EventLogRepository(context).add("ON succeeded: $reason; attempt=${attempt + 1}")
                return true
            }
            if (attempt + 1 < attempts) Thread.sleep(750)
        }
        EventLogRepository(context).add("ON FAILED: $reason; leaving fail-safe path active")
        return false
    }

    fun ensureOff(context: Context, reason: String, attempts: Int = 2): Boolean {
        val controller = Hardware.controller()
        if (controller.readState() == PowerState.OFF) return true
        repeat(attempts) { attempt ->
            if (controller.turnOff()) {
                EventLogRepository(context).add("OFF succeeded: $reason; attempt=${attempt + 1}")
                return true
            }
            if (attempt + 1 < attempts) Thread.sleep(750)
        }
        EventLogRepository(context).add("OFF FAILED: $reason; screen left ON/unknown")
        return false
    }
}

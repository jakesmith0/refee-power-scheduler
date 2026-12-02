package io.github.jakesmith0.refeepowerscheduler

import android.os.Build

enum class PowerState { ON, OFF, UNKNOWN }

data class HardwareStatus(
    val profileName: String,
    val rootAvailable: Boolean,
    val panelPowerAvailable: Boolean,
    val details: String
)

interface PowerController {
    fun status(): HardwareStatus
    fun readState(): PowerState
    fun turnOn(): Boolean
    fun turnOff(): Boolean
}

class RefeePanelPowerController : PowerController {
    private val powerPath = "/sys/class/lcd/power"

    override fun status(): HardwareStatus {
        val root = RootRunner.run("id").let { it.ok && it.output.contains("uid=0") }
        val node = RootRunner.run("test -w $powerPath && echo yes").output.contains("yes")
        val profile = "Refee / Solus Vision Amlogic"
        val details = "manufacturer=${Build.MANUFACTURER}, model=${Build.MODEL}, device=${Build.DEVICE}"
        return HardwareStatus(profile, root, node, details)
    }

    override fun readState(): PowerState {
        val result = RootRunner.run("cat $powerPath")
        if (!result.ok) return PowerState.UNKNOWN
        return when {
            result.output.contains("state: 1") -> PowerState.ON
            result.output.contains("state: 0") -> PowerState.OFF
            else -> PowerState.UNKNOWN
        }
    }

    override fun turnOn(): Boolean =
        RootRunner.run("echo 1 > $powerPath").ok && readState() == PowerState.ON

    override fun turnOff(): Boolean =
        RootRunner.run("echo 0 > $powerPath").ok && readState() == PowerState.OFF
}

object Hardware {
    fun controller(): PowerController = RefeePanelPowerController()
}

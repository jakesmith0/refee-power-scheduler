package io.github.jakesmith0.refeepowerscheduler

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import android.os.PowerManager

data class HardeningStatus(
    val batteryExempt: Boolean,
    val exactAlarms: Boolean,
    val rootAvailable: Boolean
)

object HardeningManager {
    fun apply(context: Context): HardeningStatus {
        val pkg = context.packageName
        val root = RootRunner.run("id").let { it.ok && it.output.contains("uid=0") }
        if (root) {
            val commands = listOf(
                "dumpsys deviceidle whitelist +$pkg",
                "am set-inactive $pkg false",
                "cmd appops set $pkg RUN_IN_BACKGROUND allow",
                "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow",
                "cmd appops set $pkg SCHEDULE_EXACT_ALARM allow"
            )
            commands.forEach { RootRunner.run("$it >/dev/null 2>&1 || true", 3) }
        }
        return status(context)
    }

    fun status(context: Context): HardeningStatus {
        val power = context.getSystemService(PowerManager::class.java)
        val battery = power.isIgnoringBatteryOptimizations(context.packageName)
        val alarm = context.getSystemService(AlarmManager::class.java)
        val exact = Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms()
        val root = RootRunner.run("id", 2).let { it.ok && it.output.contains("uid=0") }
        return HardeningStatus(battery, exact, root)
    }
}

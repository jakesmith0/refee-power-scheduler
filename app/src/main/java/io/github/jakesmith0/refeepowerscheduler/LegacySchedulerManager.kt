package io.github.jakesmith0.refeepowerscheduler

import android.content.Context
import android.content.pm.PackageManager

object LegacySchedulerManager {
    const val PACKAGE = "com.wyst.powersetup"

    fun isInstalled(context: Context): Boolean = try {
        context.packageManager.getApplicationInfo(PACKAGE, PackageManager.MATCH_DISABLED_COMPONENTS)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    fun isEnabled(context: Context): Boolean {
        if (!isInstalled(context)) return false
        return when (context.packageManager.getApplicationEnabledSetting(PACKAGE)) {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> false
            else -> true
        }
    }

    fun takeControl(context: Context): Boolean {
        if (!TestRepository(context).load().lastPassed) return false
        RootRunner.run("am force-stop $PACKAGE").let {
            if (!it.ok) return false
        }
        return RootRunner.run("pm disable-user --user 0 $PACKAGE").ok
    }

    fun restore(): Boolean = RootRunner.run("pm enable $PACKAGE").ok
}

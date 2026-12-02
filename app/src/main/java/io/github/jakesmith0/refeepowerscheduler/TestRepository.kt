package io.github.jakesmith0.refeepowerscheduler

import android.content.Context

data class TestState(
    val active: Boolean = false,
    val startedUptimeMs: Long = 0L,
    val expiresEpochMs: Long = 0L,
    val offOk: Boolean = false,
    val onOk: Boolean = false,
    val lastPassed: Boolean = false,
    val result: String = "Not tested"
)

class TestRepository(context: Context) {
    private val prefs = context.getSharedPreferences("self_test", Context.MODE_PRIVATE)

    fun load(): TestState = TestState(
        active = prefs.getBoolean("active", false),
        startedUptimeMs = prefs.getLong("started_uptime", 0L),
        expiresEpochMs = prefs.getLong("expires_epoch", 0L),
        offOk = prefs.getBoolean("off_ok", false),
        onOk = prefs.getBoolean("on_ok", false),
        lastPassed = prefs.getBoolean("last_passed", false),
        result = prefs.getString("result", "Not tested") ?: "Not tested"
    )

    fun save(state: TestState) {
        prefs.edit()
            .putBoolean("active", state.active)
            .putLong("started_uptime", state.startedUptimeMs)
            .putLong("expires_epoch", state.expiresEpochMs)
            .putBoolean("off_ok", state.offOk)
            .putBoolean("on_ok", state.onOk)
            .putBoolean("last_passed", state.lastPassed)
            .putString("result", state.result)
            .apply()
    }
}

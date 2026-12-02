package io.github.jakesmith0.refeepowerscheduler

import android.content.Context
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalTime

class ScheduleRepository(context: Context) {
    private val prefs = context.getSharedPreferences("schedule", Context.MODE_PRIVATE)

    fun load(): WeeklySchedule {
        val raw = prefs.getString("weekly_schedule", null) ?: return WeeklySchedule()
        return runCatching { decode(JSONObject(raw)) }.getOrElse { WeeklySchedule() }
    }

    fun save(schedule: WeeklySchedule) {
        prefs.edit().putString("weekly_schedule", encode(schedule).toString()).apply()
    }

    private fun encode(schedule: WeeklySchedule): JSONObject {
        val days = JSONObject()
        DayOfWeek.entries.forEach { day ->
            val rule = schedule.days[day] ?: DaySchedule()
            days.put(day.name, JSONObject()
                .put("mode", rule.mode.name)
                .put("on", rule.onTime.toString())
                .put("off", rule.offTime.toString()))
        }
        return JSONObject()
            .put("enabled", schedule.enabled)
            .put("zoneId", schedule.zoneId)
            .put("revision", schedule.revision)
            .put("days", days)
    }

    private fun decode(json: JSONObject): WeeklySchedule {
        val dayObject = json.getJSONObject("days")
        val rules = DayOfWeek.entries.associateWith { day ->
            val rule = dayObject.getJSONObject(day.name)
            DaySchedule(
                mode = DayMode.valueOf(rule.getString("mode")),
                onTime = LocalTime.parse(rule.getString("on")),
                offTime = LocalTime.parse(rule.getString("off"))
            )
        }
        return WeeklySchedule(
            enabled = json.optBoolean("enabled", false),
            zoneId = json.optString("zoneId", "Europe/London"),
            days = rules,
            revision = json.optLong("revision", 1L)
        )
    }
}

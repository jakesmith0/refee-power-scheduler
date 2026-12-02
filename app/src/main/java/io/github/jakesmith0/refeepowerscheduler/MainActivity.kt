package io.github.jakesmith0.refeepowerscheduler

import android.annotation.SuppressLint
import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {
    private val repository by lazy { ScheduleRepository(this) }
    private lateinit var scheduleSwitch: Switch
    private lateinit var zoneEdit: EditText
    private lateinit var summaryText: TextView
    private lateinit var statusText: TextView
    private lateinit var logText: TextView
    private val rows = linkedMapOf<DayOfWeek, DayRow>()
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    data class DayRow(
        val mode: Spinner,
        val on: Button,
        val off: Button
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        loadScheduleIntoUi()
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    @SuppressLint("SetTextI18n")
    private fun buildUi() {
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(32))
        }
        scroll.addView(root)

        root.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 24f
            setTypeface(typeface, Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = getString(R.string.app_tagline)
            textSize = 15f
            setPadding(0, dp(4), 0, dp(14))
        })

        root.addView(label("Timer status"))
        summaryText = TextView(this).apply {
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, 0, dp(10))
            setTextIsSelectable(true)
        }
        root.addView(summaryText, matchWrap())
        root.addView(button("Refresh timer status") { refreshStatus() })

        root.addView(label("Automatic weekly timer"))
        scheduleSwitch = Switch(this).apply { text = "Enable automatic ON/OFF schedule" }
        root.addView(scheduleSwitch, matchWrap())
        root.addView(TextView(this).apply {
            text = "Changes below do nothing until you press Save & apply timer. If the device unexpectedly restarts, the fail-safe behaviour is to leave the screen ON until the next genuine OFF event."
            textSize = 13f
            setPadding(0, dp(2), 0, dp(8))
        })

        root.addView(label("Schedule timezone"))
        zoneEdit = EditText(this).apply {
            setSingleLine(true)
            hint = "Europe/London"
        }
        root.addView(zoneEdit, matchWrap())

        root.addView(label("Weekly schedule"))
        root.addView(TextView(this).apply {
            text = getString(R.string.schedule_help)
            textSize = 13f
        })

        root.addView(TextView(this).apply {
            text = "For Scheduled days, the first time is ON and the second is OFF."
            textSize = 13f
        })
        val presets = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        presets.addView(button("Copy Monday to every day") { copyMonday(all = true) }, weighted())
        presets.addView(button("Copy Monday to Mon–Fri") { copyMonday(all = false) }, weighted())
        root.addView(presets, matchWrap())

        DayOfWeek.entries.forEach { day ->
            val holder = buildDayRow(day)
            rows[day] = holder.first
            root.addView(holder.second, matchWrap())
        }
        root.addView(button("SAVE & APPLY TIMER") { saveSchedule() })

        root.addView(label("Commissioning & reliability"))
        root.addView(TextView(this).apply {
            text = "The panel self-test turns the visible display OFF after 30 seconds, turns it back ON one minute later, then verifies the panel state and that Android stayed running."
            textSize = 13f
        })
        root.addView(button("Test panel timer (about 100 seconds)") { runSelfTest() })
        root.addView(button("Apply reliability / background permissions") {
            HardeningManager.apply(this)
            refreshStatus()
        })
        root.addView(button("Disable factory Power Alarm after successful test") { takeControl() })
        root.addView(button("Restore factory Power Alarm") {
            LegacySchedulerManager.restore()
            refreshStatus()
        })

        root.addView(label("Technical diagnostics"))
        statusText = TextView(this).apply {
            textSize = 13f
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        root.addView(statusText, matchWrap())

        root.addView(label("Recent scheduler events"))
        logText = TextView(this).apply {
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        root.addView(logText, matchWrap())
        setContentView(scroll)
    }

    private fun buildDayRow(day: DayOfWeek): Pair<DayRow, View> {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        val dayLabel = TextView(this).apply {
            text = day.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
            setTypeface(typeface, Typeface.BOLD)
        }
        container.addView(dayLabel, LinearLayout.LayoutParams(dp(54), ViewGroup.LayoutParams.WRAP_CONTENT))
        val mode = Spinner(this)
        mode.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            listOf("Scheduled", "Always on", "Always off")
        )
        container.addView(mode, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val on = timeButton("08:30")
        val off = timeButton("18:00")
        container.addView(on, LinearLayout.LayoutParams(dp(86), ViewGroup.LayoutParams.WRAP_CONTENT))
        container.addView(off, LinearLayout.LayoutParams(dp(86), ViewGroup.LayoutParams.WRAP_CONTENT))
        mode.setOnItemSelectedListener(SimpleItemSelectedListener { index ->
            val enabled = index == 0
            on.isEnabled = enabled
            off.isEnabled = enabled
        })
        return DayRow(mode, on, off) to container
    }

    private fun timeButton(initial: String): Button = Button(this).apply {
        text = initial
        setOnClickListener {
            val current = runCatching { LocalTime.parse(text.toString(), timeFormat) }
                .getOrDefault(LocalTime.NOON)
            TimePickerDialog(
                this@MainActivity,
                { _, hour, minute -> text = LocalTime.of(hour, minute).format(timeFormat) },
                current.hour, current.minute, true
            ).show()
        }
    }
    private fun copyMonday(all: Boolean) {
        val source = rows[DayOfWeek.MONDAY] ?: return
        val targets = if (all) DayOfWeek.entries else DayOfWeek.entries.filter { it.value <= 5 }
        targets.forEach { day ->
            val target = rows[day] ?: return@forEach
            target.mode.setSelection(source.mode.selectedItemPosition)
            target.on.text = source.on.text
            target.off.text = source.off.text
        }
    }

    private fun loadScheduleIntoUi() {
        val schedule = repository.load()
        scheduleSwitch.isChecked = schedule.enabled
        zoneEdit.setText(schedule.zoneId)
        DayOfWeek.entries.forEach { day ->
            val row = rows[day] ?: return@forEach
            val rule = schedule.days[day] ?: DaySchedule()
            val index = when (rule.mode) {
                DayMode.SCHEDULED -> 0
                DayMode.ALWAYS_ON -> 1
                DayMode.ALWAYS_OFF -> 2
            }
            row.mode.setSelection(index)
            row.on.text = rule.onTime.format(timeFormat)
            row.off.text = rule.offTime.format(timeFormat)
        }
    }

    private fun saveSchedule() {
        try {
            val zone = zoneEdit.text.toString().trim().ifBlank { "Europe/London" }
            ZoneId.of(zone)
            val days = DayOfWeek.entries.associateWith { day ->
                val row = rows.getValue(day)
                val mode = when (row.mode.selectedItemPosition) {
                    0 -> DayMode.SCHEDULED
                    1 -> DayMode.ALWAYS_ON
                    else -> DayMode.ALWAYS_OFF
                }
                DaySchedule(
                    mode = mode,
                    onTime = LocalTime.parse(row.on.text.toString(), timeFormat),
                    offTime = LocalTime.parse(row.off.text.toString(), timeFormat)
                )
            }
            val old = repository.load()
            val schedule = WeeklySchedule(
                enabled = scheduleSwitch.isChecked,
                zoneId = zone,
                days = days,
                revision = old.revision + 1
            )
            repository.save(schedule)

            if (schedule.enabled) {
                HardeningManager.apply(this)
                SchedulerService.start(this)
                if (ScheduleEngine.safeRecoveryAction(schedule, Instant.now()) == TransitionType.ON) {
                    PowerExecutor.ensureOn(this, "schedule activation")
                }
                AlarmCoordinator.scheduleNext(this, schedule, Instant.now())
                EventLogRepository(this).add("Schedule saved and enabled; revision=${schedule.revision}")
            } else {
                if (TestRepository(this).load().active) {
                    TestCoordinator.recoverInterrupted(this, "schedule disabled")
                }
                AlarmCoordinator.cancel(this)
                PowerExecutor.ensureOn(this, "schedule disabled")
                stopService(Intent(this, SchedulerService::class.java))
                EventLogRepository(this).add("Schedule disabled; panel recovered ON")
            }
            toast("Schedule saved")
            refreshStatus()
        } catch (t: Throwable) {
            toast("Schedule not saved: ${t.message ?: t.javaClass.simpleName}")
        }
    }

    private fun runSelfTest() {
        HardeningManager.apply(this)
        if (!AlarmCoordinator.canScheduleExactly(this)) {
            requestExactAlarmPermission()
            toast("Grant exact alarm permission, then run the test again")
            return
        }
        val started = TestCoordinator.start(this)
        toast(if (started) "Test armed: OFF in 30s, ON one minute later" else "Test could not start; check diagnostics")
        refreshStatus()
    }

    private fun takeControl() {
        val test = TestRepository(this).load()
        if (!test.lastPassed) {
            toast("Run and pass the panel self-test before disabling the factory scheduler")
            return
        }
        val ok = LegacySchedulerManager.takeControl(this)
        toast(if (ok) "Factory Power Alarm disabled" else "Could not disable factory Power Alarm")
        refreshStatus()
    }

    private fun requestExactAlarmPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            runCatching {
                startActivity(Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:$packageName")
                ))
            }
        }
    }
    @SuppressLint("SetTextI18n")
    private fun refreshStatus() {
        val schedule = repository.load()
        val hardware = Hardware.controller().status()
        val panelState = Hardware.controller().readState()
        val hardening = HardeningManager.status(this)
        val test = TestRepository(this).load()
        val legacy = when {
            !LegacySchedulerManager.isInstalled(this) -> "not detected"
            LegacySchedulerManager.isEnabled(this) -> "enabled"
            else -> "disabled"
        }

        val now = Instant.now()
        val zone = runCatching { ZoneId.of(schedule.zoneId) }.getOrDefault(ZoneId.of("Europe/London"))
        val formatter = DateTimeFormatter.ofPattern("EEE dd MMM 'at' HH:mm z")
        val next = runCatching { ScheduleEngine.nextTransition(schedule, now) }.getOrNull()
        val armed = AlarmCoordinator.armedTransition(this, schedule)
        val following = next?.let {
            runCatching {
                ScheduleEngine.nextTransition(schedule, Instant.ofEpochMilli(it.epochMillis + 1))
            }.getOrNull()
        }

        fun describe(transition: PlannedTransition?): String = transition?.let {
            val whenText = Instant.ofEpochMilli(it.epochMillis).atZone(zone).format(formatter)
            "${it.type} — $whenText"
        } ?: "None armed"

        val timerHeadline = when {
            test.active -> "SELF-TEST ACTIVE"
            schedule.enabled && armed != null -> "TIMER ACTIVE — ARMED"
            schedule.enabled -> "TIMER CONFIGURED — NOT ARMED"
            else -> "TIMER NOT ACTIVE"
        }
        val timerMeaning = when {
            test.active -> "A temporary commissioning test is controlling the panel right now."
            schedule.enabled && armed != null -> "The weekly schedule is enabled and Android has an alarm armed for the next change."
            schedule.enabled -> "The weekly hours are saved, but no current Android alarm is recorded. Press Save & apply timer."
            else -> "This app is not currently allowed to turn the screen off automatically."
        }

        summaryText.text = buildString {
            appendLine(timerHeadline)
            appendLine(timerMeaning)
            appendLine()
            appendLine("Screen right now: $panelState")
            appendLine("Configured: ${weeklyRuleSummary(schedule)}")
            appendLine("Next scheduled action: ${describe(next)}")
            appendLine("Actually armed alarm: ${describe(armed)}")
            if (following != null) appendLine("Following scheduled action: ${describe(following)}")
            appendLine()
            append("Fail-safe: after an unexpected reboot/power loss the screen stays ON until the next genuine scheduled OFF event.")
        }

        statusText.text = buildString {
            appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Hardware: ${hardware.profileName}")
            appendLine("Root: ${yesNo(hardware.rootAvailable)}")
            appendLine("LCD power node: ${yesNo(hardware.panelPowerAvailable)}")
            appendLine("Panel state: $panelState")
            appendLine("Schedule: ${if (schedule.enabled) "enabled" else "disabled"}")
            appendLine("Timezone: ${schedule.zoneId}")
            appendLine("Next transition: ${describe(next)}")
            appendLine("Exact alarms: ${yesNo(hardening.exactAlarms)}")
            appendLine("Battery idle exempt: ${yesNo(hardening.batteryExempt)}")
            appendLine("Self-test: ${if (test.active) "ACTIVE — ${test.result}" else test.result}")
            appendLine("Factory Power Alarm: $legacy")
            append("Device: ${hardware.details}")
        }
        logText.text = EventLogRepository(this).read().ifBlank { "No events recorded yet." }
    }

    private fun weeklyRuleSummary(schedule: WeeklySchedule): String {
        if (!schedule.enabled) return "not active"
        val rules = DayOfWeek.entries.map { schedule.days[it] ?: DaySchedule() }
        if (rules.distinct().size == 1) {
            val rule = rules.first()
            return when (rule.mode) {
                DayMode.ALWAYS_ON -> "every day Always ON"
                DayMode.ALWAYS_OFF -> "every day Always OFF"
                DayMode.SCHEDULED ->
                    "every day ON ${rule.onTime.format(timeFormat)} / OFF ${rule.offTime.format(timeFormat)}"
            }
        }
        return "custom weekly schedule"
    }

    private fun label(text: String) = TextView(this).apply {
        this.text = text
        textSize = 17f
        setTypeface(typeface, Typeface.BOLD)
        setPadding(0, dp(16), 0, dp(6))
    }

    private fun button(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text
        setOnClickListener { action() }
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun weighted() = LinearLayout.LayoutParams(
        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
    )

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun yesNo(value: Boolean) = if (value) "yes" else "NO"
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    private class SimpleItemSelectedListener(
        private val onSelected: (Int) -> Unit
    ) : android.widget.AdapterView.OnItemSelectedListener {
        override fun onItemSelected(
            parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long
        ) = onSelected(position)

        override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
    }
}


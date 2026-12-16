package com.flipanddown.app.ui.settings

import android.app.TimePickerDialog
import android.content.Intent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource as plural
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import com.flipanddown.app.BuildConfig
import com.flipanddown.app.R
import com.flipanddown.app.ui.components.BatteryGuide
import com.flipanddown.app.ui.components.Confirm
import com.flipanddown.app.ui.components.Label
import com.flipanddown.app.ui.components.Line
import com.flipanddown.app.ui.components.Link
import com.flipanddown.app.ui.components.Section
import com.flipanddown.app.ui.components.colors
import com.flipanddown.app.ui.components.duration
import com.flipanddown.app.ui.components.open
import com.flipanddown.app.ui.state.AppModel
import com.flipanddown.app.ui.state.Dashboard
import com.flipanddown.app.ui.theme.Accent
import com.flipanddown.app.ui.theme.ThemePicker

@Composable
fun SettingsScreen(
    d: Dashboard,
    app: AppModel,
    test: () -> Unit,
    notify: () -> Unit,
    vm: SettingsModel = viewModel(),
) {
    val o = d.options
    val c = LocalContext.current
    var dialog by rememberSaveable { mutableStateOf("") }
    @Composable
    fun toggle(key: String, title: Int, note: Int? = null, default: Boolean = true) {
        Line(str(title), if (note != null) str(note) else "") {
            val name = str(title)
            Switch(
                o.enabled(key, default),
                { checked ->
                    app.save(key, checked)
                    if (
                        key == "reminder" &&
                            checked &&
                            !c.getSystemService(android.app.NotificationManager::class.java)
                                .areNotificationsEnabled()
                    )
                        notify()
                },
                Modifier.semantics { contentDescription = name },
            )
        }
    }
    @Composable
    fun number(
        key: String,
        title: Int,
        current: Int,
        range: IntRange,
        step: Int = 1,
        note: String = "",
    ) {
        val name = str(title)
        val less = str(R.string.less) + " " + name
        val more = str(R.string.more) + " " + name
        Line(name, note) {
            Link("−", Modifier.semantics { contentDescription = less }, true) {
                app.save(key, (current - step).coerceIn(range))
            }
            Link(
                str(if (range.last <= 15) R.string.seconds else R.string.minute_value, current),
                selected = true,
            ) {
                dialog = key
            }
            Link("+", Modifier.semantics { contentDescription = more }, true) {
                app.save(key, (current + step).coerceIn(range))
            }
        }
        if (dialog == key) {
            var value by rememberSaveable { mutableStateOf(current.toString()) }
            AlertDialog(
                onDismissRequest = { dialog = "" },
                title = { Label(name, size = 20, bold = true) },
                text = {
                    OutlinedTextField(
                        value,
                        { if (it.length <= 4 && it.all(Char::isDigit)) value = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        label = { Label("${range.first} – ${range.last}") },
                    )
                },
                confirmButton = {
                    TextButton(
                        {
                            app.save(key, value.toInt())
                            dialog = ""
                        },
                        enabled = value.toIntOrNull() in range,
                    ) {
                        Label(str(R.string.done))
                    }
                },
                dismissButton = { Link(str(R.string.cancel)) { dialog = "" } },
            )
        }
    }
    @Composable
    fun choice(key: String, title: Int, ids: List<Int>, default: Int = 0) {
        var expanded by remember { mutableStateOf(false) }
        Line(str(title)) {
            Box {
                Link(str(ids[o.int(key, default)]), selected = true) { expanded = true }
                DropdownMenu(expanded, { expanded = false }) {
                    ids.forEachIndexed { i, id ->
                        DropdownMenuItem(
                            text = { Label(str(id)) },
                            onClick = {
                                app.save(key, i)
                                expanded = false
                            },
                        )
                    }
                }
            }
        }
    }
    androidx.compose.foundation.lazy.LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
    ) {
        item {
            Label(str(R.string.settings), size = 27, bold = true)
            Section(str(R.string.timer))
            toggle("sound", R.string.sound, R.string.sound_note)
            toggle("haptic", R.string.haptic, R.string.vibration_note)
            toggle("alarm", R.string.alarm, default = false)
            toggle("chime", R.string.chime)
            number("goal", R.string.goal, o.goal, 1..1440, 15)
        }
        item {
            number(
                "minimum",
                R.string.minimum,
                o.threshold,
                1..240,
                note = str(R.string.minimum_note),
            )
            number("arm", R.string.arm, o.int("arm", 10), 5..10)
            number("warn", R.string.warn_time, o.int("warn", 10), 5..15)
            number("duration", R.string.default_time, o.duration, 1..240, 5)
            Line(str(R.string.presets), o.presets.joinToString()) {
                Link(str(R.string.edit)) { dialog = "presets" }
            }
        }
        item {
            Section(str(R.string.detection))
            choice(
                "sensitivity",
                R.string.sensitivity,
                listOf(R.string.low, R.string.medium, R.string.high),
                1,
            )
            Link(str(R.string.test), selected = true, click = test)
        }
        item {
            Section(str(R.string.reminders))
            toggle("reminder", R.string.daily_reminder, default = false)
            val time = o.int("time", 540)
            Line(str(R.string.reminder_time)) {
                Link("%02d:%02d".format(time / 60, time % 60), selected = true) {
                    TimePickerDialog(
                            c,
                            { _, h, m -> app.save("time", h * 60 + m) },
                            time / 60,
                            time % 60,
                            android.text.format.DateFormat.is24HourFormat(c),
                        )
                        .show()
                }
            }
            Link(str(R.string.notifications), click = notify)
            if (
                android.os.Build.VERSION.SDK_INT >= 34 &&
                    !c.getSystemService(android.app.NotificationManager::class.java)
                        .canUseFullScreenIntent()
            ) {
                Line(str(R.string.full_screen), str(R.string.full_screen_tip)) {
                    Link(str(R.string.settings)) {
                        c.open(
                            Intent(
                                android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                ("package:" + c.packageName).toUri(),
                            )
                        )
                    }
                }
            }
        }
        item {
            Section(str(R.string.appearance))
            ThemePicker(o.int("theme")) { app.save("theme", it) }
            Accent(o.int("accent"), o.int("customAccent", o.int("accent"))) {
                app.save("accent", it)
            }
            Section(str(R.string.data))
            Line(
                str(R.string.export_history),
                plural(R.plurals.export_count, d.rows.size, d.rows.size),
            ) {
                Link(str(R.string.export), selected = true) { vm.share(c, d.rows) }
            }
            Line(str(R.string.clear_history), str(R.string.irreversible)) {
                TextButton({ dialog = "clear" }) {
                    Label(str(R.string.clear), color = colors.error)
                }
            }
        }
        item {
            Section(str(R.string.help))
            Line(str(R.string.how), str(R.string.explain))
            BatteryGuide()

            Line(str(R.string.privacy), str(R.string.private_text))
        }
        item {
            Section(str(R.string.about), str(R.string.version, BuildConfig.VERSION_NAME))
            Link(str(R.string.privacy_policy)) {
                c.open(
                    Intent(
                        Intent.ACTION_VIEW,
                        "https://github.com/ChSab178/Flip-Down/blob/main/PRIVACY.md".toUri(),
                    )
                )
            }
            Link(str(R.string.feedback)) {
                c.open(
                    Intent(
                        Intent.ACTION_VIEW,
                        "https://github.com/ChSab178/Flip-Down/issues/new/choose".toUri(),
                    )
                )
            }
            Link(str(R.string.licenses)) { dialog = "licenses" }
        }
    }
    when (dialog) {
        "clear" ->
            Confirm(
                str(R.string.clear_confirm),
                str(R.string.irreversible),
                str(R.string.clear),
                { dialog = "" },
            ) {
                app.clear()
                dialog = ""
            }
        "presets" ->
            Presets(o.presets, { dialog = "" }) {
                app.save("presets", it.joinToString(","))
                dialog = ""
            }
        "licenses" ->
            AlertDialog(
                onDismissRequest = { dialog = "" },
                title = { Label(str(R.string.licenses), size = 20, bold = true) },
                text = {
                    Label(
                        remember {
                            c.assets.open("licenses.txt").bufferedReader().use { it.readText() }
                        },
                        size = 12,
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    )
                },
                confirmButton = { Link(str(R.string.done)) { dialog = "" } },
            )
    }
}

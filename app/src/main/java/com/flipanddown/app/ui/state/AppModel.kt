package com.flipanddown.app.ui.state

import android.app.Application
import android.content.*
import androidx.core.content.ContextCompat
import androidx.lifecycle.*
import com.flipanddown.app.data.*
import com.flipanddown.app.domain.*
import com.flipanddown.app.service.FocusSessionService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.*
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class Dashboard(
    val rows: List<Session>,
    val options: Options,
    val date: LocalDate,
    val zone: ZoneId,
) {
    val streak = streak(rows, options.threshold, zone, date)
    val totals =
        rows.groupingBy { it.day(zone) }.fold(0L) { value, row -> value + row.focusedDurationMs }
    val today = (totals[date] ?: 0) / 60000
}

@HiltViewModel
class AppModel
@Inject
constructor(
    val app: Application,
    val repo: SessionRepository,
    val preferences: SettingsRepository,
) : ViewModel() {
    private val calendar = flow {
        while (true) {
            emit(LocalDate.now() to ZoneId.systemDefault())
            delay(15000)
        }
    }
        .distinctUntilChanged()
    val dashboard =
        combine(repo.sessions, preferences.options, calendar) { rows, o, local ->
                Dashboard(rows, o, local.first, local.second)
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val timer = repo.timer
    var preferencesRequested = false

    fun save(key: String, value: Any) = viewModelScope.launch {
        preferences.save(key, value)
        if (key == "reminder" || key == "time")
            com.flipanddown.app.service.schedule(app, preferences.options.first())
    }

    private fun command(action: String) =
        Intent(app, FocusSessionService::class.java).setAction(action)

    private var lastLabel = ""

    fun retry() {
        start((timer.value.plan / 60000L).toInt(), lastLabel)
    }

    fun start(minutes: Int, label: String) {
        if (timer.value.active) return
        lastLabel = label
        try {
            ContextCompat.startForegroundService(
                app,
                command("start").putExtra("minutes", minutes).putExtra("label", label),
            )
        } catch (_: IllegalStateException) {
            android.widget.Toast.makeText(
                    app,
                    com.flipanddown.app.R.string.action_failed,
                    android.widget.Toast.LENGTH_LONG,
                )
                .show()
        }
    }

    fun send(action: String) {
        if (timer.value.active) app.startService(command(action))
    }

    fun dismiss() {
        if (!timer.value.active) repo.publish(Timer())
    }

    fun clear() = viewModelScope.launch { repo.clear() }
}

fun clock(ms: Long): String {
    val seconds = (ms + 999) / 1000
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}

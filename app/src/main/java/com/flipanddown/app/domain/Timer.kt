package com.flipanddown.app.domain

enum class Phase {
    Idle,
    NotStarted,
    Arming,
    Running,
    Warning,
    Completed,
    Failed,
    Interrupted,
}

data class Timer(
    val phase: Phase = Phase.Idle,
    val plan: Long = 0,
    val focus: Long = 0,
    val window: Long = 0,
    val flips: Int = 0,
    val call: Boolean = false,
) {
    val active
        get() = phase in Phase.Arming..Phase.Warning

    val seconds
        get() = ((window + 999) / 1000).toInt()
}

class Machine(
    private val now: () -> Long,
    initial: Timer,
    private val warningMs: Long = 10000,
    private var last: Long = now(),
) {
    var state = initial
        private set

    fun step(down: Boolean, call: Boolean = false, giveUp: Boolean = false): Timer {
        val time = now()
        val dt = (time - last).coerceAtLeast(0)
        last = time
        val s = state
        val left = (s.window - dt).coerceAtLeast(0)
        state =
            when (s.phase) {
                Phase.Arming ->
                    when {
                        left == 0L -> s.copy(phase = Phase.NotStarted, window = 0)
                        giveUp -> s.copy(phase = Phase.Failed)
                        down -> s.copy(phase = Phase.Running, window = 0)
                        else -> s.copy(window = left)
                    }
                Phase.Running -> {
                    val next = s.copy(focus = minOf(s.plan, s.focus + dt))
                    when {
                        next.focus == s.plan -> next.copy(phase = Phase.Completed)
                        giveUp -> next.copy(phase = Phase.Failed)
                        !down && !call -> next.copy(phase = Phase.Warning, window = warningMs)
                        else -> next
                    }
                }
                Phase.Warning -> {
                    val remaining = if (call || s.call) s.window else left
                    when {
                        giveUp || remaining == 0L -> s.copy(phase = Phase.Failed, window = 0)
                        down ->
                            s.copy(
                                phase = Phase.Running,
                                window = 0,
                                flips = s.flips + 1,
                                call = false,
                            )
                        else -> s.copy(window = remaining, call = call)
                    }
                }
                else -> s
            }
        return state
    }
}

object DetectionConfig {
    const val enterMs = 700L
    const val leaveMs = 300L
    const val alpha = .8f
    val enter = listOf(-8.5f, -8f, -7.5f)
    val leave = listOf(-4.5f, -5.5f, -6.5f)
}

enum class Orientation {
    FACE_DOWN,
    FACE_UP_OR_LIFTED,
}

class Gate(private val level: Int = 1) {
    private var since: Long? = null
    private var down = false

    fun sample(z: Float, time: Long): Orientation {
        with(DetectionConfig) {
            val change = if (down) z > leave[level] else z <= enter[level]
            if (!change) since = null
            else {
                val start = since ?: time
                since = start
                if (time - start >= (if (down) leaveMs else enterMs)) {
                    down = !down
                    since = null
                }
            }
        }
        return if (down) Orientation.FACE_DOWN else Orientation.FACE_UP_OR_LIFTED
    }
}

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
        get() = phase == Phase.Arming || phase == Phase.Running || phase == Phase.Warning

    val seconds
        get() = ((window + 999) / 1000).toInt()
}

class SessionTimer(
    private val now: () -> Long,
    initial: Timer,
    private val warningMs: Long = 10000,
    private var last: Long = now(),
) {
    var state = initial
        private set

    fun step(down: Boolean, call: Boolean = false, giveUp: Boolean = false): Timer {
        val time = now()
        val elapsedMs = (time - last).coerceAtLeast(0)
        last = time
        val current = state
        val windowLeftMs = (current.window - elapsedMs).coerceAtLeast(0)
        state =
            when (current.phase) {
                Phase.Arming ->
                    when {
                        windowLeftMs == 0L -> current.copy(phase = Phase.NotStarted, window = 0)
                        giveUp -> current.copy(phase = Phase.Failed)
                        down -> current.copy(phase = Phase.Running, window = 0)
                        else -> current.copy(window = windowLeftMs)
                    }
                Phase.Running -> {
                    val next = current.copy(focus = minOf(current.plan, current.focus + elapsedMs))
                    when {
                        next.focus == current.plan -> next.copy(phase = Phase.Completed)
                        giveUp -> next.copy(phase = Phase.Failed)
                        !down && !call -> next.copy(phase = Phase.Warning, window = warningMs)
                        else -> next
                    }
                }
                Phase.Warning -> {
                    val remaining = if (call || current.call) current.window else windowLeftMs
                    when {
                        giveUp || remaining == 0L -> current.copy(phase = Phase.Failed, window = 0)
                        down ->
                            current.copy(
                                phase = Phase.Running,
                                window = 0,
                                flips = current.flips + 1,
                                call = false,
                            )
                        else -> current.copy(window = remaining, call = call)
                    }
                }
                else -> current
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

class OrientationGate(private val level: Int = 1) {
    private var candidateSince: Long? = null
    private var down = false

    fun sample(z: Float, time: Long): Orientation {
        with(DetectionConfig) {
            val crossedThreshold = if (down) z > leave[level] else z <= enter[level]
            if (!crossedThreshold) {
                candidateSince = null
            } else {
                val start = candidateSince ?: time
                candidateSince = start
                if (time - start >= (if (down) leaveMs else enterMs)) {
                    down = !down
                    candidateSince = null
                }
            }
        }
        return if (down) Orientation.FACE_DOWN else Orientation.FACE_UP_OR_LIFTED
    }
}

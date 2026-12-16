package com.flipanddown.app.service

/** The activity and service both run on the main thread. */
object Visibility {
    var resumed = false
}

fun needsAlert(warning: Boolean, call: Boolean, resumed: Boolean, interactive: Boolean) =
    warning && !call && !(resumed && interactive)

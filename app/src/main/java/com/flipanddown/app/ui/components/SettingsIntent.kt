package com.flipanddown.app.ui.components

import android.app.*
import android.content.*
import android.widget.Toast
import androidx.lifecycle.*
import com.flipanddown.app.R
import com.flipanddown.app.domain.*
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.unavailable, Toast.LENGTH_SHORT).show()
    } catch (_: SecurityException) {
        Toast.makeText(this, R.string.unavailable, Toast.LENGTH_SHORT).show()
    }
}

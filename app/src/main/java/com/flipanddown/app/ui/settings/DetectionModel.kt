package com.flipanddown.app.ui.settings

import android.app.*
import android.content.*
import androidx.lifecycle.*
import com.flipanddown.app.domain.*
import com.flipanddown.app.sensor.FlipDetector
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class DetectionModel : ViewModel() {
    fun samples(context: Context, level: Int) =
        FlipDetector(context.applicationContext, level).samples
}

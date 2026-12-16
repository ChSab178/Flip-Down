package com.flipanddown.app.ui.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.flipanddown.app.R
import com.flipanddown.app.domain.Orientation
import com.flipanddown.app.ui.components.Label
import com.flipanddown.app.ui.components.Link

@Composable
fun Detection(level: Int, back: () -> Unit, vm: DetectionModel = viewModel()) {
    val c = LocalContext.current
    var waiting by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(4000)
        waiting = false
    }
    val sample by remember(level) { vm.samples(c, level) }.collectAsStateWithLifecycle(null)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Link(str(R.string.back), Modifier.align(Alignment.Start), click = back)
        Spacer(Modifier.weight(1f))
        Label(str(R.string.test), size = 26, bold = true)
        val s = sample
        if (s == null) Label(str(if (waiting) R.string.waiting else R.string.no_motion))
        else {
            Label(
                str(R.string.z_value, s.first),
                size = 17,
                modifier = Modifier.padding(vertical = 28.dp),
            )
            Label(
                str(if (s.second == Orientation.FACE_DOWN) R.string.face_down else R.string.lifted),
                size = 22,
                bold = true,
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

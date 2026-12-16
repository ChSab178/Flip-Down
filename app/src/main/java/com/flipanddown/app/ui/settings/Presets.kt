package com.flipanddown.app.ui.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.flipanddown.app.R
import com.flipanddown.app.ui.components.Label
import com.flipanddown.app.ui.components.Link
import com.flipanddown.app.ui.components.colors

@Composable
fun Presets(initial: List<Int>, close: () -> Unit, save: (List<Int>) -> Unit) {
    val list = remember { initial.toMutableStateList() }
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = close,
        title = { Label(str(R.string.presets), size = 21, bold = true) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                list.toList().forEachIndexed { i, n ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Label(str(R.string.minute_value, n), modifier = Modifier.weight(1f))
                        if (i > 0) Link(str(R.string.move)) { list.add(i - 1, list.removeAt(i)) }
                        Link(str(R.string.remove), Modifier.padding(start = 8.dp)) {
                            list.remove(n)
                        }
                    }
                }
                val valid = value.toIntOrNull()?.let { it in 1..240 && it !in list } == true
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value,
                        { if (it.length <= 3 && it.all(Char::isDigit)) value = it },
                        Modifier.weight(1f),
                        label = { Label(str(R.string.min)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    TextButton(
                        {
                            list.add(value.toInt())
                            value = ""
                        },
                        enabled = valid,
                    ) {
                        Label(str(R.string.add))
                    }
                }
                if (value.isNotEmpty() && !valid)
                    Label(str(R.string.invalid), size = 13, color = colors.error)
            }
        },
        confirmButton = {
            TextButton({ save(list.toList()) }, enabled = list.isNotEmpty()) {
                Label(str(R.string.done))
            }
        },
        dismissButton = { Link(str(R.string.cancel), click = close) },
    )
}

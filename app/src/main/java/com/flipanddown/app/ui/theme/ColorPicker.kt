package com.flipanddown.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.flipanddown.app.R

private val spectrum = (0..6).map { Color.hsv(it * 60f, 1f, 1f) }

// Keep the current gesture alive across recompositions as the preview changes.
@Composable
private fun Modifier.pick(onPoint: (Float, Float) -> Unit): Modifier {
    val update by rememberUpdatedState(onPoint)
    return pointerInput(Unit) {
        awaitEachGesture {
            fun choose(point: Offset) {
                update(
                    (point.x / size.width).coerceIn(0f, 1f),
                    (point.y / size.height).coerceIn(0f, 1f),
                )
            }
            val down = awaitFirstDown()
            down.consume()
            choose(down.position)
            drag(down.id) {
                it.consume()
                choose(it.position)
            }
        }
    }
}

@Composable
internal fun ColorPicker(
    hue: Float,
    saturation: Float,
    brightness: Float,
    change: (Float, Float, Float) -> Unit,
) {
    val shadeName = stringResource(R.string.pick_shade)
    val hueName = stringResource(R.string.pick_hue)
    val tint = Color.hsv(hue, 1f, 1f)
    Canvas(
        Modifier.fillMaxWidth()
            .heightIn(max = 210.dp)
            .aspectRatio(1.65f)
            .clip(RoundedCornerShape(16.dp))
            .semantics { contentDescription = shadeName }
            .pick { x, y -> change(hue, x, 1f - y) }
    ) {
        drawRect(Brush.horizontalGradient(listOf(Color.White, tint)))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        val point = Offset(size.width * saturation, size.height * (1f - brightness))
        drawCircle(Color.Black.copy(alpha = .6f), 10.dp.toPx(), point, style = Stroke(4.dp.toPx()))
        drawCircle(Color.White, 10.dp.toPx(), point, style = Stroke(2.dp.toPx()))
    }
    Canvas(
        Modifier.fillMaxWidth()
            .height(52.dp)
            .semantics {
                contentDescription = hueName
                progressBarRangeInfo = ProgressBarRangeInfo(hue, 0f..360f)
                setProgress {
                    change(it.coerceIn(0f, 360f), saturation, brightness)
                    true
                }
            }
            .pick { x, _ -> change(x * 360f, saturation, brightness) }
    ) {
        val radius = 10.dp.toPx()
        drawRoundRect(
            Brush.horizontalGradient(spectrum),
            Offset(0f, center.y - radius),
            androidx.compose.ui.geometry.Size(size.width, radius * 2),
            androidx.compose.ui.geometry.CornerRadius(radius),
        )
        val point =
            Offset((size.width * hue / 360f).coerceIn(radius, size.width - radius), center.y)
        drawCircle(Color.Black.copy(alpha = .4f), radius + 4.dp.toPx(), point)
        drawCircle(Color.White, radius + 3.dp.toPx(), point)
        drawCircle(tint, radius, point)
    }
}

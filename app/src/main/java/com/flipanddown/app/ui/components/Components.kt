package com.flipanddown.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.flipanddown.app.R
import com.flipanddown.app.ui.theme.face
import kotlin.math.*

val colors
    @Composable get() = MaterialTheme.colorScheme

@Composable
fun Label(
    text: String,
    modifier: Modifier = Modifier,
    size: Int = 15,
    bold: Boolean = false,
    muted: Boolean = false,
    color: Color = LocalContentColor.current,
    center: Boolean = false,
) {
    Text(
        text,
        modifier,
        fontFamily = face,
        fontSize = size.sp,
        lineHeight = (size * 1.3).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = if (muted) color.copy(alpha = .67f) else color,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
    )
}

@Composable
fun Action(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    click: () -> Unit,
) {
    Button(
        onClick = click,
        modifier = modifier.heightIn(min = 54.dp),
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
    ) {
        Label(text, size = 15, bold = true)
    }
}

@Composable
fun Link(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    click: () -> Unit,
) {
    Box(
        modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clickable(onClick = click),
        contentAlignment = Alignment.Center,
    ) {
        Label(text, size = 14, bold = selected, muted = !selected, center = true)
    }
}

@Composable fun Rule() = HorizontalDivider(color = colors.onSurface.copy(alpha = .09f))

@Composable
fun Confirm(title: String, note: String, yes: String, dismiss: () -> Unit, confirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Label(title, size = 21, bold = true) },
        text = { Label(note) },
        confirmButton = {
            TextButton(onClick = confirm) { Label(yes, bold = true, color = colors.error) }
        },
        dismissButton = { TextButton(onClick = dismiss) { Label(str(R.string.cancel)) } },
    )
}

@Composable
fun Dial(
    value: String,
    caption: String,
    fraction: Float = 1f,
    wavy: Boolean = false,
    diameter: Int = 226,
    top: @Composable () -> Unit = {},
) {
    val accent = colors.secondary
    val bg = colors.background
    val track = colors.onSurface.copy(alpha = .11f)
    val phase =
        if (wavy)
            rememberInfiniteTransition(label = "wave")
                .animateFloat(
                    0f,
                    6.283185f,
                    infiniteRepeatable(tween(2400, easing = LinearEasing)),
                    label = "travel",
                )
        else null
    val progress by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(350), label = "ring")
    Box(
        Modifier.widthIn(max = diameter.dp).fillMaxWidth().aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val width = size.width * .033f
            val radius = size.minDimension / 2 - width * 1.2f
            val stroke = Stroke(width, cap = StrokeCap.Round)
            drawCircle(track, radius, style = stroke)
            val shift = phase?.value ?: 0f
            fun point(t: Float): Offset {
                val a = t * 2 * PI
                val r = radius * (1 + if (wavy) .019f * sin(28 * a - shift).toFloat() else 0f)
                return center + Offset(sin(a).toFloat() * r, -cos(a).toFloat() * r)
            }
            val path = Path()
            val steps = max(1, (progress * 360).toInt())
            for (i in 0..steps) {
                val p = point(progress * i / steps)
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(path, accent, style = stroke)
            drawCircle(accent, width * .92f, point(progress))
            drawCircle(bg, width * .55f, point(progress))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(.81f),
        ) {
            top()
            Text(
                value,
                fontFamily = face,
                lineHeight = TextUnit.Unspecified,
                letterSpacing = (-1).sp,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(16.sp, (diameter / 3.6).sp),
            )
            Label(caption, size = 13, muted = true, center = true)
        }
    }
}

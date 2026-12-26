package io.github.notshubham17.umbra.ui.island

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.notshubham17.umbra.core.TurnDirection
import io.github.notshubham17.umbra.ui.theme.UmbraPalette

@Composable
fun PlayGlyph(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.28f, h * 0.16f)
            lineTo(w * 0.84f, h * 0.50f)
            lineTo(w * 0.28f, h * 0.84f)
            close()
        }
        drawPath(path, color)
    }
}

@Composable
fun PauseGlyph(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val r = CornerRadius(w * 0.08f, w * 0.08f)
        drawRoundRect(color, Offset(w * 0.22f, h * 0.18f), Size(w * 0.20f, h * 0.64f), r)
        drawRoundRect(color, Offset(w * 0.58f, h * 0.18f), Size(w * 0.20f, h * 0.64f), r)
    }
}

@Composable
fun NextGlyph(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.18f, h * 0.22f)
            lineTo(w * 0.64f, h * 0.50f)
            lineTo(w * 0.18f, h * 0.78f)
            close()
        }
        drawPath(p, color)
        drawRoundRect(color, Offset(w * 0.68f, h * 0.22f), Size(w * 0.12f, h * 0.56f), CornerRadius(2f, 2f))
    }
}

@Composable
fun PrevGlyph(color: Color = Color.White, size: Dp = 18.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.82f, h * 0.22f)
            lineTo(w * 0.36f, h * 0.50f)
            lineTo(w * 0.82f, h * 0.78f)
            close()
        }
        drawPath(p, color)
        drawRoundRect(color, Offset(w * 0.20f, h * 0.22f), Size(w * 0.12f, h * 0.56f), CornerRadius(2f, 2f))
    }
}

@Composable
fun PhoneGlyph(color: Color = UmbraPalette.LiveGreen, size: Dp = 16.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
        val p = Path().apply {
            moveTo(w * 0.24f, h * 0.28f)
            quadraticTo(w * 0.24f, h * 0.76f, w * 0.72f, h * 0.76f)
        }
        drawPath(p, color, style = stroke)
        drawCircle(color, radius = w * 0.13f, center = Offset(w * 0.28f, h * 0.28f))
        drawCircle(color, radius = w * 0.13f, center = Offset(w * 0.72f, h * 0.72f))
    }
}

@Composable
fun TimerGlyph(color: Color = UmbraPalette.TimerOrange, size: Dp = 15.dp) {
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val stroke = 1.5.dp.toPx()
        drawCircle(color, radius = r * 0.78f, center = Offset(center.x, center.y + r * 0.08f), style = Stroke(stroke))
        drawLine(color, Offset(center.x - r * 0.28f, r * 0.12f), Offset(center.x + r * 0.28f, r * 0.12f), stroke, StrokeCap.Round)
        drawLine(color, Offset(center.x, center.y + r * 0.08f), Offset(center.x, center.y - r * 0.34f), stroke, StrokeCap.Round)
        drawLine(color, Offset(center.x, center.y + r * 0.08f), Offset(center.x + r * 0.28f, center.y + r * 0.08f), stroke, StrokeCap.Round)
    }
}

@Composable
fun RecordingGlyph(color: Color = UmbraPalette.AlertRed, size: Dp = 14.dp) {
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2f
        drawCircle(color.copy(alpha = 0.28f), radius = r)
        drawCircle(color, radius = r * 0.56f)
    }
}

@Composable
fun BatteryGlyph(
    percentage: Int,
    isCharging: Boolean,
    color: Color,
    size: Dp = 18.dp
) {
    Canvas(Modifier.size(width = size * 1.38f, height = size * 0.72f)) {
        val w = this.size.width
        val h = this.size.height
        val bodyW = w * 0.86f
        val stroke = 1.4.dp.toPx()
        drawRoundRect(
            color = color.copy(alpha = 0.55f),
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(bodyW - stroke, h - stroke),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(stroke)
        )
        drawRoundRect(
            color = color.copy(alpha = 0.55f),
            topLeft = Offset(bodyW + 1.2.dp.toPx(), h * 0.30f),
            size = Size(w * 0.09f, h * 0.40f),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
        )
        val pad = stroke + 1.2.dp.toPx()
        val fillW = ((bodyW - pad * 2f) * (percentage.coerceIn(0, 100) / 100f)).coerceAtLeast(1f)
        drawRoundRect(
            color = if (isCharging) UmbraPalette.LiveGreen else color,
            topLeft = Offset(pad, pad),
            size = Size(fillW, (h - pad * 2f).coerceAtLeast(1f)),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
        )
    }
}

@Composable
fun TurnArrowGlyph(direction: TurnDirection, color: Color = UmbraPalette.NavBlue, size: Dp = 16.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = 2.dp.toPx()
        when (direction) {
            TurnDirection.RIGHT, TurnDirection.SLIGHT_RIGHT -> {
                val p = Path().apply {
                    moveTo(w * 0.28f, h * 0.82f)
                    lineTo(w * 0.28f, h * 0.36f)
                    lineTo(w * 0.78f, h * 0.36f)
                }
                drawPath(p, color, style = Stroke(sw, cap = StrokeCap.Round))
                drawLine(color, Offset(w * 0.60f, h * 0.20f), Offset(w * 0.78f, h * 0.36f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.60f, h * 0.52f), Offset(w * 0.78f, h * 0.36f), sw, StrokeCap.Round)
            }
            TurnDirection.LEFT, TurnDirection.SLIGHT_LEFT -> {
                val p = Path().apply {
                    moveTo(w * 0.72f, h * 0.82f)
                    lineTo(w * 0.72f, h * 0.36f)
                    lineTo(w * 0.22f, h * 0.36f)
                }
                drawPath(p, color, style = Stroke(sw, cap = StrokeCap.Round))
                drawLine(color, Offset(w * 0.40f, h * 0.20f), Offset(w * 0.22f, h * 0.36f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.40f, h * 0.52f), Offset(w * 0.22f, h * 0.36f), sw, StrokeCap.Round)
            }
            TurnDirection.U_TURN -> {
                val p = Path().apply {
                    moveTo(w * 0.70f, h * 0.82f)
                    lineTo(w * 0.70f, h * 0.34f)
                    cubicTo(w * 0.70f, h * 0.14f, w * 0.30f, h * 0.14f, w * 0.30f, h * 0.34f)
                    lineTo(w * 0.30f, h * 0.70f)
                }
                drawPath(p, color, style = Stroke(sw, cap = StrokeCap.Round))
                drawLine(color, Offset(w * 0.16f, h * 0.54f), Offset(w * 0.30f, h * 0.70f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.44f, h * 0.54f), Offset(w * 0.30f, h * 0.70f), sw, StrokeCap.Round)
            }
            else -> {
                drawLine(color, Offset(w * 0.50f, h * 0.84f), Offset(w * 0.50f, h * 0.18f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.30f, h * 0.38f), Offset(w * 0.50f, h * 0.18f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.70f, h * 0.38f), Offset(w * 0.50f, h * 0.18f), sw, StrokeCap.Round)
            }
        }
    }
}

package com.bytuna.sifrekasam.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Şifre Kasam özel logosu:
 * Altın gradyanlı kalkan, ortasında anahtar deliği ve deliğe yönelmiş şık anahtar.
 */
@Composable
fun KasaLogo(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val goldBrush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFDE68A),
                Color(0xFFE5B84B),
                Color(0xFFB48216)
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
        val innerDark = Color(0xFF0B0F17)
        val shieldFill = Brush.verticalGradient(
            colors = listOf(Color(0xFF1E293B), Color(0xFF0F172A))
        )

        // 1. Kalkan Dış Gövdesi
        val shieldPath = Path().apply {
            moveTo(w * 0.50f, h * 0.06f)
            lineTo(w * 0.88f, h * 0.20f)
            cubicTo(
                w * 0.88f, h * 0.56f,
                w * 0.72f, h * 0.80f,
                w * 0.50f, h * 0.94f
            )
            cubicTo(
                w * 0.28f, h * 0.80f,
                w * 0.12f, h * 0.56f,
                w * 0.12f, h * 0.20f
            )
            close()
        }
        drawPath(path = shieldPath, brush = shieldFill)
        drawPath(
            path = shieldPath,
            brush = goldBrush,
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // 2. Tam Ortadaki Anahtar Deliği
        val holeCenterY = h * 0.43f
        val holeRadius = w * 0.095f
        drawCircle(
            brush = goldBrush,
            radius = holeRadius * 1.32f,
            center = Offset(w * 0.50f, holeCenterY)
        )
        drawCircle(
            color = innerDark,
            radius = holeRadius,
            center = Offset(w * 0.50f, holeCenterY)
        )
        val slotPath = Path().apply {
            moveTo(w * 0.455f, holeCenterY + holeRadius * 0.4f)
            lineTo(w * 0.545f, holeCenterY + holeRadius * 0.4f)
            lineTo(w * 0.575f, h * 0.67f)
            lineTo(w * 0.425f, h * 0.67f)
            close()
        }
        drawPath(path = slotPath, color = innerDark)

        // 3. Deliğe Doğru Yönelen Şık Altın Anahtar
        rotate(degrees = -32f, pivot = Offset(w * 0.68f, h * 0.44f)) {
            val keyShaftY = h * 0.44f
            // Anahtar ucu (deliğe yaklaşan uç)
            drawLine(
                brush = goldBrush,
                start = Offset(w * 0.55f, keyShaftY),
                end = Offset(w * 0.80f, keyShaftY),
                strokeWidth = w * 0.055f,
                cap = StrokeCap.Round
            )
            // Anahtar dişleri
            drawLine(
                brush = goldBrush,
                start = Offset(w * 0.60f, keyShaftY),
                end = Offset(w * 0.60f, keyShaftY + h * 0.07f),
                strokeWidth = w * 0.045f,
                cap = StrokeCap.Round
            )
            drawLine(
                brush = goldBrush,
                start = Offset(w * 0.66f, keyShaftY),
                end = Offset(w * 0.66f, keyShaftY + h * 0.05f),
                strokeWidth = w * 0.045f,
                cap = StrokeCap.Round
            )
            // Anahtar başlığı (halka)
            drawOval(
                brush = goldBrush,
                topLeft = Offset(w * 0.78f, keyShaftY - h * 0.075f),
                size = Size(w * 0.15f, h * 0.15f),
                style = Stroke(width = w * 0.05f)
            )
            drawCircle(
                color = innerDark,
                radius = w * 0.042f,
                center = Offset(w * 0.855f, keyShaftY)
            )
        }
    }
}

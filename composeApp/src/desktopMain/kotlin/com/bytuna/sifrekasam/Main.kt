package com.bytuna.sifrekasam

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.bytuna.sifrekasam.platform.PlatformSecurity
import com.bytuna.sifrekasam.storage.VaultManager
import java.awt.BasicStroke
import java.awt.Color
import java.awt.GradientPaint
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.geom.Path2D
import java.awt.image.BufferedImage

fun main() = application {
    val vaultManager = VaultManager()
    val windowState = rememberWindowState(width = 960.dp, height = 700.dp)
    val windowIcon = remember { BitmapPainter(createDesktopAppIcon()) }

    Window(
        onCloseRequest = {
            vaultManager.lock()
            exitApplication()
        },
        state = windowState,
        title = "Şifre Kasam — Zero-Knowledge Kasa",
        icon = windowIcon
    ) {
        LaunchedEffect(window) {
            PlatformSecurity.protectWindowFromCapture(window)
        }
        SifreKasamApp(vaultManager = vaultManager)
    }
}

private fun createDesktopAppIcon() = BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB).apply {
    val g = createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

    val goldGrad = GradientPaint(0f, 0f, Color(0xFD, 0xE6, 0x8A), 128f, 128f, Color(0xB4, 0x82, 0x16))
    val shield = Path2D.Float().apply {
        moveTo(64f, 10f)
        lineTo(112f, 28f)
        curveTo(112f, 72f, 92f, 102f, 64f, 118f)
        curveTo(36f, 102f, 16f, 72f, 16f, 28f)
        closePath()
    }
    g.color = Color(0x16, 0x20, 0x32)
    g.fill(shield)
    g.paint = goldGrad
    g.stroke = BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    g.draw(shield)

    // Anahtar deliği
    g.paint = goldGrad
    g.fill(Ellipse2D.Float(50f, 38f, 28f, 28f))
    g.color = Color(0x0B, 0x0F, 0x17)
    g.fill(Ellipse2D.Float(54f, 42f, 20f, 20f))
    val slot = Path2D.Float().apply {
        moveTo(58f, 58f)
        lineTo(70f, 58f)
        lineTo(73f, 86f)
        lineTo(55f, 86f)
        closePath()
    }
    g.fill(slot)

    // Deliğe yönelen altın anahtar
    g.color = Color(0xFD, 0xE6, 0x8A)
    g.stroke = BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    g.drawLine(68, 56, 102, 34)
    g.stroke = BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    g.drawLine(76, 51, 82, 59)
    g.drawLine(84, 46, 89, 53)
    g.color = Color(0x0B, 0x0F, 0x17)
    g.fill(Ellipse2D.Float(100f, 20f, 18f, 18f))
    g.color = Color(0xFD, 0xE6, 0x8A)
    g.draw(Ellipse2D.Float(100f, 20f, 18f, 18f))

    g.dispose()
}.toComposeImageBitmap()

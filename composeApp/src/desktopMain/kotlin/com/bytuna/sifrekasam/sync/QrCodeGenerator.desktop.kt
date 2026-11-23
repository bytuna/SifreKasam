package com.bytuna.sifrekasam.sync

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.awt.image.BufferedImage

actual fun generateQrBitmap(content: String, sizePx: Int): ImageBitmap? {
    return try {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val image = BufferedImage(sizePx, sizePx, BufferedImage.TYPE_INT_RGB)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                image.setRGB(x, y, if (matrix[x, y]) 0x000000 else 0xFFFFFF)
            }
        }
        image.toComposeImageBitmap()
    } catch (_: Exception) {
        null
    }
}

package com.bytuna.sifrekasam.sync

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.github.sarxos.webcam.Webcam
import com.github.sarxos.webcam.WebcamResolution
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.awt.image.BufferedImage

@Composable
actual fun QrCameraScannerSection(
    onQrScanned: (String) -> Unit,
    onCancel: () -> Unit
) {
    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var activeWebcam by remember { mutableStateOf<Webcam?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                activeWebcam?.close()
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            try {
                val webcam = Webcam.getDefault(5000)
                if (webcam == null) {
                    cameraError = "Laptop üzerinde kullanılabilir bir kamera bulunamadı."
                    return@withContext
                }
                webcam.viewSize = WebcamResolution.VGA.size
                webcam.open(true)
                activeWebcam = webcam

                val reader = MultiFormatReader()
                while (isActive && webcam.isOpen) {
                    val img = webcam.image
                    if (img != null) {
                        previewBitmap = img.toComposeImageBitmap()
                        val decoded = decodeQrFromBufferedImage(reader, img)
                        if (decoded != null) {
                            webcam.close()
                            withContext(Dispatchers.Main) {
                                onQrScanned(decoded)
                            }
                            break
                        }
                    }
                    delay(80)
                }
            } catch (e: Exception) {
                cameraError = "Kamera açılamadı: ${e.message ?: "Bilinmeyen hata"}"
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (cameraError != null) {
            Text(
                text = cameraError!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        } else {
            val frame = previewBitmap
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                if (frame != null) {
                    Image(
                        bitmap = frame,
                        contentDescription = "Kamera Önizleme",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Kamera başlatılıyor...",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        OutlinedButton(onClick = {
            try {
                activeWebcam?.close()
            } catch (_: Exception) {
            }
            onCancel()
        }) {
            Text("Kamerayı Kapat")
        }
    }
}

private fun decodeQrFromBufferedImage(reader: MultiFormatReader, image: BufferedImage): String? {
    return try {
        val w = image.width
        val h = image.height
        val pixels = IntArray(w * h)
        image.getRGB(0, 0, w, h, pixels, 0, w)
        val source = RGBLuminanceSource(w, h, pixels)
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        reader.decode(bitmap).text
    } catch (_: Exception) {
        null
    } finally {
        reader.reset()
    }
}

package com.bytuna.sifrekasam.sync

import androidx.compose.ui.graphics.ImageBitmap

expect fun generateQrBitmap(content: String, sizePx: Int = 512): ImageBitmap?

package com.bytuna.sifrekasam.sync

import androidx.compose.runtime.Composable

@Composable
expect fun QrCameraScannerSection(
    onQrScanned: (String) -> Unit,
    onCancel: () -> Unit
)

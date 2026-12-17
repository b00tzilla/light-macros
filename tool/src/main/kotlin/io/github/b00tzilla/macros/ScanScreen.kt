package io.github.b00tzilla.macros

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.LightQrCodeScanner
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightBarcodeFormats
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens

/** Scans a product barcode, looks it up, and returns what it found for the entry form. */
class ScanScreen(sealedActivity: SealedLightActivity) : SimpleLightScreen<FoodTemplate>(sealedActivity) {

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        var barcode by remember { mutableStateOf<String?>(null) }
        val foodFacts = remember { OpenFoodFacts() }
        DisposableEffect(Unit) { onDispose { foodFacts.close() } }

        LightTheme(colors = themeColors) {
            val code = barcode
            if (code == null) {
                LightQrCodeScanner(
                    title = "Scan barcode",
                    formats = PRODUCT_FORMATS,
                    onScanned = {},
                    onScannedBarcode = { scanned -> barcode = scanned.value },
                    onBack = { goBack() },
                    modifier = Modifier.background(LightThemeTokens.colors.background),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LightThemeTokens.colors.background),
                    contentAlignment = Alignment.Center,
                ) {
                    LightText(text = "Looking up $code…", variant = LightTextVariant.Copy)
                }
            }
        }

        LaunchedEffect(barcode) {
            val code = barcode ?: return@LaunchedEffect
            goBack(foodFacts.lookup(code))
        }
    }

    private companion object {
        val PRODUCT_FORMATS = listOf(
            LightBarcodeFormats.EAN_13,
            LightBarcodeFormats.EAN_8,
            LightBarcodeFormats.UPC_A,
            LightBarcodeFormats.UPC_E,
        )
    }
}

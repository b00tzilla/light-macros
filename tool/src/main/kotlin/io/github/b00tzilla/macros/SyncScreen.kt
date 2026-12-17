package io.github.b00tzilla.macros

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp
import kotlinx.coroutines.launch

/**
 * Shows everything not yet sent to Apple Health as one QR code. The phone can't tell whether
 * the iPhone scanned it, so the user confirms with DONE, which marks those entries as synced.
 */
class SyncScreen(
    sealedActivity: SealedLightActivity,
    private val repository: FoodRepository,
) : SimpleLightScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        var days by remember { mutableStateOf<List<HealthSync.Day>?>(null) }
        val scope = rememberCoroutineScope()
        LaunchedEffect(Unit) { days = HealthSync.groupByDay(repository.unsynced()) }

        val pending = days.orEmpty()
        MacrosScreen(
            title = "Sync to Health",
            onBack = { goBack() },
            bottomItems = if (pending.isEmpty()) emptyList() else listOf(
                LightBarButton.Text("DONE", onClick = {
                    scope.launch {
                        repository.markSynced(pending.flatMap { it.entryIds })
                        goBack()
                    }
                }),
            ),
        ) {
            when {
                days == null -> Unit
                pending.isEmpty() -> LightText(
                    text = "Everything is already synced.",
                    variant = LightTextVariant.Copy,
                )
                else -> {
                    val url = HealthSync.shortcutUrl(HealthSync.payload(pending))
                    QrCodeImage(
                        text = url,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                    )
                    Spacer(Modifier.height(1f.gridUnitsAsDp()))
                    val entryCount = pending.sumOf { it.entryIds.size }
                    LightText(
                        text = "${pending.size} day${if (pending.size == 1) "" else "s"} · " +
                            "$entryCount entr${if (entryCount == 1) "y" else "ies"}",
                        variant = LightTextVariant.Copy,
                    )
                    LightText(
                        text = "Scan with your iPhone camera, run the shortcut, then tap DONE.",
                        variant = LightTextVariant.Detail,
                        lighten = true,
                    )
                }
            }
        }
    }
}

package io.github.b00tzilla.macros

import androidx.compose.foundation.layout.Spacer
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

/** One logged food, with a way to delete it. */
class EntryScreen(
    sealedActivity: SealedLightActivity,
    private val entryId: Long,
    private val repository: FoodRepository,
) : SimpleLightScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        var entry by remember { mutableStateOf<FoodEntry?>(null) }
        val scope = rememberCoroutineScope()
        LaunchedEffect(entryId) { entry = repository.get(entryId) }

        MacrosScreen(
            title = "Entry",
            onBack = { goBack() },
            bottomItems = listOf(
                LightBarButton.Text("DELETE", onClick = {
                    scope.launch {
                        repository.delete(entryId)
                        goBack()
                    }
                }),
            ),
        ) {
            val current = entry ?: return@MacrosScreen
            LightText(text = current.name, variant = LightTextVariant.Heading)
            Spacer(Modifier.height(1f.gridUnitsAsDp()))
            LightText(text = "${current.kcal.whole()} kcal", variant = LightTextVariant.Copy)
            LightText(text = "Protein ${current.protein.short()} g", variant = LightTextVariant.Copy)
            LightText(text = "Carbs ${current.carbs.short()} g", variant = LightTextVariant.Copy)
            LightText(text = "Fat ${current.fat.short()} g", variant = LightTextVariant.Copy)
            if (current.syncedAt != null) {
                Spacer(Modifier.height(1f.gridUnitsAsDp()))
                LightText(
                    text = "Already sent to Apple Health. Deleting it here won't remove it there.",
                    variant = LightTextVariant.Detail,
                    lighten = true,
                )
            }
        }
    }
}

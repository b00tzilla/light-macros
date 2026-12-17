package io.github.b00tzilla.macros

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.textentry.LightTextEditResult
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextField
import com.thelightphone.sdk.ui.LightTextVariant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Daily calorie and macro targets shown on the home screen. */
class TargetsScreen(
    sealedActivity: SealedLightActivity,
    private val store: TargetsStore,
) : SimpleLightScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        var targets by remember { mutableStateOf<Macros?>(null) }
        val scope = rememberCoroutineScope()
        LaunchedEffect(Unit) { targets = store.targets.first() }

        fun edit(title: String, value: Double, update: (Macros, Double) -> Macros) {
            editText(title = title, text = value.short(), singleLine = true, autoCapitalize = false) { result ->
                val number = (result as? LightTextEditResult.Submitted)?.text?.toAmountOrNull()
                val current = targets
                if (number != null && current != null) targets = update(current, number)
            }
        }

        MacrosScreen(
            title = "Daily targets",
            onBack = { goBack() },
            bottomItems = listOf(
                LightBarButton.Text("SAVE", onClick = {
                    targets?.let { current ->
                        scope.launch {
                            store.save(current)
                            goBack()
                        }
                    }
                }),
            ),
        ) {
            val t = targets ?: return@MacrosScreen
            LightTextField(label = "Calories (kcal)", value = t.kcal.short(), placeholder = "2000",
                onClick = { edit("Calories (kcal)", t.kcal) { m, v -> m.copy(kcal = v) } })
            LightTextField(label = "Protein (g)", value = t.protein.short(), placeholder = "150",
                onClick = { edit("Protein (g)", t.protein) { m, v -> m.copy(protein = v) } })
            LightTextField(label = "Carbs (g)", value = t.carbs.short(), placeholder = "200",
                onClick = { edit("Carbs (g)", t.carbs) { m, v -> m.copy(carbs = v) } })
            LightTextField(label = "Fat (g)", value = t.fat.short(), placeholder = "65",
                onClick = { edit("Fat (g)", t.fat) { m, v -> m.copy(fat = v) } })
            LightText(
                text = "If you use MacroFactor, copy its targets here. It will keep adjusting them from what you sync.",
                variant = LightTextVariant.Detail,
                lighten = true,
            )
        }
    }
}

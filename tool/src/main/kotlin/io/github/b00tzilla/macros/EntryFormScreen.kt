package io.github.b00tzilla.macros

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.textentry.LightTextEditResult
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextField
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp
import kotlinx.coroutines.launch

/**
 * Logs one food. Nutrition is entered per unit (a serving, or 100 g for scanned products that
 * only list that), then multiplied by the amount eaten. Returns true once saved.
 */
class EntryFormScreen(
    sealedActivity: SealedLightActivity,
    private val repository: FoodRepository,
    private val template: FoodTemplate = FoodTemplate(),
) : SimpleLightScreen<Boolean>(sealedActivity) {

    @Composable
    override fun Content() {
        val base = template.base
        var name by remember { mutableStateOf(template.name) }
        var kcal by remember { mutableStateOf(base?.kcal?.short() ?: "") }
        var protein by remember { mutableStateOf(base?.protein?.short() ?: "") }
        var carbs by remember { mutableStateOf(base?.carbs?.short() ?: "") }
        var fat by remember { mutableStateOf(base?.fat?.short() ?: "") }
        var amount by remember { mutableStateOf("1") }
        var error by remember { mutableStateOf<String?>(null) }
        val scope = rememberCoroutineScope()

        val perUnit = kcal.toAmountOrNull()?.let {
            Macros(
                kcal = it,
                protein = protein.toAmountOrNull() ?: 0.0,
                carbs = carbs.toAmountOrNull() ?: 0.0,
                fat = fat.toAmountOrNull() ?: 0.0,
            )
        }
        val total = perUnit?.let { it * (amount.toAmountOrNull() ?: 0.0) }

        fun edit(title: String, value: String, numeric: Boolean = true, onDone: (String) -> Unit) {
            editText(title = title, text = value, singleLine = true, autoCapitalize = !numeric) { result ->
                if (result is LightTextEditResult.Submitted) onDone(result.text.trim())
            }
        }

        fun save() {
            val macros = total
            if (macros == null) {
                error = "Enter calories first."
                return
            }
            if (amount.toAmountOrNull() == null) {
                error = "Amount must be a number."
                return
            }
            scope.launch {
                repository.log(name, macros, template.barcode)
                goBack(true)
            }
        }

        MacrosScreen(
            title = "Log food",
            onBack = { goBack() },
            bottomItems = listOf(LightBarButton.Text("SAVE", onClick = ::save)),
        ) {
            template.note?.let {
                LightText(text = it, variant = LightTextVariant.Detail, lighten = true)
            }
            LightTextField(label = "Name", value = name, placeholder = "e.g. Greek yogurt",
                onClick = { edit("Name", name, numeric = false) { name = it } })
            LightTextField(label = "Calories per ${template.unitLabel}", value = kcal, placeholder = "kcal",
                onClick = { edit("Calories (kcal)", kcal) { kcal = it } })
            LightTextField(label = "Protein (g)", value = protein, placeholder = "0",
                onClick = { edit("Protein (g)", protein) { protein = it } })
            LightTextField(label = "Carbs (g)", value = carbs, placeholder = "0",
                onClick = { edit("Carbs (g)", carbs) { carbs = it } })
            LightTextField(label = "Fat (g)", value = fat, placeholder = "0",
                onClick = { edit("Fat (g)", fat) { fat = it } })
            LightTextField(label = "Amount (× ${template.unitLabel})", value = amount, placeholder = "1",
                onClick = { edit("Amount", amount) { amount = it } })
            Spacer(Modifier.height(1f.gridUnitsAsDp()))
            LightText(
                text = total?.summary() ?: "Total: enter calories",
                variant = LightTextVariant.Copy,
            )
            error?.let { LightText(text = it, variant = LightTextVariant.Detail) }
        }
    }
}

package io.github.b00tzilla.macros

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

/** Recently logged foods, one tap from logging again, plus a way to enter a new one. */
class AddFoodScreen(
    sealedActivity: SealedLightActivity,
    private val repository: FoodRepository,
) : SimpleLightScreen<Boolean>(sealedActivity) {

    @Composable
    override fun Content() {
        var recent by remember { mutableStateOf<List<RecentFood>?>(null) }
        LaunchedEffect(Unit) { recent = repository.recentFoods() }

        MacrosScreen(
            title = "Add food",
            onBack = { goBack() },
            bottomItems = listOf(LightBarButton.Text("NEW", onClick = { open(FoodTemplate()) })),
        ) {
            val foods = recent
            when {
                foods == null -> Unit
                foods.isEmpty() -> LightText(
                    text = "Foods you log show up here for next time.",
                    variant = LightTextVariant.Copy,
                    lighten = true,
                )
                else -> foods.forEach { food ->
                    LightText(
                        text = "${food.name} · ${food.kcal.whole()}",
                        variant = LightTextVariant.Copy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .lightClickable {
                                open(
                                    FoodTemplate(
                                        name = food.name,
                                        base = Macros(food.kcal, food.protein, food.carbs, food.fat),
                                        barcode = food.barcode,
                                    )
                                )
                            }
                            .padding(vertical = 0.6f.gridUnitsAsDp()),
                    )
                }
            }
        }
    }

    private fun open(template: FoodTemplate) {
        navigateTo(screenFactory = { EntryFormScreen(it, repository, template) }) { saved ->
            if (saved) goBack(true)
        }
    }
}

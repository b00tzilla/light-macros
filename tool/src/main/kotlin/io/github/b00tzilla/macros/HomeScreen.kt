package io.github.b00tzilla.macros

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.buildDatabase
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(
    private val repository: FoodRepository,
    targetsStore: TargetsStore,
) : LightViewModel<Unit>() {

    private val day = MutableStateFlow(today())

    @OptIn(ExperimentalCoroutinesApi::class)
    val entries: StateFlow<List<FoodEntry>> = day
        .flatMapLatest { repository.entriesForDay(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val targets: StateFlow<Macros> = targetsStore.targets
        .stateIn(viewModelScope, SharingStarted.Eagerly, TargetsStore.DEFAULT)

    override fun onScreenShow(screen: SimpleLightScreen<Unit>) {
        super.onScreenShow(screen)
        // Roll over to a new day if the tool was left open past midnight.
        day.value = today()
    }
}

@InitialScreen
class HomeScreen(sealedActivity: SealedLightActivity) :
    LightScreen<Unit, HomeViewModel>(sealedActivity) {

    private val repository = FoodRepository.getInstance {
        lightContext.buildDatabase(MacrosDatabase::class.java, FoodRepository.DATABASE_NAME)
    }
    private val targetsStore = TargetsStore(lightContext.dataStore)

    override val viewModelClass: Class<HomeViewModel>
        get() = HomeViewModel::class.java

    override fun createViewModel() = HomeViewModel(repository, targetsStore)

    @Composable
    override fun Content() {
        val entries by viewModel.entries.collectAsState()
        val targets by viewModel.targets.collectAsState()
        val total = entries.fold(Macros()) { sum, entry -> sum + entry.macros }

        MacrosScreen(
            title = "Macros",
            onBack = null,
            rightButton = LightBarButton.LightIcon(
                LightIcons.SETTINGS,
                onClick = { navigateTo(screenFactory = { TargetsScreen(it, targetsStore) }) },
                contentDescription = "Daily targets",
            ),
            bottomItems = listOf(
                LightBarButton.Text("SCAN", onClick = ::scan),
                LightBarButton.Text("ADD", onClick = ::add),
                LightBarButton.Text("SYNC", onClick = {
                    navigateTo(screenFactory = { SyncScreen(it, repository) })
                }),
            ),
        ) {
            LightText(text = total.kcal.whole(), variant = LightTextVariant.Title)
            LightText(
                text = "of ${targets.kcal.whole()} kcal · ${(targets.kcal - total.kcal).whole()} left",
                variant = LightTextVariant.Detail,
                lighten = true,
            )
            Spacer(Modifier.height(1f.gridUnitsAsDp()))
            MacroLine("Protein", total.protein, targets.protein)
            MacroLine("Carbs", total.carbs, targets.carbs)
            MacroLine("Fat", total.fat, targets.fat)
            Spacer(Modifier.height(1.5f.gridUnitsAsDp()))

            if (entries.isEmpty()) {
                LightText(
                    text = "Nothing logged today.",
                    variant = LightTextVariant.Copy,
                    lighten = true,
                )
            } else {
                entries.forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .lightClickable {
                                navigateTo(screenFactory = { EntryScreen(it, entry.id, repository) })
                            }
                            .padding(vertical = 0.5f.gridUnitsAsDp()),
                    ) {
                        LightText(
                            text = entry.name,
                            variant = LightTextVariant.Copy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        LightText(text = entry.kcal.whole(), variant = LightTextVariant.Copy, lighten = true)
                    }
                }
            }
        }
    }

    private fun scan() {
        navigateTo(screenFactory = { ScanScreen(it) }) { template ->
            navigateTo(screenFactory = { EntryFormScreen(it, repository, template) })
        }
    }

    private fun add() {
        navigateTo(screenFactory = { AddFoodScreen(it, repository) })
    }
}

@Composable
private fun MacroLine(label: String, eaten: Double, target: Double) {
    Row(modifier = Modifier.fillMaxWidth()) {
        LightText(text = label, variant = LightTextVariant.Copy, modifier = Modifier.weight(1f))
        LightText(text = "${eaten.whole()} / ${target.whole()} g", variant = LightTextVariant.Copy)
    }
}

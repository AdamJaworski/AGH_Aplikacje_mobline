package com.example.apkmoblineprojekt.ui.places

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.apkmoblineprojekt.data.PlaceCategoryRepository
import com.example.apkmoblineprojekt.data.PlaceRepository
import com.example.apkmoblineprojekt.data.TaskRepository
import com.example.apkmoblineprojekt.data.model.Place
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SavedPlaceItem(val place: Place, val openTaskCount: Int)

data class PlacesUiState(
    /** Miejsca po zastosowaniu filtra [selectedLabel]. */
    val places: List<SavedPlaceItem> = emptyList(),
    /** Etykiety nadane miejscom – do filtrowania listy. */
    val usedLabels: List<String> = emptyList(),
    /** Własne kategorie użytkownika – razem z wbudowanymi to etykiety do wyboru w edycji miejsca. */
    val customCategories: List<String> = emptyList(),
    /** Aktywny filtr; `null` – wszystkie miejsca. */
    val selectedLabel: String? = null,
)

class PlacesViewModel(
    private val placeRepository: PlaceRepository,
    private val categoryRepository: PlaceCategoryRepository,
    taskRepository: TaskRepository,
) : ViewModel() {

    private val selectedLabel = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PlacesUiState> = combine(
        placeRepository.observePlaces(),
        categoryRepository.observeCustomCategories(),
        taskRepository.observeTasks(),
        selectedLabel,
    ) { places, customCategories, tasks, selected ->
        val counts = tasks
            .filter { !it.done }
            .mapNotNull { it.location?.placeId }
            .groupingBy { it }
            .eachCount()
        val used = places.flatMap { it.labels }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }
        // Filtr znika, gdy żadne miejsce nie ma już tej etykiety.
        val filter = selected?.takeIf { label -> used.any { it.equals(label, ignoreCase = true) } }
        PlacesUiState(
            places = places
                .filter { place -> filter == null || place.labels.any { it.equals(filter, ignoreCase = true) } }
                .sortedBy { it.kind.ordinal }
                .map { SavedPlaceItem(it, counts[it.id] ?: 0) },
            usedLabels = used,
            customCategories = customCategories,
            selectedLabel = filter,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlacesUiState())

    fun selectLabel(label: String?) {
        selectedLabel.value = label
    }

    /**
     * Dodaje nowe miejsce (`id == 0`) albo zapisuje zmiany istniejącego, razem z etykietami.
     * Etykiety spoza wbudowanych kategorii ([builtInLabels]) trafiają do własnych kategorii,
     * więc można ich potem użyć także przy wyborze miejsca dla zadania.
     */
    fun savePlace(place: Place, builtInLabels: List<String>) {
        viewModelScope.launch {
            val labels = place.labels.map { label ->
                if (builtInLabels.any { it.equals(label, ignoreCase = true) }) label
                else categoryRepository.addCustomCategory(label)
            }
            placeRepository.savePlace(place.copy(labels = labels))
        }
    }

    fun deletePlace(id: Long) {
        viewModelScope.launch { placeRepository.deletePlace(id) }
    }
}

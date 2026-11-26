package com.example.apkmoblineprojekt.ui.placepicker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.apkmoblineprojekt.data.PlaceCategoryRepository
import com.example.apkmoblineprojekt.data.PlaceSearchRepository
import com.example.apkmoblineprojekt.data.SettingsRepository
import com.example.apkmoblineprojekt.data.model.DEFAULT_RADIUS_METERS
import com.example.apkmoblineprojekt.data.model.LocationType
import com.example.apkmoblineprojekt.data.model.NearbyPlace
import com.example.apkmoblineprojekt.data.model.PlaceCategory
import com.example.apkmoblineprojekt.data.model.TaskLocation
import com.example.apkmoblineprojekt.location.GeocodingRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlacePickerUiState(
    val query: String = "",
    val category: PlaceCategory? = null,
    /** Wybrana własna kategoria (wyklucza się z [category]). */
    val customCategory: String? = null,
    /** Własne kategorie użytkownika (z bazy). */
    val customCategories: List<String> = emptyList(),
    val results: List<NearbyPlace> = emptyList(),
    val searching: Boolean = false,
    val selection: TaskLocation? = null,
    val radiusMeters: Int = DEFAULT_RADIUS_METERS,
    /** Trwa geokodowanie wpisanego adresu (Enter / „Szukaj” na klawiaturze). */
    val geocoding: Boolean = false,
    val geocodeFailed: Boolean = false,
)

class PlacePickerViewModel(
    private val placeSearchRepository: PlaceSearchRepository,
    private val settingsRepository: SettingsRepository,
    private val geocodingRepository: GeocodingRepository,
    private val categoryRepository: PlaceCategoryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlacePickerUiState())
    val uiState: StateFlow<PlacePickerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            categoryRepository.observeCustomCategories().collect { list ->
                _uiState.update { it.copy(customCategories = list) }
            }
        }
    }

    private var searchJob: Job? = null
    private var geocodeJob: Job? = null

    /** Wywoływane przy każdym otwarciu arkusza. */
    fun start(initial: TaskLocation?) {
        geocodeJob?.cancel()
        viewModelScope.launch {
            val radius = initial?.radiusMeters ?: settingsRepository.settings.first().defaultRadiusMeters
            val custom = initial
                ?.takeIf { it.type == LocationType.CATEGORY && it.category == null }
                ?.name?.takeIf { it.isNotBlank() }
            _uiState.update {
                PlacePickerUiState(
                    category = initial?.category,
                    customCategory = custom,
                    customCategories = it.customCategories,
                    selection = initial,
                    radiusMeters = radius,
                )
            }
            search(debounce = false)
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query, geocodeFailed = false) }
        search(debounce = true)
    }

    /** Zamienia wpisany adres na współrzędne i ustawia go jako wybrany punkt. */
    fun submitQuery() {
        val query = _uiState.value.query.trim()
        if (query.isEmpty() || _uiState.value.geocoding) return
        geocodeJob = viewModelScope.launch {
            _uiState.update { it.copy(geocoding = true, geocodeFailed = false) }
            val result = geocodingRepository.geocode(query)
            _uiState.update { state ->
                if (result == null) {
                    state.copy(geocoding = false, geocodeFailed = true)
                } else {
                    state.copy(
                        geocoding = false,
                        selection = TaskLocation(
                            LocationType.POINT,
                            name = query,
                            radiusMeters = state.radiusMeters,
                            address = result.address,
                            latitude = result.lat,
                            longitude = result.lng,
                        ),
                    )
                }
            }
        }
    }

    fun selectCategory(category: PlaceCategory) {
        _uiState.update {
            it.copy(
                category = category,
                customCategory = null,
                selection = TaskLocation(LocationType.CATEGORY, category = category, radiusMeters = it.radiusMeters),
            )
        }
        search(debounce = false)
    }

    /** Własna kategoria: zadanie przypomni o sobie w pobliżu miejsc o tej nazwie. */
    fun selectCustomCategory(name: String) {
        _uiState.update {
            it.copy(
                category = null,
                customCategory = name,
                selection = TaskLocation(LocationType.CATEGORY, name = name, radiusMeters = it.radiusMeters),
            )
        }
        search(debounce = false)
    }

    /** Zapisuje nową kategorię (albo bierze istniejącą o tej nazwie) i od razu ją wybiera. */
    fun addCustomCategory(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { selectCustomCategory(categoryRepository.addCustomCategory(name)) }
    }

    fun deleteCustomCategory(name: String) {
        viewModelScope.launch {
            categoryRepository.deleteCustomCategory(name)
            // Zaznaczona kategoria zostaje w bieżącym wyborze – zadanie nadal ją zapisze.
        }
    }

    fun selectNearby(place: NearbyPlace) {
        _uiState.update {
            it.copy(
                selection = TaskLocation(
                    LocationType.POINT,
                    name = place.name,
                    category = place.category,
                    radiusMeters = it.radiusMeters,
                    latitude = place.latitude,
                    longitude = place.longitude,
                ),
            )
        }
    }

    /** TODO: pobrać bieżącą pozycję (FusedLocationProvider) i wycentrować mapę. */
    fun locateMe() = Unit

    private fun search(debounce: Boolean) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (debounce) delay(300)
            // Własnej kategorii nie da się zamienić na tag OSM – szukamy po jej nazwie.
            val (category, query) = _uiState.value.let { it.category to it.query.ifBlank { it.customCategory.orEmpty() } }
            _uiState.update { it.copy(searching = true) }
            val results = placeSearchRepository.searchNearby(category, query)
            _uiState.update { it.copy(results = results, searching = false) }
        }
    }
}

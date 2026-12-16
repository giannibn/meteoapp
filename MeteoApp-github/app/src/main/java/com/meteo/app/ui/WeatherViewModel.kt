package com.meteo.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meteo.app.data.ApiClient
import com.meteo.app.data.GeoResult
import com.meteo.app.data.Place
import com.meteo.app.data.WeatherUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WeatherViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Idle)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _suggestions = MutableStateFlow<List<GeoResult>>(emptyList())
    val suggestions: StateFlow<List<GeoResult>> = _suggestions.asStateFlow()

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching.asStateFlow()

    /** Chiamata ogni volta che l'utente sceglie un luogo (serve a ricordare l'ultima città). */
    var onPlaceChosen: ((Place) -> Unit)? = null

    private var searchJob: Job? = null
    private var loadJob: Job? = null
    private var currentPlace: Place? = null

    /** Ricerca con attesa di 350 ms dopo l'ultima lettera digitata. */
    fun onQueryChanged(query: String) {
        searchJob?.cancel()
        val q = query.trim()
        if (q.length < 2) {
            _suggestions.value = emptyList()
            _searching.value = false
            return
        }
        searchJob = viewModelScope.launch {
            delay(350)
            _searching.value = true
            try {
                _suggestions.value = ApiClient.geocoding.search(q).results.orEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _suggestions.value = emptyList()
            } finally {
                _searching.value = false
            }
        }
    }

    fun loadPlace(place: Place) {
        currentPlace = place
        _suggestions.value = emptyList()
        onPlaceChosen?.invoke(place)
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = WeatherUiState.Loading
            try {
                val data = ApiClient.forecast.forecast(place.lat, place.lon)
                _uiState.value = WeatherUiState.Success(place, data)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = WeatherUiState.Error(
                    "Impossibile caricare le previsioni.\nControlla la connessione e riprova."
                )
            }
        }
    }

    fun retry() {
        currentPlace?.let { loadPlace(it) }
    }

    fun clearSuggestions() {
        _suggestions.value = emptyList()
    }
}

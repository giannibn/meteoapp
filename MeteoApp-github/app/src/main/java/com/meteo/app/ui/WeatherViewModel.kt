package com.meteo.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meteo.app.alerts.AlertWorker
import com.meteo.app.data.ApiClient
import com.meteo.app.data.GeoResult
import com.meteo.app.data.Place
import com.meteo.app.data.Prefs
import com.meteo.app.data.WeatherRepo
import com.meteo.app.data.WeatherUiState
import com.meteo.app.widget.WidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class Screen { HOME, SETTINGS }

class WeatherViewModel(app: Application) : AndroidViewModel(app) {

    private val ctx: Application = app

    private val _state = MutableStateFlow<WeatherUiState>(WeatherUiState.Idle)
    val state: StateFlow<WeatherUiState> = _state.asStateFlow()

    private val _screen = MutableStateFlow(Screen.HOME)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _defaultPlace = MutableStateFlow(Prefs.place(app))
    val defaultPlace: StateFlow<Place?> = _defaultPlace.asStateFlow()

    private val _favorites = MutableStateFlow(Prefs.favorites(app))
    val favorites: StateFlow<List<Place>> = _favorites.asStateFlow()

    private val _background = MutableStateFlow(Prefs.background(app))
    val background: StateFlow<Int> = _background.asStateFlow()

    private val _alerts = MutableStateFlow(Prefs.alertsOn(app))
    val alerts: StateFlow<Boolean> = _alerts.asStateFlow()

    private val _hourStep = MutableStateFlow(Prefs.hourStep(app))
    val hourStep: StateFlow<Int> = _hourStep.asStateFlow()

    private val _suggestions = MutableStateFlow<List<GeoResult>>(emptyList())
    val suggestions: StateFlow<List<GeoResult>> = _suggestions.asStateFlow()

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching.asStateFlow()

    private var searchJob: Job? = null
    private var loadJob: Job? = null
    private var lastLoad = 0L
    private var started = false

    /** Avvio: carica la località predefinita, oppure apre le Impostazioni al primo uso. */
    fun start() {
        if (started) return
        started = true
        if (_alerts.value) AlertWorker.schedule(ctx)
        val place = _defaultPlace.value
        if (place != null && _favorites.value.none { same(it, place) }) addFavorite(place)
        if (place == null) {
            _screen.value = Screen.SETTINGS
        } else {
            // Mostra subito gli ultimi dati salvati, poi aggiorna.
            val cached = Prefs.snapshot(ctx)
            if (cached != null && cached.place.name == place.name) {
                _state.value = WeatherUiState.Success(cached)
            }
            load(place, showLoading = cached == null)
        }
    }

    fun refreshIfStale() {
        val place = _defaultPlace.value ?: return
        if (System.currentTimeMillis() - lastLoad > 15 * 60 * 1000L) load(place, showLoading = false)
    }

    fun reload() {
        val place = _defaultPlace.value ?: return
        load(place, showLoading = true)
    }

    private fun load(place: Place, showLoading: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (showLoading) _state.value = WeatherUiState.Loading
            try {
                val snap = WeatherRepo.fetch(ctx, place)
                lastLoad = System.currentTimeMillis()
                _state.value = WeatherUiState.Success(snap)
                WidgetUpdater.renderAll(ctx, snap)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_state.value !is WeatherUiState.Success) {
                    _state.value = WeatherUiState.Error(
                        "Impossibile caricare le previsioni.\nControlla la connessione e riprova."
                    )
                }
            }
        }
    }

    // ── Impostazioni ─────────────────────────────────────────────────────────

    fun openSettings() { _screen.value = Screen.SETTINGS }

    fun closeSettings() {
        _suggestions.value = emptyList()
        _screen.value = Screen.HOME
    }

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

    /** La città scelta diventa la località predefinita (app e widget). */
    fun setDefaultPlace(place: Place) {
        Prefs.savePlace(ctx, place)
        addFavorite(place)
        _defaultPlace.value = place
        _suggestions.value = emptyList()
        _screen.value = Screen.HOME
        load(place, showLoading = true)
    }

    private fun same(a: Place, b: Place): Boolean =
        a.name == b.name && Math.abs(a.lat - b.lat) < 0.01 && Math.abs(a.lon - b.lon) < 0.01

    /** Aggiunge la località ai preferiti (in cima, senza doppioni, massimo 8). */
    private fun addFavorite(place: Place) {
        val list = (listOf(place) + _favorites.value.filter { !same(it, place) }).take(8)
        _favorites.value = list
        Prefs.saveFavorites(ctx, list)
    }

    fun removeFavorite(place: Place) {
        val list = _favorites.value.filter { !same(it, place) }
        _favorites.value = list
        Prefs.saveFavorites(ctx, list)
    }

    fun setBackground(v: Int) {
        Prefs.setBackground(ctx, v)
        _background.value = if (v == 1) 1 else 0
    }

    /** Attiva o disattiva le notifiche di avviso meteo. */
    fun setAlerts(on: Boolean) {
        Prefs.setAlerts(ctx, on)
        _alerts.value = on
        if (on) AlertWorker.schedule(ctx) else AlertWorker.cancel(ctx)
    }

    fun setHourStep(step: Int) {
        Prefs.setHourStep(ctx, step)
        _hourStep.value = if (step == 3) 3 else 1
        WidgetUpdater.renderAll(ctx, Prefs.snapshot(ctx))
    }

    fun refreshWidgets() {
        WidgetUpdater.refresh(ctx)
    }
}

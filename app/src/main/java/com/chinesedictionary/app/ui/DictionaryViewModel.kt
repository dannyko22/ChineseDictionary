package com.chinesedictionary.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chinesedictionary.app.data.DictionaryDatabase
import com.chinesedictionary.app.data.DictionaryEntry
import com.chinesedictionary.app.data.DictionaryRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DictionaryUiState(
    val isPreparingDatabase: Boolean = true,
    val query: String = "",
    val isSearching: Boolean = false,
    val results: List<DictionaryEntry> = emptyList(),
    val favoriteIds: Set<Int> = emptySet(),
    val favorites: List<DictionaryEntry> = emptyList(),
    val errorMessage: String? = null,
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class DictionaryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DictionaryRepository(DictionaryDatabase(application))

    private val queryFlow = MutableStateFlow("")
    private val _uiState = MutableStateFlow(DictionaryUiState())
    val uiState: StateFlow<DictionaryUiState> = _uiState.asStateFlow()

    private val entryCache = LinkedHashMap<Int, DictionaryEntry>()

    init {
        viewModelScope.launch {
            try {
                repository.initialize()
                val favs = repository.getFavorites()
                val favIds = favs.map { it.id }.toSet()
                favs.forEach { entryCache[it.id] = it }
                _uiState.update {
                    it.copy(
                        isPreparingDatabase = false,
                        favorites = favs,
                        favoriteIds = favIds,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isPreparingDatabase = false,
                        errorMessage = "Failed to initialize dictionary: ${e.message}",
                    )
                }
            }
        }

        queryFlow
            .debounce(200L)
            .distinctUntilChanged()
            .onEach { query ->
                if (query.isBlank()) {
                    _uiState.update { it.copy(results = emptyList(), isSearching = false) }
                } else {
                    _uiState.update { it.copy(isSearching = true, errorMessage = null) }
                }
            }
            .mapLatest { query ->
                if (query.isBlank()) {
                    emptyList()
                } else {
                    repository.search(query)
                }
            }
            .onEach { results ->
                results.forEach { entryCache[it.id] = it }
                _uiState.update { it.copy(results = results, isSearching = false) }
            }
            .launchIn(viewModelScope)
    }

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
        queryFlow.value = newQuery
    }

    fun clearQuery() {
        onQueryChange("")
    }

    fun toggleFavorite(entry: DictionaryEntry) {
        entryCache[entry.id] = entry
        val wasFavorite = entry.id in _uiState.value.favoriteIds
        // Optimistic UI update for instant responsiveness
        _uiState.update { state ->
            if (wasFavorite) {
                state.copy(
                    favoriteIds = state.favoriteIds - entry.id,
                    favorites = state.favorites.filterNot { it.id == entry.id },
                )
            } else {
                state.copy(
                    favoriteIds = state.favoriteIds + entry.id,
                    favorites = listOf(entry) + state.favorites.filterNot { it.id == entry.id },
                )
            }
        }
        viewModelScope.launch {
            repository.toggleFavorite(entry.id)
            val refreshed = repository.getFavorites()
            _uiState.update {
                it.copy(
                    favorites = refreshed,
                    favoriteIds = refreshed.map { item -> item.id }.toSet(),
                )
            }
        }
    }

    suspend fun getEntry(id: Int): DictionaryEntry? {
        return entryCache[id] ?: repository.getById(id)?.also { entryCache[it.id] = it }
    }

    override fun onCleared() {
        super.onCleared()
        repository.close()
    }
}

package com.korenskoy.yandexmusic.presentation.main

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.korenskoy.yandexmusic.data.dto.TrackDetailsDto
import com.korenskoy.yandexmusic.data.repository.SearchRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** «Поиск» in the car: search as you type. */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchRepository: SearchRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _found = MutableStateFlow(SearchRepository.SearchResults())
    /** Artists and albums matching the query (tracks are in [results]). */
    val found: StateFlow<SearchRepository.SearchResults> = _found.asStateFlow()

    private val _results = MutableStateFlow<List<TrackDetailsDto>>(emptyList())
    val results: StateFlow<List<TrackDetailsDto>> = _results.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private var searchJob: Job? = null

    fun onQueryChange(query: String) {
        _query.value = query
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length > 2) {
            searchJob = viewModelScope.launch {
                try {
                    delay(300L) // typing pause
                    _isSearching.value = true
                    val found = searchRepository.search(trimmed)
                    _found.value = found
                    _results.value = found.tracks
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("SearchViewModel", "Search error", e)
                } finally {
                    _isSearching.value = false
                }
            }
        } else {
            _found.value = SearchRepository.SearchResults()
            _results.value = emptyList()
            _isSearching.value = false
        }
    }
}

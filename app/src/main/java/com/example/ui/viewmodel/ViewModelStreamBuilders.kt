package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.viewModelScope
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

internal fun IndividualViewModel.buildAllIndividualsStream(): StateFlow<List<Individual>> =
    repository.allIndividuals
        .catch { e ->
            Log.e("IndividualViewModel", "Failed reading individuals stream", e)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

internal fun IndividualViewModel.buildAllStrikeEventsStream(): StateFlow<List<StrikeEvent>> =
    repository.allStrikeEvents
        .catch { e ->
            Log.e("IndividualViewModel", "Failed reading strike events stream", e)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

internal fun IndividualViewModel.buildAllStrikeEventsUnlimitedStream(): StateFlow<List<StrikeEvent>> =
    repository.allStrikeEventsUnlimited
        .catch { e ->
            Log.e("IndividualViewModel", "Failed reading unlimited strike events stream", e)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

internal fun IndividualViewModel.buildHistoricalStrikesStream(): StateFlow<Map<Long, List<Pair<Int, Int>>>> =
    repository.historicalYearlyByIndividualFlow
        .catch { e ->
            Log.e("IndividualViewModel", "Failed reading historical yearly stream", e)
            emit(emptyMap())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

internal fun IndividualViewModel.buildAllTimeStrikesCountStream(): StateFlow<Int> =
    repository.allTimeStrikesCountFlow
        .catch { e ->
            Log.e("IndividualViewModel", "Failed reading all-time strikes count", e)
            emit(0)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

internal fun IndividualViewModel.buildYearlyStrikeStatsStream(
    allTimeStrikesCountFlow: StateFlow<Int>
): StateFlow<List<YearlyStrikeStat>> =
    combine(
        repository.yearlyPersonAggregatesFlow.catch { e ->
            Log.e("IndividualViewModel", "Failed reading yearly person aggregates", e)
            emit(emptyList())
        },
        allTimeStrikesCountFlow
    ) { rows, allTimeRaw ->
        computeYearlyStrikeStats(rows, allTimeRaw)
    }.catch { e ->
        Log.e("IndividualViewModel", "Failed computing yearly strike stats", e)
        emit(emptyList())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

internal fun IndividualViewModel.buildIndividualLastStrikeMapStream(): StateFlow<Map<Long, Long>> =
    repository.latestStrikeDateByIndividualFlow.map { rows ->
        mapLatestStrikeDates(rows)
    }.catch { e ->
        Log.e("IndividualViewModel", "Failed mapping latest strike dates", e)
        emit(emptyMap())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

internal fun IndividualViewModel.buildFilteredIndividualsStream(
    allIndividualsFlow: StateFlow<List<Individual>>,
    searchQueryFlow: StateFlow<String>,
    filterTypeFlow: StateFlow<String>,
    statusFilterFlow: StateFlow<RecordStatusFilter>,
    sortOrderFlow: StateFlow<SortOrder>,
    lastStrikeMapFlow: StateFlow<Map<Long, Long>>
): StateFlow<List<Individual>> =
    combine(
        allIndividualsFlow,
        searchQueryFlow,
        filterTypeFlow,
        statusFilterFlow,
        sortOrderFlow,
        lastStrikeMapFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val list = values[0] as List<Individual>
        val query = values[1] as String
        val filter = values[2] as String
        val statusFilterVal = values[3] as RecordStatusFilter
        val sort = values[4] as SortOrder
        @Suppress("UNCHECKED_CAST")
        val lastMap = values[5] as Map<Long, Long>
        filterAndSortIndividuals(list, query, filter, statusFilterVal, sort, lastMap)
    }.catch { e ->
        Log.e("IndividualViewModel", "Failed filtering individuals stream", e)
        emit(emptyList())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

internal fun IndividualViewModel.buildCurrentStrikeIndividualStream(
    allIndividualsFlow: StateFlow<List<Individual>>,
    selectedStrikeIdFlow: StateFlow<Long?>
): StateFlow<Individual?> =
    combine(allIndividualsFlow, selectedStrikeIdFlow) { list, id ->
        if (id == null) list.firstOrNull() else list.find { it.id == id } ?: list.firstOrNull()
    }.catch { e ->
        Log.e("IndividualViewModel", "Failed resolving current strike individual", e)
        emit(null)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

internal fun IndividualViewModel.buildPersonAStream(
    allIndividualsFlow: StateFlow<List<Individual>>,
    personAIdFlow: StateFlow<Long?>
): StateFlow<Individual?> =
    combine(allIndividualsFlow, personAIdFlow) { list, id ->
        if (id != null) list.find { it.id == id } else list.getOrNull(0)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

internal fun IndividualViewModel.buildPersonBStream(
    allIndividualsFlow: StateFlow<List<Individual>>,
    personBIdFlow: StateFlow<Long?>
): StateFlow<Individual?> =
    combine(allIndividualsFlow, personBIdFlow) { list, id ->
        if (id != null) list.find { it.id == id }
        else if (list.size > 1) list[1]
        else list.getOrNull(0)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

package com.example.foodomer.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.History
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.database.repositories.FoodRepository
import com.example.foodomer.database.repositories.HistoryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

sealed interface TournamentPhase {
    data object InsufficientFoods : TournamentPhase

    data class Setup(
        val bracketSize: Int,
        val contenders: List<Food>
    ) : TournamentPhase

    data class InProgress(
        val roundLabel: String,
        val matchIndex: Int,
        val totalMatchesInRound: Int,
        val leftFood: Food,
        val rightFood: Food,
        val selectedWinnerId: Int? = null,
        val isAdvancing: Boolean = false
    ) : TournamentPhase

    data class Champion(
        val champion: Food,
        val isSavedToHistory: Boolean = false,
        val isSavingHistory: Boolean = false
    ) : TournamentPhase
}

data class TournamentUiState(
    val allFoods: List<Food> = emptyList(),
    val categoryNamesById: Map<Int, String> = emptyMap(),
    val availableBracketSizes: List<Int> = emptyList(),
    val selectedBracketSize: Int = 4,
    val phase: TournamentPhase = TournamentPhase.InsufficientFoods,
    val isLoading: Boolean = true
)

sealed interface TournamentEvent {
    data class Message(val text: String) : TournamentEvent
}

private data class TournamentSessionState(
    val requestedBracketSize: Int = 4,
    val drawSeedFoods: List<Food> = emptyList(),
    val roundMatches: List<Pair<Food, Food>> = emptyList(),
    val matchIndex: Int = 0,
    val roundWinners: List<Food> = emptyList(),
    val selectedWinnerId: Int? = null,
    val isAdvancing: Boolean = false,
    val champion: Food? = null,
    val isSavedToHistory: Boolean = false,
    val isSavingHistory: Boolean = false
)

class TournamentViewModel(
    foodRepository: FoodRepository,
    categoryRepository: CategoryRepository,
    private val historyRepository: HistoryRepository,
    private val random: Random = Random.Default,
    private val stepAdvanceDelayMs: Long = 260L
) : ViewModel() {

    private val sessionState = MutableStateFlow(TournamentSessionState())
    private val _events = Channel<TournamentEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var advanceJob: Job? = null
    private var saveJob: Job? = null

    val uiState: StateFlow<TournamentUiState> = combine(
        foodRepository.getAll(),
        categoryRepository.getAll(),
        sessionState
    ) { foods, categories, session ->
        val categoryNames = categories.associate { it.id to it.name }
        val availableSizes = SUPPORTED_BRACKET_SIZES.filter { foods.size >= it }
        val resolvedSize = resolveBracketSize(session.requestedBracketSize, availableSizes)

        val phase = when {
            foods.size < 2 -> TournamentPhase.InsufficientFoods
            session.champion != null -> {
                val latestChampion = foods.find { it.id == session.champion.id } ?: session.champion
                TournamentPhase.Champion(
                    champion = latestChampion,
                    isSavedToHistory = session.isSavedToHistory,
                    isSavingHistory = session.isSavingHistory
                )
            }
            session.roundMatches.isNotEmpty() -> {
                val pair = session.roundMatches.getOrNull(session.matchIndex)
                if (pair != null) {
                    TournamentPhase.InProgress(
                        roundLabel = roundLabelForMatchCount(session.roundMatches.size),
                        matchIndex = session.matchIndex,
                        totalMatchesInRound = session.roundMatches.size,
                        leftFood = pair.first,
                        rightFood = pair.second,
                        selectedWinnerId = session.selectedWinnerId,
                        isAdvancing = session.isAdvancing
                    )
                } else {
                    buildSetupPhase(foods, resolvedSize, session.drawSeedFoods)
                }
            }
            else -> buildSetupPhase(foods, resolvedSize, session.drawSeedFoods)
        }

        TournamentUiState(
            allFoods = foods,
            categoryNamesById = categoryNames,
            availableBracketSizes = availableSizes,
            selectedBracketSize = resolvedSize,
            phase = phase,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TournamentUiState(isLoading = true)
    )

    fun selectBracketSize(size: Int) {
        val current = uiState.value
        if (size !in SUPPORTED_BRACKET_SIZES || current.allFoods.size < size) {
            emitMessage("Need at least $size dishes for a $size-dish bracket.")
            return
        }
        advanceJob?.cancel()
        saveJob?.cancel()
        val drawn = drawContenders(current.allFoods, size)
        sessionState.update {
            TournamentSessionState(
                requestedBracketSize = size,
                drawSeedFoods = drawn
            )
        }
    }

    fun reshuffleContenders() {
        val current = uiState.value
        if (current.allFoods.size < 2) return
        advanceJob?.cancel()
        saveJob?.cancel()
        val size = current.selectedBracketSize
        val drawn = drawContenders(current.allFoods, size)
        sessionState.update {
            it.copy(
                drawSeedFoods = drawn,
                roundMatches = emptyList(),
                matchIndex = 0,
                roundWinners = emptyList(),
                selectedWinnerId = null,
                isAdvancing = false,
                champion = null,
                isSavedToHistory = false,
                isSavingHistory = false
            )
        }
    }

    fun startTournament() {
        val current = uiState.value
        if (current.allFoods.size < 2) {
            emitMessage("Add at least 2 dishes to start a tournament.")
            return
        }
        advanceJob?.cancel()
        saveJob?.cancel()
        val setup = current.phase as? TournamentPhase.Setup
        val contenders = setup?.contenders?.takeIf { it.size >= 2 }
            ?: drawContenders(current.allFoods, current.selectedBracketSize)
        val pairs = pairContenders(contenders)
        if (pairs.isEmpty()) return

        sessionState.update {
            it.copy(
                drawSeedFoods = contenders,
                roundMatches = pairs,
                matchIndex = 0,
                roundWinners = emptyList(),
                selectedWinnerId = null,
                isAdvancing = false,
                champion = null,
                isSavedToHistory = false,
                isSavingHistory = false
            )
        }
    }

    fun pickWinner(winner: Food) {
        val currentSession = sessionState.value
        if (currentSession.isAdvancing || currentSession.roundMatches.isEmpty()) return
        val activeMatch = currentSession.roundMatches.getOrNull(currentSession.matchIndex) ?: return
        if (winner.id != activeMatch.first.id && winner.id != activeMatch.second.id) return

        advanceJob?.cancel()
        advanceJob = viewModelScope.launch {
            sessionState.update {
                it.copy(selectedWinnerId = winner.id, isAdvancing = true)
            }

            if (stepAdvanceDelayMs > 0L) {
                delay(stepAdvanceDelayMs)
            }

            sessionState.update { state ->
                val updatedWinners = state.roundWinners + winner
                val nextIndex = state.matchIndex + 1

                when {
                    nextIndex < state.roundMatches.size -> {
                        state.copy(
                            matchIndex = nextIndex,
                            roundWinners = updatedWinners,
                            selectedWinnerId = null,
                            isAdvancing = false
                        )
                    }
                    updatedWinners.size == 1 -> {
                        state.copy(
                            roundMatches = emptyList(),
                            matchIndex = 0,
                            roundWinners = emptyList(),
                            selectedWinnerId = null,
                            isAdvancing = false,
                            champion = updatedWinners.first(),
                            isSavedToHistory = false,
                            isSavingHistory = false
                        )
                    }
                    else -> {
                        val nextPairs = pairContenders(updatedWinners)
                        state.copy(
                            roundMatches = nextPairs,
                            matchIndex = 0,
                            roundWinners = emptyList(),
                            selectedWinnerId = null,
                            isAdvancing = false
                        )
                    }
                }
            }
        }
    }

    fun saveChampionToHistory() {
        val currentSession = sessionState.value
        val champion = currentSession.champion ?: return
        if (currentSession.isSavedToHistory || currentSession.isSavingHistory) return

        sessionState.update { it.copy(isSavingHistory = true) }
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            try {
                historyRepository.insert(History(foodId = champion.id))
                sessionState.update { state ->
                    if (state.champion?.id == champion.id) {
                        state.copy(isSavedToHistory = true, isSavingHistory = false)
                    } else {
                        state
                    }
                }
                _events.send(TournamentEvent.Message("Saved ${champion.name} to history!"))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                sessionState.update { state ->
                    if (state.champion?.id == champion.id) {
                        state.copy(isSavingHistory = false)
                    } else {
                        state
                    }
                }
                _events.send(TournamentEvent.Message("Could not save champion to history."))
            }
        }
    }

    fun playAgain() {
        advanceJob?.cancel()
        saveJob?.cancel()
        val foods = uiState.value.allFoods
        val size = uiState.value.selectedBracketSize
        val drawn = if (foods.size >= 2) drawContenders(foods, size) else emptyList()
        sessionState.value = TournamentSessionState(
            requestedBracketSize = size,
            drawSeedFoods = drawn
        )
    }

    private fun buildSetupPhase(
        foods: List<Food>,
        bracketSize: Int,
        seedFoods: List<Food>
    ): TournamentPhase.Setup {
        val activeIds = foods.associateBy { it.id }
        val validSeed = seedFoods.mapNotNull { activeIds[it.id] }
        val contenders = if (validSeed.size == bracketSize) {
            validSeed
        } else {
            drawContenders(foods, bracketSize)
        }
        return TournamentPhase.Setup(bracketSize = bracketSize, contenders = contenders)
    }

    private fun drawContenders(foods: List<Food>, bracketSize: Int): List<Food> {
        return foods.shuffled(random).take(bracketSize)
    }

    private fun pairContenders(contenders: List<Food>): List<Pair<Food, Food>> {
        val pairs = mutableListOf<Pair<Food, Food>>()
        var i = 0
        while (i + 1 < contenders.size) {
            pairs.add(contenders[i] to contenders[i + 1])
            i += 2
        }
        return pairs
    }

    private fun resolveBracketSize(requested: Int, availableSizes: List<Int>): Int {
        if (availableSizes.isEmpty()) return 2
        if (requested in availableSizes) return requested
        return availableSizes.lastOrNull { it <= requested } ?: availableSizes.first()
    }

    private fun roundLabelForMatchCount(matchCount: Int): String = when (matchCount) {
        1 -> "Final"
        2 -> "Semifinals"
        4 -> "Quarterfinals"
        else -> "Round of ${matchCount * 2}"
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch {
            _events.send(TournamentEvent.Message(message))
        }
    }

    override fun onCleared() {
        advanceJob?.cancel()
        saveJob?.cancel()
        super.onCleared()
    }

    companion object {
        val SUPPORTED_BRACKET_SIZES = listOf(2, 4, 8)
    }
}

package com.example.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GameViewModel(
    private val engine: Match3Engine = Match3Engine(),
    private val soundEffects: SoundEffects = SoundEffects()
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var effectIdCounter = 1L
    private var hintJob: Job? = null
    private var onLevelWonCallback: ((LevelDefinition, Int, Int) -> Unit)? = null
    private var onConsumeHammerCallback: (suspend () -> Boolean)? = null

    fun bindCallbacks(
        onLevelWon: (level: LevelDefinition, stars: Int, coins: Int) -> Unit,
        onConsumeHammer: suspend () -> Boolean
    ) {
        onLevelWonCallback = onLevelWon
        onConsumeHammerCallback = onConsumeHammer
    }

    fun startLevel(level: LevelDefinition) {
        hintJob?.cancel()
        val initialBoard = engine.generateBoard(level.sweetVariety)
        _uiState.value = GameUiState(
            level = level,
            board = BoardSnapshot(
                size = engine.boardSize,
                cells = initialBoard
            ),
            movesRemaining = level.moves,
            score = 0,
            collectedCounts = emptyMap(),
            combo = 0,
            phase = GamePhase.PLAYING,
            isAnimating = false,
            hammerArmed = false,
            earnedStars = 0,
            earnedCoins = 0,
            floatingCallouts = emptyList(),
            bursts = emptyList(),
            shuffleBanner = false,
            bonusRewardClaimedThisLevel = false
        )
        scheduleIdleHint()
    }

    fun markBonusClaimed() {
        _uiState.update { it.copy(bonusRewardClaimedThisLevel = true) }
    }

    fun togglePause() {
        _uiState.update { state ->
            when (state.phase) {
                GamePhase.PLAYING -> state.copy(phase = GamePhase.PAUSED, hammerArmed = false)
                GamePhase.PAUSED -> state.copy(phase = GamePhase.PLAYING)
                else -> state
            }
        }
    }

    fun toggleHammerMode(availableHammers: Int): Boolean {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.isAnimating) return false
        if (state.hammerArmed) {
            _uiState.update { it.copy(hammerArmed = false) }
            return true
        }
        if (availableHammers <= 0) return false
        _uiState.update { it.copy(hammerArmed = true, board = it.board.copy(selectedPos = null)) }
        return true
    }

    fun onCellTapped(pos: GridPos) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.isAnimating) return

        // If hammer booster is armed, smash that single tile!
        if (state.hammerArmed) {
            viewModelScope.launch {
                val cell = state.board.cells.getOrNull(pos.row)?.getOrNull(pos.col) ?: return@launch
                val consumed = onConsumeHammerCallback?.invoke() ?: false
                if (!consumed) {
                    _uiState.update { it.copy(hammerArmed = false) }
                    return@launch
                }
                _uiState.update { it.copy(hammerArmed = false, isAnimating = true) }
                val expanded = engine.expandSpecialChain(state.board.cells, setOf(pos))
                triggerCascadeFromCleared(
                    baseGrid = state.board.cells,
                    cleared = expanded,
                    spawns = emptyMap(),
                    startingCombo = 1,
                    consumeMove = false,
                    calloutLabel = "SMASH!"
                )
            }
            return
        }

        val currentSelected = state.board.selectedPos
        when {
            currentSelected == null -> {
                _uiState.update { it.copy(board = it.board.copy(selectedPos = pos)) }
            }
            currentSelected == pos -> {
                _uiState.update { it.copy(board = it.board.copy(selectedPos = null)) }
            }
            engine.areAdjacent(currentSelected, pos) -> {
                attemptSwap(currentSelected, pos)
            }
            else -> {
                _uiState.update { it.copy(board = it.board.copy(selectedPos = pos)) }
            }
        }
    }

    fun onSwipe(from: GridPos, to: GridPos) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.isAnimating || state.hammerArmed) return
        if (to.row !in 0 until engine.boardSize || to.col !in 0 until engine.boardSize) return
        if (!engine.areAdjacent(from, to)) return
        attemptSwap(from, to)
    }

    private fun attemptSwap(a: GridPos, b: GridPos) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.isAnimating) return
        hintJob?.cancel()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAnimating = true,
                    board = it.board.copy(selectedPos = null, hintPositions = emptySet())
                )
            }

            val swapped = engine.swap(state.board.cells, a, b)

            // Check special Diya Color Bomb swap first
            val specialClear = engine.resolveSpecialSwap(swapped, a, b)
            if (specialClear != null) {
                triggerCascadeFromCleared(
                    baseGrid = swapped,
                    cleared = specialClear,
                    spawns = emptyMap(),
                    startingCombo = 1,
                    consumeMove = true,
                    calloutLabel = "DIYA BLAST!"
                )
                return@launch
            }

            val resolution = engine.resolveMatches(swapped, preferredAnchors = setOf(a, b))
            if (resolution.clearedPositions.isEmpty()) {
                // Invalid swap — gentle feedback without losing a move
                soundEffects.playInvalidSwap()
                _uiState.update { it.copy(board = it.board.copy(cells = swapped)) }
                delay(140L)
                _uiState.update { it.copy(board = it.board.copy(cells = state.board.cells), isAnimating = false) }
                scheduleIdleHint()
                return@launch
            }

            triggerCascadeFromCleared(
                baseGrid = swapped,
                cleared = resolution.clearedPositions,
                spawns = resolution.specialSpawns,
                startingCombo = 1,
                consumeMove = true,
                calloutLabel = null
            )
        }
    }

    private suspend fun triggerCascadeFromCleared(
        baseGrid: List<List<Cell?>>,
        cleared: Set<GridPos>,
        spawns: Map<GridPos, Pair<SweetType, SpecialType>>,
        startingCombo: Int,
        consumeMove: Boolean,
        calloutLabel: String?
    ) {
        var grid = baseGrid
        var combo = startingCombo
        var currentCleared = cleared
        var currentSpawns = spawns
        var pendingLabel = calloutLabel

        val newMoves = if (consumeMove) {
            (_uiState.value.movesRemaining - 1).coerceAtLeast(0)
        } else {
            _uiState.value.movesRemaining
        }

        _uiState.update { it.copy(movesRemaining = newMoves, board = it.board.copy(cells = grid)) }

        while (currentCleared.isNotEmpty()) {
            soundEffects.playMatch(combo)

            val level = _uiState.value.level
            val collectedDelta = mutableMapOf<SweetType, Int>()
            val bursts = mutableListOf<BurstEffect>()

            for (pos in currentCleared) {
                val cell = grid.getOrNull(pos.row)?.getOrNull(pos.col) ?: continue
                collectedDelta[cell.type] = (collectedDelta[cell.type] ?: 0) + 1
                bursts.add(BurstEffect(effectIdCounter++, pos.row, pos.col, cell.type))
            }

            val gainedPoints = currentCleared.size * 45 * combo + if (currentSpawns.isNotEmpty()) 120 else 0
            val anchor = currentCleared.first()
            val label = pendingLabel ?: when {
                combo >= 4 -> "DHAMAKA x$combo!"
                combo == 3 -> "SUPER x3!"
                combo == 2 -> "SWEET x2!"
                currentCleared.size >= 5 -> "FEAST!"
                else -> "+$gainedPoints"
            }
            pendingLabel = null

            val callout = FloatingCallout(
                id = effectIdCounter++,
                text = label,
                row = anchor.row,
                col = anchor.col,
                isBig = combo >= 2 || currentCleared.size >= 5
            )

            _uiState.update { prev ->
                val mergedCollected = prev.collectedCounts.toMutableMap()
                collectedDelta.forEach { (type, delta) ->
                    mergedCollected[type] = (mergedCollected[type] ?: 0) + delta
                }
                prev.copy(
                    score = prev.score + gainedPoints,
                    collectedCounts = mergedCollected,
                    combo = combo,
                    board = prev.board.copy(matchedPositions = currentCleared),
                    bursts = bursts,
                    floatingCallouts = (prev.floatingCallouts + callout).takeLast(4)
                )
            }

            delay(210L)

            val afterClear = engine.clearAndApplySpawns(grid, currentCleared, currentSpawns)
            val refilled = engine.collapseAndRefill(afterClear, level.sweetVariety)
            grid = refilled

            _uiState.update { prev ->
                prev.copy(
                    board = prev.board.copy(cells = grid, matchedPositions = emptySet()),
                    bursts = emptyList()
                )
            }

            delay(170L)

            val nextResolution = engine.resolveMatches(grid)
            currentCleared = nextResolution.clearedPositions
            currentSpawns = nextResolution.specialSpawns
            combo++
        }

        // Trim floating callouts shortly after cascade settles
        val afterCascade = _uiState.value
        val metGoals = engine.areGoalsMet(afterCascade.level, afterCascade.score, afterCascade.collectedCounts)

        if (metGoals) {
            soundEffects.playWin()
            val bonusForMoves = afterCascade.movesRemaining * 90
            val finalScore = afterCascade.score + bonusForMoves
            val stars = engine.computeStars(afterCascade.level, finalScore)
            val coins = afterCascade.level.coinReward + (stars - 1) * 20
            _uiState.update {
                it.copy(
                    score = finalScore,
                    earnedStars = stars,
                    earnedCoins = coins,
                    phase = GamePhase.WON,
                    isAnimating = false,
                    combo = 0,
                    floatingCallouts = emptyList()
                )
            }
            onLevelWonCallback?.invoke(afterCascade.level, stars, coins)
            return
        }

        if (afterCascade.movesRemaining <= 0) {
            _uiState.update {
                it.copy(
                    phase = GamePhase.OUT_OF_MOVES,
                    isAnimating = false,
                    combo = 0,
                    floatingCallouts = emptyList()
                )
            }
            return
        }

        // Guarantee at least one playable move — auto-shuffle if deadlocked
        if (engine.findBestHint(grid) == null) {
            _uiState.update { it.copy(shuffleBanner = true) }
            delay(450L)
            val shuffled = engine.shufflePreservingSpecials(grid, afterCascade.level.sweetVariety)
            _uiState.update {
                it.copy(
                    board = it.board.copy(cells = shuffled),
                    shuffleBanner = false,
                    isAnimating = false,
                    combo = 0,
                    floatingCallouts = emptyList()
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    isAnimating = false,
                    combo = 0,
                    floatingCallouts = emptyList()
                )
            }
        }
        scheduleIdleHint()
    }

    private fun scheduleIdleHint() {
        hintJob?.cancel()
        hintJob = viewModelScope.launch {
            delay(4_500L)
            val state = _uiState.value
            if (state.phase != GamePhase.PLAYING || state.isAnimating) return@launch
            val hint = engine.findBestHint(state.board.cells) ?: return@launch
            _uiState.update {
                it.copy(board = it.board.copy(hintPositions = setOf(hint.first, hint.second)))
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        hintJob?.cancel()
    }
}

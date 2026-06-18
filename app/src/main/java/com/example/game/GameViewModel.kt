package com.example.game

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.data.MatchRecord
import com.example.data.PlayerProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ScreenState {
    LOBBY,
    PLANE_PATH,
    PLAYING,
    RESULTS,
    SHOP,
    STATS_VIEW
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameRepository(application)

    // Flow from Room persistence DB
    val playerProfile: StateFlow<PlayerProfile?> = repository.playerProfile
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val matchRecords: StateFlow<List<MatchRecord>> = repository.matchRecords
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Current menu view route
    val screenState = MutableStateFlow(ScreenState.LOBBY)

    // Match End notification overlay state
    val isMatchFinished = MutableStateFlow(false)

    // Real-time engine reference
    val engine = GameEngine()
    
    // Triggered State holding raw triggers for Compose Canvas refresh
    val gameTickTrigger = MutableStateFlow(0)

    // Ticker job for active combat simulation
    private var gameLoopJob: Job? = null
    
    // Result details for display in RESULTS view
    var finalPlacement = 100
    var finalKills = 0
    var finalDamage = 0
    var bpGained = 0
    var xpEarned = 0
    var rpChangeVal = 0
    var levelEarned = 1

    init {
        viewModelScope.launch {
            repository.initializeDefaultIfNeeded()
        }
    }

    fun startMatch() {
        engine.resetGame()
        isMatchFinished.value = false
        screenState.value = ScreenState.PLANE_PATH
        startGameTickerLoop()
    }

    fun ejectParachuting() {
        if (!engine.hasEjected) {
            engine.initiateEject()
            screenState.value = ScreenState.PLAYING
        }
    }

    private fun startGameTickerLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            val updateIntervalMs = 50L
            val dt = updateIntervalMs / 1000f

            while (screenState.value == ScreenState.PLAYING || screenState.value == ScreenState.PLANE_PATH) {
                engine.update(dt)

                // Check end game: either player is dead, or all enemies are eliminated!
                val playerObj = engine.players[0]
                val aliveCount = engine.getAlivePlayersCount()

                if (playerObj?.isDead == true) {
                    // Match Over - Defeat / Elimination
                    val ranking = aliveCount + 1 // standing position
                    viewModelScope.launch {
                        processMatchFinish(ranking, playerObj.kills, playerObj.damageDealt)
                    }
                    break
                } else if (aliveCount == 1 && playerObj?.isDead == false) {
                    // Winner Winner Chicken Dinner!
                    viewModelScope.launch {
                        processMatchFinish(1, playerObj.kills, playerObj.damageDealt)
                    }
                    break
                }

                // Increment trigger to force state read
                gameTickTrigger.value = gameTickTrigger.value + 1
                delay(updateIntervalMs)
            }
        }
    }

    private suspend fun processMatchFinish(placement: Int, kills: Int, damage: Int) {
        finalPlacement = placement
        finalKills = kills
        finalDamage = damage

        // Save outcomes down to local database
        val rewards = repository.saveCompletedMatch(placement, kills, damage)
        bpGained = rewards.bpGained
        xpEarned = rewards.xpGained
        rpChangeVal = rewards.rpChange
        levelEarned = rewards.newLevel

        // Cancel combat ticker
        gameLoopJob?.cancel()
        
        // Signal match completion for active game notifications
        isMatchFinished.value = true
    }

    fun proceedToResults() {
        screenState.value = ScreenState.RESULTS
    }

    fun exitMatchToLobby() {
        gameLoopJob?.cancel()
        screenState.value = ScreenState.LOBBY
    }

    // Input handlers from game controller
    fun handleMoveJoystick(dx: Float, dy: Float) {
        engine.playerInputDx = dx
        engine.playerInputDy = dy
    }

    fun handleAimFacing(angle: Float) {
        engine.playerAimAngle = angle
    }

    fun triggerFireWeapon() {
        engine.firePlayerActiveWeapon()
        gameTickTrigger.value = gameTickTrigger.value + 1
    }

    fun triggerReload() {
        engine.reloadPlayerWeapon()
        gameTickTrigger.value = gameTickTrigger.value + 1
    }

    fun triggerLoot() {
        engine.tryPickLoot()
        gameTickTrigger.value = gameTickTrigger.value + 1
    }

    fun triggerMedicalUnit(type: LootType) {
        engine.useMedicCounter(type)
        gameTickTrigger.value = gameTickTrigger.value + 1
    }

    // Shop Purchasing and Equipments
    fun purchaseItem(itemName: String, bpCost: Int) {
        viewModelScope.launch {
            val success = repository.purchaseCosmetic(itemName, bpCost)
            if (success) {
                // Instantly equip newly acquired item
                val isWeapon = itemName.contains("AWM") || itemName.contains("Crimson") || itemName.contains("Gold")
                repository.equipItem(itemName, isWeapon)
            }
        }
    }

    fun equipItem(itemName: String, isWeapon: Boolean) {
        viewModelScope.launch {
            repository.equipItem(itemName, isWeapon)
        }
    }

    fun resetGameHistory() {
        viewModelScope.launch {
            repository.resetGameData()
        }
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
    }
}

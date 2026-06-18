package com.example.data

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class GameRepository(private val context: Context) {

    private val database: GameDatabase by lazy {
        Room.databaseBuilder(
            context.applicationContext,
            GameDatabase::class.java,
            "fire_game_db"
        )
        .fallbackToDestructiveMigration()
        .build()
    }

    private val gameDao = database.gameDao()

    val playerProfile: Flow<PlayerProfile?> = gameDao.getPlayerProfile().flowOn(Dispatchers.IO)
    val matchRecords: Flow<List<MatchRecord>> = gameDao.getMatchRecords().flowOn(Dispatchers.IO)

    // Ensure we have a default profile at first run
    suspend fun initializeDefaultIfNeeded() = withContext(Dispatchers.IO) {
        val existing = gameDao.getPlayerProfileSync()
        if (existing == null) {
            gameDao.savePlayerProfile(PlayerProfile())
        }
    }

    // Process a completed match and calculate BP/XP/Rank updates
    suspend fun saveCompletedMatch(placement: Int, kills: Int, damage: Int): GameRewards = withContext(Dispatchers.IO) {
        // Fetch profile
        var profile = gameDao.getPlayerProfileSync() ?: PlayerProfile()

        // Calculate rewards
        val bpFromPlacement = when {
            placement == 1 -> 150
            placement <= 10 -> 80
            placement <= 50 -> 40
            else -> 15
        }
        val bpFromKills = kills * 15
        val totalBpGained = bpFromPlacement + bpFromKills

        val xpFromPlacement = when {
            placement == 1 -> 100
            placement <= 10 -> 60
            placement <= 50 -> 30
            else -> 10
        }
        val xpFromKills = kills * 10
        val totalXpGained = xpFromPlacement + xpFromKills

        val rankPointsFromPlacement = when {
            placement == 1 -> 50
            placement <= 10 -> 30
            placement <= 30 -> 15
            placement <= 70 -> 5
            else -> -15
        }
        val rankPointsFromKills = kills * 4
        var rpChange = rankPointsFromPlacement + rankPointsFromKills
        if (profile.rankPoints + rpChange < 1000) {
            // Cap at 1000 points minimum
            rpChange = 1000 - profile.rankPoints
        }

        // Apply profile updates
        profile.bp += totalBpGained
        profile.xp += totalXpGained
        profile.rankPoints += rpChange
        profile.matchesPlayed += 1
        if (placement == 1) profile.wins += 1
        if (placement <= 10) profile.top10Finishes += 1
        profile.kills += kills
        profile.damageDealt += damage

        // Check for Level Up (Needs Level * 200 XP per level)
        val xpRequired = profile.level * 200
        if (profile.xp >= xpRequired) {
            profile.xp -= xpRequired
            profile.level += 1
        }

        // Save profile
        gameDao.savePlayerProfile(profile)

        // Save match record in history
        val record = MatchRecord(
            placement = placement,
            kills = kills,
            damage = damage,
            bpGained = totalBpGained,
            rankPointsChange = rpChange
        )
        gameDao.insertMatchRecord(record)

        return@withContext GameRewards(
            bpGained = totalBpGained,
            xpGained = totalXpGained,
            rpChange = rpChange,
            newLevel = profile.level
        )
    }

    // Purchase weapon skin or apparel from the Fire Shop
    suspend fun purchaseCosmetic(itemName: String, bpCost: Int): Boolean = withContext(Dispatchers.IO) {
        val profile = gameDao.getPlayerProfileSync() ?: return@withContext false
        if (profile.bp >= bpCost) {
            // Parse unlocked
            val unlockedList = profile.unlockedSkinsJson
                .removePrefix("[")
                .removeSuffix("]")
                .split(",")
                .map { it.trim().trim('"') }
                .toMutableList()

            if (!unlockedList.contains(itemName)) {
                unlockedList.add(itemName)
                profile.bp -= bpCost
                // reconstruct json manual list to avoid serialization plugin dependency struggles
                profile.unlockedSkinsJson = unlockedList.joinToString(prefix = "[", postfix = "]") { "\"$it\"" }
                gameDao.savePlayerProfile(profile)
                return@withContext true
            }
        }
        return@withContext false
    }

    // Equip owned weapon skin or suit
    suspend fun equipItem(itemName: String, isWeapon: Boolean) = withContext(Dispatchers.IO) {
        val profile = gameDao.getPlayerProfileSync() ?: return@withContext
        if (isWeapon) {
            profile.equippedWeaponSkin = itemName
        } else {
            profile.equippedSuit = itemName
        }
        gameDao.savePlayerProfile(profile)
    }

    // Reset profile and history
    suspend fun resetGameData() = withContext(Dispatchers.IO) {
        gameDao.clearMatchHistory()
        gameDao.savePlayerProfile(PlayerProfile())
    }
}

data class GameRewards(
    val bpGained: Int,
    val xpGained: Int,
    val rpChange: Int,
    val newLevel: Int
)

package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// 1. Entities
@Entity(tableName = "player_profile")
data class PlayerProfile(
    @PrimaryKey val id: Int = 1,
    var username: String = "SardarPlayer",
    var level: Int = 1,
    var xp: Int = 0,
    var bp: Int = 500, // Starting Battle Points
    var rankPoints: Int = 1200, // Bronze V starts at 1200
    var matchesPlayed: Int = 0,
    var wins: Int = 0,
    var kills: Int = 0,
    var damageDealt: Int = 0,
    var top10Finishes: Int = 0,
    var equippedWeaponSkin: String = "Default Black",
    var equippedSuit: String = "Standard Uniform",
    var unlockedSkinsJson: String = "[\"Default Black\", \"Standard Uniform\"]"
) {
    fun getRankName(): String {
        return when {
            rankPoints >= 4200 -> "Conqueror 👑"
            rankPoints >= 3800 -> "Ace ♠️"
            rankPoints >= 3400 -> "Crown 👑"
            rankPoints >= 3000 -> "Diamond 💎"
            rankPoints >= 2600 -> "Platinum 🎖️"
            rankPoints >= 2200 -> "Gold 🥇"
            rankPoints >= 1700 -> "Silver 🥈"
            else -> "Bronze 🥉"
        }
    }
}

@Entity(tableName = "match_records")
data class MatchRecord(
    @PrimaryKey(autoGenerate = true) val matchId: Int = 0,
    val placement: Int,
    val kills: Int,
    val damage: Int,
    val bpGained: Int,
    val rankPointsChange: Int,
    val date: Long = System.currentTimeMillis()
)

// 2. DAO
@Dao
interface GameDao {
    @Query("SELECT * FROM player_profile WHERE id = 1 LIMIT 1")
    fun getPlayerProfile(): Flow<PlayerProfile?>

    @Query("SELECT * FROM player_profile WHERE id = 1 LIMIT 1")
    suspend fun getPlayerProfileSync(): PlayerProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePlayerProfile(profile: PlayerProfile)

    @Query("SELECT * FROM match_records ORDER BY date DESC")
    fun getMatchRecords(): Flow<List<MatchRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchRecord(record: MatchRecord)

    @Query("DELETE FROM match_records")
    suspend fun clearMatchHistory()
}

// 3. Database
@Database(entities = [PlayerProfile::class, MatchRecord::class], version = 1, exportSchema = false)
abstract class GameDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
}

package com.example.game.save

import com.example.game.data.AchievementDefinition
import com.example.game.data.GameCatalog
import com.example.game.data.LocalRunRecord
import com.example.game.data.PlayerProfile
import com.example.game.data.SavedActiveRun

/**
 * Platform service interfaces decoupled from gameplay logic so offline local services
 * can be paired with online cloud-save/leaderboard adapters in future versions.
 */
interface ProfileService {
    fun loadProfile(): PlayerProfile
    fun saveProfile(profile: PlayerProfile): Boolean
    fun loadActiveRun(): SavedActiveRun?
    fun saveActiveRun(run: SavedActiveRun): Boolean
    fun clearActiveRun()
    fun resetProfile(): PlayerProfile
    fun getSaveHealth(): SaveHealthStatus
}

interface LeaderboardService {
    fun recordRun(profile: PlayerProfile, record: LocalRunRecord): PlayerProfile
    fun topRecords(profile: PlayerProfile, limit: Int = 20): List<LocalRunRecord>
}

interface AchievementService {
    fun getProgress(profile: PlayerProfile, def: AchievementDefinition): Int
    fun isUnlocked(profile: PlayerProfile, def: AchievementDefinition): Boolean
    fun isClaimed(profile: PlayerProfile, def: AchievementDefinition): Boolean
    fun claimableCount(profile: PlayerProfile): Int
}

data class SaveHealthStatus(
    val saveVersion: Int,
    val primaryExists: Boolean,
    val backupExists: Boolean,
    val activeRunSaved: Boolean,
    val recoveredFromBackup: Boolean,
    val lastSavedEpochMs: Long
)

class LocalLeaderboardService : LeaderboardService {
    override fun recordRun(profile: PlayerProfile, record: LocalRunRecord): PlayerProfile {
        val merged = (profile.bestRecords + record)
            .sortedWith(
                compareByDescending<LocalRunRecord> { it.victory }
                    .thenByDescending { it.kills }
                    .thenByDescending { it.durationSec }
            )
            .take(30)
        return profile.copy(bestRecords = merged)
    }

    override fun topRecords(profile: PlayerProfile, limit: Int): List<LocalRunRecord> =
        profile.bestRecords.take(limit)
}

class LocalAchievementService : AchievementService {
    override fun getProgress(profile: PlayerProfile, def: AchievementDefinition): Int =
        when (def.metricKey) {
            "kills" -> profile.totalKills
            "victories" -> profile.totalVictories
            "bosses" -> profile.totalBossesDefeated
            "evolutions" -> profile.discoveredEvolutions.size
            "maxLevel" -> profile.highestLevelReached
            "longestSec" -> profile.longestSurvivalSec
            "characters" -> profile.unlockedCharacters.size
            "worlds" -> profile.unlockedWorlds.size
            else -> 0
        }

    override fun isUnlocked(profile: PlayerProfile, def: AchievementDefinition): Boolean =
        getProgress(profile, def) >= def.targetValue

    override fun isClaimed(profile: PlayerProfile, def: AchievementDefinition): Boolean =
        profile.claimedAchievements.contains(def.id)

    override fun claimableCount(profile: PlayerProfile): Int =
        GameCatalog.achievements.count { isUnlocked(profile, it) && !isClaimed(profile, it) }
}

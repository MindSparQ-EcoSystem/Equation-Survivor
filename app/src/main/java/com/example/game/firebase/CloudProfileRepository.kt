package com.example.game.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.game.data.PlayerProfile
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Hero",
    val email: String = "",
    val photoUrl: String = "",
    val totalCoins: Int = 250,
    val equippedArmorId: String = "CLOTH_DAURA",
    val ownedArmorIds: List<String> = listOf("CLOTH_DAURA"),
    val unlockedCharacterIds: List<String> = listOf("RANGER", "PYROMANCER"),
    val unlockedWorldIds: List<String> = listOf("FORGOTTEN_FOREST"),
    val permanentUpgradeLevels: Map<String, Int> = emptyMap(),
    val totalKills: Int = 0,
    val totalVictories: Int = 0,
    val voiceLanguage: String = "BILINGUAL",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

/**
 * Syncs the player's coins, armors, permanent upgrades, unlocked worlds/heroes, and preferred
 * voice language with Firestore `/users/{uid}` using the provisioned named database.
 */
class CloudProfileRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db: FirebaseFirestore by lazy {
        val dbId = appContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }

    private fun userDocRef(uid: String) = db.collection("users").document(uid)

    suspend fun loadOrCreateProfile(
        user: FirebaseUser,
        localProfile: PlayerProfile
    ): Result<PlayerProfile> {
        val path = "users/${user.uid}"
        return try {
            val snap = userDocRef(user.uid).get().await()
            if (!snap.exists()) {
                val createMap = buildCreateProfileMap(user, localProfile)
                userDocRef(user.uid).set(createMap).await()
                Result.success(localProfile.copy(playerId = user.uid))
            } else {
                val cloud = snap.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (cloud == null) {
                    Result.success(localProfile.copy(playerId = user.uid))
                } else {
                    val merged = mergeCloudWithLocal(cloud, localProfile, user.uid)
                    Result.success(merged)
                }
            }
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.GET, path))
        }
    }

    suspend fun syncProfileToCloud(
        user: FirebaseUser,
        profile: PlayerProfile
    ): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val ref = userDocRef(user.uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(buildCreateProfileMap(user, profile)).await()
            } else {
                val updates = mapOf(
                    "displayName" to safeDisplayName(user),
                    "email" to (user.email ?: "").take(120),
                    "photoUrl" to (user.photoUrl?.toString() ?: "").take(300),
                    "totalCoins" to profile.totalCoins.coerceIn(0, 100_000_000),
                    "equippedArmorId" to profile.equippedArmor.take(40).ifBlank { "CLOTH_DAURA" },
                    "ownedArmorIds" to profile.ownedArmors.distinct().take(20),
                    "unlockedCharacterIds" to profile.unlockedCharacters.distinct().take(20),
                    "unlockedWorldIds" to profile.unlockedWorlds.distinct().take(20),
                    "permanentUpgradeLevels" to profile.permanentUpgrades.entries.take(30).associate { it.key to it.value },
                    "totalKills" to profile.totalKills.coerceAtLeast(0),
                    "totalVictories" to profile.totalVictories.coerceAtLeast(0),
                    "voiceLanguage" to sanitizeVoiceLanguage(profile.settings.voiceLanguage),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    private fun buildCreateProfileMap(user: FirebaseUser, profile: PlayerProfile): Map<String, Any> = mapOf(
        "userId" to user.uid,
        "displayName" to safeDisplayName(user),
        "email" to (user.email ?: "").take(120),
        "photoUrl" to (user.photoUrl?.toString() ?: "").take(300),
        "totalCoins" to profile.totalCoins.coerceIn(0, 100_000_000),
        "equippedArmorId" to profile.equippedArmor.take(40).ifBlank { "CLOTH_DAURA" },
        "ownedArmorIds" to profile.ownedArmors.distinct().take(20),
        "unlockedCharacterIds" to profile.unlockedCharacters.distinct().take(20),
        "unlockedWorldIds" to profile.unlockedWorlds.distinct().take(20),
        "permanentUpgradeLevels" to profile.permanentUpgrades.entries.take(30).associate { it.key to it.value },
        "totalKills" to profile.totalKills.coerceAtLeast(0),
        "totalVictories" to profile.totalVictories.coerceAtLeast(0),
        "voiceLanguage" to sanitizeVoiceLanguage(profile.settings.voiceLanguage),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun mergeCloudWithLocal(cloud: CloudUserProfile, local: PlayerProfile, uid: String): PlayerProfile {
        val mergedArmors = (local.ownedArmors + cloud.ownedArmorIds).distinct()
        val mergedChars = (local.unlockedCharacters + cloud.unlockedCharacterIds).distinct()
        val mergedWorlds = (local.unlockedWorlds + cloud.unlockedWorldIds).distinct()
        val mergedUpgrades = local.permanentUpgrades.toMutableMap()
        for ((k, v) in cloud.permanentUpgradeLevels) {
            mergedUpgrades[k] = maxOf(mergedUpgrades[k] ?: 0, v)
        }
        val useCloudCoins = if (cloud.totalKills > 0 || cloud.totalVictories > 0 || cloud.ownedArmorIds.size > 1) {
            maxOf(cloud.totalCoins, local.totalCoins)
        } else {
            maxOf(cloud.totalCoins, local.totalCoins)
        }
        val chosenArmor = if (cloud.equippedArmorId in mergedArmors) cloud.equippedArmorId else local.equippedArmor
        return local.copy(
            playerId = uid,
            totalCoins = useCloudCoins,
            equippedArmor = chosenArmor,
            ownedArmors = mergedArmors,
            unlockedCharacters = mergedChars,
            unlockedWorlds = mergedWorlds,
            permanentUpgrades = mergedUpgrades,
            totalKills = maxOf(local.totalKills, cloud.totalKills),
            totalVictories = maxOf(local.totalVictories, cloud.totalVictories),
            settings = local.settings.copy(
                voiceLanguage = sanitizeVoiceLanguage(cloud.voiceLanguage)
            )
        )
    }

    private fun safeDisplayName(user: FirebaseUser): String =
        (user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Nepali Warrior").take(80)

    private fun sanitizeVoiceLanguage(lang: String): String =
        if (lang in setOf("BILINGUAL", "NEPALI", "ENGLISH", "HINDI")) lang else "BILINGUAL"
}

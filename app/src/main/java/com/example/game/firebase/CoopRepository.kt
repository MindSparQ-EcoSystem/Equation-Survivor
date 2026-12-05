package com.example.game.firebase

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

/**
 * Real-time 2-Player Co-op Expedition & Voice Messaging repository backed by Firestore.
 * Always targets the provisioned named Firestore database and obeys zero-trust room rules.
 */
class CoopRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db: FirebaseFirestore by lazy {
        val dbId = appContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }

    private fun roomRef(roomId: String) = db.collection("coop_rooms").document(roomId)

    private fun voiceCollection(roomId: String) = roomRef(roomId).collection("voice_messages")

    suspend fun createRoom(
        user: FirebaseUser,
        worldId: String,
        armorId: String,
        maxHp: Float
    ): Result<String> {
        val roomCode = generateRoomCode()
        val path = "coop_rooms/$roomCode"
        return try {
            val seed = Random.nextInt(1000, 999_999)
            val data = mapOf(
                "hostUid" to user.uid,
                "hostName" to safeName(user),
                "memberUids" to listOf(user.uid),
                "status" to "WAITING",
                "worldId" to worldId.take(40),
                "stageNumber" to 1,
                "stageSeed" to seed,
                "bossName" to stageBigKillerName(1),
                "bossHp" to stageBigKillerMaxHp(1).toDouble(),
                "bossMaxHp" to stageBigKillerMaxHp(1).toDouble(),
                "bossDefeated" to false,
                "hostKills" to 0,
                "guestKills" to 0,
                "hostCoins" to 0,
                "guestCoins" to 0,
                "hostX" to 0.0,
                "hostY" to 0.0,
                "hostHp" to maxHp.toDouble().coerceAtLeast(1.0),
                "hostMaxHp" to maxHp.toDouble().coerceAtLeast(1.0),
                "hostFacingRight" to true,
                "hostArmorId" to armorId.take(40),
                "guestX" to 64.0,
                "guestY" to 0.0,
                "guestHp" to 140.0,
                "guestMaxHp" to 140.0,
                "guestFacingRight" to true,
                "guestArmorId" to "CLOTH_DAURA",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef(roomCode).set(data).await()
            Result.success(roomCode)
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.CREATE, path))
        }
    }

    suspend fun joinRoom(
        user: FirebaseUser,
        rawCode: String,
        armorId: String,
        maxHp: Float
    ): Result<CoopRoom> {
        val roomCode = rawCode.trim().uppercase()
        if (!Regex("^[A-Z0-9]{6}$").matches(roomCode)) {
            return Result.failure(IllegalArgumentException("6-character Room Code हाल्नुहोस् (जस्तै: HIM482)।"))
        }
        val path = "coop_rooms/$roomCode"
        return try {
            val snap = roomRef(roomCode).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Room '$roomCode' भेटिएन। Code फेरि जाँच्नुहोस्।"))
            }
            val room = snap.toObject(CoopRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Invalid room data."))

            if (user.uid in room.memberUids) {
                return Result.success(room)
            }
            if (room.status != "WAITING" || room.memberUids.size >= 2) {
                return Result.failure(IllegalStateException("यो Room पहिले नै भरिइसक्यो वा खेल सुरु भइसक्यो।"))
            }

            val updates = mapOf(
                "guestUid" to user.uid,
                "guestName" to safeName(user),
                "memberUids" to listOf(room.hostUid, user.uid),
                "guestArmorId" to armorId.take(40),
                "guestHp" to maxHp.toDouble().coerceAtLeast(1.0),
                "guestMaxHp" to maxHp.toDouble().coerceAtLeast(1.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef(roomCode).update(updates).await()
            Result.success(
                room.copy(
                    guestUid = user.uid,
                    guestName = safeName(user),
                    memberUids = listOf(room.hostUid, user.uid),
                    guestArmorId = armorId
                )
            )
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.UPDATE, path))
        }
    }

    fun observeRoom(roomId: String): Flow<CoopRoom?> = callbackFlow {
        val path = "coop_rooms/$roomId"
        val reg = roomRef(roomId).addSnapshotListener { snap, err ->
            if (err != null) {
                handleFirestoreError(err, OperationType.GET, path)
                return@addSnapshotListener
            }
            val room = snap?.toObject(CoopRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            trySend(room)
        }
        awaitClose { reg.remove() }
    }

    suspend fun startMatch(roomId: String, stageNumber: Int, stageSeed: Int): Result<Unit> {
        val path = "coop_rooms/$roomId"
        val bossMax = stageBigKillerMaxHp(stageNumber).toDouble()
        return try {
            roomRef(roomId).update(
                mapOf(
                    "status" to "PLAYING",
                    "stageNumber" to stageNumber.coerceIn(1, 99),
                    "stageSeed" to stageSeed,
                    "bossName" to stageBigKillerName(stageNumber),
                    "bossHp" to bossMax,
                    "bossMaxHp" to bossMax,
                    "bossDefeated" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.UPDATE, path))
        }
    }

    suspend fun pushHostTelemetry(
        roomId: String,
        x: Float,
        y: Float,
        hp: Float,
        maxHp: Float,
        kills: Int,
        coins: Int,
        facingRight: Boolean,
        armorId: String,
        bossHp: Float?,
        bossDefeated: Boolean?,
        stageNumber: Int? = null,
        stageSeed: Int? = null,
        bossName: String? = null,
        bossMaxHp: Float? = null,
        status: String? = null
    ): Result<Unit> {
        val path = "coop_rooms/$roomId"
        return try {
            val map = mutableMapOf<String, Any>(
                "hostX" to x.toDouble(),
                "hostY" to y.toDouble(),
                "hostHp" to hp.toDouble().coerceAtLeast(0.0),
                "hostMaxHp" to maxHp.toDouble().coerceAtLeast(1.0),
                "hostKills" to kills.coerceAtLeast(0),
                "hostCoins" to coins.coerceAtLeast(0),
                "hostFacingRight" to facingRight,
                "hostArmorId" to armorId.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (bossHp != null) map["bossHp"] = bossHp.toDouble().coerceAtLeast(0.0)
            if (bossDefeated != null) map["bossDefeated"] = bossDefeated
            if (stageNumber != null) map["stageNumber"] = stageNumber.coerceIn(1, 99)
            if (stageSeed != null) map["stageSeed"] = stageSeed
            if (bossName != null) map["bossName"] = bossName.take(80)
            if (bossMaxHp != null) map["bossMaxHp"] = bossMaxHp.toDouble().coerceAtLeast(1.0)
            if (status != null) map["status"] = status
            roomRef(roomId).update(map).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.UPDATE, path))
        }
    }

    suspend fun pushGuestTelemetry(
        roomId: String,
        x: Float,
        y: Float,
        hp: Float,
        maxHp: Float,
        kills: Int,
        coins: Int,
        facingRight: Boolean,
        armorId: String,
        bossHp: Float?,
        bossDefeated: Boolean?,
        status: String? = null
    ): Result<Unit> {
        val path = "coop_rooms/$roomId"
        return try {
            val map = mutableMapOf<String, Any>(
                "guestX" to x.toDouble(),
                "guestY" to y.toDouble(),
                "guestHp" to hp.toDouble().coerceAtLeast(0.0),
                "guestMaxHp" to maxHp.toDouble().coerceAtLeast(1.0),
                "guestKills" to kills.coerceAtLeast(0),
                "guestCoins" to coins.coerceAtLeast(0),
                "guestFacingRight" to facingRight,
                "guestArmorId" to armorId.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (bossHp != null) map["bossHp"] = bossHp.toDouble().coerceAtLeast(0.0)
            if (bossDefeated != null) map["bossDefeated"] = bossDefeated
            if (status != null) map["status"] = status
            roomRef(roomId).update(map).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.UPDATE, path))
        }
    }

    suspend fun closeRoom(roomId: String, isHost: Boolean): Result<Unit> {
        val path = "coop_rooms/$roomId"
        return try {
            if (isHost) {
                roomRef(roomId).delete().await()
            } else {
                roomRef(roomId).update(
                    mapOf(
                        "status" to "FINISHED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.DELETE, path))
        }
    }

    suspend fun sendVoiceMessage(
        roomId: String,
        user: FirebaseUser,
        memberUids: List<String>,
        kind: String,
        text: String,
        audioBase64: String,
        sampleRate: Int = 8000
    ): Result<Unit> {
        val path = "coop_rooms/$roomId/voice_messages"
        return try {
            val safeMembers = if (user.uid in memberUids) memberUids.take(2) else listOf(user.uid)
            val data = mapOf(
                "senderUid" to user.uid,
                "senderName" to safeName(user),
                "memberUids" to safeMembers,
                "kind" to if (kind == "AUDIO") "AUDIO" else "QUICK_CALL",
                "text" to text.take(140),
                "audioBase64" to audioBase64.take(140_000),
                "sampleRate" to sampleRate.coerceIn(4000, 24000),
                "createdAt" to FieldValue.serverTimestamp()
            )
            voiceCollection(roomId).add(data).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.CREATE, path))
        }
    }

    fun observeVoiceMessages(roomId: String, myUid: String): Flow<List<CoopVoiceMessage>> = callbackFlow {
        val path = "coop_rooms/$roomId/voice_messages"
        val reg = voiceCollection(roomId)
            .whereArrayContains("memberUids", myUid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, path)
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CoopVoiceMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    ?.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    private fun safeName(user: FirebaseUser): String =
        (user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Warrior").take(60)

    private fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(alphabet[Random.nextInt(alphabet.length)]) }
        }
    }

    companion object {
        fun stageBigKillerName(stageNumber: Int): String = when (((stageNumber - 1) % 5) + 1) {
            1 -> "Alley Iron Killer"
            2 -> "Jungle Fang Destroyer"
            3 -> "River Rock Leviathan"
            4 -> "Sky Storm Titan"
            else -> "Temple Shadow Overlord"
        }

        fun stageBigKillerMaxHp(stageNumber: Int): Float =
            (720f + (stageNumber - 1) * 440f).coerceAtLeast(720f)
    }
}

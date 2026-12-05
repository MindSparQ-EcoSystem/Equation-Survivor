package com.example.game.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class CoopRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "Host",
    val guestUid: String = "",
    val guestName: String = "",
    val memberUids: List<String> = emptyList(),
    val status: String = "WAITING",
    val worldId: String = "FORGOTTEN_FOREST",
    val stageNumber: Int = 1,
    val stageSeed: Int = 1001,
    val bossName: String = "Alley Warlord",
    val bossHp: Double = 600.0,
    val bossMaxHp: Double = 600.0,
    val bossDefeated: Boolean = false,
    val hostKills: Int = 0,
    val guestKills: Int = 0,
    val hostCoins: Int = 0,
    val guestCoins: Int = 0,
    val hostX: Double = 0.0,
    val hostY: Double = 0.0,
    val hostHp: Double = 140.0,
    val hostMaxHp: Double = 140.0,
    val hostFacingRight: Boolean = true,
    val hostArmorId: String = "CLOTH_DAURA",
    val guestX: Double = 60.0,
    val guestY: Double = 0.0,
    val guestHp: Double = 140.0,
    val guestMaxHp: Double = 140.0,
    val guestFacingRight: Boolean = true,
    val guestArmorId: String = "CLOTH_DAURA",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun partnerName(myUid: String): String =
        if (myUid == hostUid) guestName.ifBlank { "Partner" } else hostName.ifBlank { "Host" }

    fun myKills(myUid: String): Int = if (myUid == hostUid) hostKills else guestKills
    fun partnerKills(myUid: String): Int = if (myUid == hostUid) guestKills else hostKills
    fun partnerCoins(myUid: String): Int = if (myUid == hostUid) guestCoins else hostCoins
    fun partnerX(myUid: String): Float = (if (myUid == hostUid) guestX else hostX).toFloat()
    fun partnerY(myUid: String): Float = (if (myUid == hostUid) guestY else hostY).toFloat()
    fun partnerHp(myUid: String): Float = (if (myUid == hostUid) guestHp else hostHp).toFloat()
    fun partnerMaxHp(myUid: String): Float = (if (myUid == hostUid) guestMaxHp else hostMaxHp).toFloat().coerceAtLeast(1f)
    fun partnerFacingRight(myUid: String): Boolean = if (myUid == hostUid) guestFacingRight else hostFacingRight
    fun partnerArmorId(myUid: String): String = if (myUid == hostUid) guestArmorId else hostArmorId
    fun hasPartner(): Boolean = memberUids.size >= 2 && guestUid.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class CoopVoiceMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "Friend",
    val memberUids: List<String> = emptyList(),
    val kind: String = "QUICK_CALL",
    val text: String = "",
    val audioBase64: String = "",
    val sampleRate: Int = 8000,
    val createdAt: Timestamp? = null
)

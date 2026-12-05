package com.example.game.save

import android.content.Context
import android.util.Log
import com.example.game.data.PlayerProfile
import com.example.game.data.SavedActiveRun
import com.squareup.moshi.Moshi
import java.io.File
import java.io.FileOutputStream

/**
 * Offline-first versioned JSON save manager featuring:
 * - Atomic temporary file writes (.tmp -> rename)
 * - Rotating backup copy (.bak)
 * - Automatic corruption recovery from backup
 * - Independent active-run persistence for Save & Resume
 */
class SaveManager(context: Context) : ProfileService {

    private val saveDir = File(context.filesDir, "equation_save").apply { mkdirs() }
    private val primaryFile = File(saveDir, "profile_v1.json")
    private val backupFile = File(saveDir, "profile_v1.bak")
    private val tempFile = File(saveDir, "profile_v1.tmp")

    private val activeRunFile = File(saveDir, "active_run_v1.json")
    private val activeRunTemp = File(saveDir, "active_run_v1.tmp")

    private val moshi: Moshi = Moshi.Builder().build()
    private val profileAdapter = moshi.adapter(PlayerProfile::class.java)
    private val activeRunAdapter = moshi.adapter(SavedActiveRun::class.java)

    private var recoveredFromBackup = false
    private var lastSavedEpochMs: Long = 0L

    @Synchronized
    override fun loadProfile(): PlayerProfile {
        recoveredFromBackup = false
        parseProfileFile(primaryFile)?.let { loaded ->
            lastSavedEpochMs = primaryFile.lastModified()
            return migrateIfNeeded(loaded)
        }
        // Attempt automatic corruption recovery from rotating backup
        parseProfileFile(backupFile)?.let { backupLoaded ->
            Log.w(TAG, "Primary profile missing or corrupted; recovered from backup.")
            recoveredFromBackup = true
            val migrated = migrateIfNeeded(backupLoaded)
            saveProfile(migrated)
            return migrated
        }
        val fresh = PlayerProfile()
        saveProfile(fresh)
        return fresh
    }

    @Synchronized
    override fun saveProfile(profile: PlayerProfile): Boolean {
        return try {
            val json = profileAdapter.toJson(profile)
            // Rotate existing healthy primary into backup first
            if (primaryFile.exists() && primaryFile.length() > 2) {
                primaryFile.copyTo(backupFile, overwrite = true)
            }
            writeAtomic(tempFile, primaryFile, json)
            lastSavedEpochMs = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save profile", e)
            false
        }
    }

    @Synchronized
    override fun loadActiveRun(): SavedActiveRun? {
        if (!activeRunFile.exists()) return null
        return try {
            val raw = activeRunFile.readText(Charsets.UTF_8)
            activeRunAdapter.fromJson(raw)
        } catch (e: Exception) {
            Log.w(TAG, "Corrupted active run file cleared", e)
            activeRunFile.delete()
            null
        }
    }

    @Synchronized
    override fun saveActiveRun(run: SavedActiveRun): Boolean {
        return try {
            val json = activeRunAdapter.toJson(run)
            writeAtomic(activeRunTemp, activeRunFile, json)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save active run", e)
            false
        }
    }

    @Synchronized
    override fun clearActiveRun() {
        runCatching {
            if (activeRunFile.exists()) activeRunFile.delete()
            if (activeRunTemp.exists()) activeRunTemp.delete()
        }
    }

    @Synchronized
    override fun resetProfile(): PlayerProfile {
        clearActiveRun()
        runCatching {
            if (primaryFile.exists()) primaryFile.delete()
            if (backupFile.exists()) backupFile.delete()
            if (tempFile.exists()) tempFile.delete()
        }
        recoveredFromBackup = false
        val fresh = PlayerProfile()
        saveProfile(fresh)
        return fresh
    }

    @Synchronized
    override fun getSaveHealth(): SaveHealthStatus = SaveHealthStatus(
        saveVersion = CURRENT_SAVE_VERSION,
        primaryExists = primaryFile.exists(),
        backupExists = backupFile.exists(),
        activeRunSaved = activeRunFile.exists(),
        recoveredFromBackup = recoveredFromBackup,
        lastSavedEpochMs = lastSavedEpochMs
    )

    private fun parseProfileFile(file: File): PlayerProfile? {
        if (!file.exists() || file.length() == 0L) return null
        return try {
            profileAdapter.fromJson(file.readText(Charsets.UTF_8))
        } catch (e: Exception) {
            Log.w(TAG, "Failed parsing ${file.name}", e)
            null
        }
    }

    private fun migrateIfNeeded(profile: PlayerProfile): PlayerProfile {
        return if (profile.saveVersion < CURRENT_SAVE_VERSION) {
            profile.copy(saveVersion = CURRENT_SAVE_VERSION)
        } else {
            profile
        }
    }

    private fun writeAtomic(tmp: File, target: File, content: String) {
        FileOutputStream(tmp).use { fos ->
            fos.write(content.toByteArray(Charsets.UTF_8))
            fos.flush()
            runCatching { fos.fd.sync() }
        }
        if (target.exists()) {
            target.delete()
        }
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }

    companion object {
        private const val TAG = "SaveManager"
        const val CURRENT_SAVE_VERSION = 1
    }
}

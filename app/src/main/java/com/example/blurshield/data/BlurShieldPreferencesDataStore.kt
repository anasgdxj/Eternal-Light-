package com.example.blurshield.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.blurshield.model.BlurShieldSettings
import com.example.blurshield.model.ProtectionMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.blurShieldDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "blur_shield_preferences"
)

class BlurShieldPreferencesDataStore(private val context: Context) {

    private object Keys {
        val PROTECTION_MODE = stringPreferencesKey("protection_mode")
        val INCLUDED_PACKAGES = stringSetPreferencesKey("included_packages")
        val FRAME_INTERVAL_MS = longPreferencesKey("frame_interval_ms")
        val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
        val HOLD_TO_PEEK_ENABLED = booleanPreferencesKey("hold_to_peek_enabled")
        val KIDS_LOCK_PIN_SET = booleanPreferencesKey("kids_lock_pin_set")
        val SETTINGS_LOCKED_BY_PIN = booleanPreferencesKey("settings_locked_by_pin")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
    }

    val settingsFlow: Flow<BlurShieldSettings> = context.blurShieldDataStore.data.map { prefs ->
        val mode = ProtectionMode.fromId(prefs[Keys.PROTECTION_MODE])
        val packages = prefs[Keys.INCLUDED_PACKAGES] ?: BlurShieldSettings.DEFAULT_TARGET_PACKAGES
        val intervalMs = (prefs[Keys.FRAME_INTERVAL_MS] ?: mode.defaultIntervalMs)
            .coerceIn(100L, 1000L)
        val blurIntensity = (prefs[Keys.BLUR_INTENSITY] ?: 0.85f).coerceIn(0.35f, 1.0f)
        val pinHash = prefs[Keys.PIN_HASH].orEmpty()
        val pinSalt = prefs[Keys.PIN_SALT].orEmpty()
        val isPinSet = prefs[Keys.KIDS_LOCK_PIN_SET] == true && pinHash.isNotBlank() && pinSalt.isNotBlank()

        BlurShieldSettings(
            protectionMode = mode,
            includedPackages = packages,
            frameIntervalMs = intervalMs,
            blurIntensity = blurIntensity,
            holdToPeekEnabled = prefs[Keys.HOLD_TO_PEEK_ENABLED] ?: true,
            isKidsLockPinSet = isPinSet,
            isSettingsLockedByPin = (prefs[Keys.SETTINGS_LOCKED_BY_PIN] ?: false) && isPinSet,
            pinHash = pinHash,
            pinSalt = pinSalt
        )
    }

    suspend fun setProtectionMode(mode: ProtectionMode) {
        context.blurShieldDataStore.edit { prefs ->
            prefs[Keys.PROTECTION_MODE] = mode.id
            prefs[Keys.FRAME_INTERVAL_MS] = mode.defaultIntervalMs
            if (mode == ProtectionMode.KIDS_LOCK && !prefs[Keys.PIN_HASH].isNullOrBlank()) {
                prefs[Keys.KIDS_LOCK_PIN_SET] = true
                prefs[Keys.SETTINGS_LOCKED_BY_PIN] = true
            } else if (mode != ProtectionMode.KIDS_LOCK) {
                prefs[Keys.SETTINGS_LOCKED_BY_PIN] = false
            }
        }
    }

    suspend fun toggleIncludedPackage(packageName: String) {
        context.blurShieldDataStore.edit { prefs ->
            val current = (prefs[Keys.INCLUDED_PACKAGES] ?: BlurShieldSettings.DEFAULT_TARGET_PACKAGES)
                .toMutableSet()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            prefs[Keys.INCLUDED_PACKAGES] = current
        }
    }

    suspend fun setIncludedPackages(packages: Set<String>) {
        context.blurShieldDataStore.edit { prefs ->
            prefs[Keys.INCLUDED_PACKAGES] = packages
        }
    }

    suspend fun setFrameIntervalMs(intervalMs: Long) {
        context.blurShieldDataStore.edit { prefs ->
            prefs[Keys.FRAME_INTERVAL_MS] = intervalMs.coerceIn(100L, 1000L)
        }
    }

    suspend fun setBlurIntensity(intensity: Float) {
        context.blurShieldDataStore.edit { prefs ->
            prefs[Keys.BLUR_INTENSITY] = intensity.coerceIn(0.35f, 1.0f)
        }
    }

    suspend fun setHoldToPeekEnabled(enabled: Boolean) {
        context.blurShieldDataStore.edit { prefs ->
            prefs[Keys.HOLD_TO_PEEK_ENABLED] = enabled
        }
    }

    suspend fun saveKidsLockPin(pin: String) {
        val salt = PinSecurityHelper.generateSalt()
        val hash = PinSecurityHelper.hashPin(pin, salt)
        context.blurShieldDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.KIDS_LOCK_PIN_SET] = true
            prefs[Keys.PROTECTION_MODE] = ProtectionMode.KIDS_LOCK.id
            prefs[Keys.SETTINGS_LOCKED_BY_PIN] = true
        }
    }

    suspend fun setSettingsLocked(locked: Boolean) {
        context.blurShieldDataStore.edit { prefs ->
            prefs[Keys.SETTINGS_LOCKED_BY_PIN] = locked
        }
    }

    suspend fun clearKidsLockPin() {
        context.blurShieldDataStore.edit { prefs ->
            prefs.remove(Keys.PIN_SALT)
            prefs.remove(Keys.PIN_HASH)
            prefs[Keys.KIDS_LOCK_PIN_SET] = false
            prefs[Keys.SETTINGS_LOCKED_BY_PIN] = false
        }
    }
}

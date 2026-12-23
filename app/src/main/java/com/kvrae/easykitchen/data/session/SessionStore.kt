package com.kvrae.easykitchen.data.session

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The tokens of the signed-in account. */
@Serializable
data class Session(val accessToken: String, val refreshToken: String, val expiresAtMillis: Long)

interface SessionStore {
    suspend fun load(): Session?
    suspend fun save(session: Session)
    suspend fun clear()
}

private val Context.sessionDataStore by preferencesDataStore("session")

/**
 * Keeps the tokens encrypted with a key that never leaves the phone's Keystore. A copy of the file is
 * useless on another phone, so it is also left out of backups (res/xml/backup_rules.xml).
 */
class EncryptedSessionStore(context: Context) : SessionStore {
    private val dataStore = context.applicationContext.sessionDataStore

    override suspend fun load(): Session? = try {
        dataStore.data.first()[SESSION]?.let { Json.decodeFromString<Session>(decrypt(it)) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // The key is gone, for example after a restore. The person signs in again.
        Log.w("SessionStore", "Couldn't read the session: ${e.javaClass.simpleName}")
        null
    }

    override suspend fun save(session: Session) {
        val encrypted = try {
            encrypt(Json.encodeToString(Session.serializer(), session))
        } catch (e: Exception) {
            // Never stored unencrypted. The session then lasts until the app is closed.
            Log.w("SessionStore", "Couldn't encrypt the session: ${e.javaClass.simpleName}")
            return clear()
        }
        dataStore.edit { it[SESSION] = encrypted }
    }

    override suspend fun clear() {
        dataStore.edit { it.remove(SESSION) }
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).apply {
            init(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
        }.generateKey()
    }

    private fun encrypt(text: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        return Base64.encodeToString(cipher.iv + cipher.doFinal(text.toByteArray()), Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String {
        val bytes = Base64.decode(stored, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
        return String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES))
    }

    private companion object {
        val SESSION = stringPreferencesKey("session")
        const val PROVIDER = "AndroidKeyStore"
        const val KEY_ALIAS = "easy_kitchen_session"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}

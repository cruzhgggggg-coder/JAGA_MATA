package com.jagamata.app.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Enkripsi AES-GCM untuk hash PIN dengan kunci di Android Keystore. Hash PIN 4 digit mudah
 * di-brute-force bila file pengaturannya bocor; kunci Keystore tidak bisa ikut disalin.
 * Pengganti EncryptedSharedPreferences, yang sudah deprecated.
 */
class PinHashCipher(private val keyProvider: () -> SecretKey = { keystoreKey() }) {
    /** Nilai siap simpan. Bila Keystore perangkat bermasalah, hash disimpan apa adanya agar PIN tetap bisa dibuat. */
    fun encrypt(hash: String): String =
        runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, keyProvider())
            PREFIX + toHex(cipher.iv) + SEPARATOR + toHex(cipher.doFinal(hash.toByteArray(Charsets.UTF_8)))
        }.getOrDefault(hash)

    /** Hash asli; nilai lama tanpa enkripsi dikembalikan apa adanya, data rusak menjadi "" (semua PIN ditolak). */
    fun decrypt(stored: String): String {
        if (!isEncrypted(stored)) return stored
        return runCatching {
            val (iv, body) = stored.removePrefix(PREFIX).split(SEPARATOR)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, keyProvider(), GCMParameterSpec(TAG_BITS, fromHex(iv)))
            String(cipher.doFinal(fromHex(body)), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun isEncrypted(stored: String): Boolean = stored.startsWith(PREFIX)

    private fun toHex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    private fun fromHex(hex: String): ByteArray = hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private companion object {
        const val PREFIX = "enc1:"
        const val SEPARATOR = ":"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_BITS = 128
        const val KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "jagamata_parent_pin"

        fun keystoreKey(): SecretKey {
            val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
            (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
            val spec =
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build()
            return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).run {
                init(spec)
                generateKey()
            }
        }
    }
}

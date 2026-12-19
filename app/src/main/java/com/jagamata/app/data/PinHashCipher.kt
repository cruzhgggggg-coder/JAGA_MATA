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
 *
 * B2: [keystoreKey] disinkronkan — dua pembuatan kunci bersamaan bisa menimpa alias
 * sehingga ciphertext lama tidak terbuka.
 * B3: fallback enkripsi TIDAK lagi menyimpan hash polos diam-diam; [encrypt] melempar
 * [PinStorageException] dan pemanggil memutuskan (fail-closed).
 */
class PinHashCipher(private val keyProvider: () -> SecretKey = { keystoreKey() }) {
    /** Nilai siap simpan. Melempar [PinStorageException] bila Keystore perangkat bermasalah. */
    fun encrypt(hash: String): String =
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, keyProvider())
            PREFIX + toHex(cipher.iv) + SEPARATOR + toHex(cipher.doFinal(hash.toByteArray(Charsets.UTF_8)))
        } catch (t: Throwable) {
            throw PinStorageException("Enkripsi hash PIN gagal", t)
        }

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

        private val keyLock = Any()

        /** B2: sinkron — cek-then-act pada alias Keystore tidak boleh balapan. */
        fun keystoreKey(): SecretKey {
            synchronized(keyLock) {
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
}

/** Enkripsi/hash PIN tidak bisa diamankan ke penyimpanan perangkat. */
class PinStorageException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

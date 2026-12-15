package com.hd.notes.data.security

import java.nio.ByteBuffer
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256-GCM authenticated encryption for sensitive note and version history fields.
 * Format: "enc:v1:" + Base64(ivLength[4 bytes] + iv + ciphertextWithAuthTag)
 */
class AesGcmNoteCrypto(
    private val keyProvider: KeyProvider
) : NoteCrypto {

    override fun isEncrypted(storedValue: String): Boolean {
        return storedValue.startsWith(PREFIX_V1)
    }

    override fun encrypt(plaintext: String): String {
        val key = keyProvider.getOrCreateKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)

        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        val packed = ByteBuffer.allocate(4 + iv.size + ciphertext.size)
            .putInt(iv.size)
            .put(iv)
            .put(ciphertext)
            .array()

        return PREFIX_V1 + Base64.getEncoder().encodeToString(packed)
    }

    override fun decrypt(storedValue: String): String {
        if (!isEncrypted(storedValue)) {
            // Backward compatibility for legacy unencrypted rows prior to Phase 4.
            return storedValue
        }

        return try {
            val encoded = storedValue.removePrefix(PREFIX_V1)
            val packed = Base64.getDecoder().decode(encoded)
            val buffer = ByteBuffer.wrap(packed)

            if (buffer.remaining() < 4) return ""
            val ivLength = buffer.int
            if (ivLength <= 0 || ivLength > 32 || buffer.remaining() <= ivLength) {
                return ""
            }

            val iv = ByteArray(ivLength)
            buffer.get(iv)
            val ciphertext = ByteArray(buffer.remaining())
            buffer.get(ciphertext)

            val key = keyProvider.getOrCreateKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))

            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            // Fail safely without crashing or logging sensitive data.
            ""
        }
    }

    companion object {
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val PREFIX_V1 = "enc:v1:"
    }
}


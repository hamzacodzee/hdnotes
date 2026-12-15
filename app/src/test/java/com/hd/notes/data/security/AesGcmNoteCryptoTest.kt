package com.hd.notes.data.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class AesGcmNoteCryptoTest {

    private fun createTestCrypto(): AesGcmNoteCrypto {
        val keyGen = KeyGenerator.getInstance("AES").apply { init(256) }
        val secretKey: SecretKey = keyGen.generateKey()
        val provider = object : KeyProvider {
            override fun getOrCreateKey(): SecretKey = secretKey
        }
        return AesGcmNoteCrypto(provider)
    }

    @Test
    fun encryptAndDecrypt_roundTripsUtf8ContentWithRandomIv() {
        val crypto = createTestCrypto()
        val plaintext = "Private note 🔐\nLine 2 with unicode: café"

        val cipher1 = crypto.encrypt(plaintext)
        val cipher2 = crypto.encrypt(plaintext)

        assertTrue(crypto.isEncrypted(cipher1))
        assertTrue(crypto.isEncrypted(cipher2))
        assertNotEquals(cipher1, cipher2)
        assertEquals(plaintext, crypto.decrypt(cipher1))
        assertEquals(plaintext, crypto.decrypt(cipher2))
    }

    @Test
    fun decrypt_detectsTamperingAndHandlesCorruptedDataSafely() {
        val crypto = createTestCrypto()
        val encrypted = crypto.encrypt("Secret content")
        val tampered = encrypted.dropLast(2) + "AA"

        assertEquals("", crypto.decrypt(tampered))
        assertEquals("", crypto.decrypt("enc:v1:not-valid-base64!!!"))
    }

    @Test
    fun decrypt_returnsLegacyPlaintextUnchanged() {
        val crypto = createTestCrypto()
        assertFalse(crypto.isEncrypted("Legacy plaintext"))
        assertEquals("Legacy plaintext", crypto.decrypt("Legacy plaintext"))
    }
}


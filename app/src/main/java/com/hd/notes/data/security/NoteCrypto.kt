package com.hd.notes.data.security

import javax.crypto.SecretKey

/**
 * Provides the symmetric encryption key used to protect local note data.
 */
interface KeyProvider {
    fun getOrCreateKey(): SecretKey
}

/**
 * Contract for encrypting and decrypting sensitive note fields.
 */
interface NoteCrypto {
    fun encrypt(plaintext: String): String
    fun decrypt(storedValue: String): String
    fun isEncrypted(storedValue: String): Boolean
}


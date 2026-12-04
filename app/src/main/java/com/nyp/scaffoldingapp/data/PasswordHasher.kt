package com.nyp.scaffoldingapp.data

import java.security.MessageDigest

// Turns a password into scrambled text that can't be turned back into the password.
// We save this instead of the real password.
object PasswordHasher {
    fun hash(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
package com.example.util

import java.security.MessageDigest

object PinHasher {
  private const val SALT = "khoroch_khata_pin_v1_"

  fun hashPin(pin: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val bytes = digest.digest((SALT + pin).toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }

  fun verifyPin(inputPin: String, storedHash: String): Boolean {
    if (inputPin.length != 4 || !inputPin.all { it.isDigit() }) return false
    return hashPin(inputPin) == storedHash
  }
}

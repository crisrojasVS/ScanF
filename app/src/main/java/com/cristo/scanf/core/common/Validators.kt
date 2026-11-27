package com.cristo.scanf.core.common

object Validators {
    const val MIN_PASSWORD_LENGTH = 6

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

    private val BARCODE_REGEX = Regex("^\\d{8,14}$")

    /** Códigos EAN-8, UPC-A, EAN-13, GTIN-14: solo dígitos, de 8 a 14. */
    fun isValidBarcode(code: String): Boolean = BARCODE_REGEX.matches(code.trim())

    fun isValidPassword(password: String): Boolean = password.length >= MIN_PASSWORD_LENGTH
}

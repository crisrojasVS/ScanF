package com.cristo.scanf.core.session

enum class UserRole(val value: String) {
    USER("user"),
    ADMIN("admin");

    companion object {
        fun fromValue(value: String?): UserRole =
            entries.firstOrNull { it.value.equals(value, ignoreCase = true) } ?: USER
    }
}

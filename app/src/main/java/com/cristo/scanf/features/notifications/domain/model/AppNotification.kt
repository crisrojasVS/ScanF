package com.cristo.scanf.features.notifications.domain.model

enum class NotificationType(val value: String) {
    REPORT_RESOLVED("report_resolved"),
    PRODUCT_ALERT("product_alert"),
    SYSTEM("system");

    companion object {
        fun fromValue(value: String?): NotificationType =
            entries.firstOrNull { it.value == value } ?: SYSTEM
    }
}

data class AppNotification(
    val id: Int,
    val title: String,
    val body: String,
    val type: NotificationType,
    val barcode: String?,
    val isRead: Boolean,
    /** Milisegundos desde epoch; 0 si el servidor no mandó fecha válida. */
    val createdAt: Long,
)

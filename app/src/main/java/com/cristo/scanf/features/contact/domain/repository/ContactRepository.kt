package com.cristo.scanf.features.contact.domain.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.contact.domain.model.ContactMessage

interface ContactRepository {
    suspend fun sendMessage(message: ContactMessage): AppResult<Unit>
}

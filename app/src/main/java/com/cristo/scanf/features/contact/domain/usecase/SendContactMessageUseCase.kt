package com.cristo.scanf.features.contact.domain.usecase

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.contact.domain.model.ContactMessage
import com.cristo.scanf.features.contact.domain.repository.ContactRepository
import javax.inject.Inject

class SendContactMessageUseCase @Inject constructor(
    private val repository: ContactRepository,
) {
    suspend operator fun invoke(message: ContactMessage): AppResult<Unit> =
        repository.sendMessage(
            message.copy(
                name = message.name.trim(),
                email = message.email.trim(),
                subject = message.subject.trim(),
                message = message.message.trim(),
            ),
        )
}

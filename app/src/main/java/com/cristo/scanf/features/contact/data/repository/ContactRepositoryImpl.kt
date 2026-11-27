package com.cristo.scanf.features.contact.data.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.map
import com.cristo.scanf.core.network.safeApiCall
import com.cristo.scanf.features.contact.data.remote.ContactApi
import com.cristo.scanf.features.contact.data.remote.ContactRequestDto
import com.cristo.scanf.features.contact.domain.model.ContactMessage
import com.cristo.scanf.features.contact.domain.repository.ContactRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContactRepositoryImpl @Inject constructor(
    private val api: ContactApi,
) : ContactRepository {

    override suspend fun sendMessage(message: ContactMessage): AppResult<Unit> =
        safeApiCall {
            api.sendMessage(
                ContactRequestDto(
                    name = message.name,
                    email = message.email,
                    subject = message.subject,
                    message = message.message,
                ),
            )
        }.map { }
}

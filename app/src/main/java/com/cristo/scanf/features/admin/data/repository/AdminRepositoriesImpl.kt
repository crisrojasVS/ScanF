package com.cristo.scanf.features.admin.data.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.map
import com.cristo.scanf.core.network.safeApiCall
import com.cristo.scanf.core.session.UserRole
import com.cristo.scanf.features.admin.data.mapper.toDomain
import com.cristo.scanf.features.admin.data.mapper.toDto
import com.cristo.scanf.features.admin.data.mapper.toRequest
import com.cristo.scanf.features.admin.data.remote.AdminApi
import com.cristo.scanf.features.admin.data.remote.AlertRequestDto
import com.cristo.scanf.features.admin.data.remote.CreateUserRequestDto
import com.cristo.scanf.features.admin.data.remote.ResolveReportRequestDto
import com.cristo.scanf.features.admin.data.remote.UpdateMessageRequestDto
import com.cristo.scanf.features.admin.data.remote.UpdateUserRequestDto
import com.cristo.scanf.features.admin.domain.model.AdminMessage
import com.cristo.scanf.features.admin.domain.model.AdminReport
import com.cristo.scanf.features.admin.domain.model.AdminStats
import com.cristo.scanf.features.admin.domain.model.AdminUser
import com.cristo.scanf.features.admin.domain.model.MessageStatus
import com.cristo.scanf.features.admin.domain.model.NutritionChanges
import com.cristo.scanf.features.admin.domain.model.ProductDraft
import com.cristo.scanf.features.admin.domain.repository.AdminDashboardRepository
import com.cristo.scanf.features.admin.domain.repository.AdminMessagesRepository
import com.cristo.scanf.features.admin.domain.repository.AdminProductsRepository
import com.cristo.scanf.features.admin.domain.repository.AdminReportsRepository
import com.cristo.scanf.features.admin.domain.repository.AdminUsersRepository
import com.cristo.scanf.features.product.data.mapper.toDomain
import com.cristo.scanf.features.product.domain.model.Product
import com.cristo.scanf.features.reports.domain.model.ReportStatus
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdminDashboardRepositoryImpl @Inject constructor(
    private val api: AdminApi,
) : AdminDashboardRepository {

    override suspend fun getStats(): AppResult<AdminStats> =
        safeApiCall { api.getStats() }.map { it.toDomain() }

    override suspend fun sendAlert(title: String, body: String, barcode: String?): AppResult<Unit> =
        safeApiCall {
            api.sendAlert(
                AlertRequestDto(
                    title = title,
                    body = body,
                    barcode = barcode,
                    audience = if (barcode == null) "all" else null,
                ),
            )
        }
}

@Singleton
class AdminUsersRepositoryImpl @Inject constructor(
    private val api: AdminApi,
) : AdminUsersRepository {

    override suspend fun getUsers(query: String): AppResult<List<AdminUser>> =
        safeApiCall { api.getUsers(query.trim().ifEmpty { null }) }
            .map { response -> response.data.map { it.toDomain() } }

    override suspend fun createUser(name: String, email: String, password: String, role: UserRole): AppResult<AdminUser> =
        safeApiCall { api.createUser(CreateUserRequestDto(name, email, password, role.value)) }
            .map { it.toDomain() }

    override suspend fun updateUser(id: Int, role: UserRole?, isActive: Boolean?): AppResult<AdminUser> =
        safeApiCall { api.updateUser(id, UpdateUserRequestDto(role?.value, isActive)) }
            .map { it.toDomain() }

    override suspend fun deleteUser(id: Int): AppResult<Unit> = safeApiCall { api.deleteUser(id) }
}

@Singleton
class AdminProductsRepositoryImpl @Inject constructor(
    private val api: AdminApi,
) : AdminProductsRepository {

    override suspend fun getProducts(query: String): AppResult<List<Product>> =
        safeApiCall { api.getProducts(query.trim().ifEmpty { null }, limit = 50) }
            .map { response -> response.data.map { it.toDomain() } }

    override suspend fun getProduct(id: Int): AppResult<Product> =
        safeApiCall { api.getProduct(id) }.map { it.toDomain() }

    override suspend fun saveProduct(id: Int?, draft: ProductDraft): AppResult<Product> =
        safeApiCall {
            if (id == null) api.createProduct(draft.toRequest()) else api.updateProduct(id, draft.toRequest())
        }.map { it.toDomain() }

    override suspend fun deleteProduct(id: Int): AppResult<Unit> = safeApiCall { api.deleteProduct(id) }
}

@Singleton
class AdminReportsRepositoryImpl @Inject constructor(
    private val api: AdminApi,
) : AdminReportsRepository {

    override suspend fun getReports(status: ReportStatus): AppResult<List<AdminReport>> =
        safeApiCall { api.getReports(status.value) }.map { response -> response.data.map { it.toDomain() } }

    override suspend fun resolveReport(
        id: Int,
        status: ReportStatus,
        response: String,
        changes: NutritionChanges?,
    ): AppResult<Unit> =
        safeApiCall {
            api.resolveReport(
                id,
                ResolveReportRequestDto(
                    status = status.value,
                    adminResponse = response,
                    productChanges = changes?.takeIf { !it.isEmpty }?.toDto(),
                ),
            )
        }.map { }

    override suspend fun deleteReport(id: Int): AppResult<Unit> = safeApiCall { api.deleteReport(id) }
}

@Singleton
class AdminMessagesRepositoryImpl @Inject constructor(
    private val api: AdminApi,
) : AdminMessagesRepository {

    override suspend fun getMessages(status: MessageStatus): AppResult<List<AdminMessage>> =
        safeApiCall { api.getMessages(status.value) }.map { response -> response.data.map { it.toDomain() } }

    override suspend fun updateMessage(id: Int, status: MessageStatus?, response: String?): AppResult<AdminMessage> =
        safeApiCall { api.updateMessage(id, UpdateMessageRequestDto(status?.value, response)) }
            .map { it.toDomain() }

    override suspend fun deleteMessage(id: Int): AppResult<Unit> = safeApiCall { api.deleteMessage(id) }
}

package com.cristo.scanf.features.admin.domain.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.session.UserRole
import com.cristo.scanf.features.admin.domain.model.AdminMessage
import com.cristo.scanf.features.admin.domain.model.AdminReport
import com.cristo.scanf.features.admin.domain.model.AdminStats
import com.cristo.scanf.features.admin.domain.model.AdminUser
import com.cristo.scanf.features.admin.domain.model.MessageStatus
import com.cristo.scanf.features.admin.domain.model.NutritionChanges
import com.cristo.scanf.features.admin.domain.model.ProductDraft
import com.cristo.scanf.features.product.domain.model.Product
import com.cristo.scanf.features.reports.domain.model.ReportStatus

interface AdminDashboardRepository {
    suspend fun getStats(): AppResult<AdminStats>

    /** Envía una alerta push. [barcode] null = a todos los usuarios. */
    suspend fun sendAlert(title: String, body: String, barcode: String?): AppResult<Unit>
}

interface AdminUsersRepository {
    suspend fun getUsers(query: String): AppResult<List<AdminUser>>
    suspend fun createUser(name: String, email: String, password: String, role: UserRole): AppResult<AdminUser>
    suspend fun updateUser(id: Int, role: UserRole?, isActive: Boolean?): AppResult<AdminUser>
    suspend fun deleteUser(id: Int): AppResult<Unit>
}

interface AdminProductsRepository {
    suspend fun getProducts(query: String): AppResult<List<Product>>
    suspend fun getProduct(id: Int): AppResult<Product>

    /** [id] null crea el producto; con id lo actualiza. */
    suspend fun saveProduct(id: Int?, draft: ProductDraft): AppResult<Product>
    suspend fun deleteProduct(id: Int): AppResult<Unit>
}

interface AdminReportsRepository {
    suspend fun getReports(status: ReportStatus): AppResult<List<AdminReport>>

    /** Resuelve o rechaza; el servidor envía el push al usuario que reportó. */
    suspend fun resolveReport(
        id: Int,
        status: ReportStatus,
        response: String,
        changes: NutritionChanges?,
    ): AppResult<Unit>

    suspend fun deleteReport(id: Int): AppResult<Unit>
}

interface AdminMessagesRepository {
    suspend fun getMessages(status: MessageStatus): AppResult<List<AdminMessage>>
    suspend fun updateMessage(id: Int, status: MessageStatus?, response: String?): AppResult<AdminMessage>
    suspend fun deleteMessage(id: Int): AppResult<Unit>
}

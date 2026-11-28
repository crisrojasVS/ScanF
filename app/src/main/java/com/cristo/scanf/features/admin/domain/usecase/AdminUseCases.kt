package com.cristo.scanf.features.admin.domain.usecase

import com.cristo.scanf.core.common.AppError
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.Validators
import com.cristo.scanf.core.session.UserRole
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
import com.cristo.scanf.features.product.domain.model.Product
import com.cristo.scanf.features.reports.domain.model.ReportStatus
import javax.inject.Inject

private fun invalid(message: String) = AppResult.Failure(AppError.Server(400, message))

// --- Panel -------------------------------------------------------------------

class GetAdminStatsUseCase @Inject constructor(private val repository: AdminDashboardRepository) {
    suspend operator fun invoke(): AppResult<AdminStats> = repository.getStats()
}

/** Alerta push: a todos o solo a quienes escanearon el producto de [barcode]. */
class SendAlertUseCase @Inject constructor(private val repository: AdminDashboardRepository) {
    suspend operator fun invoke(title: String, body: String, barcode: String?): AppResult<Unit> {
        val code = barcode?.trim()?.takeIf { it.isNotEmpty() }
        if (title.isBlank() || body.isBlank()) return invalid("Escribe título y mensaje")
        if (code != null && !Validators.isValidBarcode(code)) return invalid("Código de barras no válido")
        return repository.sendAlert(title.trim(), body.trim(), code)
    }
}

// --- Usuarios ----------------------------------------------------------------

class GetUsersUseCase @Inject constructor(private val repository: AdminUsersRepository) {
    suspend operator fun invoke(query: String): AppResult<List<AdminUser>> = repository.getUsers(query)
}

class CreateUserUseCase @Inject constructor(private val repository: AdminUsersRepository) {
    suspend operator fun invoke(name: String, email: String, password: String, role: UserRole): AppResult<AdminUser> =
        repository.createUser(name.trim(), email.trim(), password, role)
}

class UpdateUserUseCase @Inject constructor(private val repository: AdminUsersRepository) {
    suspend operator fun invoke(id: Int, role: UserRole? = null, isActive: Boolean? = null): AppResult<AdminUser> =
        repository.updateUser(id, role, isActive)
}

class DeleteUserUseCase @Inject constructor(private val repository: AdminUsersRepository) {
    suspend operator fun invoke(id: Int): AppResult<Unit> = repository.deleteUser(id)
}

// --- Productos ---------------------------------------------------------------

class GetAdminProductsUseCase @Inject constructor(private val repository: AdminProductsRepository) {
    suspend operator fun invoke(query: String): AppResult<List<Product>> = repository.getProducts(query)
}

class GetAdminProductUseCase @Inject constructor(private val repository: AdminProductsRepository) {
    suspend operator fun invoke(id: Int): AppResult<Product> = repository.getProduct(id)
}

class SaveProductUseCase @Inject constructor(private val repository: AdminProductsRepository) {
    suspend operator fun invoke(id: Int?, draft: ProductDraft): AppResult<Product> {
        if (!Validators.isValidBarcode(draft.barcode)) return invalid("Código de barras no válido (8 a 14 dígitos)")
        if (draft.name.isBlank()) return invalid("El nombre es obligatorio")
        return repository.saveProduct(id, draft.copy(barcode = draft.barcode.trim(), name = draft.name.trim()))
    }
}

class DeleteProductUseCase @Inject constructor(private val repository: AdminProductsRepository) {
    suspend operator fun invoke(id: Int): AppResult<Unit> = repository.deleteProduct(id)
}

// --- Reportes ----------------------------------------------------------------

class GetAdminReportsUseCase @Inject constructor(private val repository: AdminReportsRepository) {
    suspend operator fun invoke(status: ReportStatus): AppResult<List<AdminReport>> = repository.getReports(status)
}

/** Resuelve o rechaza un reporte. Al hacerlo, la API notifica por push al usuario que lo creó. */
class ResolveReportUseCase @Inject constructor(private val repository: AdminReportsRepository) {
    suspend operator fun invoke(
        id: Int,
        status: ReportStatus,
        response: String,
        changes: NutritionChanges? = null,
    ): AppResult<Unit> {
        if (status == ReportStatus.PENDING) return invalid("Elige resolver o rechazar")
        if (response.isBlank()) return invalid("Escribe una respuesta para el usuario")
        return repository.resolveReport(id, status, response.trim(), changes)
    }
}

class DeleteReportUseCase @Inject constructor(private val repository: AdminReportsRepository) {
    suspend operator fun invoke(id: Int): AppResult<Unit> = repository.deleteReport(id)
}

// --- Mensajes de Contáctame --------------------------------------------------

class GetAdminMessagesUseCase @Inject constructor(private val repository: AdminMessagesRepository) {
    suspend operator fun invoke(status: MessageStatus): AppResult<List<AdminMessage>> = repository.getMessages(status)
}

class MarkMessageReadUseCase @Inject constructor(private val repository: AdminMessagesRepository) {
    suspend operator fun invoke(id: Int): AppResult<AdminMessage> =
        repository.updateMessage(id, MessageStatus.READ, null)
}

class AnswerMessageUseCase @Inject constructor(private val repository: AdminMessagesRepository) {
    suspend operator fun invoke(id: Int, response: String): AppResult<AdminMessage> {
        if (response.isBlank()) return invalid("Escribe una respuesta")
        return repository.updateMessage(id, MessageStatus.ANSWERED, response.trim())
    }
}

class DeleteMessageUseCase @Inject constructor(private val repository: AdminMessagesRepository) {
    suspend operator fun invoke(id: Int): AppResult<Unit> = repository.deleteMessage(id)
}

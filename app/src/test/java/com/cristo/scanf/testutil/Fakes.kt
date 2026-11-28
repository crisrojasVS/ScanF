package com.cristo.scanf.testutil

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.session.UserRole
import com.cristo.scanf.core.session.UserSession
import com.cristo.scanf.features.admin.domain.model.AdminReport
import com.cristo.scanf.features.admin.domain.model.AdminStats
import com.cristo.scanf.features.admin.domain.model.NutritionChanges
import com.cristo.scanf.features.admin.domain.repository.AdminDashboardRepository
import com.cristo.scanf.features.admin.domain.repository.AdminReportsRepository
import com.cristo.scanf.features.auth.domain.repository.AuthRepository
import com.cristo.scanf.features.lists.domain.model.ListItem
import com.cristo.scanf.features.lists.domain.model.ShoppingList
import com.cristo.scanf.features.lists.domain.model.ShoppingListDetail
import com.cristo.scanf.features.lists.domain.repository.ListsRepository
import com.cristo.scanf.features.notifications.domain.repository.DeviceRepository
import com.cristo.scanf.features.product.domain.model.Nutrition
import com.cristo.scanf.features.product.domain.model.Product
import com.cristo.scanf.features.product.domain.repository.ProductRepository
import com.cristo.scanf.features.reports.domain.model.Report
import com.cristo.scanf.features.reports.domain.model.ReportStatus
import com.cristo.scanf.features.reports.domain.model.ReportType
import com.cristo.scanf.features.reports.domain.repository.ReportsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow

// Datos de ejemplo ------------------------------------------------------------

val testSession = UserSession(
    token = "token-123",
    userId = 2,
    name = "Usuario de Prueba",
    email = "user@scanf.com",
    role = UserRole.USER,
)

val testProduct = Product(
    id = 2,
    barcode = "7613034626844",
    name = "Barra de chocolate",
    brand = "Nestlé",
    quantity = "100 g",
    imageUrl = null,
    nutriScore = null,
    novaGroup = 4,
    nutrition = Nutrition(calories = 535.0, fat = 30.0, sugars = 56.0, salt = 0.2, proteins = 7.0),
    ingredients = null,
)

fun testListItem(id: Int = 1, name: String = "Avena", quantity: Int = 1) = ListItem(
    id = id, name = name, quantity = quantity, isChecked = false,
    barcode = null, brand = null, imageUrl = null, nutriScore = null,
)

// Fakes de repositorios ---------------------------------------------------------

class FakeAuthRepository : AuthRepository {
    var loginResult: AppResult<UserSession> = AppResult.Success(testSession)
    var registerResult: AppResult<Unit> = AppResult.Success(Unit)

    val calls = mutableListOf<String>()
    var lastLoginEmail: String? = null
    var lastRegisterName: String? = null

    override suspend fun login(email: String, password: String): AppResult<UserSession> {
        calls += "login"
        lastLoginEmail = email
        return loginResult
    }

    override suspend fun register(name: String, email: String, password: String): AppResult<Unit> {
        calls += "register"
        lastRegisterName = name
        return registerResult
    }

    override suspend fun logout() {
        calls += "logout"
    }

    override fun observeSession(): Flow<UserSession?> = MutableStateFlow(null)
    override fun observeSessionExpired(): Flow<Unit> = emptyFlow()
}

class FakeDeviceRepository(private val log: MutableList<String>) : DeviceRepository {
    override suspend fun registerCurrentDevice(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun registerToken(token: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun unregisterCurrentDevice(): AppResult<Unit> {
        log += "unregisterDevice"
        return AppResult.Success(Unit)
    }
}

class FakeProductRepository : ProductRepository {
    var registerCalls = 0
    var result: AppResult<Product> = AppResult.Success(testProduct)

    override suspend fun getByBarcode(barcode: String): AppResult<Product> = result

    override suspend fun registerScan(barcode: String): AppResult<Product> {
        registerCalls++
        return result
    }
}

class FakeListsRepository : ListsRepository {
    var lists: MutableList<ShoppingList> = mutableListOf()
    var failure: AppResult.Failure? = null

    var barcodeCalls = 0
    var lastQuantity: Int? = null

    private fun <T> fail(): AppResult<T>? = failure

    override suspend fun getLists(): AppResult<List<ShoppingList>> = fail() ?: AppResult.Success(lists.toList())

    override suspend fun createList(name: String): AppResult<ShoppingList> {
        fail<ShoppingList>()?.let { return it }
        val created = ShoppingList(id = lists.size + 10, name = name, itemCount = 0, checkedCount = 0)
        lists += created
        return AppResult.Success(created)
    }

    override suspend fun getList(id: Int): AppResult<ShoppingListDetail> =
        AppResult.Success(ShoppingListDetail(id, "Lista", emptyList()))

    override suspend fun renameList(id: Int, name: String): AppResult<ShoppingList> =
        AppResult.Success(ShoppingList(id, name, 0, 0))

    override suspend fun deleteList(id: Int): AppResult<Unit> {
        fail<Unit>()?.let { return it }
        lists.removeAll { it.id == id }
        return AppResult.Success(Unit)
    }

    override suspend fun addItemByBarcode(listId: Int, barcode: String): AppResult<ListItem> {
        barcodeCalls++
        return AppResult.Success(testListItem(name = "Producto $barcode"))
    }

    override suspend fun addItemByName(listId: Int, name: String): AppResult<ListItem> =
        AppResult.Success(testListItem(name = name))

    override suspend fun setChecked(listId: Int, itemId: Int, checked: Boolean): AppResult<ListItem> =
        AppResult.Success(testListItem(id = itemId))

    override suspend fun setQuantity(listId: Int, itemId: Int, quantity: Int): AppResult<ListItem> {
        lastQuantity = quantity
        return AppResult.Success(testListItem(id = itemId, quantity = quantity))
    }

    override suspend fun removeItem(listId: Int, itemId: Int): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun clearChecked(listId: Int): AppResult<Unit> = AppResult.Success(Unit)
}

class FakeReportsRepository : ReportsRepository {
    var createCalls = 0
    var lastType: ReportType? = null

    override suspend fun createReport(productId: Int, type: ReportType, description: String): AppResult<Unit> {
        createCalls++
        lastType = type
        return AppResult.Success(Unit)
    }

    override suspend fun getMyReports(): AppResult<List<Report>> = AppResult.Success(emptyList())
}

class FakeAdminReportsRepository : AdminReportsRepository {
    var resolveCalls = 0
    var lastStatus: ReportStatus? = null
    var lastChanges: NutritionChanges? = null

    override suspend fun getReports(status: ReportStatus): AppResult<List<AdminReport>> =
        AppResult.Success(emptyList())

    override suspend fun resolveReport(
        id: Int,
        status: ReportStatus,
        response: String,
        changes: NutritionChanges?,
    ): AppResult<Unit> {
        resolveCalls++
        lastStatus = status
        lastChanges = changes
        return AppResult.Success(Unit)
    }

    override suspend fun deleteReport(id: Int): AppResult<Unit> = AppResult.Success(Unit)
}

class FakeAdminDashboardRepository : AdminDashboardRepository {
    var alertCalls = 0
    var lastBarcode: String? = "unset"

    override suspend fun getStats(): AppResult<AdminStats> =
        AppResult.Success(AdminStats(0, 0, 0, 0, 0, emptyList()))

    override suspend fun sendAlert(title: String, body: String, barcode: String?): AppResult<Unit> {
        alertCalls++
        lastBarcode = barcode
        return AppResult.Success(Unit)
    }
}

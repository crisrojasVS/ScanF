package com.cristo.scanf.features

import com.cristo.scanf.core.common.AppError
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.admin.domain.model.NutritionChanges
import com.cristo.scanf.features.admin.domain.usecase.ResolveReportUseCase
import com.cristo.scanf.features.admin.domain.usecase.SendAlertUseCase
import com.cristo.scanf.features.lists.domain.usecase.AddItemByBarcodeUseCase
import com.cristo.scanf.features.lists.domain.usecase.ChangeItemQuantityUseCase
import com.cristo.scanf.features.product.domain.usecase.ScanProductUseCase
import com.cristo.scanf.features.reports.domain.model.ReportStatus
import com.cristo.scanf.features.reports.domain.model.ReportType
import com.cristo.scanf.features.reports.domain.usecase.CreateReportUseCase
import com.cristo.scanf.testutil.FakeAdminDashboardRepository
import com.cristo.scanf.testutil.FakeAdminReportsRepository
import com.cristo.scanf.testutil.FakeListsRepository
import com.cristo.scanf.testutil.FakeProductRepository
import com.cristo.scanf.testutil.FakeReportsRepository
import com.cristo.scanf.testutil.testProduct
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Casos de uso de los procesos de negocio (escaneo, listas, reportes, administración). */
class BusinessUseCasesTest {

    // --- Proceso 1: escaneo -------------------------------------------------

    @Test
    fun `escaneo con codigo valido registra el escaneo`() = runTest {
        val repository = FakeProductRepository()

        val result = ScanProductUseCase(repository)("7613034626844")

        assertEquals(1, repository.registerCalls)
        assertEquals(AppResult.Success(testProduct), result)
    }

    @Test
    fun `escaneo con codigo invalido no llama a la API`() = runTest {
        val repository = FakeProductRepository()

        val result = ScanProductUseCase(repository)("12ab")

        assertEquals(0, repository.registerCalls)
        assertEquals(AppResult.Failure(AppError.Server(400, "Código de barras no válido")), result)
    }

    // --- Listas de compras ----------------------------------------------------

    @Test
    fun `agregar a la lista un codigo invalido no llama a la API`() = runTest {
        val repository = FakeListsRepository()

        val result = AddItemByBarcodeUseCase(repository)(listId = 1, barcode = "abc")

        assertEquals(0, repository.barcodeCalls)
        assertTrue(result is AppResult.Failure)
    }

    @Test
    fun `agregar a la lista un codigo valido llama al repositorio`() = runTest {
        val repository = FakeListsRepository()

        val result = AddItemByBarcodeUseCase(repository)(listId = 1, barcode = " 7613034626844 ")

        assertEquals(1, repository.barcodeCalls)
        assertTrue(result is AppResult.Success)
    }

    @Test
    fun `la cantidad de un articulo se limita entre 1 y 99`() = runTest {
        val repository = FakeListsRepository()
        val useCase = ChangeItemQuantityUseCase(repository)

        useCase(1, 1, 0)
        assertEquals(1, repository.lastQuantity)

        useCase(1, 1, 500)
        assertEquals(99, repository.lastQuantity)

        useCase(1, 1, 5)
        assertEquals(5, repository.lastQuantity)
    }

    // --- Proceso 3: reportes y moderación -----------------------------------------

    @Test
    fun `reporte con descripcion muy corta se rechaza`() = runTest {
        val repository = FakeReportsRepository()

        val result = CreateReportUseCase(repository)(2, ReportType.WRONG_NUTRITION, "mal")

        assertEquals(0, repository.createCalls)
        assertTrue(result is AppResult.Failure)
    }

    @Test
    fun `reporte valido se envia con su tipo`() = runTest {
        val repository = FakeReportsRepository()

        val result = CreateReportUseCase(repository)(2, ReportType.WRONG_NAME, "El nombre del producto está mal escrito")

        assertEquals(1, repository.createCalls)
        assertEquals(ReportType.WRONG_NAME, repository.lastType)
        assertTrue(result is AppResult.Success)
    }

    @Test
    fun `resolver un reporte exige una respuesta para el usuario`() = runTest {
        val repository = FakeAdminReportsRepository()

        val result = ResolveReportUseCase(repository)(1, ReportStatus.RESOLVED, "   ")

        assertEquals(0, repository.resolveCalls)
        assertTrue(result is AppResult.Failure)
    }

    @Test
    fun `no se puede resolver un reporte dejandolo pendiente`() = runTest {
        val repository = FakeAdminReportsRepository()

        val result = ResolveReportUseCase(repository)(1, ReportStatus.PENDING, "Listo")

        assertEquals(0, repository.resolveCalls)
        assertTrue(result is AppResult.Failure)
    }

    @Test
    fun `resolver un reporte envia la correccion del producto`() = runTest {
        val repository = FakeAdminReportsRepository()
        val changes = NutritionChanges(sugars = 52.0)

        val result = ResolveReportUseCase(repository)(1, ReportStatus.RESOLVED, "Corregido", changes)

        assertEquals(1, repository.resolveCalls)
        assertEquals(ReportStatus.RESOLVED, repository.lastStatus)
        assertEquals(changes, repository.lastChanges)
        assertTrue(result is AppResult.Success)
    }

    // --- Alertas push del administrador -------------------------------------------

    @Test
    fun `alerta sin titulo o mensaje no se envia`() = runTest {
        val repository = FakeAdminDashboardRepository()

        val result = SendAlertUseCase(repository)("", "Revisa tu despensa", null)

        assertEquals(0, repository.alertCalls)
        assertTrue(result is AppResult.Failure)
    }

    @Test
    fun `alerta con codigo en blanco se envia a todos`() = runTest {
        val repository = FakeAdminDashboardRepository()

        SendAlertUseCase(repository)("Aviso", "Mensaje", "   ")

        assertEquals(1, repository.alertCalls)
        assertNull(repository.lastBarcode)
    }

    @Test
    fun `alerta con codigo invalido no se envia`() = runTest {
        val repository = FakeAdminDashboardRepository()

        val result = SendAlertUseCase(repository)("Aviso", "Mensaje", "12")

        assertEquals(0, repository.alertCalls)
        assertTrue(result is AppResult.Failure)
    }

    @Test
    fun `alerta con producto valido se envia con su codigo`() = runTest {
        val repository = FakeAdminDashboardRepository()

        SendAlertUseCase(repository)("Retiro", "Revisa tu despensa", "7613034626844")

        assertEquals("7613034626844", repository.lastBarcode)
    }
}

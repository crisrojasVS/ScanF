package com.cristo.scanf.core

import com.cristo.scanf.core.navigation.Routes
import com.cristo.scanf.core.navigation.routeForPush
import com.cristo.scanf.core.notifications.PushExtras
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A qué pantalla lleva cada notificación y a qué canal pertenece. */
class PushRoutingTest {

    @Test
    fun `reporte revisado abre Mis reportes`() {
        assertEquals(Routes.MY_REPORTS, routeForPush("report_resolved", null))
    }

    @Test
    fun `alerta de producto abre la ficha con su codigo`() {
        assertEquals(Routes.productDetail("7613034626844"), routeForPush("product_alert", "7613034626844"))
    }

    @Test
    fun `alerta de producto sin codigo solo abre la app`() {
        assertNull(routeForPush("product_alert", null))
        assertNull(routeForPush("product_alert", "  "))
    }

    @Test
    fun `respuesta a Contactame abre la bandeja de notificaciones`() {
        assertEquals(Routes.NOTIFICATIONS, routeForPush("contact_replied", null))
    }

    @Test
    fun `avisos de administracion abren sus pestanas`() {
        assertEquals(Routes.ADMIN_REPORTS, routeForPush("new_report", "7613034626844"))
        assertEquals(Routes.ADMIN_MESSAGES, routeForPush("new_message", null))
    }

    @Test
    fun `aviso general y tipos desconocidos solo abren la app`() {
        assertNull(routeForPush("system", null))
        assertNull(routeForPush("algo-nuevo", null))
        assertNull(routeForPush(null, null))
    }

    @Test
    fun `las rutas de administracion se reconocen como tal`() {
        assertTrue(Routes.isAdminRoute(routeForPush("new_report", null)))
        assertTrue(Routes.isAdminRoute(routeForPush("new_message", null)))
        assertFalse(Routes.isAdminRoute(routeForPush("report_resolved", null)))
        assertFalse(Routes.isAdminRoute(routeForPush("contact_replied", null)))
    }

    @Test
    fun `solo los avisos de administracion usan el canal de administracion`() {
        assertTrue(PushExtras.isAdminType("new_report"))
        assertTrue(PushExtras.isAdminType("new_message"))
        assertFalse(PushExtras.isAdminType("report_resolved"))
        assertFalse(PushExtras.isAdminType("product_alert"))
        assertFalse(PushExtras.isAdminType("contact_replied"))
        assertFalse(PushExtras.isAdminType(null))
    }
}

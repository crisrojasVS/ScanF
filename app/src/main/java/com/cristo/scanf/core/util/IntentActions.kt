package com.cristo.scanf.core.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Abre la app de correo con destinatario y asunto. Devuelve false si no hay app disponible. */
fun Context.openEmail(to: String, subject: String = ""): Boolean {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$to")).apply {
        putExtra(Intent.EXTRA_SUBJECT, subject)
    }
    return safeStart(intent)
}

/** Abre el marcador telefónico con el número (no llama directo, no requiere permiso). */
fun Context.openDialer(phone: String): Boolean =
    safeStart(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))

/**
 * Abre WhatsApp con un mensaje inicial. wa.me exige solo dígitos con código de país,
 * así que se quitan el "+", espacios y guiones si el número viene escrito con ellos.
 */
fun Context.openWhatsApp(phone: String, message: String = ""): Boolean {
    val digits = phone.filter(Char::isDigit)
    val uri = Uri.parse("https://wa.me/$digits?text=${Uri.encode(message)}")
    return safeStart(Intent(Intent.ACTION_VIEW, uri))
}

private fun Context.safeStart(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (e: ActivityNotFoundException) {
    false
}

package com.voluntariado.app

import android.content.Context

class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences("voluntariado_session", Context.MODE_PRIVATE)

    fun guardarSesion(token: String, nombre: String, correo: String, rol: String) {
        prefs.edit()
            .putString("token", token)
            .putString("nombre", nombre)
            .putString("correo", correo)
            .putString("rol", rol)
            .apply()
    }

    fun obtenerToken(): String? = prefs.getString("token", null)

    fun obtenerNombreUsuario(): String? = prefs.getString("nombre", null)

    fun obtenerRol(): String = prefs.getString("rol", "VOLUNTARIO") ?: "VOLUNTARIO"

    fun esAdmin(): Boolean = obtenerRol().equals("ADMIN", ignoreCase = true)

    fun estaLogueado(): Boolean = !obtenerToken().isNullOrBlank()

    fun cerrarSesion() {
        prefs.edit().clear().apply()
    }
}
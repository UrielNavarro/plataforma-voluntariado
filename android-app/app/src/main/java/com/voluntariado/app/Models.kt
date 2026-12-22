package com.voluntariado.app

import com.google.gson.annotations.SerializedName

data class Ubicacion(
    val ciudad: String,
    val estado: String
)

data class Convocatoria(
    val id: String? = null,
    val titulo: String,
    val descripcion: String,
    val organizacion: String,
    val categoria: String,
    val ubicacion: Ubicacion,
    val fecha: String,
    @SerializedName("duracion_horas") val duracionHoras: Int,
    @SerializedName("voluntarios_requeridos") val voluntariosRequeridos: Int,
    @SerializedName("voluntarios_registrados") val voluntariosRegistrados: Int = 0,
    val estado: String
)

data class Usuario(
    val id: String? = null,
    val nombre: String,
    val correo: String,
    val rol: String = "VOLUNTARIO"
)

data class RegistroRequest(
    val nombre: String,
    val correo: String,
    val password: String
)

data class LoginRequest(
    val correo: String,
    val password: String
)

data class AuthResponse(
    val token: String,
    val usuario: Usuario
)

data class EstadoInscripcion(
    val inscrito: Boolean
)
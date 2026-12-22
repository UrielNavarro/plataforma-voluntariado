package com.voluntariado.app

import retrofit2.Call
import retrofit2.http.*

interface ApiService {

    @POST("api/usuarios/login")
    fun login(@Body request: LoginRequest): Call<AuthResponse>

    @POST("api/usuarios/registro")
    fun registrarUsuario(@Body request: RegistroRequest): Call<AuthResponse>

    @GET("api/convocatorias")
    fun obtenerTodas(): Call<List<Convocatoria>>

    @GET("api/convocatorias/{id}")
    fun obtenerPorId(@Path("id") id: String): Call<Convocatoria>

    @GET("api/convocatorias/categoria/{categoria}")
    fun filtrarPorCategoria(@Path("categoria") categoria: String): Call<List<Convocatoria>>

    @POST("api/convocatorias")
    fun crearConvocatoria(@Body convocatoria: Convocatoria): Call<Convocatoria>

    @PUT("api/convocatorias/{id}")
    fun actualizarConvocatoria(@Path("id") id: String, @Body convocatoria: Convocatoria): Call<Convocatoria>

    @DELETE("api/convocatorias/{id}")
    fun eliminarConvocatoria(@Path("id") id: String): Call<Void>

    @GET("api/convocatorias/{id}/inscripcion")
    fun consultarInscripcion(@Path("id") id: String): Call<EstadoInscripcion>

    @POST("api/convocatorias/{id}/inscripcion")
    fun inscribir(@Path("id") id: String): Call<Convocatoria>

    @DELETE("api/convocatorias/{id}/inscripcion")
    fun cancelarInscripcion(@Path("id") id: String): Call<Convocatoria>
}
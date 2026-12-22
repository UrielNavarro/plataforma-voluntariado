package com.voluntariado.app

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.voluntariado.app.databinding.ActivityDetalleBinding
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DetalleActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetalleBinding
    private lateinit var session: SessionManager
    private var convocatoriaId: String? = null
    private var convocatoriaActual: Convocatoria? = null
    private var estoyInscrito = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetalleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        session = SessionManager(this)
        convocatoriaId = intent.getStringExtra("CONV_ID")

        val visAdmin = if (session.esAdmin()) View.VISIBLE else View.GONE
        binding.btnIrEditar.visibility = visAdmin
        binding.btnEliminar.visibility = visAdmin

        binding.btnInscribirme.setOnClickListener {
            convocatoriaId?.let { id ->
                if (estoyInscrito) cancelarInscripcion(id) else inscribirse(id)
            }
        }

        binding.btnIrEditar.setOnClickListener {
            val intent = Intent(this, FormConvocatoriaActivity::class.java)
            intent.putExtra("CONV_ID", convocatoriaId)
            startActivity(intent)
        }

        binding.btnEliminar.setOnClickListener {
            convocatoriaId?.let { confirmarEliminacion(it) }
        }

        binding.btnVolver.setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        convocatoriaId?.let {
            cargarDetalle(it)
            cargarEstadoInscripcion(it)
        }
    }

    private fun cargarDetalle(id: String) {
        RetrofitClient.api.obtenerPorId(id).enqueue(object : Callback<Convocatoria> {
            override fun onResponse(call: Call<Convocatoria>, response: Response<Convocatoria>) {
                val c = response.body() ?: return
                convocatoriaActual = c
                renderizar(c)
            }

            override fun onFailure(call: Call<Convocatoria>, t: Throwable) {
                Toast.makeText(this@DetalleActivity, "No se pudo cargar el detalle", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun cargarEstadoInscripcion(id: String) {
        RetrofitClient.api.consultarInscripcion(id).enqueue(object : Callback<EstadoInscripcion> {
            override fun onResponse(call: Call<EstadoInscripcion>, response: Response<EstadoInscripcion>) {
                if (manejarSesionExpirada(response.code())) return
                val estado = response.body() ?: return
                estoyInscrito = estado.inscrito
                convocatoriaActual?.let { actualizarBotonInscripcion(it) }
            }

            override fun onFailure(call: Call<EstadoInscripcion>, t: Throwable) {}
        })
    }

    private fun renderizar(c: Convocatoria) {
        with(binding) {
            tvDetTitulo.text = c.titulo
            tvDetOrgCategoria.text = "${c.organizacion} • ${c.categoria}"
            tvDetDescripcion.text = c.descripcion
            tvDetUbicacion.text = "Ubicación: ${c.ubicacion.ciudad}, ${c.ubicacion.estado}"
            tvDetFecha.text = "Fecha: ${c.fecha}"
            tvDetDuracion.text = "Duración: ${c.duracionHoras} horas"
            tvDetCupo.text = "Voluntarios: ${c.voluntariosRegistrados} de ${c.voluntariosRequeridos}"
            tvDetEstado.text = "Estatus: ${c.estado.uppercase()}"
        }
        actualizarBotonInscripcion(c)
    }

    private fun actualizarBotonInscripcion(c: Convocatoria) {
        with(binding.btnInscribirme) {
            when {
                estoyInscrito -> {
                    isEnabled = true
                    text = "Cancelar mi inscripción"
                    backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DC3545"))
                }
                c.estado.equals("abierta", ignoreCase = true) && c.voluntariosRegistrados < c.voluntariosRequeridos -> {
                    isEnabled = true
                    text = "Postularme como Voluntario"
                    backgroundTintList = ColorStateList.valueOf(Color.parseColor("#198754"))
                }
                else -> {
                    isEnabled = false
                    text = "Cupo Completo / Cerrada"
                    backgroundTintList = ColorStateList.valueOf(Color.parseColor("#6C757D"))
                }
            }
        }
    }

    private fun inscribirse(id: String) {
        RetrofitClient.api.inscribir(id).enqueue(object : Callback<Convocatoria> {
            override fun onResponse(call: Call<Convocatoria>, response: Response<Convocatoria>) {
                if (manejarSesionExpirada(response.code())) return
                val actualizada = response.body()
                if (response.isSuccessful && actualizada != null) {
                    estoyInscrito = true
                    convocatoriaActual = actualizada
                    renderizar(actualizada)
                    Toast.makeText(this@DetalleActivity, "Inscripción registrada", Toast.LENGTH_SHORT).show()
                } else {
                    val msg = if (response.code() == 409) "Ya estás inscrito o el cupo está lleno"
                    else "No se pudo completar (${response.code()})"
                    Toast.makeText(this@DetalleActivity, msg, Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<Convocatoria>, t: Throwable) {
                Toast.makeText(this@DetalleActivity, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun cancelarInscripcion(id: String) {
        RetrofitClient.api.cancelarInscripcion(id).enqueue(object : Callback<Convocatoria> {
            override fun onResponse(call: Call<Convocatoria>, response: Response<Convocatoria>) {
                if (manejarSesionExpirada(response.code())) return
                val actualizada = response.body()
                if (response.isSuccessful && actualizada != null) {
                    estoyInscrito = false
                    convocatoriaActual = actualizada
                    renderizar(actualizada)
                    Toast.makeText(this@DetalleActivity, "Inscripción cancelada", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@DetalleActivity, "No se pudo cancelar (${response.code()})", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<Convocatoria>, t: Throwable) {
                Toast.makeText(this@DetalleActivity, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun confirmarEliminacion(id: String) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar convocatoria")
            .setMessage("¿Deseas eliminar permanentemente este registro y sus inscripciones?")
            .setPositiveButton("Eliminar") { _, _ -> eliminar(id) }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun eliminar(id: String) {
        RetrofitClient.api.eliminarConvocatoria(id).enqueue(object : Callback<Void> {
            override fun onResponse(call: Call<Void>, response: Response<Void>) {
                if (manejarSesionExpirada(response.code())) return
                if (response.isSuccessful) {
                    Toast.makeText(this@DetalleActivity, "Convocatoria eliminada", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    val msg = if (response.code() == 403) "Requiere rol ADMIN" else "Error (${response.code()})"
                    Toast.makeText(this@DetalleActivity, msg, Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<Void>, t: Throwable) {
                Toast.makeText(this@DetalleActivity, "Error de conexión: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun manejarSesionExpirada(code: Int): Boolean {
        if (code == 401) {
            session.cerrarSesion()
            Toast.makeText(this, "Sesión expirada, inicia sesión de nuevo", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            return true
        }
        return false
    }
}
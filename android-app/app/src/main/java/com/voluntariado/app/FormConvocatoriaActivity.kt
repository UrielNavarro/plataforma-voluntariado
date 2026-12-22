package com.voluntariado.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.voluntariado.app.databinding.ActivityFormConvocatoriaBinding
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class FormConvocatoriaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFormConvocatoriaBinding
    private lateinit var session: SessionManager
    private var editId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        session = SessionManager(this)
        if (!session.esAdmin()) {
            Toast.makeText(this, "Requiere rol ADMIN", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding = ActivityFormConvocatoriaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.etFormRegistrados.visibility = View.GONE

        editId = intent.getStringExtra("CONV_ID")
        if (editId != null) {
            binding.tvFormHeader.text = "Editar Convocatoria"
            binding.btnGuardarForm.text = "Actualizar Convocatoria"
            cargarDatosExistentes(editId!!)
        }

        binding.btnGuardarForm.setOnClickListener { guardar() }
    }

    private fun cargarDatosExistentes(id: String) {
        RetrofitClient.api.obtenerPorId(id).enqueue(object : Callback<Convocatoria> {
            override fun onResponse(call: Call<Convocatoria>, response: Response<Convocatoria>) {
                val c = response.body() ?: return
                with(binding) {
                    etFormTitulo.setText(c.titulo)
                    etFormDescripcion.setText(c.descripcion)
                    etFormOrganizacion.setText(c.organizacion)
                    etFormCategoria.setText(c.categoria)
                    etFormCiudad.setText(c.ubicacion.ciudad)
                    etFormEstadoUbicacion.setText(c.ubicacion.estado)
                    etFormFecha.setText(c.fecha)
                    etFormHoras.setText(c.duracionHoras.toString())
                    etFormRequeridos.setText(c.voluntariosRequeridos.toString())
                    etFormEstado.setText(c.estado)
                }
            }

            override fun onFailure(call: Call<Convocatoria>, t: Throwable) {
                Toast.makeText(this@FormConvocatoriaActivity, "Error al cargar datos", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun guardar() {
        val titulo = binding.etFormTitulo.text.toString().trim()
        val descripcion = binding.etFormDescripcion.text.toString().trim()
        val organizacion = binding.etFormOrganizacion.text.toString().trim()
        val categoria = binding.etFormCategoria.text.toString().trim()
        val requeridos = binding.etFormRequeridos.text.toString().toIntOrNull() ?: 0

        if (titulo.isEmpty() || descripcion.isEmpty() || organizacion.isEmpty() || categoria.isEmpty()) {
            Toast.makeText(this, "Completa todos los campos de texto obligatorios", Toast.LENGTH_SHORT).show()
            return
        }
        if (requeridos <= 0) {
            Toast.makeText(this, "El cupo requerido debe ser mayor a 0", Toast.LENGTH_SHORT).show()
            return
        }

        val convocatoria = Convocatoria(
            id = editId,
            titulo = titulo,
            descripcion = descripcion,
            organizacion = organizacion,
            categoria = categoria,
            ubicacion = Ubicacion(
                ciudad = binding.etFormCiudad.text.toString().trim(),
                estado = binding.etFormEstadoUbicacion.text.toString().trim()
            ),
            fecha = binding.etFormFecha.text.toString().trim(),
            duracionHoras = binding.etFormHoras.text.toString().toIntOrNull() ?: 1,
            voluntariosRequeridos = requeridos,
            estado = binding.etFormEstado.text.toString().trim().ifEmpty { "abierta" }
        )

        val peticion = if (editId == null) {
            RetrofitClient.api.crearConvocatoria(convocatoria)
        } else {
            RetrofitClient.api.actualizarConvocatoria(editId!!, convocatoria)
        }

        peticion.enqueue(object : Callback<Convocatoria> {
            override fun onResponse(call: Call<Convocatoria>, response: Response<Convocatoria>) {
                when {
                    response.code() == 401 -> {
                        session.cerrarSesion()
                        Toast.makeText(this@FormConvocatoriaActivity, "Sesión expirada", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this@FormConvocatoriaActivity, LoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                    }
                    response.code() == 403 -> {
                        Toast.makeText(this@FormConvocatoriaActivity, "Requiere rol ADMIN", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    response.isSuccessful -> {
                        Toast.makeText(this@FormConvocatoriaActivity, "Convocatoria guardada", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    else -> {
                        Toast.makeText(this@FormConvocatoriaActivity, "Error al guardar (${response.code()})", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            override fun onFailure(call: Call<Convocatoria>, t: Throwable) {
                Toast.makeText(this@FormConvocatoriaActivity, "Error de conexión: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }
}
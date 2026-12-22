package com.voluntariado.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.voluntariado.app.databinding.ActivityMainBinding
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: ConvocatoriaAdapter
    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        session = SessionManager(this)
        val nombre = session.obtenerNombreUsuario() ?: "Voluntario"
        binding.tvBienvenida.text = "$nombre • ${session.obtenerRol()}"
        binding.btnNuevaConvocatoria.visibility = if (session.esAdmin()) View.VISIBLE else View.GONE

        adapter = ConvocatoriaAdapter(emptyList()) { convocatoria ->
            val intent = Intent(this, DetalleActivity::class.java)
            intent.putExtra("CONV_ID", convocatoria.id)
            startActivity(intent)
        }

        binding.rvConvocatorias.layoutManager = LinearLayoutManager(this)
        binding.rvConvocatorias.adapter = adapter

        binding.btnFiltrar.setOnClickListener {
            val cat = binding.etFiltroCategoria.text.toString().trim()
            if (cat.isEmpty()) cargarTodas() else filtrarPorCategoria(cat)
        }

        binding.btnTodas.setOnClickListener {
            binding.etFiltroCategoria.setText("")
            cargarTodas()
        }

        binding.btnNuevaConvocatoria.setOnClickListener {
            startActivity(Intent(this, FormConvocatoriaActivity::class.java))
        }

        binding.btnCerrarSesion.setOnClickListener {
            session.cerrarSesion()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        cargarTodas()
    }

    private fun cargarTodas() {
        RetrofitClient.api.obtenerTodas().enqueue(object : Callback<List<Convocatoria>> {
            override fun onResponse(call: Call<List<Convocatoria>>, response: Response<List<Convocatoria>>) {
                response.body()?.let { adapter.actualizarDatos(it) }
            }

            override fun onFailure(call: Call<List<Convocatoria>>, t: Throwable) {
                Toast.makeText(this@MainActivity, "Error de conexión: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun filtrarPorCategoria(categoria: String) {
        RetrofitClient.api.filtrarPorCategoria(categoria).enqueue(object : Callback<List<Convocatoria>> {
            override fun onResponse(call: Call<List<Convocatoria>>, response: Response<List<Convocatoria>>) {
                response.body()?.let {
                    adapter.actualizarDatos(it)
                    Toast.makeText(this@MainActivity, "${it.size} coincidencias", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<List<Convocatoria>>, t: Throwable) {
                Toast.makeText(this@MainActivity, "Error al filtrar: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
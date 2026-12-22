package com.voluntariado.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.voluntariado.app.databinding.ActivityLoginBinding
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        session = SessionManager(this)

        if (session.estaLogueado()) {
            irAlInicio()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener { iniciarSesion() }
        binding.btnRegistrar.setOnClickListener { registrarCuenta() }
    }

    private fun iniciarSesion() {
        val correo = binding.etCorreo.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (correo.isEmpty() || password.isEmpty()) {
            mostrarMensaje("Ingresa correo y contraseña")
            return
        }

        RetrofitClient.api.login(LoginRequest(correo, password))
            .enqueue(object : Callback<AuthResponse> {
                override fun onResponse(call: Call<AuthResponse>, response: Response<AuthResponse>) {
                    val auth = response.body()
                    if (response.isSuccessful && auth != null) {
                        session.guardarSesion(auth.token, auth.usuario.nombre, auth.usuario.correo, auth.usuario.rol)
                        mostrarMensaje("Bienvenido, ${auth.usuario.nombre}")
                        irAlInicio()
                    } else {
                        mostrarMensaje("Correo o contraseña incorrectos")
                    }
                }

                override fun onFailure(call: Call<AuthResponse>, t: Throwable) {
                    mostrarMensaje("Sin conexión con el servidor: ${t.message}")
                }
            })
    }

    private fun registrarCuenta() {
        val nombre = binding.etNombre.text.toString().trim()
        val correo = binding.etCorreo.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (nombre.isEmpty() || correo.isEmpty() || password.length < 6) {
            mostrarMensaje("Completa nombre, correo y contraseña (mínimo 6 caracteres)")
            return
        }

        RetrofitClient.api.registrarUsuario(RegistroRequest(nombre, correo, password))
            .enqueue(object : Callback<AuthResponse> {
                override fun onResponse(call: Call<AuthResponse>, response: Response<AuthResponse>) {
                    val auth = response.body()
                    if (response.isSuccessful && auth != null) {
                        session.guardarSesion(auth.token, auth.usuario.nombre, auth.usuario.correo, auth.usuario.rol)
                        mostrarMensaje("Cuenta creada correctamente")
                        irAlInicio()
                    } else {
                        val msg = if (response.code() == 409) "Ese correo ya está registrado"
                        else "No se pudo completar el registro (${response.code()})"
                        mostrarMensaje(msg)
                    }
                }

                override fun onFailure(call: Call<AuthResponse>, t: Throwable) {
                    mostrarMensaje("Error de red: ${t.message}")
                }
            })
    }

    private fun irAlInicio() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun mostrarMensaje(texto: String) {
        Toast.makeText(this, texto, Toast.LENGTH_SHORT).show()
    }
}
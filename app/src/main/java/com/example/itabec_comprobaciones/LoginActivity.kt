package com.example.itabec_comprobaciones

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import com.example.itabec_comprobaciones.databinding.ActivityLoginBinding
import com.example.itabec_comprobaciones.ui.theme.Prefs
import org.json.JSONObject

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var progressDialog: AlertDialog

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // ------------------------------------------------------------
        // ✔ CREAR UNA SOLA VEZ EL PROGRESSDIALOG
        // ------------------------------------------------------------
        val builder = AlertDialog.Builder(this)
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_progress, null)
        builder.setView(view)
        builder.setCancelable(false)
        progressDialog = builder.create()

        // ✔ Si ya inició sesión antes → saltarse login
        if (Prefs.isLoggedIn(this)) {
            val intent = Intent(this, MainActivity::class.java)
            intent.putExtra("abrirFragment", "inicio")
            startActivity(intent)
            finish()
            return
        }

        // ✔ Autocompletar correo y contraseña
        binding.edtCorreo.setText(Prefs.getCorreo(this))
        binding.edtContra.setText(Prefs.getContra(this))

        // ✔ Botón Iniciar Sesión
        binding.btnIniciarSesion.setOnClickListener {
            val correo = binding.edtCorreo.text.toString().trim()
            val contra = binding.edtContra.text.toString().trim()

            if (correo.isEmpty() || contra.isEmpty()) {
                Toast.makeText(this, "Ingrese usuario y contraseña", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            iniciarSesion(correo, contra)
        }
    }

    // ------------------------------------------------------------
    // ✔ Mostrar ProgressDialog (SIEMPRE desde UI thread)
    // ------------------------------------------------------------
    private fun mostrarProgress() {
        runOnUiThread {
            if (!progressDialog.isShowing) {
                progressDialog.show()
            }
        }
    }

    // ------------------------------------------------------------
    // ✔ Ocultar ProgressDialog
    // ------------------------------------------------------------
    private fun ocultarProgress() {
        runOnUiThread {
            if (progressDialog.isShowing) {
                progressDialog.dismiss()
            }
        }
    }

    // ✔ FUNCIÓN DE LOGIN CON VOLLEY
    private fun iniciarSesion(correo: String, contra: String) {

        mostrarProgress()

        val url =
            "http://sistemasiceet.tamaulipas.gob.mx/wsjc/comprobaciones.php?usuario=$correo&pas=$contra"

        val queue = Volley.newRequestQueue(this)

        val stringRequest = StringRequest(
            Request.Method.GET, url,
            { response ->

                ocultarProgress()

                if (response.isNullOrEmpty() || response.contains("null")) {
                    Toast.makeText(this, "Usuario o contraseña incorrectos", Toast.LENGTH_SHORT).show()
                    return@StringRequest
                }

                try {
                    val json = JSONObject(response)

                    val id = json.getString("id")
                    val email = json.getString("correoelectronico")
                    val nombre = json.getString("nombre")
                    val password = json.getString("contra")
                    val idprograma = json.getString("idprograma")

                    if (id == "0") {
                        Toast.makeText(this, "Usuario no encontrado", Toast.LENGTH_SHORT).show()
                        return@StringRequest
                    }

                    // ✔ Guardar datos en SharedPreferences
                    Prefs.saveUser(this, id, email, nombre, password, idprograma)

                    // ✔ Guardar sesión iniciada
                    Prefs.setLoggedIn(this, true)

                    // Ir a MainActivity
                    val intent = Intent(this, MainActivity::class.java)
                    intent.putExtra("abrirFragment", "inicio")
                    startActivity(intent)
                    finish()

                } catch (e: Exception) {
                    Toast.makeText(this, "Error al procesar respuesta", Toast.LENGTH_SHORT).show()
                }
            },
            {
                ocultarProgress()
                Toast.makeText(this, "Error de conexión con el servidor", Toast.LENGTH_SHORT).show()
            })

        queue.add(stringRequest)
    }
}

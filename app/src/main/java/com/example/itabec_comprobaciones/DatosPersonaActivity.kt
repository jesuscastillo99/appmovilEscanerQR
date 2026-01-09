package com.example.itabec_comprobaciones

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.itabec_comprobaciones.databinding.ActivityDatosBinding

class DatosPersonaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDatosBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDatosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // --- Recuperar datos del QR desde SharedPreferences ---
        val prefs = getSharedPreferences("datos_qr", Context.MODE_PRIVATE)

        val numeroPrograma = prefs.getString("numeroPrograma", "") ?: ""
        val curp = prefs.getString("curp", "") ?: ""
        val folioCheque = prefs.getString("folioCheque", "") ?: ""

        // --- Recuperar URL enviada desde el fragment ---
        val nombreImagen = numeroPrograma + curp + folioCheque
        val urlImagen = "https://nasitabec.tamaulipas.gob.mx/cargas/comprobaciones/$nombreImagen.jpg"
        // --- Mostrar variables QR en el TextView ---
        binding.txtResultado.text =
            "Programa: $numeroPrograma\nCURP: $curp\nFolio: $folioCheque"
        //Toast.makeText(this, urlImagen, Toast.LENGTH_SHORT).show()
        // --- Cargar imagen en el ImageView usando Glide ---
        if (urlImagen.isNotEmpty()) {
            Glide.with(this)
                .load(urlImagen)
                .skipMemoryCache(true)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .placeholder(android.R.color.darker_gray)
                .error(android.R.color.holo_red_dark)
                .into(binding.imgResultado)
        }

        //Botón para cerrar y mandar al inicio
        binding.btnCerrar.setOnClickListener{
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }

        binding.btnTomarfoto2.setOnClickListener {
            val intent = Intent(this, FotoActivity::class.java)
            startActivity(intent)
        }

    }
}

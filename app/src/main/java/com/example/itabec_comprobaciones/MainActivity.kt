package com.example.itabec_comprobaciones

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.itabec_comprobaciones.databinding.ActivityMainBinding
import com.example.itabec_comprobaciones.fragments.CapturarqrFragment
import com.example.itabec_comprobaciones.fragments.InicioFragment
import com.example.itabec_comprobaciones.ui.theme.Prefs


class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)


        // RECIBIR EL FRAGMENT A ABRIR DESDE LOGIN

        val abrirFragment = intent.getStringExtra("abrirFragment")

        if (abrirFragment == "inicio") {
            loadFragment(InicioFragment())
        } else {
            // Si no viene nada en el intent, carga InicioFragment por default
            loadFragment(InicioFragment())
        }


        // CONFIGURACIÓN DEL MENÚ INFERIOR

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.menu_inicio -> {
                    loadFragment(InicioFragment())
                    true
                }
                R.id.menu_foto -> {
                    loadFragment(CapturarqrFragment())
                    true
                }
                R.id.menu_cerrar_sesion -> {
                    // Borrar sesión guardada
                    Prefs.setLoggedIn(this, false)

                    // Regresar al LoginActivity y limpiar todas las activities abiertas
                    val intent = Intent(this, LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)

                    true
                }
                else -> false
            }
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}

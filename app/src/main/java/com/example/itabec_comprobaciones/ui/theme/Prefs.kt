package com.example.itabec_comprobaciones.ui.theme
import android.content.Context

object Prefs {

    private const val PREF_NAME = "login_prefs"
    private const val KEY_ID = "id"
    private const val KEY_CORREO = "correo"
    private const val KEY_NOMBRE = "nombre"
    private const val KEY_CONTRA = "contra"
    private const val KEY_IDPROGRAMA = "idprograma"
    private const val KEY_LOGGED = "logged"

    fun saveUser(context: Context, id: String, correo: String, nombre: String, contra: String, idprograma: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ID, id)
            .putString(KEY_CORREO, correo)
            .putString(KEY_NOMBRE, nombre)
            .putString(KEY_CONTRA, contra)
            .putString(KEY_IDPROGRAMA, idprograma)
            .apply()
    }

    fun getId(context: Context): String? {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ID, null)
    }

    fun getCorreo(context: Context): String? {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CORREO, null)
    }

    fun getNombre(context: Context): String? {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_NOMBRE, null)
    }

    fun getContra(context: Context): String? {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CONTRA, null)
    }

    fun getIdPrograma(context: Context): String? {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_IDPROGRAMA, null)
    }

    fun setLoggedIn(context: Context, value: Boolean) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_LOGGED, value)
            .apply()
    }

    fun isLoggedIn(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_LOGGED, false)
    }

    fun logout(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }


}
package com.example.itabec_comprobaciones

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.itabec_comprobaciones.databinding.ActivityFotoBinding
import com.example.itabec_comprobaciones.network.RetrofitClient
import com.example.itabec_comprobaciones.ui.theme.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.view.LayoutInflater

class FotoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFotoBinding
    private var imageCapture: ImageCapture? = null
    private var useFrontCamera = false
    private lateinit var progressDialog: AlertDialog
    private val permisoCamara =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
            if (ok) iniciarCamara()
            else Toast.makeText(this, "Permiso de cámara denegado", Toast.LENGTH_SHORT).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFotoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val builder = AlertDialog.Builder(this)
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_progress, null)
        builder.setView(view)
        builder.setCancelable(false)
        progressDialog = builder.create()


        if (tienePermiso()) iniciarCamara()
        else permisoCamara.launch(Manifest.permission.CAMERA)

        binding.btntomarfoto.setOnClickListener {
            // Bloquear el botón para evitar doble click
            binding.btntomarfoto.isEnabled = false
            binding.btntomarfoto.postDelayed({
                binding.btntomarfoto.isEnabled = true   // 🔓 Se vuelve a activar después de 1.5 segundos
            }, 1500)

            tomarFoto()
        }

        binding.btnVoltearCamara.setOnClickListener {
            useFrontCamera = !useFrontCamera
            iniciarCamara()
        }
    }


    // ✔ Mostrar ProgressDialog (SIEMPRE desde UI thread)

    private fun mostrarProgress() {
        runOnUiThread {
            if (!progressDialog.isShowing) {
                progressDialog.show()
            }
        }
    }


    // ✔ Ocultar ProgressDialog

    private fun ocultarProgress() {
        runOnUiThread {
            if (progressDialog.isShowing) {
                progressDialog.dismiss()
            }
        }
    }

    private fun tienePermiso(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    // ================================
    //  INICIO DE CÁMARA
    // ================================
    private fun iniciarCamara() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({

            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }

            imageCapture = ImageCapture.Builder()
                .setTargetRotation(binding.previewView.display.rotation)
                .build()

            val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
            else CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    selector,
                    preview,
                    imageCapture
                )
            } catch (e: Exception) {
                Toast.makeText(this, "Error cámara: ${e.message}", Toast.LENGTH_SHORT).show()
            }

        }, ContextCompat.getMainExecutor(this))
    }

    // ================================
    //  TOMAR FOTO
    // ================================
    private fun tomarFoto() {
        val captura = imageCapture ?: return

        val archivo = File(
            cacheDir,
            "temp_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(System.currentTimeMillis())}.jpg"
        )

        val outputOptions = ImageCapture.OutputFileOptions.Builder(archivo).build()

        captura.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {

                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    lifecycleScope.launch {
                        val compressedPath = comprimirImagen(archivo.absolutePath)
                        subirComprobanteUnificado(archivo.absolutePath)
                    }
                }

                override fun onError(e: ImageCaptureException) {
                    Toast.makeText(this@FotoActivity, "Error al tomar foto: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private suspend fun comprimirImagen(originalPath: String): String =
        withContext(Dispatchers.IO) {

            val originalFile = File(originalPath)
            val bitmap = BitmapFactory.decodeFile(originalFile.absolutePath)

            // Comprimir calidad (0-100)
            val compressedFile = File(
                cacheDir,
                "compressed_${System.currentTimeMillis()}.jpg"
            )

            val outputStream = compressedFile.outputStream()

            // Ajustar calidad (50 es buena calidad y buen tamaño)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 55, outputStream)

            outputStream.flush()
            outputStream.close()

            return@withContext compressedFile.absolutePath
        }

    // ================================
    //  SUBIR ARCHIVO POR RETROFIT
    //  (ADAPTADO DE TU CÓDIGO ORIGINAL)
    // ================================
    private suspend fun subirComprobanteUnificado(imagePath: String) = withContext(Dispatchers.IO) {

        // Deshabilitar botón
        withContext(Dispatchers.Main) {
            binding.btntomarfoto.isEnabled = false
            mostrarProgress()
        }

        // Recuperar datos del QR guardados en SharedPreferences
        val prefs = getSharedPreferences("datos_qr", MODE_PRIVATE)
        val numero = prefs.getString("numeroPrograma", null)
        val curp = prefs.getString("curp", null)
        val folio = prefs.getString("folioCheque", null)

        if (numero == null || curp == null || folio == null) {
            withContext(Dispatchers.Main) {
                Toast.makeText(this@FotoActivity, "Datos QR no encontrados", Toast.LENGTH_SHORT).show()
                ocultarProgress()
                binding.btntomarfoto.isEnabled = true
            }
            return@withContext
        }

        // Helpers
        fun String.toRequestBody() = RequestBody.create(MultipartBody.FORM, this)

        val programaRB = numero.toRequestBody()
        val curpRB = curp.toRequestBody()
        val chequeRB = folio.toRequestBody()
        val usuarioRB = Prefs.getId(this@FotoActivity).toString().toRequestBody()
        // Foto
        val imgFile = File(imagePath)
        if (!imgFile.exists()) {
            withContext(Dispatchers.Main) {
                Toast.makeText(this@FotoActivity, "Imagen no encontrada", Toast.LENGTH_SHORT).show()
                ocultarProgress()
                binding.btntomarfoto.isEnabled = true
            }
            return@withContext
        }

        val reqImg = RequestBody.create("image/jpeg".toMediaTypeOrNull(), imgFile)
        val fotoPart = MultipartBody.Part.createFormData(
            "foto",
            "${numero}${curp}${folio}.jpg",
            reqImg
        )

        try {
            val response = RetrofitClient.instance.subirComprobante(
                programaRB,
                curpRB,
                chequeRB,
                usuarioRB,
                fotoPart
            )

            if (response.isSuccessful) {
                val json = response.body()?.string()
                val jsonObj = JSONObject(json)
                val mensaje = jsonObj.optString("MENSAJE",
                    jsonObj.optString("mensaje", json ?: "Respuesta inesperada")
                )

                withContext(Dispatchers.Main) {
                    ocultarProgress()
                    AlertDialog.Builder(this@FotoActivity)
                        .setTitle("Confirmación")
                        .setMessage(mensaje)
                        .setPositiveButton("Aceptar") { _, _ ->

                            val intent = Intent(this@FotoActivity, DatosPersonaActivity::class.java)
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                            startActivity(intent)
                            finish()
                        }
                        .show()
                    binding.btntomarfoto.isEnabled = true
                }

            } else {
                withContext(Dispatchers.Main) {
                    ocultarProgress()
                    Toast.makeText(
                        this@FotoActivity,
                        "Error: ${response.errorBody()?.string()}",
                        Toast.LENGTH_SHORT
                    ).show()

                    binding.btntomarfoto.isEnabled = true
                }
            }

        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                ocultarProgress()
                Toast.makeText(this@FotoActivity, "Excepción: ${e.message}", Toast.LENGTH_SHORT).show()
                binding.btntomarfoto.isEnabled = true
            }
        }
    }
}

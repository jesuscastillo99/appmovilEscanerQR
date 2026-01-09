package com.example.itabec_comprobaciones.fragments

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.itabec_comprobaciones.DatosPersonaActivity
import com.example.itabec_comprobaciones.FotoActivity
import com.example.itabec_comprobaciones.MainActivity
import com.example.itabec_comprobaciones.R
import com.example.itabec_comprobaciones.databinding.FragmentCapturarqrBinding
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.ExecutorService
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class CapturarqrFragment : Fragment() {

    private var _binding: FragmentCapturarqrBinding? = null
    private val binding get() = _binding!!

    private val cameraExecutor by lazy { Executors.newSingleThreadExecutor() }
    private var analyzingQR = false // Solo se activa al presionar el botón
    private val CAMERA_PERMISSION = Manifest.permission.CAMERA

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCapturarqrBinding.inflate(inflater, container, false)
        permitirCertificadosNoConfiables()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Verificar permisos
        if (hasCameraPermission()) startCamera()
        else requestPermissions(arrayOf(CAMERA_PERMISSION), 101)

        binding.btnEscanear.setOnClickListener {
            if (analyzingQR) return@setOnClickListener  // Evita que vuelva a entrar

            analyzingQR = true
            binding.btnEscanear.isEnabled = false
            binding.btnEscanear.text = "Escaneando..."
        }
    }

    private fun hasCameraPermission(): Boolean {
        return ActivityCompat.checkSelfPermission(
            requireContext(),
            CAMERA_PERMISSION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }

            val barcodeScanner = BarcodeScanning.getClient()

            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                if (!analyzingQR) {
                    imageProxy.close()
                    return@setAnalyzer
                }

                val mediaImage = imageProxy.image
                if (mediaImage != null) {
                    val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

                    barcodeScanner.process(image)
                        .addOnSuccessListener { barcodes ->
                            for (barcode in barcodes) {
                                val raw = barcode.rawValue ?: continue
                                analyzingQR = false // Evitar múltiples lecturas
                                imageProxy.close()
                                processQR(raw)
                                return@addOnSuccessListener
                            }
                        }
                        .addOnFailureListener {
                            Toast.makeText(requireContext(), "Error leyendo QR", Toast.LENGTH_SHORT).show()
                        }
                        .addOnCompleteListener {
                            imageProxy.close()
                        }
                }
            }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    viewLifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error iniciando cámara", Toast.LENGTH_SHORT).show()
            }

        }, ContextCompat.getMainExecutor(requireContext()))
    }

    private fun processQR(rawText: String) {
        val parts = rawText.split("-")

        if (parts.size != 3) {
            Toast.makeText(requireContext(), "Formato QR inválido", Toast.LENGTH_SHORT).show()
            return
        }

        val numeroPrograma = parts[0]
        val curp = parts[1]
        val folioCheque = parts[2]

        // Guardar en SharedPreferences
        val prefs = requireContext().getSharedPreferences("datos_qr", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("numeroPrograma", numeroPrograma)
            .putString("curp", curp)
            .putString("folioCheque", folioCheque)
            .apply()

        // Construir nombre de imagen
        val nombreImagen = numeroPrograma + curp + folioCheque + ".jpg"

        // URL completa del NAS
        val url = "https://nasitabec.tamaulipas.gob.mx/cargas/comprobaciones/$nombreImagen"

        // Revisar si la imagen existe (HEAD request)
        Thread {
                try {
                    val connection = URL(url).openConnection() as HttpsURLConnection
                    connection.requestMethod = "GET"
                    connection.connectTimeout = 3000
                    connection.readTimeout = 3000

                    val code = connection.responseCode

                    if (code == 200) {

                        requireActivity().runOnUiThread {
                            //Volver a habilitar el botón de escaneo
                            analyzingQR = false
                            binding.btnEscanear.isEnabled = true
                            binding.btnEscanear.text = getString(R.string.txt_caqr_escanear)

                            //Cuando se encuentra la imagen se cargan los datos en la siguiente activity
                            Toast.makeText(requireContext(), "Imagen encontrada", Toast.LENGTH_SHORT).show()
                            val intent = Intent(requireContext(), DatosPersonaActivity::class.java)
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            startActivity(intent)
                        }
                    } else {
                        requireActivity().runOnUiThread {
                            //Volver a habilitar el botón de escaneo
                            analyzingQR = false
                            binding.btnEscanear.isEnabled = true
                            binding.btnEscanear.text = getString(R.string.txt_caqr_escanear)

                            //Cuando no se encuentra la imagen se manda a tomar la foto
                            Toast.makeText(requireContext(), "Imagen no encontrada", Toast.LENGTH_SHORT).show()
                            val intent = Intent(requireContext(), FotoActivity::class.java)
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            startActivity(intent)
                        }
                    }

                    connection.disconnect()

                } catch (e: Exception) {
                    requireActivity().runOnUiThread {
                        Toast.makeText(requireContext(), "Error al verificar imagen", Toast.LENGTH_SHORT).show()
                    }
                }

        }.start()
    }

    @Suppress("CustomX509TrustManager")
    private fun permitirCertificadosNoConfiables() {
        try {
            val trustAllCerts = arrayOf<TrustManager>(
                object : X509TrustManager {
                    override fun getAcceptedIssuers(): Array<java.security.cert.X509Certificate> = arrayOf()
                    override fun checkClientTrusted(chain: Array<java.security.cert.X509Certificate>, authType: String) {}
                    override fun checkServerTrusted(chain: Array<java.security.cert.X509Certificate>, authType: String) {}
                }
            )

            val sc = SSLContext.getInstance("SSL")
            sc.init(null, trustAllCerts, java.security.SecureRandom())
            HttpsURLConnection.setDefaultSSLSocketFactory(sc.socketFactory)
            HttpsURLConnection.setDefaultHostnameVerifier { _, _ -> true }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

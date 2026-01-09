package com.example.itabec_comprobaciones.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.example.itabec_comprobaciones.databinding.FragmentInicioBinding
import com.example.itabec_comprobaciones.ui.theme.Prefs
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.utils.ColorTemplate

class InicioFragment : Fragment() {

    private var _binding: FragmentInicioBinding? = null
    private val binding get() = _binding!!


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentInicioBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        obtenerDatosDelWebService()
    }


    private fun obtenerDatosDelWebService() {
        val nombre = Prefs.getNombre(requireContext())
        val idUsuario = Prefs.getId(requireContext())
        val idPrograma = Prefs.getIdPrograma(requireContext())

        val url =
            "http://sistemasiceet.tamaulipas.gob.mx/wsjc/comprobaciones.php?idus=$idUsuario&idp=$idPrograma"

        val queue = Volley.newRequestQueue(requireContext())

        val request = JsonObjectRequest(
            Request.Method.GET,
            url,
            null,
            { response ->
                try {
                    val total = response.getInt("total")
                    val totalSubidos = response.getInt("totalsubidos")
                    val subidosU = response.getInt("subidosu")


                    binding.txtNombre.setText(nombre)
                    binding.txtCantidadSubida.setText(subidosU.toString())

                    cargarGrafica(total, totalSubidos)

                } catch (e: Exception) {
                    Toast.makeText(requireContext(), "Error al procesar datos", Toast.LENGTH_LONG)
                        .show()
                }
            },
            { error ->
                Toast.makeText(
                    requireContext(),
                    "Error al conectar con el servidor: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        )

        queue.add(request)
    }


    private fun cargarGrafica(totalBecas: Int, escaneadas: Int) {

        val restantes = totalBecas - escaneadas

        val entries = ArrayList<PieEntry>()
        entries.add(PieEntry(escaneadas.toFloat(), "Escaneadas"))
        entries.add(PieEntry(restantes.toFloat(), "Restantes"))

        val dataSet = PieDataSet(entries, "")
        dataSet.sliceSpace = 3f
        dataSet.selectionShift = 5f
        dataSet.colors = listOf(
            ColorTemplate.MATERIAL_COLORS[0],
            ColorTemplate.MATERIAL_COLORS[1]
        )

        val data = PieData(dataSet)
        data.setDrawValues(true)
        data.setValueTextSize(12f)

        binding.pieChart.apply {

            this.data = data

            maxAngle = 180f
            rotationAngle = 180f
            isRotationEnabled = false
            // AQUÍ CAMBIAS EL COLOR DE LOS LABELS ("Escaneadas", "Restantes")
            setEntryLabelColor(android.graphics.Color.BLACK)
            setUsePercentValues(false)
            description.isEnabled = false
            legend.isEnabled = false
            holeRadius = 60f
            transparentCircleRadius = 65f

            animateY(1400, Easing.EaseInOutQuad)

            invalidate()
        }
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

package com.example.itabec_comprobaciones.network

import com.android.volley.NetworkResponse
import com.android.volley.Request
import com.android.volley.Response
import com.android.volley.toolbox.HttpHeaderParser
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.collections.HashMap
import com.android.volley.AuthFailureError

open class VolleyMultipartRequest(
    method: Int,
    url: String,
    private val listener: Response.Listener<NetworkResponse>,
    private val errorListener: Response.ErrorListener
) : Request<NetworkResponse>(method, url, errorListener) {

    private var headers: MutableMap<String, String> = HashMap()

    override fun getHeaders(): MutableMap<String, String> {
        return headers
    }

    override fun parseNetworkResponse(response: NetworkResponse?): Response<NetworkResponse> {
        return try {
            Response.success(response, HttpHeaderParser.parseCacheHeaders(response))
        } catch (e: Exception) {
            Response.error(null)
        }
    }

    override fun deliverResponse(response: NetworkResponse?) {
        listener.onResponse(response)
    }

    @Throws(AuthFailureError::class)
    override fun getBodyContentType(): String {
        return "multipart/form-data;boundary=$boundary"
    }

    override fun getBody(): ByteArray {
        val bos = ByteArrayOutputStream()
        try {
            // Parámetros texto
            val params = getParams()
            if (params != null && params.isNotEmpty()) {
                for ((key, value) in params) {
                    bos.write(buildTextPart(key, value))
                }
            }

            // Parámetro foto
            val data = getFileUploads()
            if (data != null && data.isNotEmpty()) {
                for ((key, value) in data) {
                    bos.write(buildFilePart(key, value.fileName, value.data))
                }
            }

            bos.write(endBoundary)
        } catch (e: IOException) {
            e.printStackTrace()
        }

        return bos.toByteArray()
    }

    open fun getFileUploads(): Map<String, DataPart>? = null

    override fun getParams(): MutableMap<String, String>? = HashMap()

    private val boundary = "apiclient-" + System.currentTimeMillis()
    private val lineEnd = "\r\n"
    private val twoHyphens = "--"
    private val endBoundary = "$twoHyphens$boundary$twoHyphens$lineEnd".toByteArray()

    @Throws(IOException::class)
    private fun buildTextPart(paramName: String, value: String): ByteArray {
        val part = StringBuilder()
        part.append(twoHyphens + boundary + lineEnd)
        part.append("Content-Disposition: form-data; name=\"$paramName\"$lineEnd")
        part.append("Content-Type: text/plain; charset=UTF-8$lineEnd")
        part.append(lineEnd)
        part.append(value + lineEnd)
        return part.toString().toByteArray()
    }

    @Throws(IOException::class)
    private fun buildFilePart(paramName: String, fileName: String, data: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream()
        bos.write((twoHyphens + boundary + lineEnd).toByteArray())
        bos.write("Content-Disposition: form-data; name=\"$paramName\"; filename=\"$fileName\"$lineEnd".toByteArray())
        bos.write("Content-Type: image/jpeg$lineEnd".toByteArray())
        bos.write(lineEnd.toByteArray())
        bos.write(data)
        bos.write(lineEnd.toByteArray())
        return bos.toByteArray()
    }

    data class DataPart(val fileName: String, val data: ByteArray)
}
package com.example.itabec_comprobaciones.network

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface ApiService {

    @Multipart
    @POST("cargas/subircomprobacion.php")
    suspend fun subirComprobante(
        @Part("programa") programa: RequestBody,
        @Part("curp") curp: RequestBody,
        @Part("cheque") cheque: RequestBody,
        @Part("usuario") usuario: RequestBody,
        @Part foto: MultipartBody.Part
    ): Response<ResponseBody>
}

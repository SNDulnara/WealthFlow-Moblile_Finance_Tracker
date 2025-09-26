package com.example.wealthflow

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Path

interface ExchangeRateAPI {
    @GET("v6/latest/{base}")
    fun getExchangeRate(@Path("base") base: String): Call<ExchangeRateResponse>

}

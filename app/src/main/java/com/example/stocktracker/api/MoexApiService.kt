package com.example.stocktracker.api

import com.example.stocktracker.model.MoexResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface MoexApiService {
    @GET("iss/engines/stock/markets/shares/boards/TQBR/securities.json")
    suspend fun getSecurities(
        @Query("securities") tickers: String? = null,
        @Query("iss.meta") meta: String = "off",
        @Query("iss.only") only: String = "marketdata"
    ): MoexResponse

    // Запрос курса USD/RUB (валютный рынок, инструмент USDRUB_TOM)
    @GET("iss/engines/currency/markets/selt/boards/CETS/securities.json")
    suspend fun getCurrencyRate(
        @Query("securities") securities: String = "USDRUB_TOM",
        @Query("iss.meta") meta: String = "off",
        @Query("iss.only") only: String = "marketdata"
    ): MoexResponse
}
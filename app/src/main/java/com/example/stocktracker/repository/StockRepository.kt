package com.example.stocktracker.repository

import com.example.stocktracker.api.MoexRetrofitClient
import com.example.stocktracker.model.MoexResponse
import com.example.stocktracker.model.StockItem

class StockRepository {
    suspend fun fetchStocks(tickers: Set<String>): List<StockItem> {
        if (tickers.isEmpty()) return emptyList()
        val tickersParam = tickers.joinToString(",")
        val response: MoexResponse = MoexRetrofitClient.apiService.getSecurities(tickers = tickersParam)

        val columns = response.marketdata.columns
        val data = response.marketdata.data

        val secIdIndex = columns.indexOf("SECID")
        val lastIndex = columns.indexOf("LAST")
        val changeIndex = columns.indexOf("CHANGE")

        if (secIdIndex == -1 || lastIndex == -1 || changeIndex == -1) return emptyList()

        val stocks = mutableListOf<StockItem>()
        for (row in data) {
            try {
                val ticker = row[secIdIndex] as? String ?: continue
                if (ticker !in tickers) continue
                val price = (row[lastIndex] as? Double) ?: (row[lastIndex] as? Number)?.toDouble() ?: continue
                val change = (row[changeIndex] as? Double) ?: (row[changeIndex] as? Number)?.toDouble() ?: continue
                stocks.add(StockItem(ticker = ticker, price = price, change = change))
            } catch (_: Exception) {}
        }
        return stocks
    }

    // Новый метод для курса USD/RUB с валютного рынка MOEX
    suspend fun fetchUsdRate(): Double {
        // используем отдельный эндпоинт для валютных пар
        val response = MoexRetrofitClient.apiService.getCurrencyRate()
        val columns = response.marketdata.columns
        val data = response.marketdata.data
        val lastIndex = columns.indexOf("LAST")
        if (lastIndex == -1) return 0.0
        // обычно одна строка
        if (data.isNotEmpty()) {
            val row = data[0]
            return (row[lastIndex] as? Double) ?: 0.0
        }
        return 0.0
    }
}
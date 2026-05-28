package com.example.stocktracker.model

// Ответ от MOEX ISS
data class MoexResponse(
    val marketdata: MarketdataBlock
)

// Блок с колонками и данными
data class MarketdataBlock(
    val columns: List<String>,
    val data: List<List<Any?>>
)

// Наш внутренний объект для таблицы (тикер, цена, изменение)
data class StockItem(
    val ticker: String,
    val price: Double,
    val change: Double
)
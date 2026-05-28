package com.example.stocktracker.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.stocktracker.R
import com.example.stocktracker.databinding.ItemStockBinding
import com.example.stocktracker.model.StockItem

class StockAdapter(
    private var stocks: List<StockItem>,
    private val onItemLongClick: (StockItem) -> Unit,
    private var currency: String = "RUB",
    private var usdRate: Double = 75.0
) : RecyclerView.Adapter<StockAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemStockBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemStockBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val stock = stocks[position]
        holder.binding.tickerText.text = stock.ticker

        // Конвертация цены в выбранную валюту
        val price = if (currency == "USD") stock.price / usdRate else stock.price
        val change = if (currency == "USD") stock.change / usdRate else stock.change
        val currencySymbol = if (currency == "USD") "$" else "₽"

        holder.binding.priceText.text = String.format("%.2f %s", price, currencySymbol)

        val changeText = holder.binding.changeText
        val arrow = if (change >= 0) "▲" else "▼"
        val color = if (change >= 0)
            ContextCompat.getColor(holder.binding.root.context, android.R.color.holo_green_dark)
        else
            ContextCompat.getColor(holder.binding.root.context, android.R.color.holo_red_dark)

        changeText.text = "$arrow ${String.format("%.2f %s", change, currencySymbol)}"
        changeText.setTextColor(color)

        // Подсветка строки
        val bgColor = if (change >= 0)
            ContextCompat.getColor(holder.binding.root.context, R.color.green_light)
        else
            ContextCompat.getColor(holder.binding.root.context, R.color.red_light)
        holder.binding.rowLayout.setBackgroundColor(bgColor)

        holder.binding.root.setOnLongClickListener {
            onItemLongClick(stock)
            true
        }
    }

    override fun getItemCount(): Int = stocks.size

    fun updateData(newStocks: List<StockItem>) {
        this.stocks = newStocks
        notifyDataSetChanged()
    }

    // Метод для обновления валюты без перезагрузки данных
    fun updateCurrency(currency: String, usdRate: Double) {
        this.currency = currency
        this.usdRate = usdRate
        notifyDataSetChanged()
    }
}
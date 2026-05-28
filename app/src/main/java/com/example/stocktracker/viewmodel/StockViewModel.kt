package com.example.stocktracker.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.stocktracker.model.StockItem
import com.example.stocktracker.repository.StockRepository
import kotlinx.coroutines.launch

class StockViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StockRepository()
    private val prefs = application.getSharedPreferences("stock_prefs", Context.MODE_PRIVATE)

    // Тикеры
    private val _selectedTickers = MutableLiveData<Set<String>>(loadSavedTickers())
    val selectedTickers: LiveData<Set<String>> get() = _selectedTickers

    // Котировки (всегда в рублях, конвертация происходит в адаптере)
    private val _stocks = MutableLiveData<List<StockItem>>()
    val stocks: LiveData<List<StockItem>> get() = _stocks

    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> get() = _loading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> get() = _error

    // Сортировка
    enum class SortField { TICKER, PRICE, CHANGE }
    enum class SortOrder { ASC, DESC }

    private var currentSortField = SortField.TICKER
    private var currentSortOrder = SortOrder.ASC

    private val _sortField = MutableLiveData(SortField.TICKER)
    val sortField: LiveData<SortField> get() = _sortField
    private val _sortOrder = MutableLiveData(SortOrder.ASC)
    val sortOrder: LiveData<SortOrder> get() = _sortOrder

    // Курс USD/RUB
    private val _usdRate = MutableLiveData(75.0) // значение по умолчанию
    val usdRate: LiveData<Double> get() = _usdRate

    init {
        if (_selectedTickers.value?.isNotEmpty() == true) {
            loadStocks()
        }
        // При старте можно загрузить курс
        fetchUsdRate()
    }

    fun addTicker(ticker: String) {
        val current = _selectedTickers.value?.toMutableSet() ?: mutableSetOf()
        if (current.add(ticker.uppercase())) {
            _selectedTickers.value = current
            saveTickers(current)
            loadStocks()
        }
    }

    fun removeTicker(ticker: String) {
        val current = _selectedTickers.value?.toMutableSet() ?: return
        if (current.remove(ticker.uppercase())) {
            _selectedTickers.value = current
            saveTickers(current)
            loadStocks()
        }
    }

    fun refreshStocks() {
        loadStocks()
    }

    fun sortStocks(field: SortField) {
        if (currentSortField == field) {
            currentSortOrder = if (currentSortOrder == SortOrder.ASC) SortOrder.DESC else SortOrder.ASC
        } else {
            currentSortField = field
            currentSortOrder = SortOrder.ASC
        }
        _sortField.value = currentSortField
        _sortOrder.value = currentSortOrder
        applySort()
    }

    fun fetchUsdRate() {
        viewModelScope.launch {
            try {
                // Получаем курс USD/RUB с MOEX
                val response = repository.fetchUsdRate()
                if (response > 0) {
                    _usdRate.value = response
                }
            } catch (e: Exception) {
                // оставляем предыдущее значение
            }
        }
    }

    private fun applySort() {
        val currentList = _stocks.value ?: return
        val sorted = when (currentSortField) {
            SortField.TICKER -> if (currentSortOrder == SortOrder.ASC) currentList.sortedBy { it.ticker } else currentList.sortedByDescending { it.ticker }
            SortField.PRICE -> if (currentSortOrder == SortOrder.ASC) currentList.sortedBy { it.price } else currentList.sortedByDescending { it.price }
            SortField.CHANGE -> if (currentSortOrder == SortOrder.ASC) currentList.sortedBy { it.change } else currentList.sortedByDescending { it.change }
        }
        _stocks.value = sorted
    }

    private fun loadStocks() {
        val tickers = _selectedTickers.value ?: emptySet()
        viewModelScope.launch {
            try {
                _loading.value = true
                _error.value = null
                val data = repository.fetchStocks(tickers)
                _stocks.value = data
                applySort()
            } catch (e: Exception) {
                _error.value = e.message ?: "Ошибка"
            } finally {
                _loading.value = false
            }
        }
    }

    private fun saveTickers(tickers: Set<String>) {
        prefs.edit().putStringSet("tickers", tickers).apply()
    }

    private fun loadSavedTickers(): Set<String> {
        return prefs.getStringSet("tickers", emptySet()) ?: emptySet()
    }
}
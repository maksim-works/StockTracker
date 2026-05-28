package com.example.stocktracker

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.stocktracker.adapter.StockAdapter
import com.example.stocktracker.databinding.ActivityMainBinding
import com.example.stocktracker.viewmodel.StockViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: StockViewModel
    private lateinit var adapter: StockAdapter

    private val handler = Handler(Looper.getMainLooper())
    private var autoRefreshRunnable: Runnable? = null

    private var isAutoRefreshEnabled = false
    private var refreshIntervalMs = 5000L
    private var currentCurrency = "RUB"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadSettings()

        viewModel = ViewModelProvider(this)[StockViewModel::class.java]

        // Адаптер с начальной валютой и курсом
        adapter = StockAdapter(
            emptyList(),
            { stock -> showDeleteTickerDialog(stock.ticker) },
            currentCurrency,
            viewModel.usdRate.value ?: 75.0
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        // Данные
        viewModel.stocks.observe(this) { stocks ->
            adapter.updateData(stocks)
        }

        viewModel.loading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) android.view.View.VISIBLE else android.view.View.GONE
        }

        viewModel.error.observe(this) { errorMessage ->
            errorMessage?.let { Toast.makeText(this, "Ошибка: $it", Toast.LENGTH_LONG).show() }
        }

        // Сортировка
        viewModel.sortField.observe(this) { updateSortIndicator() }
        viewModel.sortOrder.observe(this) { updateSortIndicator() }

        // При изменении курса обновляем адаптер (если выбрана валюта USD)
        viewModel.usdRate.observe(this) { rate ->
            if (currentCurrency == "USD") {
                adapter.updateCurrency(currentCurrency, rate)
            }
        }

        // Кнопки
        binding.refreshButton.setOnClickListener { viewModel.refreshStocks() }
        binding.fabAddTicker.setOnClickListener { showAddTickerDialog() }
        binding.settingsButton.setOnClickListener { showSettingsDialog() }

        // Заголовки сортировки
        binding.headerTicker.setOnClickListener { viewModel.sortStocks(StockViewModel.SortField.TICKER) }
        binding.headerPrice.setOnClickListener { viewModel.sortStocks(StockViewModel.SortField.PRICE) }
        binding.headerChange.setOnClickListener { viewModel.sortStocks(StockViewModel.SortField.CHANGE) }

        updateAutoRefresh()
    }

    private fun updateSortIndicator() {
        val field = viewModel.sortField.value ?: StockViewModel.SortField.TICKER
        val order = viewModel.sortOrder.value ?: StockViewModel.SortOrder.ASC
        val arrow = if (order == StockViewModel.SortOrder.ASC) " ▲" else " ▼"
        binding.headerTicker.text = "Тикер" + if (field == StockViewModel.SortField.TICKER) arrow else ""
        binding.headerPrice.text = "Цена" + if (field == StockViewModel.SortField.PRICE) arrow else ""
        binding.headerChange.text = "Изм." + if (field == StockViewModel.SortField.CHANGE) arrow else ""
    }

    private fun loadSettings() {
        val prefs = getSharedPreferences("stock_prefs", Context.MODE_PRIVATE)
        isAutoRefreshEnabled = prefs.getBoolean("auto_refresh", false)
        refreshIntervalMs = prefs.getLong("refresh_interval", 5000L)
        currentCurrency = prefs.getString("currency", "RUB") ?: "RUB"
    }

    private fun saveSettings() {
        val prefs = getSharedPreferences("stock_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("auto_refresh", isAutoRefreshEnabled)
            .putLong("refresh_interval", refreshIntervalMs)
            .putString("currency", currentCurrency)
            .apply()
    }

    private fun showSettingsDialog() {
        val builder = AlertDialog.Builder(this)
        val view = layoutInflater.inflate(R.layout.dialog_settings, null)
        val switchAuto = view.findViewById<SwitchCompat>(R.id.switch_auto_refresh)
        val editInterval = view.findViewById<EditText>(R.id.edit_interval)
        val spinnerCurrency = view.findViewById<Spinner>(R.id.spinner_currency)

        switchAuto.isChecked = isAutoRefreshEnabled
        editInterval.setText((refreshIntervalMs / 1000).toString())

        // Устанавливаем текущую валюту
        val currencyValues = arrayOf("RUB", "USD")
        val currencyIndex = currencyValues.indexOf(currentCurrency)
        spinnerCurrency.setSelection(if (currencyIndex >= 0) currencyIndex else 0)

        builder.setView(view)
            .setTitle("Настройки")
            .setPositiveButton("Сохранить") { dialog, _ ->
                isAutoRefreshEnabled = switchAuto.isChecked
                val secondsStr = editInterval.text.toString()
                val seconds = secondsStr.toIntOrNull()
                if (seconds != null && seconds > 0) {
                    refreshIntervalMs = seconds * 1000L
                } else {
                    Toast.makeText(this, "Введите целое число > 0", Toast.LENGTH_SHORT).show()
                }

                // Обработка валюты
                val selectedCurrency = currencyValues[spinnerCurrency.selectedItemPosition]
                if (selectedCurrency != currentCurrency) {
                    currentCurrency = selectedCurrency
                    // Обновляем курс в ViewModel (на случай, если он изменился)
                    viewModel.fetchUsdRate()
                    // Сразу говорим адаптеру использовать новую валюту с текущим известным курсом
                    adapter.updateCurrency(currentCurrency, viewModel.usdRate.value ?: 75.0)
                }

                saveSettings()
                updateAutoRefresh()
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun updateAutoRefresh() {
        autoRefreshRunnable?.let { handler.removeCallbacks(it) }
        autoRefreshRunnable = null
        if (isAutoRefreshEnabled) {
            val runnable = object : Runnable {
                override fun run() {
                    viewModel.refreshStocks()
                    handler.postDelayed(this, refreshIntervalMs)
                }
            }
            autoRefreshRunnable = runnable
            handler.postDelayed(runnable, refreshIntervalMs)
            Toast.makeText(this, "Автообновление включено (${refreshIntervalMs / 1000}с)", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Автообновление отключено", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        autoRefreshRunnable?.let { handler.removeCallbacks(it) }
    }

    private fun showAddTickerDialog() {
        val editText = EditText(this)
        editText.hint = "Например: SBER"
        editText.filters = arrayOf(android.text.InputFilter.AllCaps())
        AlertDialog.Builder(this)
            .setTitle("Добавить тикер")
            .setView(editText)
            .setPositiveButton("Добавить") { dialog, _ ->
                val ticker = editText.text.toString().trim()
                if (ticker.isNotEmpty()) viewModel.addTicker(ticker.uppercase())
                else Toast.makeText(this, "Введите тикер", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showDeleteTickerDialog(ticker: String) {
        AlertDialog.Builder(this)
            .setTitle("Удалить тикер")
            .setMessage("Убрать $ticker из списка?")
            .setPositiveButton("Удалить") { _, _ -> viewModel.removeTicker(ticker) }
            .setNegativeButton("Отмена", null)
            .show()
    }
}
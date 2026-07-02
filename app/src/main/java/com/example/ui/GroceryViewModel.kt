package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DailySales
import com.example.data.GroceryRepository
import com.example.data.Product
import com.example.data.PurchaseRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GroceryViewModel(
    private val repository: GroceryRepository,
    context: Context
) : ViewModel() {

    private val sharedPrefs = context.getSharedPreferences("grocery_shop_settings", Context.MODE_PRIVATE)

    // --- State Streams ---
    val allProducts: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDailySales: StateFlow<List<DailySales>> = repository.allDailySales
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPurchases: StateFlow<List<PurchaseRecord>> = repository.allPurchases
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Settings State ---
    private val _currencySymbol = MutableStateFlow(sharedPrefs.getString("currency_symbol", "₹") ?: "₹")
    val currencySymbol: StateFlow<String> = _currencySymbol.asStateFlow()

    private val _defaultProfitMargin = MutableStateFlow(sharedPrefs.getFloat("default_profit_margin", 20f))
    val defaultProfitMargin: StateFlow<Float> = _defaultProfitMargin.asStateFlow()

    private val _lowStockThreshold = MutableStateFlow(sharedPrefs.getInt("low_stock_threshold", 5))
    val lowStockThreshold: StateFlow<Int> = _lowStockThreshold.asStateFlow()

    // --- Today's Sales State ---
    private val _todayDate = MutableStateFlow(getTodayDateString())
    val todayDate: StateFlow<String> = _todayDate.asStateFlow()

    val todaySales: StateFlow<DailySales?> = combine(allDailySales, _todayDate) { salesList, date ->
        salesList.find { it.date == date }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // --- Helper to get Today's Date ---
    fun getTodayDateString(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return formatter.format(Date())
    }

    // --- Settings Updates ---
    fun updateCurrencySymbol(symbol: String) {
        _currencySymbol.value = symbol
        sharedPrefs.edit().putString("currency_symbol", symbol).apply()
    }

    fun updateDefaultProfitMargin(margin: Float) {
        _defaultProfitMargin.value = margin
        sharedPrefs.edit().putFloat("default_profit_margin", margin).apply()
    }

    fun updateLowStockThreshold(threshold: Int) {
        _lowStockThreshold.value = threshold
        sharedPrefs.edit().putInt("low_stock_threshold", threshold).apply()
    }

    // --- Products (Stock) Actions ---
    fun addProduct(
        name: String,
        currentQuantity: Int,
        purchasePrice: Double,
        sellingPrice: Double,
        lowStockAlertThreshold: Int
    ) {
        viewModelScope.launch {
            val product = Product(
                name = name,
                currentQuantity = currentQuantity,
                purchasePrice = purchasePrice,
                sellingPrice = sellingPrice,
                lowStockAlertThreshold = lowStockAlertThreshold
            )
            repository.insertProduct(product)
        }
    }

    fun updateProduct(product: Product) {
        viewModelScope.launch {
            repository.updateProduct(product)
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }

    // --- Daily Sales Actions ---
    fun saveDailySales(
        date: String,
        cash: Double,
        online: Double,
        expenses: Double,
        profit: Double
    ) {
        viewModelScope.launch {
            val existing = repository.getDailySalesByDate(date)
            val sales = DailySales(
                id = existing?.id ?: 0,
                date = date,
                cashAmount = cash,
                onlineAmount = online,
                expenses = expenses,
                profit = profit
            )
            repository.insertDailySales(sales)
        }
    }

    // --- Purchase Actions ---
    fun addPurchase(
        productId: Int,
        supplierName: String,
        quantity: Int,
        purchasePrice: Double
    ) {
        viewModelScope.launch {
            val product = repository.getProductById(productId) ?: return@launch
            val totalAmount = quantity * purchasePrice
            val purchaseRecord = PurchaseRecord(
                productId = productId,
                productName = product.name,
                supplierName = supplierName,
                quantity = quantity,
                purchasePrice = purchasePrice,
                totalAmount = totalAmount
            )
            repository.insertPurchase(purchaseRecord)
        }
    }
}

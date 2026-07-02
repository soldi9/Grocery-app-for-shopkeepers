package com.example.data

import kotlinx.coroutines.flow.Flow

class GroceryRepository(private val groceryDao: GroceryDao) {

    val allProducts: Flow<List<Product>> = groceryDao.getAllProducts()
    val allDailySales: Flow<List<DailySales>> = groceryDao.getAllDailySales()
    val allPurchases: Flow<List<PurchaseRecord>> = groceryDao.getAllPurchases()

    suspend fun getProductById(id: Int): Product? = groceryDao.getProductById(id)

    suspend fun insertProduct(product: Product): Long = groceryDao.insertProduct(product)

    suspend fun updateProduct(product: Product) = groceryDao.updateProduct(product)

    suspend fun deleteProduct(product: Product) = groceryDao.deleteProduct(product)

    suspend fun getDailySalesByDate(date: String): DailySales? = groceryDao.getDailySalesByDate(date)

    suspend fun insertDailySales(sales: DailySales): Long = groceryDao.insertDailySales(sales)

    suspend fun insertPurchase(purchase: PurchaseRecord) {
        groceryDao.insertPurchase(purchase)
        groceryDao.increaseProductStock(purchase.productId, purchase.quantity)
    }
}

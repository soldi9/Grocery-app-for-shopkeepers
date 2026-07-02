package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GroceryDao {

    // --- Products (Stock) ---
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun getAllProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Int): Product?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long

    @Update
    suspend fun updateProduct(product: Product)

    @Delete
    suspend fun deleteProduct(product: Product)

    @Query("UPDATE products SET currentQuantity = currentQuantity + :addQuantity WHERE id = :productId")
    suspend fun increaseProductStock(productId: Int, addQuantity: Int)

    // --- Daily Sales ---
    @Query("SELECT * FROM daily_sales ORDER BY date DESC")
    fun getAllDailySales(): Flow<List<DailySales>>

    @Query("SELECT * FROM daily_sales WHERE date = :date LIMIT 1")
    suspend fun getDailySalesByDate(date: String): DailySales?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailySales(sales: DailySales): Long

    // --- Purchases ---
    @Query("SELECT * FROM purchases ORDER BY timestamp DESC")
    fun getAllPurchases(): Flow<List<PurchaseRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchase(purchase: PurchaseRecord): Long
}

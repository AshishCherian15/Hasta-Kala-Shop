package com.hastakala.shop.data.dao

import androidx.room.*
import com.hastakala.shop.data.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name")
    fun getAll(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE stock <= lowStockThreshold")
    fun getLowStock(): Flow<List<Product>>

    @Query("SELECT COUNT(*) FROM products")
    fun totalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM products WHERE stock <= lowStockThreshold")
    fun lowStockCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<Product>)

    @Query("UPDATE products SET stock = stock - 1 WHERE id = :id")
    suspend fun decrementStock(id: String)
}

@Dao
interface ColorDao {
    @Query("SELECT * FROM color_variants WHERE productId = :productId")
    fun forProduct(productId: String): Flow<List<ColorVariant>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(colors: List<ColorVariant>)
}

@Dao
interface SaleDao {
    @Query("SELECT * FROM sales ORDER BY timestamp DESC LIMIT :limit")
    fun recent(limit: Int = 20): Flow<List<Sale>>

    @Query("SELECT IFNULL(SUM(price),0) FROM sales WHERE timestamp >= :since")
    fun totalSince(since: Long): Flow<Double>

    @Query("SELECT COUNT(*) FROM sales WHERE timestamp >= :since")
    fun countSince(since: Long): Flow<Int>

    @Query("SELECT productName as name, COUNT(*) as count, SUM(price) as total FROM sales GROUP BY productName ORDER BY count DESC")
    fun bestSellers(): Flow<List<ProductSalesAgg>>

    @Query("SELECT color as name, COUNT(*) as count FROM sales GROUP BY color ORDER BY count DESC")
    fun colorPerformance(): Flow<List<ColorAgg>>

    @Insert
    suspend fun insert(sale: Sale): Long
}

data class ProductSalesAgg(val name: String, val count: Int, val total: Double)
data class ColorAgg(val name: String, val count: Int)

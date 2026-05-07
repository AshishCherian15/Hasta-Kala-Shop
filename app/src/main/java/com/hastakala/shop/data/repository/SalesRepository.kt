package com.hastakala.shop.data.repository

import com.hastakala.shop.data.HastaKalaDatabase
import com.hastakala.shop.data.entities.Sale

class SalesRepository(private val db: HastaKalaDatabase) {
    val products = db.productDao().getAll()
    val lowStock = db.productDao().getLowStock()
    val totalProducts = db.productDao().totalCount()
    val lowStockCount = db.productDao().lowStockCount()
    val recentSales = db.saleDao().recent(20)
    val bestSellers = db.saleDao().bestSellers()
    val colorPerformance = db.saleDao().colorPerformance()

    fun salesSince(since: Long) = db.saleDao().totalSince(since)
    fun salesCountSince(since: Long) = db.saleDao().countSince(since)
    fun colorsForProduct(productId: String) = db.colorDao().forProduct(productId)

    suspend fun addSale(sale: Sale) {
        db.saleDao().insert(sale)
        db.productDao().decrementStock(sale.productId)
    }
}

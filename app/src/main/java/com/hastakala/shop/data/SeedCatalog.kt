package com.hastakala.shop.data

import android.net.Uri
import com.hastakala.shop.data.entities.ColorVariant
import com.hastakala.shop.data.entities.DiaryEntryEntity
import com.hastakala.shop.data.entities.Product
import com.hastakala.shop.data.entities.Sale
import kotlin.math.roundToInt

internal data class VariantSeed(
    val colorName: String,
    val colorHex: String,
    val priceMultiplier: Double,
    val imageQuery: String,
)

internal data class ProductSeed(
    val product: Product,
    val variants: List<VariantSeed>,
)

internal object SeedCatalog {
    private fun royaltyFreeImage(query: String): String = "https://source.unsplash.com/featured/900x900/?${Uri.encode(query)}"

    private fun drawableUri(name: String): String = "android.resource://com.hastakala.shop/drawable/$name"

    private fun imageUri(imageRef: String): String = when {
        imageRef.startsWith("remote:") -> royaltyFreeImage(imageRef.removePrefix("remote:"))
        else -> drawableUri(imageRef)
    }

    private fun variant(
        colorName: String,
        colorHex: String,
        priceMultiplier: Double,
        imageQuery: String,
    ) = VariantSeed(colorName, colorHex, priceMultiplier, imageQuery)

    private fun product(
        id: String,
        name: String,
        category: String,
        categoryId: Int,
        ref: String,
        stock: Int,
        price: Double,
        lowStockThreshold: Int = 10,
        description: String,
        materialCost: Double,
        imageQuery: String,
        variants: List<VariantSeed>,
    ) = ProductSeed(
        product = Product(
            id = id,
            name = name,
            category = category,
            categoryId = categoryId,
            ref = ref,
            stock = stock,
            standardPrice = price,
            lowStockThreshold = lowStockThreshold,
            description = description,
            materialCost = materialCost,
            imageUrl = imageUri(imageQuery),
        ),
        variants = variants,
    )

    private fun catalogPrice(base: Double, multiplier: Double): Double = (base * multiplier * 100).roundToInt() / 100.0

    private fun buildSales(
        productSeeds: List<ProductSeed>,
        now: Long,
        day: Long,
        productCycle: List<String>,
        paymentMethods: List<String>,
    ): List<Sale> {
        val productById = productSeeds.associateBy { it.product.id }
        val sales = mutableListOf<Sale>()

        for (daysAgo in 0..45) {
            val productId = productCycle[daysAgo % productCycle.size]
            val seed = productById.getValue(productId)
            val product = seed.product
            val variant = seed.variants[daysAgo % seed.variants.size]
            val timestamp = now - (daysAgo * day) - ((8 + (daysAgo % 9)) * 3600_000L)
            val paymentMethod = paymentMethods[daysAgo % paymentMethods.size]
            val price = catalogPrice(product.standardPrice, variant.priceMultiplier)

            sales += Sale(
                productId = product.id,
                productName = product.name,
                color = variant.colorName,
                price = price,
                quantity = 1 + (daysAgo % 3),
                saleType = if (product.id == "p6" && daysAgo % 4 == 0) "Custom" else "Inventory",
                timestamp = timestamp,
                paymentMethod = paymentMethod,
                    variantImageUri = imageUri(variant.imageQuery),
            )

            if (daysAgo % 2 == 0) {
                val bagSeed = productById.getValue("p1")
                val bagVariant = bagSeed.variants[(daysAgo + 1) % bagSeed.variants.size]
                sales += Sale(
                    productId = bagSeed.product.id,
                    productName = bagSeed.product.name,
                    color = bagVariant.colorName,
                    price = catalogPrice(bagSeed.product.standardPrice, bagVariant.priceMultiplier),
                    quantity = 2,
                    saleType = "Inventory",
                    timestamp = timestamp - 75 * 60_000L,
                    paymentMethod = paymentMethods[(daysAgo + 1) % paymentMethods.size],
                    variantImageUri = imageUri(bagVariant.imageQuery),
                )
            }

            if (daysAgo % 5 == 0) {
                val secondId = productCycle[(daysAgo + 3) % productCycle.size]
                val secondSeed = productById.getValue(secondId)
                val secondVariant = secondSeed.variants[(daysAgo + 2) % secondSeed.variants.size]
                sales += Sale(
                    productId = secondSeed.product.id,
                    productName = secondSeed.product.name,
                    color = secondVariant.colorName,
                    price = catalogPrice(secondSeed.product.standardPrice, secondVariant.priceMultiplier),
                    quantity = 1 + (daysAgo % 2),
                    saleType = if (daysAgo % 10 == 0) "Custom" else "Inventory",
                    timestamp = timestamp - 3 * 3600_000L,
                    paymentMethod = paymentMethods[(daysAgo + 2) % paymentMethods.size],
                    variantImageUri = imageUri(secondVariant.imageQuery),
                )
            }
        }

        return sales.sortedByDescending { it.timestamp }
    }

    private fun buildDiaryEntries(now: Long, day: Long): List<DiaryEntryEntity> = listOf(
        DiaryEntryEntity(
            timestamp = now - 1 * day,
            note = "Morning workshop: completed 6 indigo sling bags and packed 2 urgent courier orders.",
            category = "Workshop",
            materialCost = 1320.0,
            saleValue = 2700.0
        ),
        DiaryEntryEntity(
            timestamp = now - 2 * day,
            note = "Custom order dispatched: terracotta vase pair with matte indigo finish for cafe client.",
            category = "Order",
            materialCost = 980.0,
            saleValue = 2100.0
        ),
        DiaryEntryEntity(
            timestamp = now - 4 * day,
            note = "Inventory audit: ceramic mugs and brass bells below threshold, raw clay reorder raised.",
            category = "Reminder",
            materialCost = 0.0,
            saleValue = 0.0
        ),
        DiaryEntryEntity(
            timestamp = now - 6 * day,
            note = "Weekly haat sale: strong walk-ins after noon, ivory and mustard variants sold fastest.",
            category = "Workshop",
            materialCost = 1540.0,
            saleValue = 3650.0
        ),
        DiaryEntryEntity(
            timestamp = now - 10 * day,
            note = "Corporate gifting inquiry received for 25 keychains; shared quote and color samples.",
            category = "Order",
            materialCost = 620.0,
            saleValue = 1450.0
        ),
        DiaryEntryEntity(
            timestamp = now - 15 * day,
            note = "Dye batch test: adjusted sage tone to avoid fading on cotton scarves.",
            category = "Workshop",
            materialCost = 430.0,
            saleValue = 0.0
        ),
        DiaryEntryEntity(
            timestamp = now - 21 * day,
            note = "Repriced premium ivory variants by 12% after higher demand from repeat customers.",
            category = "Idea",
            materialCost = 0.0,
            saleValue = 0.0
        ),
        DiaryEntryEntity(
            timestamp = now - 28 * day,
            note = "Festival weekend recap: best sellers were handmade bag, ikat runner, and terracotta urn.",
            category = "Order",
            materialCost = 2100.0,
            saleValue = 5400.0
        ),
        DiaryEntryEntity(
            timestamp = now - 34 * day,
            note = "Launched jewelry shelf with beaded earrings and lac bangles; high evening footfall noticed.",
            category = "Workshop",
            materialCost = 1260.0,
            saleValue = 2980.0
        ),
        DiaryEntryEntity(
            timestamp = now - 40 * day,
            note = "Home decor bundle offer (coasters + macrame) improved average bill value in weekend fair.",
            category = "Order",
            materialCost = 940.0,
            saleValue = 2460.0
        )
    )

    fun coreProducts(): List<ProductSeed> = listOf(
        product(
            id = "p1",
            name = "Handmade Bag",
            category = "Bags",
            categoryId = 1,
            ref = "WB-001",
            stock = 26,
            price = 1200.0,
            description = "Hand-stitched cotton bag with reinforced handles and block-print detailing.",
            materialCost = 620.0,
            imageQuery = "handmade_bag",
            variants = listOf(
                variant("Rust Red", "#B7412C", 1.03, "handmade_bag"),
                variant("Indigo Blue", "#405A8A", 1.08, "handmade_bag"),
                variant("Leaf Green", "#5B8C3A", 1.05, "handmade_bag"),
                variant("Ivory Gold", "#D9C58B", 1.15, "handmade_bag"),
            )
        ),
        product(
            id = "p2",
            name = "Terracotta Vase",
            category = "Pottery",
            categoryId = 2,
            ref = "TV-001",
            stock = 17,
            price = 850.0,
            description = "Tall terracotta vase finished with matte glaze and traditional motifs.",
            materialCost = 330.0,
            imageQuery = "terracotta_vase",
            variants = listOf(
                variant("Terracotta", "#C76A3A", 1.0, "terracotta_vase"),
                variant("Sage Green", "#7A9B6A", 1.03, "terracotta_vase"),
                variant("Charcoal", "#3D3D3D", 1.12, "terracotta_vase"),
            )
        ),
        product(
            id = "p3",
            name = "Woven Sling Bag",
            category = "Bags",
            categoryId = 1,
            ref = "WB-004",
            stock = 8,
            price = 1400.0,
            lowStockThreshold = 6,
            description = "Premium woven sling bag for boutique and gifting orders.",
            materialCost = 780.0,
            imageQuery = "woven_sling_bag",
            variants = listOf(
                variant("Crimson", "#B22B30", 1.06, "woven_sling_bag"),
                variant("Olive Green", "#6B7F44", 1.03, "woven_sling_bag"),
                variant("Mustard Gold", "#D2A238", 1.1, "woven_sling_bag"),
                variant("Indigo Blue", "#405A8A", 1.08, "woven_sling_bag"),
            )
        ),
        product(
            id = "p4",
            name = "Silk Scarf",
            category = "Textiles",
            categoryId = 3,
            ref = "SS-010",
            stock = 38,
            price = 950.0,
            description = "Soft silk scarf with artisan dye finish and light sheen.",
            materialCost = 410.0,
            imageQuery = "silk_scarf",
            variants = listOf(
                variant("Rose Red", "#C04B67", 1.07, "silk_scarf"),
                variant("Jade Green", "#4C8B7D", 1.05, "silk_scarf"),
                variant("Sun Yellow", "#E8B42A", 1.08, "silk_scarf"),
                variant("Ivory", "#E6D9BB", 1.12, "silk_scarf"),
            )
        ),
        product(
            id = "p5",
            name = "Ceramic Mug",
            category = "Pottery",
            categoryId = 2,
            ref = "CM-102",
            stock = 14,
            price = 320.0,
            lowStockThreshold = 9,
            description = "Handmade ceramic mug with glossy finish and comfortable grip.",
            materialCost = 145.0,
            imageQuery = "ceramic_mug",
            variants = listOf(
                variant("Terracotta", "#C76A3A", 1.0, "ceramic_mug"),
                variant("Teal Green", "#4C8C8A", 1.05, "ceramic_mug"),
                variant("Mustard", "#D2A238", 1.08, "ceramic_mug"),
            )
        ),
        product(
            id = "p6",
            name = "Sage Keychain",
            category = "Accessories",
            categoryId = 4,
            ref = "SK-021",
            stock = 54,
            price = 450.0,
            description = "Mini hand-crafted keychain, ideal for bulk gifting and add-on sales.",
            materialCost = 120.0,
            imageQuery = "sage_keychain",
            variants = listOf(
                variant("Sage", "#6B8A5A", 1.0, "sage_keychain"),
                variant("Gold", "#C59C3B", 1.16, "sage_keychain"),
                variant("Charcoal", "#3D3D3D", 1.1, "sage_keychain"),
            )
        ),
        product(
            id = "p7",
            name = "Ikat Runner",
            category = "Textiles",
            categoryId = 3,
            ref = "IR-050",
            stock = 13,
            price = 2400.0,
            description = "Long table runner with hand-woven ikat pattern and premium fabric finish.",
            materialCost = 1250.0,
            imageQuery = "ikat_runner",
            variants = listOf(
                variant("Indigo", "#405A8A", 1.08, "ikat_runner"),
                variant("Rust Red", "#B7412C", 1.04, "ikat_runner"),
                variant("Ivory Gold", "#D9C58B", 1.15, "ikat_runner"),
                variant("Olive", "#6B7F44", 1.03, "ikat_runner"),
            )
        ),
        product(
            id = "p8",
            name = "Terracotta Pot",
            category = "Pottery",
            categoryId = 2,
            ref = "TP-040",
            stock = 11,
            price = 850.0,
            description = "Terracotta planter suitable for indoor decor and gifting orders.",
            materialCost = 290.0,
            imageQuery = "terracotta_pot",
            variants = listOf(
                variant("Terracotta", "#C76A3A", 1.0, "terracotta_pot"),
                variant("Leaf Green", "#5B8C3A", 1.05, "terracotta_pot"),
                variant("Ivory", "#E6D9BB", 1.12, "terracotta_pot"),
            )
        ),
        product(
            id = "p9",
            name = "Brass Temple Bell",
            category = "Metalwork",
            categoryId = 5,
            ref = "BT-090",
            stock = 9,
            price = 2100.0,
            lowStockThreshold = 7,
            description = "Hand-finished brass bell with traditional sound and polished sheen.",
            materialCost = 980.0,
            imageQuery = "brass_temple_bell",
            variants = listOf(
                variant("Brass Gold", "#C59C3B", 1.14, "brass_temple_bell"),
                variant("Charcoal", "#3D3D3D", 1.1, "brass_temple_bell"),
                variant("Ivory", "#E6D9BB", 1.12, "brass_temple_bell"),
            )
        ),
        product(
            id = "p10",
            name = "Block Print Table Runner",
            category = "Textiles",
            categoryId = 3,
            ref = "BP-081",
            stock = 16,
            price = 1650.0,
            description = "Cotton table runner with block print details for retail shelves.",
            materialCost = 680.0,
            imageQuery = "block_print_table_runner",
            variants = listOf(
                variant("Indigo", "#405A8A", 1.08, "block_print_table_runner"),
                variant("Mustard Gold", "#D2A238", 1.1, "block_print_table_runner"),
                variant("Sage", "#6B8A5A", 1.02, "block_print_table_runner"),
                variant("Red Ochre", "#B35A2B", 1.04, "block_print_table_runner"),
            )
        ),
    )

    fun coreDiaryEntries(now: Long, day: Long): List<DiaryEntryEntity> = buildDiaryEntries(now, day)

    fun expansionProducts(): List<ProductSeed> = listOf(
        product(
            id = "p11",
            name = "Macrame Wall Hanging",
            category = "Home Decor",
            categoryId = 6,
            ref = "MW-112",
            stock = 19,
            price = 1850.0,
            description = "Boho-style macrame wall decor made with premium cotton ropes.",
            materialCost = 820.0,
            imageQuery = "macrame_wall_hanging",
            variants = listOf(
                variant("Sand Ivory", "#E6D9BB", 1.12, "macrame_wall_hanging"),
                variant("Sage", "#6B8A5A", 1.02, "macrame_wall_hanging"),
                variant("Terracotta", "#C76A3A", 1.0, "macrame_wall_hanging"),
                variant("Mustard", "#D2A238", 1.08, "macrame_wall_hanging"),
            )
        ),
        product(
            id = "p12",
            name = "Beaded Earrings",
            category = "Jewelry",
            categoryId = 7,
            ref = "BE-208",
            stock = 42,
            price = 640.0,
            description = "Colorful handcrafted beaded earrings for festive and casual wear.",
            materialCost = 230.0,
            imageQuery = "beaded_earrings",
            variants = listOf(
                variant("Crimson", "#B22B30", 1.06, "beaded_earrings"),
                variant("Gold", "#C59C3B", 1.16, "beaded_earrings"),
                variant("Aqua", "#59A9B4", 1.04, "beaded_earrings"),
            )
        ),
        product(
            id = "p13",
            name = "Lac Bangles Set",
            category = "Jewelry",
            categoryId = 7,
            ref = "LB-144",
            stock = 27,
            price = 980.0,
            description = "Traditional lac bangles set with mirror and foil details.",
            materialCost = 420.0,
            imageQuery = "lac_bangles_set",
            variants = listOf(
                variant("Maroon", "#6D2634", 1.08, "lac_bangles_set"),
                variant("Mustard Gold", "#D2A238", 1.1, "lac_bangles_set"),
                variant("Ivory", "#E6D9BB", 1.12, "lac_bangles_set"),
                variant("Charcoal", "#3D3D3D", 1.1, "lac_bangles_set"),
            )
        ),
        product(
            id = "p14",
            name = "Copper Bottle",
            category = "Metalwork",
            categoryId = 5,
            ref = "CB-067",
            stock = 21,
            price = 1550.0,
            description = "Hammered copper bottle with leak-proof cap and artisan finish.",
            materialCost = 760.0,
            imageQuery = "copper_bottle",
            variants = listOf(
                variant("Copper", "#B56A43", 1.1, "copper_bottle"),
                variant("Green Patina", "#5F8E7A", 1.09, "copper_bottle"),
                variant("Charcoal", "#3D3D3D", 1.1, "copper_bottle"),
            )
        ),
        product(
            id = "p15",
            name = "Handpainted Coasters",
            category = "Home Decor",
            categoryId = 6,
            ref = "HC-305",
            stock = 33,
            price = 720.0,
            description = "Set of 4 handpainted MDF coasters with protective lacquer coat.",
            materialCost = 280.0,
            imageQuery = "handpainted_coasters",
            variants = listOf(
                variant("Ivory", "#E6D9BB", 1.12, "handpainted_coasters"),
                variant("Indigo", "#405A8A", 1.08, "handpainted_coasters"),
                variant("Sage", "#6B8A5A", 1.02, "handpainted_coasters"),
                variant("Mustard", "#D2A238", 1.05, "handpainted_coasters"),
            )
        ),
        product(
            id = "p16",
            name = "Ceramic Bag",
            category = "Bags",
            categoryId = 1,
            ref = "CBG-001",
            stock = 12,
            price = 2250.0,
            description = "Unique ceramic-accented handbag with handcrafted handles and canvas body.",
            materialCost = 980.0,
            imageQuery = "ceramic_bag",
            variants = listOf(
                variant("Ivory", "#E6D9BB", 1.05, "ceramic_bag"),
                variant("Indigo", "#405A8A", 1.08, "ceramic_bag"),
                variant("Terracotta", "#C76A3A", 1.0, "ceramic_bag"),
            )
        ),
    )

    fun extraDiaryEntries(now: Long, day: Long): List<DiaryEntryEntity> = listOf(
        DiaryEntryEntity(
            timestamp = now - 12 * day,
            note = "Added new jewelry and home decor line; customer interest highest for earring bundles.",
            category = "Order",
            materialCost = 1180.0,
            saleValue = 2740.0
        ),
        DiaryEntryEntity(
            timestamp = now - 18 * day,
            note = "Coaster bundle trial improved repeat purchases when paired with pottery items.",
            category = "Workshop",
            materialCost = 740.0,
            saleValue = 1960.0
        )
    )

    suspend fun seedCore(db: HastaKalaDatabase) {
        val categories = listOf(
            com.hastakala.shop.data.entities.CategoryEntity(categoryId = 1, categoryName = "Bags", description = "Daily and premium handcrafted bags"),
            com.hastakala.shop.data.entities.CategoryEntity(categoryId = 2, categoryName = "Pottery", description = "Terracotta and ceramic handcrafted pieces"),
            com.hastakala.shop.data.entities.CategoryEntity(categoryId = 3, categoryName = "Textiles", description = "Scarves, runners and woven fabric work"),
            com.hastakala.shop.data.entities.CategoryEntity(categoryId = 4, categoryName = "Accessories", description = "Gift-ready artisan accessories"),
            com.hastakala.shop.data.entities.CategoryEntity(categoryId = 5, categoryName = "Metalwork", description = "Decorative and ritual metal crafts"),
            com.hastakala.shop.data.entities.CategoryEntity(categoryId = 6, categoryName = "Home Decor", description = "Handmade decor for modern and traditional homes"),
            com.hastakala.shop.data.entities.CategoryEntity(categoryId = 7, categoryName = "Jewelry", description = "Statement and festive handcrafted jewelry"),
        )
        categories.forEach { db.categoryDao().insert(it) }

        val core = coreProducts()
        db.productDao().insertAll(core.map { it.product })
        db.colorDao().insertAll(
            core.flatMap { seed ->
                seed.variants.map { variant ->
                    ColorVariant(
                        productId = seed.product.id,
                        colorName = variant.colorName,
                        colorHex = variant.colorHex,
                        priceOverride = catalogPrice(seed.product.standardPrice, variant.priceMultiplier),
                        colorImageUri = imageUri(variant.imageQuery),
                    )
                }
            }
        )

        val now = System.currentTimeMillis()
        val day = 24 * 60 * 60 * 1000L
        val sales = buildSales(
            productSeeds = core,
            now = now,
            day = day,
            productCycle = listOf("p1", "p2", "p4", "p7", "p8", "p9", "p10", "p6", "p3", "p5"),
            paymentMethods = listOf("UPI", "Cash", "Card"),
        )
        val sd = db.saleDao()
        sales.forEach { sd.insert(it) }
        db.diaryDao().insertAll(coreDiaryEntries(now, day))
    }

    suspend fun seedExpansion(db: HastaKalaDatabase) {
        val extra = expansionProducts()
        db.productDao().insertAll(extra.map { it.product })
        db.colorDao().insertAll(
            extra.flatMap { seed ->
                seed.variants.map { variant ->
                    ColorVariant(
                        productId = seed.product.id,
                        colorName = variant.colorName,
                        colorHex = variant.colorHex,
                        priceOverride = catalogPrice(seed.product.standardPrice, variant.priceMultiplier),
                        colorImageUri = imageUri(variant.imageQuery),
                    )
                }
            }
        )

        val now = System.currentTimeMillis()
        val day = 24 * 60 * 60 * 1000L
        val sales = buildSales(
            productSeeds = extra,
            now = now,
            day = day,
            productCycle = listOf("p11", "p12", "p13", "p14", "p15", "p16"),
            paymentMethods = listOf("UPI", "Cash", "Card"),
        )
        val sd = db.saleDao()
        sales.forEach { sd.insert(it) }
        db.diaryDao().insertAll(extraDiaryEntries(now, day))
    }
}

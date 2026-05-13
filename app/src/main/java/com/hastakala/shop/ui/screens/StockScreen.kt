package com.hastakala.shop.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.net.Uri
import androidx.compose.ui.window.Dialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.hastakala.shop.ui.components.contentHorizontalPadding
import com.hastakala.shop.ui.components.sectionSpacing
import com.hastakala.shop.data.entities.ColorVariant
import com.hastakala.shop.data.entities.Product
import com.hastakala.shop.ui.theme.*
import com.hastakala.shop.viewmodel.MainViewModel
import com.hastakala.shop.viewmodel.PriceSuggestion
import com.hastakala.shop.viewmodel.ProductCopySuggestion
import com.hastakala.shop.viewmodel.SmartRestockAlert
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private sealed interface StockListItem {
    data class Header(val category: String) : StockListItem
    data class ProductItem(val product: Product) : StockListItem
}

@Composable
fun StockScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val uiPrefs = remember(context) { context.getSharedPreferences("ui_prefs", Context.MODE_PRIVATE) }
    val listState = rememberLazyListState()
    val isCompact = LocalConfiguration.current.screenWidthDp < 380
    val products by vm.products.collectAsStateWithLifecycle()
    val lowCnt by vm.lowStockCount.collectAsStateWithLifecycle()
    val total by vm.totalProducts.collectAsStateWithLifecycle()
    val alerts by vm.smartRestockAlerts.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var editorOpen by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var deleteTarget by remember { mutableStateOf<Product?>(null) }
    var viewTarget by remember { mutableStateOf<Product?>(null) }
    var focusedProductId by remember { mutableStateOf<String?>(null) }
    val horizontalPadding = contentHorizontalPadding()
    val sectionGap = sectionSpacing()

    LaunchedEffect(Unit) {
        val pendingQuery = uiPrefs.getString("pendingStockSearchQuery", null)
        if (!pendingQuery.isNullOrBlank()) {
            searchQuery = pendingQuery
            uiPrefs.edit().remove("pendingStockSearchQuery").apply()
        }
    }

    // Calculate stock health
    val avgStock = if (products.isNotEmpty()) products.sumOf { it.stock } / products.size else 0
    val healthStatus = when {
        lowCnt == 0 && avgStock > 20 -> "Excellent"
        lowCnt == 0 && avgStock > 10 -> "Good"
        lowCnt > 0 && lowCnt <= total / 4 -> "Caution"
        else -> "Critical"
    }
    
    val visibleProducts = products.filter {
        searchQuery.isBlank() ||
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.category.contains(searchQuery, ignoreCase = true) ||
            it.ref.contains(searchQuery, ignoreCase = true) ||
            it.description.contains(searchQuery, ignoreCase = true)
    }

    val orderedProducts = visibleProducts
        .sortedWith(compareBy<Product> { it.category.lowercase() }.thenBy { it.name.lowercase() })
    val groupedByCategory = orderedProducts.groupBy { it.category }
    val displayItems = remember(groupedByCategory) {
        buildList {
            groupedByCategory.toSortedMap().forEach { (category, categoryProducts) ->
                add(StockListItem.Header(category))
                categoryProducts.forEach { product -> add(StockListItem.ProductItem(product)) }
            }
        }
    }

    LaunchedEffect(displayItems, searchQuery) {
        val pendingQuery = uiPrefs.getString("pendingStockSearchQuery", null)
        val targetQuery = when {
            !pendingQuery.isNullOrBlank() -> pendingQuery
            searchQuery.isNotBlank() -> searchQuery
            else -> null
        }

        if (targetQuery == null) {
            focusedProductId = null
            return@LaunchedEffect
        }

        val targetIndex = displayItems.indexOfFirst { item ->
            when (item) {
                is StockListItem.ProductItem -> {
                    val product = item.product
                    product.name.contains(targetQuery, ignoreCase = true) ||
                        product.category.contains(targetQuery, ignoreCase = true) ||
                        product.ref.contains(targetQuery, ignoreCase = true) ||
                        product.description.contains(targetQuery, ignoreCase = true)
                }
                else -> false
            }
        }

        if (targetIndex >= 0) {
            val targetProduct = (displayItems[targetIndex] as StockListItem.ProductItem).product
            focusedProductId = targetProduct.id
            listState.animateScrollToItem(targetIndex)
            delay(1800)
            if (focusedProductId == targetProduct.id) focusedProductId = null
        } else {
            focusedProductId = null
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = horizontalPadding),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(16.dp))
            Text("Inventory Control", fontSize = 28.sp, fontWeight = FontWeight.Black, color = DeepTeal)
            Text("Track stock levels and reorder items", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
            Spacer(Modifier.height(sectionGap))
        }
        
        item {
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, null)
                                }
                            }
                        },
                        label = { Text("Search products") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedBorderColor = DeepTeal,
                        )
                    )
                    Button(
                        onClick = {
                            editingProduct = null
                            editorOpen = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepTeal)
                    ) {
                        Icon(Icons.Outlined.AddCircle, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add Product")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (isCompact) {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StockStatSmall("IN STOCK", total.toString(), Icons.Outlined.Inventory2, Modifier.fillMaxWidth())
                    StockStatSmall("LOW STOCK", lowCnt.toString(), Icons.Outlined.ErrorOutline, Modifier.fillMaxWidth(), isAlert = true)
                    StockStatSmall("HEALTH", healthStatus, Icons.AutoMirrored.Outlined.TrendingUp, Modifier.fillMaxWidth(), isHealth = true)
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StockStatSmall("IN STOCK", total.toString(), Icons.Outlined.Inventory2, Modifier.weight(1f))
                    StockStatSmall("LOW STOCK", lowCnt.toString(), Icons.Outlined.ErrorOutline, Modifier.weight(1f), isAlert = true)
                    StockStatSmall("HEALTH", healthStatus, Icons.AutoMirrored.Outlined.TrendingUp, Modifier.weight(1f), isHealth = true)
                }
            }
        }
        
        item {
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DeepTeal.copy(alpha = 0.08f)),
                border = BorderStroke(1.dp, DeepTeal.copy(alpha = 0.2f)),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Average Stock Level", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${avgStock} units", fontWeight = FontWeight.Black, fontSize = 20.sp, color = DeepTeal)
                    }
                    Box(
                        Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(DeepTeal.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${((avgStock.coerceIn(0, 30).toFloat() / 30) * 100).toInt()}%", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DeepTeal)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (alerts.isNotEmpty()) {
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.TipsAndUpdates, null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Restock Plan", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                        alerts.forEach { alert ->
                            RestockPlanRow(alert)
                        }
                    }
                }
            }
        }
        
        item { Spacer(Modifier.height(8.dp)) }
        
        if (visibleProducts.isEmpty()) {
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.SearchOff, null, tint = DeepTeal, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No matching products", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("Try a different keyword or add a new item.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                }
            }
        }

        itemsIndexed(displayItems) { _, item ->
            when (item) {
                is StockListItem.Header -> Text(
                    item.category,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = DeepTeal,
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
                )
                is StockListItem.ProductItem -> ProductRow(
                    p = item.product,
                    onView = { viewTarget = item.product },
                    onEdit = { editingProduct = item.product; editorOpen = true },
                    onDelete = { deleteTarget = item.product },
                    onAdjust = { delta -> vm.updateProductStock(item.product.id, (item.product.stock + delta).coerceAtLeast(0)) },
                    isHighlighted = focusedProductId == item.product.id
                )
            }
        }
        
        item { Spacer(Modifier.height(100.dp)) }
    }

    if (editorOpen) {
        ProductEditorDialog(
            product = editingProduct,
            vm = vm,
            onDismiss = { editorOpen = false },
            onSave = { product ->
                if (editingProduct == null) {
                    vm.addProduct(product)
                } else {
                    vm.updateProduct(product)
                }
            }
        )
    }

    deleteTarget?.let { product ->
        DeleteProductDialog(
            product = product,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                vm.deleteProduct(product.id)
                deleteTarget = null
            }
        )
    }

    viewTarget?.let { product ->
        ProductViewDialog(
            product = product,
            vm = vm,
            onDismiss = { viewTarget = null }
        )
    }
}

@Composable
private fun StockStatSmall(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    isAlert: Boolean = false,
    isHealth: Boolean = false
) {
    val (containerColor, contentColor) = when {
        isAlert -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        isHealth -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Icon(icon, null, tint = contentColor, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(8.dp))
            Text(label, color = contentColor.copy(alpha = 0.7f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
            Text(value, fontWeight = FontWeight.Black, fontSize = 18.sp, color = contentColor)
        }
    }
}

@Composable
private fun ProductRow(
    p: Product,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAdjust: (Int) -> Unit,
    isHighlighted: Boolean = false
) {
    val isLow = p.stock <= p.lowStockThreshold
    val stockPercentage = (p.stock.toFloat() / (p.lowStockThreshold + 10)).coerceIn(0f, 1f)
    
    Card(
        Modifier.fillMaxWidth(), 
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = if (isHighlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface),
        border = if (isHighlighted) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) else null,
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (isLow) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center) {
                    if (p.imageUrl != null) {
                        AsyncImage(
                            model = p.imageUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(p.category.first().toString(), fontSize = 20.sp, fontWeight = FontWeight.Black,
                            color = if (isLow) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        p.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "REF: ${p.ref}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${p.stock} units", 
                            color = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant, 
                            fontWeight = FontWeight.Bold, 
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Low: ${p.lowStockThreshold}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                    }
                }
                if (isLow) {
                    Box(Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.error).padding(6.dp)) {
                        Icon(Icons.Outlined.PriorityHigh, null, tint = MaterialTheme.colorScheme.onError, modifier = Modifier.size(14.dp))
                    }
                } else {
                    Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                }
            }
            
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onAdjust(-1) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Icon(Icons.Outlined.Remove, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("-1")
                }
                TextButton(onClick = { onAdjust(1) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("+1")
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onView) {
                    Icon(Icons.Outlined.Visibility, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("View")
                }
                TextButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
                TextButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Delete")
                }
            }

            Spacer(Modifier.height(10.dp))
            
            // Stock progress bar
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(stockPercentage)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isLow) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary)
                )
            }
        }
    }
}

@Composable
private fun ProductViewDialog(
    product: Product,
    vm: MainViewModel,
    onDismiss: () -> Unit
) {
    val variants by vm.colorsForProduct(product.id).collectAsStateWithLifecycle(initialValue = emptyList())
    var expandedImageUrl by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        title = { Text("Product Details", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(product.name, fontWeight = FontWeight.Black, fontSize = 18.sp, color = DeepTeal)
                Text(product.category, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Card(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clickable(enabled = !product.imageUrl.isNullOrBlank()) {
                            expandedImageUrl = product.imageUrl
                        }
                ) {
                    if (!product.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = localImageModel(product.imageUrl),
                            contentDescription = product.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No product image", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                DetailRow("Reference", product.ref)
                DetailRow("Category", product.category)
                DetailRow("Stock", product.stock.toString())
                DetailRow("Low stock threshold", product.lowStockThreshold.toString())
                DetailRow("Standard price", "₹${product.standardPrice.toInt()}")
                DetailRow("Material cost", "₹${product.materialCost.toInt()}")
                DetailRow("Description", product.description.ifBlank { "No description added." })

                Text("Color Variants", fontWeight = FontWeight.Bold, color = DeepTeal)
                if (variants.isEmpty()) {
                    Text("No variants available for this product.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                } else {
                    variants.forEach { variant ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(variant.colorHex.ifBlank { "#1A1A1A" }.let { if (it.startsWith("#")) it else "#$it" })))
                                            .clickable(enabled = !variant.colorImageUri.isNullOrBlank()) { expandedImageUrl = variant.colorImageUri },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!variant.colorImageUri.isNullOrBlank()) {
                                            AsyncImage(
                                                model = localImageModel(variant.colorImageUri),
                                                contentDescription = variant.colorName,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(variant.colorName, fontWeight = FontWeight.SemiBold)
                                        Text("Hex: ${variant.colorHex}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("₹${(variant.priceOverride ?: product.standardPrice).toInt()}", fontWeight = FontWeight.Bold, color = DeepTeal)
                                }
                                if (!variant.colorImageUri.isNullOrBlank()) {
                                    Text("Tap the thumbnail to expand variant image.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    )

    if (!expandedImageUrl.isNullOrBlank()) {
        Dialog(onDismissRequest = { expandedImageUrl = null }) {
            Card(shape = RoundedCornerShape(18.dp)) {
                Box(modifier = Modifier.size(320.dp), contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = localImageModel(expandedImageUrl),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    IconButton(
                        onClick = { expandedImageUrl = null },
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close image")
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun localImageModel(path: String?): Any? {
    val trimmed = path?.trim().orEmpty()
    if (trimmed.isBlank()) return null
    return when {
        trimmed.startsWith("android.resource://") || trimmed.startsWith("content://") || trimmed.startsWith("file://") -> Uri.parse(trimmed)
        else -> File(trimmed)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorDialog(
    product: Product?,
    vm: MainViewModel,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(product) { mutableStateOf(product?.name.orEmpty()) }
    var category by remember(product) { mutableStateOf(product?.category.orEmpty()) }
    val categories by vm.categories.collectAsStateWithLifecycle(initialValue = emptyList())
    var selectedCategoryId by remember(product, categories) {
        mutableStateOf(product?.categoryId ?: categories.firstOrNull { it.categoryName.equals(product?.category, ignoreCase = true) }?.categoryId)
    }
    var categoryMenuOpen by remember { mutableStateOf(false) }
    var ref by remember(product) { mutableStateOf(product?.ref.orEmpty()) }
    var stock by remember(product) { mutableStateOf(product?.stock?.toString().orEmpty()) }
    var standardPrice by remember(product) { mutableStateOf(product?.standardPrice?.toString().orEmpty()) }
    var lowStockThreshold by remember(product) { mutableStateOf(product?.lowStockThreshold?.toString().orEmpty()) }
    var description by remember(product) { mutableStateOf(product?.description.orEmpty()) }
    var materialCost by remember(product) { mutableStateOf(product?.materialCost?.toString().orEmpty()) }
    var imageUrl by remember(product) { mutableStateOf(product?.imageUrl.orEmpty()) }
    var error by remember { mutableStateOf("") }

    // Color variants local state
    val savedVariants by vm.colorsForProduct(product?.id ?: "").collectAsStateWithLifecycle(initialValue = emptyList())
    val localVariants: androidx.compose.runtime.snapshots.SnapshotStateList<ColorVariant> = remember(product?.id) { mutableStateListOf<ColorVariant>() }
    var newVariantName by remember { mutableStateOf("") }
    var newVariantHex by remember { mutableStateOf("") }
    var newVariantPrice by remember { mutableStateOf("") }
    var copySuggestion by remember { mutableStateOf<ProductCopySuggestion?>(null) }
    var priceSuggestion by remember { mutableStateOf<PriceSuggestion?>(null) }
    var copyRegenerateSeed by remember { mutableStateOf(0) }
    var aiBusy by remember { mutableStateOf(false) }

    LaunchedEffect(product?.id, savedVariants) {
        if (localVariants.isEmpty() && savedVariants.isNotEmpty()) {
            localVariants.addAll(savedVariants)
        }
    }

    // Image picker
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            scope.launch(Dispatchers.IO) {
                try {
                    val destDir = java.io.File(context.filesDir, "images").also { f -> f.mkdirs() }
                    val dest = java.io.File(destDir, "product_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { inp -> dest.outputStream().use { inp.copyTo(it) } }
                    imageUrl = dest.absolutePath
                } catch (_: Exception) {}
            }
        }
    }

    // Color variant image upload removed to avoid variant data loss issues

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val trimmedName = name.trim()
                val resolvedCategory = categories.firstOrNull { it.categoryId == selectedCategoryId }?.categoryName ?: category.trim()
                val trimmedRef = ref.trim().ifBlank { "REF-${System.currentTimeMillis().toString().takeLast(4)}" }
                val parsedStock = stock.toIntOrNull()
                val parsedPrice = standardPrice.toDoubleOrNull()
                val parsedThreshold = lowStockThreshold.toIntOrNull()
                val parsedMaterialCost = materialCost.toDoubleOrNull()
                if (trimmedName.isBlank() || resolvedCategory.isBlank() || parsedStock == null || parsedPrice == null || parsedThreshold == null || parsedMaterialCost == null) {
                    error = "Fill in the required fields with valid numbers."
                    return@TextButton
                }
                val savedProduct = Product(
                    id = product?.id ?: "prod-${System.currentTimeMillis()}",
                    name = trimmedName,
                    category = resolvedCategory,
                    categoryId = selectedCategoryId,
                    ref = trimmedRef,
                    stock = parsedStock.coerceAtLeast(0),
                    standardPrice = parsedPrice.coerceAtLeast(0.0),
                    lowStockThreshold = parsedThreshold.coerceAtLeast(0),
                    description = description.trim(),
                    materialCost = parsedMaterialCost.coerceAtLeast(0.0),
                    imageUrl = imageUrl.trim().ifBlank { null }
                )
                onSave(savedProduct)
                // Save color variants
                scope.launch {
                    vm.deleteColorVariantsForProduct(savedProduct.id).join()
                    val snapshot: List<ColorVariant> = localVariants.toList()
                    for (v in snapshot) {
                        vm.addColorVariant(
                            ColorVariant(
                                productId = savedProduct.id,
                                colorName = v.colorName,
                                colorHex = v.colorHex,
                                priceOverride = v.priceOverride,
                                colorImageUri = v.colorImageUri
                            )
                        ).join()
                    }
                }
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text(if (product == null) "Add Product" else "Edit Product", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DeepTeal, unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant))
                ExposedDropdownMenuBox(expanded = categoryMenuOpen, onExpandedChange = { categoryMenuOpen = !categoryMenuOpen }) {
                    OutlinedTextField(
                        value = categories.firstOrNull { it.categoryId == selectedCategoryId }?.categoryName ?: category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuOpen) },
                        modifier = Modifier.menuAnchor(type = MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DeepTeal, unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant)
                    )
                    ExposedDropdownMenu(expanded = categoryMenuOpen, onDismissRequest = { categoryMenuOpen = false }) {
                        categories.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.categoryName) },
                                onClick = {
                                    selectedCategoryId = c.categoryId
                                    category = c.categoryName
                                    categoryMenuOpen = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("Reference") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DeepTeal, unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = stock, onValueChange = { stock = it.filter(Char::isDigit) }, label = { Text("Stock") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DeepTeal, unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant))
                    OutlinedTextField(value = lowStockThreshold, onValueChange = { lowStockThreshold = it.filter(Char::isDigit) }, label = { Text("Alert below") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DeepTeal, unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = standardPrice, onValueChange = { standardPrice = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Price") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DeepTeal, unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant))
                    OutlinedTextField(value = materialCost, onValueChange = { materialCost = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Material Cost") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DeepTeal, unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                aiBusy = true
                                val suggestion = vm.suggestPriceBand(
                                    productName = name.ifBlank { product?.name.orEmpty() },
                                    category = categories.firstOrNull { it.categoryId == selectedCategoryId }?.categoryName ?: category,
                                    materialCost = materialCost.toDoubleOrNull() ?: 0.0,
                                    existingPrice = standardPrice.toDoubleOrNull(),
                                )
                                priceSuggestion = suggestion
                                standardPrice = "%.0f".format((suggestion.minPrice + suggestion.maxPrice) / 2)
                                aiBusy = false
                            }
                        },
                        enabled = !aiBusy,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Outlined.AttachMoney, null, modifier = Modifier.size(16.dp), tint = DeepTeal)
                        Spacer(Modifier.width(6.dp))
                        Text("Suggest price")
                    }
                    if (priceSuggestion != null) {
                        AssistChip(
                            onClick = {},
                            label = { Text(priceSuggestion!!.confidenceLabel) },
                            leadingIcon = { Icon(Icons.Outlined.EmojiEvents, null, modifier = Modifier.size(14.dp)) }
                        )
                    }
                }
                if (priceSuggestion != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f))
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Price band ₹${"%,.0f".format(priceSuggestion!!.minPrice)} - ₹${"%,.0f".format(priceSuggestion!!.maxPrice)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            LinearProgressIndicator(
                                progress = { priceSuggestion!!.confidenceScore.toFloat() },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                color = DeepTeal,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text(priceSuggestion!!.rationale, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), minLines = 2, shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DeepTeal, unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant))
                // ── Image Picker ──────────────────────────────────────────
                Text("Product Image", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = DeepTeal)
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { imagePicker.launch("image/*") },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, DeepTeal.copy(alpha = 0.3f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (imageUrl.isNotBlank()) {
                        AsyncImage(model = imageUrl, contentDescription = null, modifier = Modifier.fillMaxWidth().height(120.dp), contentScale = ContentScale.Crop)
                    } else {
                        Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.AddPhotoAlternate, null, tint = DeepTeal)
                                Spacer(Modifier.width(8.dp))
                                Text("Tap to pick image from device", fontSize = 13.sp, color = DeepTeal)
                            }
                        }
                    }
                }
                // ── Color Variants ────────────────────────────────────────
                Text("Color Variants", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = DeepTeal)
                for (idx in localVariants.indices) {
                    val v: ColorVariant = localVariants[idx]
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        val swatch: androidx.compose.ui.graphics.Color = try {
                            val hex = if (v.colorHex.startsWith("#")) v.colorHex else "#${v.colorHex}"
                            androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(hex))
                        } catch (_: Exception) { DeepTeal }
                        Box(Modifier.size(20.dp).clip(CircleShape).background(swatch))
                        Spacer(Modifier.width(8.dp))
                        Spacer(Modifier.width(6.dp))
                        Spacer(Modifier.width(6.dp))
                        Column(Modifier.weight(1f)) {
                            Text(v.colorName, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${v.colorHex} • ${v.priceOverride?.let { "₹${"%,.0f".format(it)}" } ?: "Base price"}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        // photo upload disabled
                        IconButton(onClick = { localVariants.removeAt(idx) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.Close, null, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newVariantName, onValueChange = { newVariantName = it }, label = { Text("Name") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(10.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DeepTeal, unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant))
                    OutlinedTextField(value = newVariantHex, onValueChange = { newVariantHex = it }, label = { Text("#Hex") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(10.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DeepTeal, unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant))
                    OutlinedTextField(
                        value = newVariantPrice,
                        onValueChange = { newVariantPrice = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Price") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DeepTeal, unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant)
                    )
                    IconButton(onClick = {
                        if (newVariantName.isNotBlank()) {
                            val hex = if (newVariantHex.startsWith("#")) newVariantHex.trim() else "#${newVariantHex.trim()}".ifBlank { "#888888" }
                            localVariants.add(
                                ColorVariant(
                                    productId = product?.id ?: "",
                                    colorName = newVariantName.trim(),
                                    colorHex = hex.ifBlank { "#888888" },
                                    priceOverride = newVariantPrice.toDoubleOrNull(),
                                )
                            )
                            newVariantName = ""
                            newVariantHex = ""
                            newVariantPrice = ""
                            
                        }
                    }) {
                        Icon(Icons.Outlined.AddCircleOutline, null, tint = DeepTeal)
                    }
                }
                // color photo upload removed
                if (error.isNotBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    )
}

@Composable
private fun DeleteProductDialog(
    product: Product,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onConfirm) { Text("Delete") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text("Delete ${product.name}?") },
        text = { Text("This removes the product from inventory. Existing sales history stays intact.") }
    )
}

@Composable
private fun RestockPlanRow(alert: SmartRestockAlert) {
    val recommendationQty = (alert.recentWeeklySales.coerceAtLeast(4) + alert.lowStockThreshold).coerceAtLeast(alert.lowStockThreshold)
    val status = when {
        alert.stock <= alert.lowStockThreshold -> "Immediate"
        alert.estDaysLeft != null && alert.estDaysLeft <= 7 -> "This week"
        else -> "Monitor"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(alert.productName, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "Stock ${alert.stock} • Suggested make +$recommendationQty",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(status, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
    }
}

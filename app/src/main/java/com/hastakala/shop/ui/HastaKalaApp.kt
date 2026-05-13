package com.hastakala.shop.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.net.Uri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hastakala.shop.ui.components.BottomNav
import com.hastakala.shop.ui.components.TopBar
import com.hastakala.shop.ui.navigation.Routes
import com.hastakala.shop.ui.screens.*
import com.hastakala.shop.ui.theme.DeepTeal
import com.hastakala.shop.ui.theme.HastaKalaTheme
import com.hastakala.shop.ui.theme.MintGreen
import com.hastakala.shop.viewmodel.MainViewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun HastaKalaApp() {
    val context = LocalContext.current
    val authPrefs = remember(context) {
        runCatching {
            val masterKey = androidx.security.crypto.MasterKey.Builder(context).setKeyScheme(androidx.security.crypto.MasterKey.KeyScheme.AES256_GCM).build()
            androidx.security.crypto.EncryptedSharedPreferences.create(
                context,
                "auth_prefs",
                masterKey,
                androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrElse {
            context.getSharedPreferences("auth_prefs", android.content.Context.MODE_PRIVATE)
        }
    }
    val profilePrefs = remember(context) { context.getSharedPreferences("profile_prefs", android.content.Context.MODE_PRIVATE) }
    val uiPrefs = remember(context) { context.getSharedPreferences("ui_prefs", android.content.Context.MODE_PRIVATE) }
    val builtInProfilePhotoUri = remember(context) { "android.resource://${context.packageName}/drawable/artisan_profile_photo" }
    val builtInShopLogoUri = remember(context) { "android.resource://${context.packageName}/drawable/shop_logo" }
    var isAuthenticated by remember { mutableStateOf(authPrefs.getBoolean("isAuthenticated", false)) }
    var appFontScale by remember { mutableFloatStateOf(uiPrefs.getFloat("fontScale", 1.0f).coerceIn(0.85f, 1.35f)) }
    val nav = rememberNavController()
    val vm: MainViewModel = viewModel()
    val products by vm.products.collectAsStateWithLifecycle()
    val recentSales by vm.recentSales.collectAsStateWithLifecycle()
    val diaryEntries by vm.diaryEntries.collectAsStateWithLifecycle()
    val backstack by nav.currentBackStackEntryAsState()
    val current = backstack?.destination?.route ?: Routes.SPLASH
    
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showSearchDialog by remember { mutableStateOf(false) }
    var billingMenuOpen by remember { mutableStateOf(true) }
    val showGlobalTopBar = current != Routes.SPLASH && current != Routes.AUTH && current != Routes.PROFILE && current != Routes.DIARY && current != Routes.ABOUT && current != Routes.SETTINGS
    val showBack = current in setOf(Routes.ADD_SALE, Routes.HISTORY, Routes.ANALYTICS, Routes.STOCK, Routes.ALERTS, Routes.CALCULATOR, Routes.ABOUT, Routes.SETTINGS, Routes.CATEGORIES) &&
        nav.previousBackStackEntry != null

    LaunchedEffect(isAuthenticated) {
        if (isAuthenticated) {
            vm.ensureSeedData()
        }
    }

    val drawerShopName = remember(current, isAuthenticated) {
        profilePrefs.getString("shopName", null)
            ?: authPrefs.getString("shopName", "Hasta-Kala Shop")
            ?: "Hasta-Kala Shop"
    }
    val drawerOwnerName = remember(current, isAuthenticated) {
        profilePrefs.getString("name", null)
            ?: authPrefs.getString("name", "Artisan")
            ?: "Artisan"
    }
    val profilePhotoUri = remember(current, isAuthenticated) {
        profilePrefs.getString("profilePhotoUri", builtInProfilePhotoUri) ?: builtInProfilePhotoUri
    }
    val shopLogoUri = remember(current, isAuthenticated) {
        profilePrefs.getString("shopLogoUri", authPrefs.getString("shopLogoUri", builtInShopLogoUri)) ?: builtInShopLogoUri
    }

    val (topTitle, topSubtitle) = when (current) {
        Routes.DASHBOARD -> "Hasta-Kala" to "Artisan Dashboard"
        Routes.ADD_SALE -> "Quick Sale" to "Record sale details"
        Routes.HISTORY -> "Sales Log" to "Transaction history"
        Routes.ANALYTICS -> "Performance Hub" to "Business analytics"
        Routes.STOCK -> "Inventory Control" to "Stock and restock"
        Routes.ALERTS -> "Notifications" to "Low stock alerts"
        Routes.CATEGORIES -> "Categories" to "Manage product groups"
        Routes.ABOUT -> "About Hasta-Kala" to "Project goals and guidance"
        Routes.SETTINGS -> "Settings" to "App preferences"
        else -> "Hasta-Kala" to "Artisan Dashboard"
    }

    HastaKalaTheme {
        val baseDensity = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(baseDensity.density, baseDensity.fontScale * appFontScale)
        ) {
            ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = current != Routes.SPLASH && current != Routes.AUTH,
            drawerContent = {
                ModalDrawerSheet(
                    drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                    drawerContainerColor = MaterialTheme.colorScheme.surface,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .background(Brush.verticalGradient(listOf(DeepTeal, MintGreen))),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Column(Modifier.padding(20.dp)) {
                            Box(
                                Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!shopLogoUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = shopLogoUri,
                                        contentDescription = "Shop logo",
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = com.hastakala.shop.R.drawable.app_icon),
                                        contentDescription = "App logo",
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(drawerShopName, color = MaterialTheme.colorScheme.onPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black)
                            Text("$drawerOwnerName • Artisan Management Suite", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f), fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    
                    DrawerItem("Dashboard", Icons.Outlined.Dashboard, current == Routes.DASHBOARD) {
                        scope.launch { drawerState.close() }
                        nav.navigate(Routes.DASHBOARD) {
                            popUpTo(Routes.DASHBOARD) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                    NavigationDrawerItem(
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Billing", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Icon(
                                    if (billingMenuOpen) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = null
                                )
                            }
                        },
                        selected = current == Routes.ADD_SALE || current == Routes.HISTORY,
                        onClick = { billingMenuOpen = !billingMenuOpen },
                        icon = { Icon(Icons.AutoMirrored.Outlined.ReceiptLong, null) },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = DeepTeal.copy(alpha = 0.1f),
                            selectedIconColor = DeepTeal,
                            selectedTextColor = DeepTeal,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    AnimatedVisibility(visible = billingMenuOpen) {
                        Column {
                            DrawerSubItem("Quick Bill", Icons.Outlined.PointOfSale, current == Routes.ADD_SALE) {
                                scope.launch { drawerState.close() }
                                if (current != Routes.ADD_SALE) {
                                    nav.navigate(Routes.ADD_SALE) {
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                            DrawerSubItem("Sales History", Icons.Outlined.History, current == Routes.HISTORY) {
                                scope.launch { drawerState.close() }
                                if (current != Routes.HISTORY) {
                                    nav.navigate(Routes.HISTORY) {
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        }
                    }
                    DrawerItem("Analytics", Icons.Outlined.QueryStats, current == Routes.ANALYTICS) {
                        scope.launch { drawerState.close() }
                        if (current != Routes.ANALYTICS) {
                            nav.navigate(Routes.ANALYTICS) {
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                    DrawerItem("Artisan Profile", Icons.Outlined.Person, current == Routes.PROFILE) {
                        scope.launch { drawerState.close() }
                        if (current != Routes.PROFILE) {
                            nav.navigate(Routes.PROFILE) { 
                                launchSingleTop = true
                                restoreState = false
                            }
                        } else {
                            scope.launch { drawerState.close() }
                        }
                    }
                    DrawerItem("My Notes", Icons.Outlined.EditNote, current == Routes.DIARY) {
                        scope.launch { drawerState.close() }
                        if (current != Routes.DIARY) {
                            nav.navigate(Routes.DIARY) { 
                                launchSingleTop = true
                                restoreState = false
                            }
                        } else {
                            scope.launch { drawerState.close() }
                        }
                    }
                    DrawerItem("Stock Inventory", Icons.Outlined.Inventory2, current == Routes.STOCK) {
                        scope.launch { drawerState.close() }
                        if (current != Routes.STOCK) {
                            nav.navigate(Routes.STOCK) { 
                                launchSingleTop = true
                                restoreState = true
                            }
                        } else {
                            scope.launch { drawerState.close() }
                        }
                    }
                    DrawerItem("Notifications", Icons.Outlined.NotificationsActive, current == Routes.ALERTS) {
                        scope.launch { drawerState.close() }
                        if (current != Routes.ALERTS) {
                            nav.navigate(Routes.ALERTS) {
                                launchSingleTop = true
                                restoreState = true
                            }
                        } else {
                            scope.launch { drawerState.close() }
                        }
                    }
                    DrawerItem("Categories", Icons.Outlined.Category, current == Routes.CATEGORIES) {
                        scope.launch { drawerState.close() }
                        if (current != Routes.CATEGORIES) {
                            nav.navigate(Routes.CATEGORIES) {
                                launchSingleTop = true
                                restoreState = false
                            }
                        }
                    }
                    DrawerItem("Calculator", Icons.Outlined.Calculate, current == Routes.CALCULATOR) {
                        scope.launch { drawerState.close() }
                        if (current != Routes.CALCULATOR) {
                            nav.navigate(Routes.CALCULATOR) {
                                launchSingleTop = true
                                restoreState = true
                            }
                        } else {
                            scope.launch { drawerState.close() }
                        }
                    }
                    
                    Spacer(Modifier.height(24.dp))
                    HorizontalDivider(Modifier.padding(horizontal = 20.dp))
                    DrawerItem("About App", Icons.Outlined.Info, current == Routes.ABOUT) {
                        scope.launch { drawerState.close() }
                        if (current != Routes.ABOUT) {
                            nav.navigate(Routes.ABOUT) {
                                launchSingleTop = true
                                restoreState = false
                            }
                        }
                    }
                    DrawerItem("Settings", Icons.Outlined.Settings, current == Routes.SETTINGS) {
                        scope.launch { drawerState.close() }
                        if (current != Routes.SETTINGS) {
                            nav.navigate(Routes.SETTINGS) {
                                launchSingleTop = true
                            }
                        }
                    }
                    DrawerItem("Sign Out", Icons.AutoMirrored.Outlined.Logout, false) {
                        scope.launch {
                            drawerState.close()
                            val imagesDir = File(context.filesDir, "images")
                            if (imagesDir.exists()) imagesDir.deleteRecursively()
                            val billsDir = File(context.filesDir, "bills")
                            if (billsDir.exists()) billsDir.deleteRecursively()
                            context.cacheDir.listFiles()?.forEach { file ->
                                if (file.name.startsWith("hasta_kala_bill_")) file.delete()
                            }
                            vm.clearAllBusinessDataSync()
                            authPrefs.edit().clear().apply()
                            profilePrefs.edit().clear().apply()
                            uiPrefs.edit().clear().apply()
                            context.getSharedPreferences("ai_prefs", android.content.Context.MODE_PRIVATE).edit().clear().apply()
                            authPrefs.edit().putBoolean("isAuthenticated", false).apply()
                            isAuthenticated = false
                            nav.navigate(Routes.AUTH) {
                                popUpTo(Routes.DASHBOARD) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    }
                }
            }
            ) {
                Scaffold(
                topBar = { 
                    if (showGlobalTopBar) {
                        TopBar(
                            title = topTitle,
                            subtitle = topSubtitle,
                            showBack = showBack,
                            onNavigationClick = {
                                if (showBack) {
                                    nav.popBackStack()
                                } else {
                                    scope.launch { drawerState.open() }
                                }
                            },
                            onProfileClick = {
                                if (current != Routes.PROFILE) {
                                    nav.navigate(Routes.PROFILE) { launchSingleTop = true }
                                }
                            },
                            onSearchClick = { showSearchDialog = true },
                            profilePhotoUri = profilePhotoUri
                        ) 
                    }
                },
                bottomBar = {
                    val hideBottomBar = current == Routes.SPLASH || current == Routes.AUTH || current == Routes.PROFILE || current == Routes.DIARY || current == Routes.ABOUT || current == Routes.CALCULATOR || current == Routes.SETTINGS || current == Routes.CATEGORIES || current == Routes.ALERTS
                    if (!hideBottomBar) {
                        BottomNav(current) { route ->
                            if (route != current) nav.navigate(route) {
                                popUpTo(Routes.DASHBOARD) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                },
                ) { padding ->
                    NavHost(
                    navController = nav,
                    startDestination = Routes.SPLASH,
                    modifier = Modifier.padding(padding),
                    enterTransition = { fadeIn(tween(400)) + slideInHorizontally(tween(500)) { it / 10 } },
                    exitTransition = { fadeOut(tween(300)) },
                ) {
                    composable(Routes.SPLASH) {
                        SplashScreen(onFinish = {
                            nav.navigate(if (isAuthenticated) Routes.DASHBOARD else Routes.AUTH) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        })
                    }
                    composable(Routes.AUTH) {
                        AuthScreen(
                            onAuthenticated = {
                                isAuthenticated = authPrefs.getBoolean("isAuthenticated", false)
                                vm.ensureSeedData()
                                nav.navigate(Routes.DASHBOARD) {
                                    popUpTo(Routes.AUTH) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                    composable(Routes.DASHBOARD) {
                        DashboardScreen(vm,
                            onAddSale = { nav.navigate(Routes.ADD_SALE) },
                            onAnalytics = { nav.navigate(Routes.ANALYTICS) },
                            onHistory = { nav.navigate(Routes.HISTORY) },
                            onStock = { nav.navigate(Routes.STOCK) },
                            onCalculator = { nav.navigate(Routes.CALCULATOR) })
                    }
                    composable(Routes.ADD_SALE) { QuickBillScreen(vm) }
                    composable(Routes.HISTORY) { HistoryScreen(vm) }
                    composable(Routes.ANALYTICS) { AnalyticsScreen(vm) }
                    composable(Routes.STOCK) { StockScreen(vm) }
                    composable(Routes.ALERTS) { NotificationsScreen(vm = vm, onOpenStock = { query ->
                        if (!query.isNullOrBlank()) {
                            uiPrefs.edit().putString("pendingStockSearchQuery", query).apply()
                        }
                        nav.navigate(Routes.STOCK) { launchSingleTop = true }
                    }) }
                    composable(Routes.CATEGORIES) { CategoryManagementScreen(vm = vm, onBack = { nav.popBackStack() }) }
                    composable(Routes.CALCULATOR) {
                        CalculatorScreen(
                            onBack = { nav.popBackStack() },
                            onUseResult = {
                                nav.navigate(Routes.ADD_SALE) { launchSingleTop = true }
                            }
                        )
                    }
                    composable(Routes.PROFILE) { ProfileScreen(vm = vm) { nav.popBackStack() } }
                    composable(Routes.DIARY) { DiaryScreen(vm = vm) { nav.popBackStack() } }
                    composable(Routes.ABOUT) {
                        AboutScreen(
                            onBack = { nav.popBackStack() },
                            onOpenQuickSale = {
                                nav.navigate(Routes.ADD_SALE) {
                                    popUpTo(Routes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenAnalytics = {
                                nav.navigate(Routes.ANALYTICS) {
                                    popUpTo(Routes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenStock = {
                                nav.navigate(Routes.STOCK) {
                                    popUpTo(Routes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            vm = vm,
                            onBack = { nav.popBackStack() },
                            fontScale = appFontScale,
                            onFontScaleChange = { scale ->
                                appFontScale = scale
                                uiPrefs.edit().putFloat("fontScale", scale).apply()
                            }
                        )
                    }
                }
            }
            }

            if (showSearchDialog) {
                GlobalSearchDialog(
                    products = products,
                    recentSales = recentSales,
                    diaryEntries = diaryEntries,
                    onDismiss = { showSearchDialog = false },
                    onOpenStock = { query ->
                        val editor = uiPrefs.edit()
                        if (!query.isNullOrBlank()) editor.putString("pendingStockSearchQuery", query) else editor.remove("pendingStockSearchQuery")
                        editor.apply()
                        showSearchDialog = false
                        nav.navigate(Routes.STOCK) { launchSingleTop = true }
                    },
                    onOpenHistory = { query ->
                        val editor = uiPrefs.edit()
                        if (!query.isNullOrBlank()) editor.putString("pendingHistorySearchQuery", query) else editor.remove("pendingHistorySearchQuery")
                        editor.apply()
                        showSearchDialog = false
                        nav.navigate(Routes.HISTORY) { launchSingleTop = true }
                    },
                    onOpenDiary = { entryId ->
                        val editor = uiPrefs.edit()
                        if (entryId != null) {
                            editor.putLong("pendingDiaryEntryId", entryId)
                        } else {
                            editor.remove("pendingDiaryEntryId")
                        }
                        editor.apply()
                        showSearchDialog = false
                        nav.navigate(Routes.DIARY) { launchSingleTop = true }
                    }
                )
            }
        }
    }
}

@Composable
private fun GlobalSearchDialog(
    products: List<com.hastakala.shop.data.entities.Product>,
    recentSales: List<com.hastakala.shop.data.entities.Sale>,
    diaryEntries: List<com.hastakala.shop.data.entities.DiaryEntryEntity>,
    onDismiss: () -> Unit,
    onOpenStock: (String?) -> Unit,
    onOpenHistory: (String?) -> Unit,
    onOpenDiary: (Long?) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val normalized = query.trim()
    val filteredProducts = remember(products, normalized) {
        if (normalized.isBlank()) products.take(5)
        else products.filter {
            it.name.contains(normalized, ignoreCase = true) ||
                it.ref.contains(normalized, ignoreCase = true) ||
                it.category.contains(normalized, ignoreCase = true) ||
                it.description.contains(normalized, ignoreCase = true)
        }.take(6)
    }
    val filteredSales = remember(recentSales, normalized) {
        if (normalized.isBlank()) recentSales.take(5)
        else recentSales.filter {
            it.productName.contains(normalized, ignoreCase = true) ||
                it.color.contains(normalized, ignoreCase = true) ||
                it.saleType.contains(normalized, ignoreCase = true)
        }.take(6)
    }
    val filteredDiary = remember(diaryEntries, normalized) {
        if (normalized.isBlank()) diaryEntries.take(5)
        else diaryEntries.filter {
            it.note.contains(normalized, ignoreCase = true) ||
                it.category.contains(normalized, ignoreCase = true)
        }.take(6)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Search shop data") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    trailingIcon = if (query.isNotBlank()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Close, null)
                            }
                        }
                    } else null,
                    singleLine = true,
                    label = { Text("Search products or sales") },
                    shape = RoundedCornerShape(16.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AssistChip(onClick = { onOpenStock(null) }, label = { Text("Open Stock") }, leadingIcon = { Icon(Icons.Outlined.Inventory2, null, modifier = Modifier.size(16.dp)) })
                    AssistChip(onClick = { onOpenHistory(null) }, label = { Text("Open History") }, leadingIcon = { Icon(Icons.Outlined.History, null, modifier = Modifier.size(16.dp)) })
                    AssistChip(onClick = { onOpenDiary(null) }, label = { Text("Open Diary") }, leadingIcon = { Icon(Icons.Outlined.EditNote, null, modifier = Modifier.size(16.dp)) })
                }

                Text("Products", fontWeight = FontWeight.Bold, color = DeepTeal, fontSize = 12.sp)
                if (filteredProducts.isEmpty()) {
                    Text("No matching products", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredProducts.forEach { product ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenStock(product.name) }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(product.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${product.category} • ${product.ref}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text("₹${"%,.0f".format(product.standardPrice)}", fontWeight = FontWeight.Bold, color = DeepTeal)
                                }
                            }
                        }
                    }
                }

                Text("Sales", fontWeight = FontWeight.Bold, color = DeepTeal, fontSize = 12.sp)
                if (filteredSales.isEmpty()) {
                    Text("No matching sales", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredSales.forEach { sale ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenHistory(sale.productName) }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(sale.productName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${sale.saleType} • ${sale.color}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text("₹${"%,.0f".format(sale.price * sale.quantity)}", fontWeight = FontWeight.Bold, color = DeepTeal)
                                }
                            }
                        }
                    }
                }

                Text("Diary", fontWeight = FontWeight.Bold, color = DeepTeal, fontSize = 12.sp)
                if (filteredDiary.isEmpty()) {
                    Text("No matching diary notes", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredDiary.forEach { entry ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenDiary(entry.id) }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(entry.category, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(entry.note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text("₹${"%,.0f".format(entry.saleValue)}", fontWeight = FontWeight.Bold, color = DeepTeal)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun DrawerItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    NavigationDrawerItem(
        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, null) },
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = DeepTeal.copy(alpha = 0.1f),
            selectedIconColor = DeepTeal,
            selectedTextColor = DeepTeal,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

@Composable
private fun DrawerSubItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    NavigationDrawerItem(
        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, null, modifier = Modifier.size(18.dp)) },
        modifier = Modifier.padding(start = 26.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = DeepTeal.copy(alpha = 0.08f),
            selectedIconColor = DeepTeal,
            selectedTextColor = DeepTeal,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

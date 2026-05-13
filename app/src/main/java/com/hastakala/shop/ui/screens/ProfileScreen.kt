package com.hastakala.shop.ui.screens

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hastakala.shop.ui.components.contentHorizontalPadding
import com.hastakala.shop.ui.components.sectionSpacing
import com.hastakala.shop.ui.theme.DeepTeal
import com.hastakala.shop.ui.theme.MintGreen
import com.hastakala.shop.ui.theme.Amber
import com.hastakala.shop.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ProfileScreen(vm: MainViewModel, onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val builtInProfilePhotoUri = remember(context) { "android.resource://${context.packageName}/drawable/artisan_profile_photo" }
    val builtInShopLogoUri = remember(context) { "android.resource://${context.packageName}/drawable/shop_logo" }
    val builtInShopPhotoUri = remember(context) { "android.resource://${context.packageName}/drawable/shop_photo" }
    val prefs = remember(context) {
        context.getSharedPreferences("profile_prefs", Context.MODE_PRIVATE)
    }
    val authPrefs = remember(context) {
        context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
    }

    var name by rememberSaveable {
        mutableStateOf(prefs.getString("name", authPrefs.getString("name", "Aruna Devi")) ?: "Aruna Devi")
    }
    var shopName by rememberSaveable {
        mutableStateOf(prefs.getString("shopName", authPrefs.getString("shopName", "Hasta-Kala Handicrafts")) ?: "Hasta-Kala Handicrafts")
    }
    var phone by rememberSaveable {
        mutableStateOf(prefs.getString("phone", authPrefs.getString("phone", "+91 98765 43210")) ?: "+91 98765 43210")
    }
    var email by rememberSaveable {
        mutableStateOf(prefs.getString("email", authPrefs.getString("email", "info@hastakala.craft")) ?: "info@hastakala.craft")
    }
    var website by rememberSaveable {
        mutableStateOf(prefs.getString("website", "www.hastakala.craft") ?: "www.hastakala.craft")
    }
    var location by rememberSaveable {
        mutableStateOf(prefs.getString("location", "Bengaluru, Karnataka") ?: "Bengaluru, Karnataka")
    }
    var saved by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val weekSales by vm.weekSales.collectAsStateWithLifecycle()
    val totalProducts by vm.totalProducts.collectAsStateWithLifecycle()
    val recentSales by vm.recentSales.collectAsStateWithLifecycle()
    val avgSale = if (recentSales.isNotEmpty()) recentSales.take(20).map { it.price }.average() else 0.0

    var profilePhotoUri by rememberSaveable {
        mutableStateOf(prefs.getString("profilePhotoUri", builtInProfilePhotoUri) ?: builtInProfilePhotoUri)
    }
    var shopLogoUri by rememberSaveable {
        mutableStateOf(prefs.getString("shopLogoUri", builtInShopLogoUri) ?: builtInShopLogoUri)
    }
    var shopPhotoUri by rememberSaveable {
        mutableStateOf(prefs.getString("shopPhotoUri", builtInShopPhotoUri) ?: builtInShopPhotoUri)
    }
    var expandedPhotoUri by remember { mutableStateOf<String?>(null) }
    var expandedPhotoTitle by remember { mutableStateOf("") }
    var sourceTarget by remember { mutableStateOf<String?>(null) }
    var pendingCapturePath by remember { mutableStateOf<String?>(null) }
    var pendingCaptureTarget by remember { mutableStateOf<String?>(null) }

    fun copyToInternal(uri: Uri, filename: String): String? = runCatching {
        val dir = File(context.filesDir, "images").also { it.mkdirs() }
        val dest = File(dir, filename)
        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        }
        dest.absolutePath
    }.getOrNull()

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val path = withContext(Dispatchers.IO) {
                    copyToInternal(uri, "profile_photo_${System.currentTimeMillis()}.jpg") ?: uri.toString()
                }
                prefs.edit().putString("profilePhotoUri", path).apply()
                profilePhotoUri = path
            }
        }
    }
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val path = withContext(Dispatchers.IO) {
                    copyToInternal(uri, "shop_logo_${System.currentTimeMillis()}.jpg") ?: uri.toString()
                }
                prefs.edit().putString("shopLogoUri", path).apply()
                shopLogoUri = path
            }
        }
    }
    val shopPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val path = withContext(Dispatchers.IO) {
                    copyToInternal(uri, "shop_photo_${System.currentTimeMillis()}.jpg") ?: uri.toString()
                }
                prefs.edit().putString("shopPhotoUri", path).apply()
                shopPhotoUri = path
            }
        }
    }

    val cameraCapture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && !pendingCapturePath.isNullOrBlank()) {
            val path = pendingCapturePath!!
            when (pendingCaptureTarget) {
                "profile" -> {
                    prefs.edit().putString("profilePhotoUri", path).apply()
                    profilePhotoUri = path
                }
                "logo" -> {
                    prefs.edit().putString("shopLogoUri", path).apply()
                    shopLogoUri = path
                }
                "shop" -> {
                    prefs.edit().putString("shopPhotoUri", path).apply()
                    shopPhotoUri = path
                }
            }
        }
        pendingCapturePath = null
        pendingCaptureTarget = null
    }

    fun launchCameraFor(target: String) {
        val dir = File(context.filesDir, "images").also { it.mkdirs() }
        val fileName = when (target) {
            "profile" -> "profile_photo_${System.currentTimeMillis()}.jpg"
            "logo" -> "shop_logo_${System.currentTimeMillis()}.jpg"
            else -> "shop_photo_${System.currentTimeMillis()}.jpg"
        }
        val file = File(dir, fileName)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCapturePath = file.absolutePath
        pendingCaptureTarget = target
        cameraCapture.launch(uri)
    }
    
    val horizontalPadding = contentHorizontalPadding()
    val sectionGap = sectionSpacing()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding, vertical = 8.dp)
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, Modifier.size(32.dp)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = DeepTeal)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                "Artisan Profile",
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                color = DeepTeal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(sectionGap))

        // Profile Avatar
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(128.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(DeepTeal.copy(alpha = 0.08f))
                    .border(1.dp, DeepTeal.copy(alpha = 0.18f), RoundedCornerShape(24.dp))
                    .clickable {
                        if (profilePhotoUri.isNullOrBlank()) photoPicker.launch("image/*")
                        else {
                            expandedPhotoUri = profilePhotoUri
                            expandedPhotoTitle = "Profile Photo"
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (profilePhotoUri != null) {
                    AsyncImage(
                        model = profilePhotoUri,
                        contentDescription = "Profile photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(Icons.Outlined.Person, null, tint = DeepTeal, modifier = Modifier.size(56.dp))
                }
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DeepTeal)
                        .padding(8.dp)
                        .clickable { sourceTarget = "profile" }
                ) {
                    Icon(Icons.Outlined.PhotoCamera, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            if (profilePhotoUri == null) "Tap avatar to upload profile photo" else "Profile photo updated",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Spacer(Modifier.height(14.dp))
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(1.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(DeepTeal.copy(alpha = 0.08f))
                        .border(1.dp, DeepTeal.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (shopLogoUri != null) {
                        AsyncImage(
                            model = shopLogoUri,
                            contentDescription = "Shop logo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(Icons.Outlined.Storefront, null, tint = DeepTeal, modifier = Modifier.size(24.dp))
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text("Shop Logo", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        if (shopLogoUri == null) "Tap to upload logo used on splash" else "Logo synced for splash",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row {
                    IconButton(onClick = {
                        if (!shopLogoUri.isNullOrBlank()) {
                            expandedPhotoUri = shopLogoUri
                            expandedPhotoTitle = "Shop Logo"
                        }
                    }) {
                        Icon(Icons.Outlined.Visibility, null, tint = DeepTeal)
                    }
                    IconButton(onClick = { sourceTarget = "logo" }) {
                        Icon(Icons.Outlined.PhotoCamera, null, tint = DeepTeal)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Shop Photo
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(1.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(14.dp))
                        .background(DeepTeal.copy(alpha = 0.08f))
                        .border(1.dp, DeepTeal.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (shopPhotoUri != null) {
                        AsyncImage(model = shopPhotoUri, contentDescription = "Shop photo", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        Icon(Icons.Outlined.PhotoLibrary, null, tint = DeepTeal, modifier = Modifier.size(24.dp))
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text("Shop Photo", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        if (shopPhotoUri == null) "Tap to upload shop/workspace photo" else "Shop photo uploaded",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Row {
                    IconButton(onClick = {
                        if (!shopPhotoUri.isNullOrBlank()) {
                            expandedPhotoUri = shopPhotoUri
                            expandedPhotoTitle = "Shop Photo"
                        }
                    }) {
                        Icon(Icons.Outlined.Visibility, null, tint = DeepTeal)
                    }
                    IconButton(onClick = { sourceTarget = "shop" }) {
                        Icon(Icons.Outlined.PhotoCamera, null, tint = DeepTeal)
                    }
                }
            }
        }

        Spacer(Modifier.height(sectionGap))

        // Business Stats Cards
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = "Week Sales",
                value = "₹${"%,.0f".format(weekSales)}",
                icon = Icons.Outlined.AttachMoney,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Products",
                value = totalProducts.toString(),
                icon = Icons.Outlined.Inventory2,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Avg Sale",
                value = "₹${"%,.0f".format(avgSale)}",
                icon = Icons.Outlined.Star,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(sectionGap))

        // Profile Information
        Text("Personal Information", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DeepTeal)
        Spacer(Modifier.height(12.dp))
        
        ProfileField("Artisan Name", name) { name = it }
        Spacer(Modifier.height(16.dp))
        ProfileField("Shop Name", shopName) { shopName = it }
        Spacer(Modifier.height(16.dp))
        ProfileField("Email", email) { email = it }
        Spacer(Modifier.height(16.dp))
        ProfileField("Phone Number", phone) { phone = it }

        Spacer(Modifier.height(sectionGap))

        // Contact & Social
        Text("Contact & Links", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DeepTeal)
        Spacer(Modifier.height(12.dp))
        ProfileField("Website", website) { website = it }
        Spacer(Modifier.height(16.dp))
        ProfileField("Location", location) { location = it }

        Spacer(Modifier.height(sectionGap))

        Button(
            onClick = {
                prefs.edit()
                    .putString("name", name)
                    .putString("shopName", shopName)
                    .putString("phone", phone)
                    .putString("email", email)
                    .putString("website", website)
                    .putString("location", location)
                    .putString("profilePhotoUri", profilePhotoUri)
                    .putString("shopLogoUri", shopLogoUri)
                    .putString("shopPhotoUri", shopPhotoUri)
                    .apply()
                authPrefs.edit()
                    .putString("name", name)
                    .putString("shopName", shopName)
                    .putString("phone", phone)
                    .putString("email", email)
                    .putString("website", website)
                    .putString("location", location)
                    .putString("shopLogoUri", shopLogoUri)
                    .putLong("lastSyncAt", System.currentTimeMillis())
                    .apply()
                saved = true
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DeepTeal)
        ) {
            Icon(Icons.Outlined.Check, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Save Profile Changes", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        
        if (saved) {
            Spacer(Modifier.height(12.dp))
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MintGreen.copy(alpha = 0.15f)),
                border = BorderStroke(1.dp, MintGreen),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = MintGreen, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Profile saved successfully!", fontWeight = FontWeight.SemiBold, color = DeepTeal)
                }
            }
            LaunchedEffect(Unit) { 
                delay(2000)
                saved = false
            }
        }
        
        Spacer(Modifier.height(80.dp))
    }

    if (!expandedPhotoUri.isNullOrBlank()) {
        Dialog(onDismissRequest = { expandedPhotoUri = null }) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.inverseSurface)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(expandedPhotoTitle, color = MaterialTheme.colorScheme.inverseOnSurface, fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = { expandedPhotoUri = null }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.inverseOnSurface)
                        }
                    }
                    AsyncImage(
                        model = expandedPhotoUri,
                        contentDescription = expandedPhotoTitle,
                        modifier = Modifier.fillMaxWidth().height(420.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }
    }

    if (!sourceTarget.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = { sourceTarget = null },
            title = { Text("Update photo") },
            text = { Text("Choose a source") },
            confirmButton = {
                TextButton(onClick = {
                    when (sourceTarget) {
                        "profile" -> photoPicker.launch("image/*")
                        "logo" -> logoPicker.launch("image/*")
                        "shop" -> shopPhotoPicker.launch("image/*")
                    }
                    sourceTarget = null
                }) { Text("Gallery") }
            },
            dismissButton = {
                TextButton(onClick = {
                    sourceTarget?.let { launchCameraFor(it) }
                    sourceTarget = null
                }) { Text("Camera") }
            }
        )
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(
            Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = DeepTeal, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(6.dp))
            Text(title, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, fontWeight = FontWeight.Black, fontSize = 13.sp, color = DeepTeal, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ProfileField(label: String, value: String, onValueChange: (String) -> Unit) {
    Column {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DeepTeal.copy(alpha = 0.8f))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DeepTeal,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            singleLine = true
        )
    }
}

package com.hastakala.shop.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hastakala.shop.data.entities.Sale
import com.hastakala.shop.ui.theme.*
import com.hastakala.shop.viewmodel.MainViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickBillScreen(vm: MainViewModel) {
    val products by vm.products.collectAsStateWithLifecycle()
    val recent by vm.recentSales.collectAsStateWithLifecycle()
    var selectedProductId by remember { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var selectedColor by remember { mutableStateOf("Terracotta") }
    var price by remember { mutableStateOf("") }
    var savedFlash by remember { mutableStateOf(false) }

    val selected = products.find { it.id == selectedProductId } ?: products.firstOrNull()
    LaunchedEffect(selected) {
        if (selected != null && price.isBlank()) price = selected.standardPrice.toInt().toString()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(8.dp))
        Text("Quick Bill Entry", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        Text("Fast tracking for your latest masterpiece sale.", color = InkMuted, fontSize = 13.sp)
        Spacer(Modifier.height(20.dp))

        Text("Select Product", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        ExposedDropdownMenuBox(expanded = menuOpen, onExpandedChange = { menuOpen = !menuOpen }) {
            OutlinedTextField(
                value = selected?.name ?: "Select",
                onValueChange = {},
                readOnly = true,
                trailingIcon = { Icon(Icons.Outlined.KeyboardArrowDown, null) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = CreamSoft,
                    focusedContainerColor = CreamSoft,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = Terracotta,
                ),
            )
            ExposedDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                products.forEach { p ->
                    DropdownMenuItem(text = { Text(p.name) }, onClick = {
                        selectedProductId = p.id
                        price = p.standardPrice.toInt().toString()
                        menuOpen = false
                    })
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("Select Color", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        val colors = listOf("Terracotta" to Terracotta, "Indigo" to Indigo, "Sage" to Sage, "Mustard" to Mustard)
        FlowRowSimple(items = colors) { (name, c) ->
            ColorChip(name, c, selected = selectedColor == name) { selectedColor = name }
        }

        Spacer(Modifier.height(20.dp))
        Text("Sale Price", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CreamSoft),
            elevation = CardDefaults.cardElevation(0.dp)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("₹", fontSize = 16.sp, color = InkMuted)
                Spacer(Modifier.width(12.dp))
                BasicTextFieldStyled(price, { price = it.filter { ch -> ch.isDigit() } })
            }
        }
        Text("Standard price for \"${selected?.name ?: "—"}\"", color = InkMuted,
            fontSize = 12.sp, modifier = Modifier.align(Alignment.End).padding(top = 4.dp))

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                val p = selected ?: return@Button
                val amt = price.toDoubleOrNull() ?: return@Button
                vm.addSale(Sale(productId = p.id, productName = p.name, color = selectedColor,
                    price = amt, timestamp = System.currentTimeMillis()))
                savedFlash = true
                price = ""
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Terracotta, contentColor = Cream),
        ) {
            Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(8.dp))
            Text("Save Sale", fontWeight = FontWeight.Bold)
        }

        AnimatedVisibility(savedFlash, enter = fadeIn(), exit = fadeOut()) {
            LaunchedEffect(Unit) { delay(1500); savedFlash = false }
            Box(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(10.dp))
                .background(SuccessSoft).padding(12.dp)) {
                Text("✓ Sale saved successfully!", color = SuccessGreen, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(28.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Recent Sales", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            Text("View History", color = Terracotta, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Spacer(Modifier.height(10.dp))
        recent.take(5).forEach { s ->
            RecentSaleRow(s.productName, s.color, "₹${"%,.0f".format(s.price)}")
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ColorChip(name: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    val border = if (selected) BorderStroke(2.dp, color) else BorderStroke(1.dp, Color(0xFFEDE5DA))
    Box(
        Modifier.clip(RoundedCornerShape(20.dp))
            .background(if (selected) color.copy(alpha = 0.1f) else CreamSoft)
            .clickable { onClick() }
            .border(border, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(18.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(8.dp))
            Text(name, color = if (selected) color else InkDark,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
        }
    }
}

@Composable
private fun RecentSaleRow(name: String, color: String, amount: String) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CreamSoft),
        elevation = CardDefaults.cardElevation(0.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape)
                .background(when (color.lowercase()) {
                    "indigo" -> Indigo; "sage" -> Sage; "mustard" -> Mustard; else -> Terracotta
                })) {}
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, fontWeight = FontWeight.SemiBold)
                Text("Just now", color = InkMuted, fontSize = 12.sp)
            }
            Text(amount, color = Terracotta, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun BasicTextFieldStyled(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.End),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = Color.Transparent,
            focusedContainerColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = Color.Transparent,
        ),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> FlowRowSimple(items: List<T>, content: @Composable (T) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { content(it) }
    }
}

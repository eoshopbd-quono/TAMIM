package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.i18n.QuonoStrings
import com.example.data.i18n.formatBdt
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.PlatformSettings
import com.example.data.model.Product
import com.example.data.model.SellerApprovalStatus
import com.example.data.model.SellerStore
import com.example.data.model.SupportTicket
import com.example.data.model.TicketStatus
import com.example.data.model.UserProfile
import com.example.data.model.WithdrawalRequest
import com.example.data.model.WithdrawalStatus
import com.example.ui.components.StatusPill
import com.example.ui.theme.QuonoBlueSoft
import com.example.ui.theme.QuonoCrimsonSoft
import com.example.ui.theme.QuonoEmeraldSoft
import com.example.ui.theme.QuonoOrange
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    strings: QuonoStrings,
    usersState: UiState<List<UserProfile>>,
    sellersState: UiState<List<SellerStore>>,
    productsState: UiState<List<Product>>,
    categoriesState: UiState<List<Category>>,
    ordersState: UiState<List<Order>>,
    couponsState: UiState<List<Coupon>>,
    withdrawalsState: UiState<List<WithdrawalRequest>>,
    ticketsState: UiState<List<SupportTicket>>,
    settings: PlatformSettings,
    onBack: () -> Unit,
    onSeedCatalog: () -> Unit,
    onUpdateSellerStatus: (String, SellerApprovalStatus) -> Unit,
    onSaveCategory: (String?, String, String, String, Long, Boolean) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onToggleProductFlashSale: (String, Boolean) -> Unit,
    onCreateCoupon: (String, String, String, String, Double, Double, Double, Boolean) -> Unit,
    onToggleCoupon: (String, Boolean) -> Unit,
    onUpdateOrderAndPayment: (String, OrderStatus, PaymentStatus, String) -> Unit,
    onUpdateWithdrawal: (String, WithdrawalStatus, String) -> Unit,
    onReplyTicket: (String, TicketStatus, String) -> Unit,
    onBroadcastNotification: (List<String>, String, String, String, String) -> Unit,
    onSaveSettings: (PlatformSettings) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val sellers = (sellersState as? UiState.Success)?.data ?: emptyList()
    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val coupons = (couponsState as? UiState.Success)?.data ?: emptyList()
    val withdrawals = (withdrawalsState as? UiState.Success)?.data ?: emptyList()
    val tickets = (ticketsState as? UiState.Success)?.data ?: emptyList()

    val totalSales = orders.filter { it.orderStatus != OrderStatus.CANCELLED.name && it.orderStatus != OrderStatus.REFUNDED.name }
        .sumOf { it.totalBdt }
    val totalCommission = orders.filter { it.orderStatus != OrderStatus.CANCELLED.name && it.orderStatus != OrderStatus.REFUNDED.name }
        .sumOf { it.commissionBdt }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.adminPanel) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            val tabs = listOf("Overview", "Sellers", "Catalog & Coupons", "Orders", "Payouts & Support", "Settings")
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                tabs.forEachIndexed { idx, title ->
                    Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title) })
                }
            }

            when (selectedTab) {
                0 -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { AdminKpiCard("Total Customers", "${users.size}") }
                    item { AdminKpiCard("Total Sellers", "${sellers.size} (${sellers.count { it.approvalStatus == "PENDING" }} pending)") }
                    item { AdminKpiCard("Total Products & Categories", "${products.size} products • ${categories.size} categories") }
                    item { AdminKpiCard("Total Orders", "${orders.size}") }
                    item { AdminKpiCard("Total Marketplace Sales", formatBdt(totalSales)) }
                    item { AdminKpiCard("Platform Commission Earned", formatBdt(totalCommission)) }
                    item {
                        Button(onClick = onSeedCatalog, modifier = Modifier.fillMaxWidth()) {
                            Text("Initialize / Verify Default Marketplace Catalog")
                        }
                    }
                }

                1 -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(sellers, key = { it.id }) { seller ->
                        val st = SellerApprovalStatus.fromRaw(seller.approvalStatus)
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${seller.storeName} (${seller.district})", style = MaterialTheme.typography.titleSmall)
                                        Text(seller.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(
                                        text = st.name,
                                        containerColor = if (st == SellerApprovalStatus.APPROVED) QuonoEmeraldSoft else QuonoBlueSoft,
                                        contentColor = if (st == SellerApprovalStatus.APPROVED) Color(0xFF065F46) else Color(0xFF1E40AF)
                                    )
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(onClick = { onUpdateSellerStatus(seller.id, SellerApprovalStatus.APPROVED) }) { Text("Approve") }
                                    OutlinedButton(onClick = { onUpdateSellerStatus(seller.id, SellerApprovalStatus.SUSPENDED) }) { Text("Suspend") }
                                    OutlinedButton(onClick = { onUpdateSellerStatus(seller.id, SellerApprovalStatus.REJECTED) }) { Text("Reject") }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    var showCatDialog by remember { mutableStateOf(false) }
                    var showCouponDialog by remember { mutableStateOf(false) }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { showCatDialog = true }, modifier = Modifier.weight(1f)) { Text("+ Category") }
                                Button(onClick = { showCouponDialog = true }, modifier = Modifier.weight(1f)) { Text("+ Coupon") }
                            }
                        }
                        item { Text("Categories (${categories.size})", style = MaterialTheme.typography.titleMedium) }
                        items(categories, key = { it.id }) { cat ->
                            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${cat.nameEn} / ${cat.nameBn}", modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFEF4444))
                                    }
                                }
                            }
                        }
                        item { Text("Coupons (${coupons.size})", style = MaterialTheme.typography.titleMedium) }
                        items(coupons, key = { it.id }) { coupon ->
                            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(coupon.code, style = MaterialTheme.typography.titleSmall, color = QuonoOrange)
                                        Text("${coupon.titleEn} (Min ${formatBdt(coupon.minOrderBdt)})", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Switch(checked = coupon.activeFlag, onCheckedChange = { onToggleCoupon(coupon.id, it) })
                                }
                            }
                        }
                        item { Text("Flash Sale Product Control (${products.size})", style = MaterialTheme.typography.titleMedium) }
                        items(products, key = { it.id }) { prod ->
                            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(prod.titleEn, style = MaterialTheme.typography.titleSmall)
                                        Text("${formatBdt(prod.priceBdt)} • ${prod.sellerName}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Switch(checked = prod.flashSaleFlag, onCheckedChange = { onToggleProductFlashSale(prod.id, it) })
                                }
                            }
                        }
                    }

                    if (showCatDialog) {
                        var nameEn by remember { mutableStateOf("") }
                        var nameBn by remember { mutableStateOf("") }
                        AlertDialog(
                            onDismissRequest = { showCatDialog = false },
                            title = { Text("Add Category") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(nameEn, { nameEn = it }, label = { Text("Category Name (EN)") }, singleLine = true)
                                    OutlinedTextField(nameBn, { nameBn = it }, label = { Text("ক্যাটাগরি (বাংলা)") }, singleLine = true)
                                }
                            },
                            confirmButton = {
                                Button(onClick = {
                                    if (nameEn.length >= 2) {
                                        onSaveCategory(null, nameEn, nameBn, "category", (categories.size + 1).toLong(), true)
                                        showCatDialog = false
                                    }
                                }) { Text("Save") }
                            },
                            dismissButton = { TextButton(onClick = { showCatDialog = false }) { Text("Cancel") } }
                        )
                    }

                    if (showCouponDialog) {
                        var code by remember { mutableStateOf("") }
                        var title by remember { mutableStateOf("") }
                        var value by remember { mutableStateOf("100") }
                        var minOrder by remember { mutableStateOf("500") }
                        AlertDialog(
                            onDismissRequest = { showCouponDialog = false },
                            title = { Text("Create Coupon") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(code, { code = it.uppercase() }, label = { Text("Coupon Code") }, singleLine = true)
                                    OutlinedTextField(title, { title = it }, label = { Text("Offer Title") }, singleLine = true)
                                    OutlinedTextField(value, { value = it }, label = { Text("Flat Discount (BDT)") }, singleLine = true)
                                    OutlinedTextField(minOrder, { minOrder = it }, label = { Text("Minimum Order (BDT)") }, singleLine = true)
                                }
                            },
                            confirmButton = {
                                Button(onClick = {
                                    if (code.length >= 2 && title.length >= 2) {
                                        onCreateCoupon(
                                            code, title, title, "FLAT",
                                            value.toDoubleOrNull() ?: 50.0,
                                            minOrder.toDoubleOrNull() ?: 0.0,
                                            value.toDoubleOrNull() ?: 50.0,
                                            false
                                        )
                                        showCouponDialog = false
                                    }
                                }) { Text("Create") }
                            },
                            dismissButton = { TextButton(onClick = { showCouponDialog = false }) { Text("Cancel") } }
                        )
                    }
                }

                3 -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(orders, key = { it.id }) { order ->
                        val st = OrderStatus.fromRaw(order.orderStatus)
                        val pay = PaymentStatus.fromRaw(order.paymentStatus)
                        Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${order.orderNumber} • ${order.sellerName}", style = MaterialTheme.typography.titleSmall)
                                    StatusPill(st.name, QuonoBlueSoft, Color(0xFF1E40AF))
                                }
                                Text("${formatBdt(order.totalBdt)} • ${order.paymentMethod} (${pay.name}) • Ref: ${order.paymentReference}", style = MaterialTheme.typography.bodySmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(onClick = {
                                        onUpdateOrderAndPayment(order.id, OrderStatus.CONFIRMED, PaymentStatus.VERIFIED, "Payment verified & order confirmed by Admin")
                                    }) { Text("Verify Payment") }
                                    OutlinedButton(onClick = {
                                        onUpdateOrderAndPayment(order.id, OrderStatus.DELIVERED, PaymentStatus.VERIFIED, "Delivered by Admin")
                                    }) { Text("Mark Delivered") }
                                    OutlinedButton(onClick = {
                                        onUpdateOrderAndPayment(order.id, OrderStatus.REFUNDED, PaymentStatus.REFUNDED, "Refunded by Admin")
                                    }) { Text("Refund") }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    var broadcastTitle by remember { mutableStateOf("") }
                    var broadcastBody by remember { mutableStateOf("") }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Broadcast Notification to Customers", style = MaterialTheme.typography.titleSmall)
                                    OutlinedTextField(broadcastTitle, { broadcastTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(broadcastBody, { broadcastBody = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                                    Button(onClick = {
                                        if (broadcastTitle.isNotBlank() && broadcastBody.isNotBlank()) {
                                            onBroadcastNotification(users.map { it.userId }, broadcastTitle, broadcastTitle, broadcastBody, broadcastBody)
                                            broadcastTitle = ""
                                            broadcastBody = ""
                                        }
                                    }) { Text("Send to ${users.size} Users") }
                                }
                            }
                        }
                        item { Text("Seller Withdrawals (${withdrawals.size})", style = MaterialTheme.typography.titleMedium) }
                        items(withdrawals, key = { it.id }) { w ->
                            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${w.sellerName} • ${formatBdt(w.amountBdt)} (${w.payoutMethod}: ${w.accountNumber})", style = MaterialTheme.typography.titleSmall)
                                    Text("Status: ${w.status}", style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(onClick = { onUpdateWithdrawal(w.id, WithdrawalStatus.PAID, "Disbursed via ${w.payoutMethod}") }) { Text("Mark Paid") }
                                        OutlinedButton(onClick = { onUpdateWithdrawal(w.id, WithdrawalStatus.REJECTED, "Rejected by Admin") }) { Text("Reject") }
                                    }
                                }
                            }
                        }
                        item { Text("Support Tickets (${tickets.size})", style = MaterialTheme.typography.titleMedium) }
                        items(tickets, key = { it.id }) { t ->
                            var replyInput by remember(t.id) { mutableStateOf(t.adminReply) }
                            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${t.subject} (${t.status}) — ${t.userName}", style = MaterialTheme.typography.titleSmall)
                                    Text(t.message, style = MaterialTheme.typography.bodySmall)
                                    OutlinedTextField(replyInput, { replyInput = it }, label = { Text("Admin Reply") }, modifier = Modifier.fillMaxWidth())
                                    Button(onClick = { onReplyTicket(t.id, TicketStatus.RESOLVED, replyInput) }) {
                                        Text("Reply & Resolve")
                                    }
                                }
                            }
                        }
                    }
                }

                5 -> {
                    var commission by remember(settings) { mutableStateOf(settings.commissionPercent.toString()) }
                    var dhakaFee by remember(settings) { mutableStateOf(settings.dhakaDeliveryFeeBdt.toString()) }
                    var outsideFee by remember(settings) { mutableStateOf(settings.outsideDhakaFeeBdt.toString()) }
                    var freeThresh by remember(settings) { mutableStateOf(settings.freeDeliveryThresholdBdt.toString()) }
                    var flashActive by remember(settings) { mutableStateOf(settings.flashSaleActiveFlag) }
                    var privacy by remember(settings) { mutableStateOf(settings.privacyPolicyText) }
                    var terms by remember(settings) { mutableStateOf(settings.termsText) }

                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item { OutlinedTextField(commission, { commission = it }, label = { Text("Platform Commission (%)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                        item { OutlinedTextField(dhakaFee, { dhakaFee = it }, label = { Text("Dhaka Delivery Fee (BDT)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                        item { OutlinedTextField(outsideFee, { outsideFee = it }, label = { Text("Outside Dhaka Delivery Fee (BDT)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                        item { OutlinedTextField(freeThresh, { freeThresh = it }, label = { Text("Free Delivery Threshold (BDT)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Flash Sale Active")
                                Switch(checked = flashActive, onCheckedChange = { flashActive = it })
                            }
                        }
                        item { OutlinedTextField(privacy, { privacy = it }, label = { Text("Privacy Policy") }, minLines = 3, modifier = Modifier.fillMaxWidth()) }
                        item { OutlinedTextField(terms, { terms = it }, label = { Text("Terms & Conditions") }, minLines = 3, modifier = Modifier.fillMaxWidth()) }
                        item {
                            Button(
                                onClick = {
                                    onSaveSettings(
                                        settings.copy(
                                            commissionPercent = commission.toDoubleOrNull() ?: settings.commissionPercent,
                                            dhakaDeliveryFeeBdt = dhakaFee.toDoubleOrNull() ?: settings.dhakaDeliveryFeeBdt,
                                            outsideDhakaFeeBdt = outsideFee.toDoubleOrNull() ?: settings.outsideDhakaFeeBdt,
                                            freeDeliveryThresholdBdt = freeThresh.toDoubleOrNull() ?: settings.freeDeliveryThresholdBdt,
                                            flashSaleActiveFlag = flashActive,
                                            privacyPolicyText = privacy,
                                            termsText = terms,
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Save Platform Settings") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(title: String, value: String) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = QuonoOrange)
        }
    }
}

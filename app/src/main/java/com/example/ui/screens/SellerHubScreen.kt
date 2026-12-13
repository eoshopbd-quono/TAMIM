package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.example.data.i18n.BangladeshGeo
import com.example.data.i18n.QuonoStrings
import com.example.data.i18n.formatBdt
import com.example.data.model.Category
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.SellerApprovalStatus
import com.example.data.model.SellerPrivateKyc
import com.example.data.model.SellerStore
import com.example.data.model.WithdrawalRequest
import com.example.data.model.WithdrawalStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.UiStateBox
import com.example.ui.theme.QuonoBlueSoft
import com.example.ui.theme.QuonoCrimsonSoft
import com.example.ui.theme.QuonoEmeraldSoft
import com.example.ui.theme.QuonoOrange
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SellerHubScreen(
    strings: QuonoStrings,
    sellerStoreState: UiState<SellerStore?>,
    sellerKycState: UiState<SellerPrivateKyc?>,
    sellerProductsState: UiState<List<Product>>,
    sellerOrdersState: UiState<List<Order>>,
    sellerWithdrawalsState: UiState<List<WithdrawalRequest>>,
    categories: List<Category>,
    onBack: () -> Unit,
    onRegisterSeller: (String, String, String, String, String, String, String, String, String, String, String) -> Unit,
    onSaveProduct: (String?, String, Category, String, String, String, String, String, Double, Double, Long, List<String>, List<String>, List<String>, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateOrderDispatch: (String, OrderStatus, String, String, String) -> Unit,
    onRequestWithdrawal: (String, Double, String, String) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showProductDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showWithdrawDialog by remember { mutableStateOf(false) }

    val store = (sellerStoreState as? UiState.Success)?.data
    val kyc = (sellerKycState as? UiState.Success)?.data

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(store?.storeName ?: strings.sellerHub) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (store != null && store.approvalStatus == SellerApprovalStatus.APPROVED.name && selectedTab == 1) {
                FloatingActionButton(
                    onClick = {
                        editingProduct = null
                        showProductDialog = true
                    },
                    containerColor = QuonoOrange,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add product")
                }
            }
        }
    ) { innerPadding ->
        UiStateBox(state = sellerStoreState, modifier = Modifier.fillMaxSize().padding(innerPadding)) { sellerStore ->
            if (sellerStore == null) {
                SellerOnboardingForm(
                    strings = strings,
                    onSubmit = onRegisterSeller
                )
            } else if (sellerStore.approvalStatus != SellerApprovalStatus.APPROVED.name) {
                val st = SellerApprovalStatus.fromRaw(sellerStore.approvalStatus)
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Filled.HourglassTop,
                        title = "${sellerStore.storeName} — ${if (strings.isBn) st.labelBn else st.labelEn}",
                        body = strings.t(
                            "নিরাপত্তা ও গুণমান যাচাইয়ের জন্য QUONO অ্যাডমিন অনুমোদন প্রয়োজন। অ্যাডমিন প্যানেল থেকে অনুমোদন পেলেই পণ্য যোগ করতে পারবেন।",
                            "Seller accounts require Admin approval before listing products on QUONO. Once approved from the Admin Dashboard, your Seller Hub unlocks automatically."
                        )
                    )
                }
            } else {
                val orders = (sellerOrdersState as? UiState.Success)?.data ?: emptyList()
                val products = (sellerProductsState as? UiState.Success)?.data ?: emptyList()
                val withdrawals = (sellerWithdrawalsState as? UiState.Success)?.data ?: emptyList()

                val grossSales = orders.filter { it.orderStatus != OrderStatus.CANCELLED.name && it.orderStatus != OrderStatus.REFUNDED.name }
                    .sumOf { it.subtotalBdt }
                val commissionPaid = orders.filter { it.orderStatus != OrderStatus.CANCELLED.name && it.orderStatus != OrderStatus.REFUNDED.name }
                    .sumOf { it.commissionBdt }
                val netEarnings = orders.filter { it.orderStatus != OrderStatus.CANCELLED.name && it.orderStatus != OrderStatus.REFUNDED.name }
                    .sumOf { it.sellerNetBdt }
                val withdrawnTotal = withdrawals.filter { it.status != WithdrawalStatus.REJECTED.name }.sumOf { it.amountBdt }
                val availableBalance = (netEarnings - withdrawnTotal).coerceAtLeast(0.0)

                Column(modifier = Modifier.fillMaxSize()) {
                    val tabs = listOf(
                        strings.t("সংক্ষিপ্ত", "Overview"),
                        strings.t("পণ্য", "Products"),
                        strings.t("অর্ডার", "Orders"),
                        strings.t("আয় ও উত্তোলন", "Payouts")
                    )
                    TabRow(selectedTabIndex = selectedTab) {
                        tabs.forEachIndexed { idx, title ->
                            Tab(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                text = { Text(title, maxLines = 1) }
                            )
                        }
                    }

                    when (selectedTab) {
                        0 -> LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                SellerMetricCard(strings.t("মোট বিক্রয় (BDT)", "Gross Sales"), formatBdt(grossSales))
                            }
                            item {
                                SellerMetricCard(strings.t("মার্কেটপ্লেস কমিশন", "Platform Commission"), formatBdt(commissionPaid))
                            }
                            item {
                                SellerMetricCard(strings.t("নিট আয়", "Net Seller Earnings"), formatBdt(netEarnings))
                            }
                            item {
                                SellerMetricCard(strings.t("উত্তোলনযোগ্য ব্যালেন্স", "Available Balance"), formatBdt(availableBalance))
                            }
                            item {
                                SellerMetricCard(
                                    strings.t("পণ্য ও অর্ডার", "Active Inventory & Orders"),
                                    "${products.size} ${strings.t("টি পণ্য", "products")} • ${orders.size} ${strings.t("টি অর্ডার", "orders")}"
                                )
                            }
                        }

                        1 -> LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (products.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.Storefront,
                                        title = strings.t("কোনো পণ্য নেই", "No Products Listed"),
                                        body = strings.t("+ বাটনে ট্যাপ করে প্রথম পণ্য যোগ করুন।", "Tap the + button to list your first product.")
                                    )
                                }
                            } else {
                                items(products, key = { it.id }) { prod ->
                                    Card(
                                        shape = MaterialTheme.shapes.medium,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(if (strings.isBn) prod.titleBn else prod.titleEn, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "${formatBdt(prod.priceBdt)} • Stock: ${prod.stockCount} • Sold: ${prod.soldCount}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row {
                                                IconButton(onClick = {
                                                    editingProduct = prod
                                                    showProductDialog = true
                                                }) {
                                                    Icon(Icons.Filled.Edit, contentDescription = "Edit")
                                                }
                                                IconButton(onClick = { onDeleteProduct(prod.id) }) {
                                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFEF4444))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(orders, key = { it.id }) { order ->
                                SellerOrderActionCard(
                                    order = order,
                                    strings = strings,
                                    onUpdateDispatch = onUpdateOrderDispatch
                                )
                            }
                        }

                        3 -> LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(strings.t("উত্তোলনযোগ্য ব্যালেন্স", "Available for Withdrawal"), style = MaterialTheme.typography.titleSmall)
                                        Text(formatBdt(availableBalance), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = QuonoOrange)
                                        Button(
                                            onClick = { showWithdrawDialog = true },
                                            enabled = availableBalance >= 100.0
                                        ) {
                                            Text(strings.t("টাকা উত্তোলনের অনুরোধ করুন", "Request Withdrawal"))
                                        }
                                    }
                                }
                            }
                            items(withdrawals, key = { it.id }) { w ->
                                val st = WithdrawalStatus.fromRaw(w.status)
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("${formatBdt(w.amountBdt)} • ${w.payoutMethod}", style = MaterialTheme.typography.titleSmall)
                                            Text(w.accountNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPill(
                                            text = if (strings.isBn) st.labelBn else st.labelEn,
                                            containerColor = if (st == WithdrawalStatus.PAID) QuonoEmeraldSoft else QuonoBlueSoft,
                                            contentColor = if (st == WithdrawalStatus.PAID) Color(0xFF065F46) else Color(0xFF1E40AF)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (showProductDialog && categories.isNotEmpty()) {
                    SellerProductDialog(
                        strings = strings,
                        existing = editingProduct,
                        categories = categories,
                        onDismiss = { showProductDialog = false },
                        onSave = { cat, titleEn, titleBn, descEn, descBn, specs, origPrice, price, stock, sizes, colors, images, flash ->
                            onSaveProduct(
                                editingProduct?.id,
                                sellerStore.storeName,
                                cat, titleEn, titleBn, descEn, descBn, specs,
                                origPrice, price, stock, sizes, colors, images, flash
                            )
                            showProductDialog = false
                        }
                    )
                }

                if (showWithdrawDialog) {
                    var amountInput by remember { mutableStateOf(availableBalance.toInt().toString()) }
                    var method by remember { mutableStateOf(kyc?.payoutMethod ?: "bKash") }
                    var account by remember { mutableStateOf(kyc?.payoutAccountNumber ?: "") }
                    AlertDialog(
                        onDismissRequest = { showWithdrawDialog = false },
                        title = { Text(strings.t("টাকা উত্তোলন", "Request Withdrawal")) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = amountInput,
                                    onValueChange = { amountInput = it },
                                    label = { Text("Amount (BDT, min ৳100)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("bKash", "Nagad", "Rocket", "Bank").forEach { m ->
                                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                                    }
                                }
                                OutlinedTextField(
                                    value = account,
                                    onValueChange = { account = it },
                                    label = { Text("Account / MFS Number") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                val amt = amountInput.toDoubleOrNull() ?: 0.0
                                if (amt >= 100.0 && account.length >= 4) {
                                    onRequestWithdrawal(sellerStore.storeName, amt, method, account)
                                    showWithdrawDialog = false
                                }
                            }) { Text("Submit") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showWithdrawDialog = false }) { Text("Cancel") }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SellerMetricCard(title: String, value: String) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SellerOnboardingForm(
    strings: QuonoStrings,
    onSubmit: (String, String, String, String, String, String, String, String, String, String, String) -> Unit,
) {
    var ownerName by remember { mutableStateOf("") }
    var storeName by remember { mutableStateOf("") }
    var storeNameBn by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var district by remember { mutableStateOf(BangladeshGeo.districts.first().district) }
    var address by remember { mutableStateOf("") }
    var docRef by remember { mutableStateOf("") }
    var payoutMethod by remember { mutableStateOf("bKash") }
    var payoutAccount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = strings.t("QUONO সেলার হিসেবে নিবন্ধন করুন", "Register as a QUONO Seller"),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = strings.t("ব্যবসার তথ্য ও পেআউট অ্যাকাউন্ট দিন। অ্যাডমিন অনুমোদনের পর বিক্রি শুরু করতে পারবেন।", "Submit your store KYC & payout details. Admin approval unlocks listing & orders."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item { OutlinedTextField(ownerName, { ownerName = it }, label = { Text("Seller Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(storeName, { storeName = it }, label = { Text("Store Name (English)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(storeNameBn, { storeNameBn = it }, label = { Text("দোকানের নাম (বাংলা)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(phone, { phone = it }, label = { Text("Phone (+880...)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(email, { email = it }, label = { Text("Business Email") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item {
            Text("District", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BangladeshGeo.districts.forEach { d ->
                    FilterChip(selected = district == d.district, onClick = { district = d.district }, label = { Text(d.district) })
                }
            }
        }
        item { OutlinedTextField(address, { address = it }, label = { Text("Business Address") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(docRef, { docRef = it }, label = { Text("NID / Trade License Number") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item {
            Text("Payout Method (bKash / Nagad / Rocket / Bank)", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("bKash", "Nagad", "Rocket", "Bank").forEach { m ->
                    FilterChip(selected = payoutMethod == m, onClick = { payoutMethod = m }, label = { Text(m) })
                }
            }
        }
        item { OutlinedTextField(payoutAccount, { payoutAccount = it }, label = { Text("$payoutMethod Account Number") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(description, { description = it }, label = { Text("Store Description") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
        item {
            Button(
                onClick = {
                    if (ownerName.length >= 2 && storeName.length >= 2 && phone.length >= 6 && email.length >= 3 && address.length >= 4 && docRef.length >= 2 && payoutAccount.length >= 4) {
                        onSubmit(storeName, storeNameBn, district, description, ownerName, phone, email, address, docRef, payoutMethod, payoutAccount)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(strings.t("আবেদন জমা দিন", "Submit Seller Application"))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SellerOrderActionCard(
    order: Order,
    strings: QuonoStrings,
    onUpdateDispatch: (String, OrderStatus, String, String, String) -> Unit,
) {
    var courier by remember(order.id) { mutableStateOf(order.courierPartner) }
    var tracking by remember(order.id) { mutableStateOf(order.trackingNumber) }
    val status = OrderStatus.fromRaw(order.orderStatus)

    Card(
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${order.orderNumber} • ${order.customerName}", style = MaterialTheme.typography.titleSmall)
                StatusPill(
                    text = status.labelEn,
                    containerColor = if (status == OrderStatus.CANCELLED) QuonoCrimsonSoft else QuonoBlueSoft,
                    contentColor = if (status == OrderStatus.CANCELLED) Color(0xFF991B1B) else Color(0xFF1E40AF)
                )
            }
            Text("Total: ${formatBdt(order.subtotalBdt)} (Net: ${formatBdt(order.sellerNetBdt)}) • ${order.deliveryDistrict}", style = MaterialTheme.typography.bodySmall)
            if (status != OrderStatus.CANCELLED && status != OrderStatus.REFUNDED) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Pathao", "Steadfast", "QUONO Express").forEach { partner ->
                        FilterChip(selected = courier == partner, onClick = { courier = partner }, label = { Text(partner) })
                    }
                }
                OutlinedTextField(
                    value = tracking,
                    onValueChange = { tracking = it },
                    label = { Text("Tracking ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        OrderStatus.CONFIRMED,
                        OrderStatus.PACKED,
                        OrderStatus.SHIPPED,
                        OrderStatus.OUT_FOR_DELIVERY,
                        OrderStatus.DELIVERED
                    ).forEach { next ->
                        OutlinedButton(onClick = {
                            onUpdateDispatch(order.id, next, courier, tracking, "Updated to ${next.labelEn} via $courier")
                        }) {
                            Text(next.labelEn, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SellerProductDialog(
    strings: QuonoStrings,
    existing: Product?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Category, String, String, String, String, String, Double, Double, Long, List<String>, List<String>, List<String>, Boolean) -> Unit,
) {
    var selectedCategory by remember {
        mutableStateOf(categories.firstOrNull { it.id == existing?.categoryId } ?: categories.first())
    }
    var titleEn by remember { mutableStateOf(existing?.titleEn ?: "") }
    var titleBn by remember { mutableStateOf(existing?.titleBn ?: "") }
    var descEn by remember { mutableStateOf(existing?.descriptionEn ?: "") }
    var descBn by remember { mutableStateOf(existing?.descriptionBn ?: "") }
    var specs by remember { mutableStateOf(existing?.specsText ?: "") }
    var origPrice by remember { mutableStateOf(existing?.originalPriceBdt?.toInt()?.toString() ?: "1000") }
    var price by remember { mutableStateOf(existing?.priceBdt?.toInt()?.toString() ?: "850") }
    var stock by remember { mutableStateOf(existing?.stockCount?.toString() ?: "20") }
    var flashSale by remember { mutableStateOf(existing?.flashSaleFlag ?: false) }
    var pickedImageUri by remember { mutableStateOf(existing?.imageKeys?.firstOrNull() ?: "prod_default") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedImageUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) strings.t("নতুন পণ্য যোগ", "Add New Product") else strings.t("পণ্য সম্পাদনা", "Edit Product")) },
        text = {
            LazyColumn(
                modifier = Modifier.height(400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                        Text("  Pick Product Photo")
                    }
                }
                item {
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory.id == cat.id,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.nameEn) }
                            )
                        }
                    }
                }
                item { OutlinedTextField(titleEn, { titleEn = it }, label = { Text("Title (English)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(titleBn, { titleBn = it }, label = { Text("শিরোনাম (বাংলা)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(origPrice, { origPrice = it }, label = { Text("Original Price (BDT)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(price, { price = it }, label = { Text("Selling Price (BDT)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(stock, { stock = it }, label = { Text("Stock Count") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(descEn, { descEn = it }, label = { Text("Description (English)") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(descBn, { descBn = it }, label = { Text("বিবরণ (বাংলা)") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(specs, { specs = it }, label = { Text("Specifications") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Flash Sale")
                        Switch(checked = flashSale, onCheckedChange = { flashSale = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val op = origPrice.toDoubleOrNull() ?: 100.0
                val sp = price.toDoubleOrNull() ?: op
                val st = stock.toLongOrNull() ?: 10L
                if (titleEn.trim().length >= 2 && descEn.trim().length >= 4) {
                    onSave(
                        selectedCategory, titleEn, titleBn, descEn, descBn, specs,
                        op, sp, st, listOf("Standard"), listOf("Default"), listOf(pickedImageUri), flashSale
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

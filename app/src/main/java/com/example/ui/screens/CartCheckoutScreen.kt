package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.firebase.MarketplaceRepository
import com.example.data.i18n.BangladeshGeo
import com.example.data.i18n.QuonoStrings
import com.example.data.i18n.formatBdt
import com.example.data.model.CartItem
import com.example.data.model.Coupon
import com.example.data.model.DeliveryAddress
import com.example.data.model.PaymentMethod
import com.example.data.model.PlatformSettings
import com.example.data.model.Product
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.QuonoImage
import com.example.ui.components.UiStateBox
import com.example.ui.theme.QuonoEmerald
import com.example.ui.theme.QuonoOrange
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CartCheckoutScreen(
    strings: QuonoStrings,
    cartState: UiState<List<CartItem>>,
    products: List<Product>,
    addresses: List<DeliveryAddress>,
    coupons: List<Coupon>,
    settings: PlatformSettings,
    loyaltyPoints: Long,
    onUpdateQty: (String, Long) -> Unit,
    onRemoveItem: (String) -> Unit,
    onSaveAddress: (String?, String, String, String, String, String, String, Boolean) -> Unit,
    onPlaceOrder: (List<CartItem>, DeliveryAddress, PaymentMethod, String, Coupon?, () -> Unit) -> Unit,
    onBrowseProducts: () -> Unit,
) {
    var couponCodeInput by remember { mutableStateOf("") }
    var appliedCoupon by remember { mutableStateOf<Coupon?>(null) }
    var selectedAddressId by remember(addresses) {
        mutableStateOf(addresses.firstOrNull { it.defaultAddress }?.id ?: addresses.firstOrNull()?.id)
    }
    var selectedPayment by remember { mutableStateOf(PaymentMethod.COD) }
    var paymentReference by remember { mutableStateOf("") }
    var showAddAddressDialog by remember { mutableStateOf(false) }

    val selectedAddress = remember(addresses, selectedAddressId) {
        addresses.firstOrNull { it.id == selectedAddressId } ?: addresses.firstOrNull()
    }

    UiStateBox(state = cartState, modifier = Modifier.fillMaxSize()) { cartItems ->
        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Filled.ShoppingCart,
                    title = strings.emptyCartTitle,
                    body = strings.emptyCartBody,
                    action = {
                        Button(onClick = onBrowseProducts) {
                            Text(strings.t("শপিং শুরু করুন", "Start Shopping"))
                        }
                    }
                )
            }
        } else {
            val groupedBySeller = remember(cartItems) { cartItems.groupBy { it.sellerName } }
            val subtotal = remember(cartItems) { cartItems.sumOf { it.unitPriceBdt * it.quantity } }
            val isDhaka = selectedAddress?.district?.equals("Dhaka", ignoreCase = true) ?: true
            val baseFee = if (isDhaka) settings.dhakaDeliveryFeeBdt else settings.outsideDhakaFeeBdt
            val sellerCount = groupedBySeller.size
            val freeDelivery =
                (settings.freeDeliveryThresholdBdt > 0 && subtotal >= settings.freeDeliveryThresholdBdt) ||
                    (appliedCoupon?.freeDeliveryFlag == true)
            val totalDeliveryFee = if (freeDelivery) 0.0 else baseFee * sellerCount
            val discount = MarketplaceRepository.computeCouponDiscount(subtotal, appliedCoupon)
            val grandTotal = (subtotal - discount + totalDeliveryFee).coerceAtLeast(0.0)

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.myCart, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = strings.t("${groupedBySeller.size} জন বিক্রেতা", "${groupedBySeller.size} seller(s)"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Multi-seller cart sections
                groupedBySeller.forEach { (sellerName, items) ->
                    item(key = "seller_$sellerName") {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = QuonoOrange, modifier = Modifier.size(18.dp))
                                    Text(sellerName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                HorizontalDivider()

                                items.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        QuonoImage(
                                            imageKey = item.imageKey,
                                            contentDescription = item.productTitleEn,
                                            modifier = Modifier
                                                .size(68.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (strings.isBn) item.productTitleBn else item.productTitleEn,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 2
                                            )
                                            Text(
                                                text = "${item.selectedSize} • ${item.selectedColor}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = formatBdt(item.unitPriceBdt),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            IconButton(onClick = { onRemoveItem(item.id) }) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { onUpdateQty(item.id, item.quantity - 1) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
                                                }
                                                Text(
                                                    text = item.quantity.toString(),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    modifier = Modifier.padding(horizontal = 4.dp)
                                                )
                                                IconButton(
                                                    onClick = { onUpdateQty(item.id, item.quantity + 1) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(Icons.Filled.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Coupon Section
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(strings.t("ডিসকাউন্ট কুপন", "Discount Coupon"), style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = couponCodeInput,
                                    onValueChange = { couponCodeInput = it.uppercase() },
                                    placeholder = { Text(strings.applyCoupon) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val match = coupons.firstOrNull { it.code.equals(couponCodeInput.trim(), ignoreCase = true) }
                                        appliedCoupon = match
                                    }
                                ) {
                                    Text(strings.apply)
                                }
                            }
                            if (coupons.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    coupons.forEach { coupon ->
                                        FilterChip(
                                            selected = appliedCoupon?.id == coupon.id,
                                            onClick = {
                                                couponCodeInput = coupon.code
                                                appliedCoupon = if (appliedCoupon?.id == coupon.id) null else coupon
                                            },
                                            label = { Text("${coupon.code} (${if (strings.isBn) coupon.titleBn else coupon.titleEn})") }
                                        )
                                    }
                                }
                            }
                            if (appliedCoupon != null) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = QuonoEmerald, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "${appliedCoupon?.code} ${strings.t("সক্রিয়", "applied")}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = QuonoEmerald
                                    )
                                }
                            }
                        }
                    }
                }

                // Delivery Address Selector
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(strings.deliveryAddress, style = MaterialTheme.typography.titleSmall)
                                }
                                TextButton(onClick = { showAddAddressDialog = true }) {
                                    Text("+ ${strings.addAddress}")
                                }
                            }

                            if (addresses.isEmpty()) {
                                OutlinedButton(
                                    onClick = { showAddAddressDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(strings.addAddress)
                                }
                            } else {
                                addresses.forEach { addr ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedAddressId = addr.id },
                                        color = if (selectedAddress?.id == addr.id) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = selectedAddress?.id == addr.id,
                                                onClick = { selectedAddressId = addr.id }
                                            )
                                            Column {
                                                Text(
                                                    text = "${addr.label} • ${addr.recipientName} (${addr.phone})",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                                Text(
                                                    text = "${addr.streetAddress}, ${addr.area}, ${addr.district}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Payment Method Selector (Bangladesh Gateways)
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(strings.paymentMethod, style = MaterialTheme.typography.titleSmall)
                            }
                            PaymentMethod.entries.forEach { method ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedPayment = method }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selectedPayment == method,
                                        onClick = { selectedPayment = method }
                                    )
                                    Text(
                                        text = if (strings.isBn) method.labelBn else method.labelEn,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }

                            if (selectedPayment != PaymentMethod.COD) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = strings.t(
                                            "নিরাপত্তার জন্য মোবাইল অ্যাপে পেমেন্ট পাসওয়ার্ড/পিন সংরক্ষণ করা হয় না। ${selectedPayment.wireValue} TrxID দিলে ব্যাকএন্ড/অ্যাডমিন তা যাচাই করবে।",
                                            "For security, payment PIN/card credentials are never stored in the app. Enter your ${selectedPayment.wireValue} TrxID/Ref for backend verification."
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                OutlinedTextField(
                                    value = paymentReference,
                                    onValueChange = { paymentReference = it },
                                    label = { Text(strings.t("TrxID / পেমেন্ট রেফারেন্স", "TrxID / Payment Reference")) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Order Summary & Confirm
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryLine(strings.subtotal, formatBdt(subtotal))
                            SummaryLine(
                                strings.deliveryFee,
                                if (totalDeliveryFee == 0.0) strings.t("ফ্রি", "FREE") else formatBdt(totalDeliveryFee)
                            )
                            if (discount > 0.0) {
                                SummaryLine(strings.discount, "-${formatBdt(discount)}")
                            }
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(strings.total, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = formatBdt(grandTotal),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    val addr = selectedAddress ?: return@Button
                                    onPlaceOrder(cartItems, addr, selectedPayment, paymentReference, appliedCoupon) {
                                        appliedCoupon = null
                                        paymentReference = ""
                                    }
                                },
                                enabled = selectedAddress != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("confirm_order_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = QuonoOrange)
                            ) {
                                Text(
                                    text = if (selectedAddress == null) {
                                        strings.t("প্রথমে ডেলিভারি ঠিকানা যোগ করুন", "Add Delivery Address First")
                                    } else {
                                        "${strings.confirmOrder} • ${formatBdt(grandTotal)}"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAddressDialog) {
        AddAddressDialog(
            strings = strings,
            onDismiss = { showAddAddressDialog = false },
            onSave = { label, name, phone, district, area, street, isDefault ->
                onSaveAddress(null, label, name, phone, district, area, street, isDefault)
                showAddAddressDialog = false
            }
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddAddressDialog(
    strings: QuonoStrings,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, Boolean) -> Unit,
) {
    var label by remember { mutableStateOf("Home") }
    var recipientName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedDistrict by remember { mutableStateOf(BangladeshGeo.districts.first()) }
    var area by remember { mutableStateOf(selectedDistrict.areas.first()) }
    var street by remember { mutableStateOf("") }
    var isDefault by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addAddress) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(strings.t("লেবেল (Home/Office)", "Label (Home/Office)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = recipientName,
                    onValueChange = { recipientName = it },
                    label = { Text(strings.t("প্রাপকের নাম", "Recipient Name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.t("ফোন নম্বর (+880...)", "Phone Number (+880...)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(strings.t("জেলা নির্বাচন করুন:", "Select District:"), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BangladeshGeo.districts.forEach { d ->
                        FilterChip(
                            selected = selectedDistrict.district == d.district,
                            onClick = {
                                selectedDistrict = d
                                area = d.areas.first()
                            },
                            label = { Text(if (strings.isBn) d.districtBn else d.district) }
                        )
                    }
                }
                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text(strings.t("এলাকা / থানা", "Area / Thana")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = street,
                    onValueChange = { street = it },
                    label = { Text(strings.t("বাসা / রোড নং", "House / Road Address")) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isDefault, onCheckedChange = { isDefault = it })
                    Text(strings.t("ডিফল্ট ঠিকানা হিসেবে সেট করুন", "Set as default address"), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (recipientName.isNotBlank() && phone.length >= 6 && street.length >= 3) {
                        onSave(label, recipientName, phone, selectedDistrict.district, area, street, isDefault)
                    }
                }
            ) {
                Text(strings.t("সংরক্ষণ", "Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.t("বাতিল", "Cancel"))
            }
        }
    )
}

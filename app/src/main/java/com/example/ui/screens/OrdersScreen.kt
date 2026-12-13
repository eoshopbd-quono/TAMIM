package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.i18n.QuonoStrings
import com.example.data.i18n.formatBdt
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.UiStateBox
import com.example.ui.theme.QuonoBlueSoft
import com.example.ui.theme.QuonoCrimsonSoft
import com.example.ui.theme.QuonoEmerald
import com.example.ui.theme.QuonoEmeraldSoft
import com.example.ui.theme.QuonoOrange
import com.example.ui.viewmodel.UiState

private val standardTimeline = listOf(
    OrderStatus.PENDING,
    OrderStatus.CONFIRMED,
    OrderStatus.PROCESSING,
    OrderStatus.PACKED,
    OrderStatus.SHIPPED,
    OrderStatus.OUT_FOR_DELIVERY,
    OrderStatus.DELIVERED,
)

@Composable
fun OrdersScreen(
    strings: QuonoStrings,
    ordersState: UiState<List<Order>>,
    onCancelOrReturn: (String, OrderStatus, String) -> Unit,
    onBrowseProducts: () -> Unit,
) {
    UiStateBox(state = ordersState, modifier = Modifier.fillMaxSize()) { orders ->
        if (orders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Filled.ReceiptLong,
                    title = strings.t("কোনো অর্ডার নেই", "No Orders Yet"),
                    body = strings.t(
                        "আপনার অর্ডারকৃত পণ্যের লাইভ স্ট্যাটাস ও কুরিয়ার ট্র্যাকিং এখানে দেখতে পাবেন।",
                        "Track your order progress from Pending to Delivered right here."
                    ),
                    action = {
                        Button(onClick = onBrowseProducts) {
                            Text(strings.t("কেনাকাটা করুন", "Browse Marketplace"))
                        }
                    }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(strings.myOrders, style = MaterialTheme.typography.headlineSmall)
                }

                items(orders, key = { it.id }) { order ->
                    OrderTrackingCard(
                        order = order,
                        strings = strings,
                        onCancel = {
                            onCancelOrReturn(order.id, OrderStatus.CANCELLED, "Cancelled by customer")
                        },
                        onReturn = {
                            onCancelOrReturn(order.id, OrderStatus.RETURNED, "Return requested by customer")
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun OrderTrackingCard(
    order: Order,
    strings: QuonoStrings,
    onCancel: () -> Unit,
    onReturn: () -> Unit,
) {
    val status = OrderStatus.fromRaw(order.orderStatus)
    val payStatus = PaymentStatus.fromRaw(order.paymentStatus)
    val parsedItems = order.parsedItems()

    val (pillBg, pillFg) = when (status) {
        OrderStatus.DELIVERED -> QuonoEmeraldSoft to Color(0xFF065F46)
        OrderStatus.CANCELLED, OrderStatus.RETURNED, OrderStatus.REFUNDED -> QuonoCrimsonSoft to Color(0xFF991B1B)
        else -> QuonoBlueSoft to Color(0xFF1E40AF)
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(order.orderNumber, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = "${order.sellerName} • ${order.paymentMethod}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = if (strings.isBn) status.labelBn else status.labelEn,
                    containerColor = pillBg,
                    contentColor = pillFg
                )
            }

            HorizontalDivider()

            parsedItems.forEach { line ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${line.quantity}x ${if (strings.isBn) line.titleBn else line.titleEn}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatBdt(line.priceBdt * line.quantity),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${strings.total} (${if (strings.isBn) payStatus.labelBn else payStatus.labelEn})",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = formatBdt(order.totalBdt),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Courier & Tracking Info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = QuonoOrange, modifier = Modifier.size(16.dp))
                Text(
                    text = "${order.courierPartner} • ${order.trackingNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Visual Timeline Stepper for active fulfillment flow
            val currentIdx = standardTimeline.indexOf(status)
            if (currentIdx >= 0) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    standardTimeline.forEachIndexed { idx, step ->
                        val reached = idx <= currentIdx
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(if (reached) QuonoEmerald else MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                if (reached) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                            }
                            Text(
                                text = if (strings.isBn) step.labelBn else step.labelEn,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (idx == currentIdx) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (order.statusNote.isNotBlank()) {
                Text(
                    text = order.statusNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (status == OrderStatus.PENDING || status == OrderStatus.CONFIRMED) {
                    OutlinedButton(onClick = onCancel) {
                        Text(strings.cancelOrder)
                    }
                }
                if (status == OrderStatus.DELIVERED) {
                    OutlinedButton(onClick = onReturn) {
                        Text(strings.requestReturn)
                    }
                }
            }
        }
    }
}

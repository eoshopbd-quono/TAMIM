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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.i18n.QuonoStrings
import com.example.data.model.PlatformSettings
import com.example.data.model.SupportTicket
import com.example.data.model.TicketStatus
import com.example.ui.components.StatusPill
import com.example.ui.components.UiStateBox
import com.example.ui.theme.QuonoBlueSoft
import com.example.ui.theme.QuonoEmeraldSoft
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SupportCenterScreen(
    strings: QuonoStrings,
    ticketsState: UiState<List<SupportTicket>>,
    onBack: () -> Unit,
    onSubmitTicket: (String, String, String, String) -> Unit,
) {
    val categories = listOf("Order Issue", "Return & Refund", "Payment", "Delivery", "Account")
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var orderId by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    val faqs = listOf(
        strings.t("ডেলিভারি কত দিন সময় লাগে?", "How long does delivery take?") to
            strings.t("ঢাকায় ১-২ দিন এবং সারা দেশে ২-৫ দিন সময় লাগে।", "1-2 days inside Dhaka Metro and 2-5 days across Bangladesh."),
        strings.t("পেমেন্টের কোন কোন মাধ্যম রয়েছে?", "Which payment methods are supported?") to
            strings.t("ক্যাশ অন ডেলিভারি, বিকাশ, নগদ, রকেট এবং SSLCommerz।", "Cash on Delivery, bKash, Nagad, Rocket, and SSLCommerz."),
        strings.t("কীভাবে রিটার্ন বা রিফান্ড পাব?", "How do returns and refunds work?") to
            strings.t("ডেলিভারির ৭ দিনের মধ্যে অর্ডার স্ক্রিন থেকে রিটার্ন অনুরোধ করা যায়।", "Request a return within 7 days of delivery from your Orders tab."),
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.supportCenter) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(strings.t("সাধারণ জিজ্ঞাসা (FAQ)", "Frequently Asked Questions"), style = MaterialTheme.typography.titleMedium)
            }
            items(faqs) { (q, a) ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(q, style = MaterialTheme.typography.titleSmall)
                        Text(a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.t("সাপোর্ট টিকেট খুলুন", "Open Support Ticket"), style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = orderId,
                            onValueChange = { orderId = it },
                            label = { Text(strings.t("অর্ডার নম্বর (ঐচ্ছিক)", "Order Number (Optional)")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text(strings.t("বিষয়", "Subject")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = message,
                            onValueChange = { message = it },
                            label = { Text(strings.t("বিস্তারিত লিখুন", "Describe your issue")) },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (subject.trim().length >= 2 && message.trim().length >= 4) {
                                    onSubmitTicket(orderId, selectedCategory, subject, message)
                                    orderId = ""
                                    subject = ""
                                    message = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.t("টিকেট জমা দিন", "Submit Ticket"))
                        }
                    }
                }
            }

            item {
                Text(strings.t("আমার সাপোর্ট টিকেট", "My Support Tickets"), style = MaterialTheme.typography.titleMedium)
            }

            item {
                UiStateBox(state = ticketsState) { tickets ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        tickets.forEach { ticket ->
                            val st = TicketStatus.fromRaw(ticket.status)
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(ticket.subject, style = MaterialTheme.typography.titleSmall)
                                        StatusPill(
                                            text = if (strings.isBn) st.labelBn else st.labelEn,
                                            containerColor = if (st == TicketStatus.RESOLVED) QuonoEmeraldSoft else QuonoBlueSoft,
                                            contentColor = if (st == TicketStatus.RESOLVED) Color(0xFF065F46) else Color(0xFF1E40AF)
                                        )
                                    }
                                    Text(ticket.message, style = MaterialTheme.typography.bodySmall)
                                    if (ticket.adminReply.isNotBlank()) {
                                        Text(
                                            text = "${strings.t("অ্যাডমিন উত্তর:", "Admin Reply:")} ${ticket.adminReply}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalPoliciesScreen(
    strings: QuonoStrings,
    settings: PlatformSettings,
    onBack: () -> Unit,
) {
    val policySections = listOf(
        strings.t("গোপনীয়তা নীতি (Privacy Policy)", "Privacy Policy") to settings.privacyPolicyText,
        strings.t("ব্যবহারের শর্তাবলী (Terms & Conditions)", "Terms & Conditions") to settings.termsText,
        strings.t("রিটার্ন নীতি (Return Policy)", "Return Policy") to settings.returnPolicyText,
        strings.t("রিফান্ড নীতি (Refund Policy)", "Refund Policy") to settings.refundPolicyText,
        strings.t("বিক্রেতা নীতিমালা (Seller Policy)", "Seller Policy") to settings.sellerPolicyText,
        strings.t("শিপিং ও ডেলিভারি নীতি (Shipping Policy)", "Shipping Policy") to settings.shippingPolicyText,
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.legalPolicies) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(policySections) { (title, body) ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = body.ifBlank { "Standard QUONO Bangladesh marketplace policy applies." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

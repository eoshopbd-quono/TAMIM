package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.i18n.AppLanguage
import com.example.data.i18n.QuonoStrings
import com.example.data.i18n.formatBdt
import com.example.data.model.DeliveryAddress
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.ui.theme.QuonoOrange

@Composable
fun AccountScreen(
    strings: QuonoStrings,
    language: AppLanguage,
    isDarkMode: Boolean,
    isAdmin: Boolean,
    profile: UserProfile?,
    wishlist: List<WishlistItem>,
    addresses: List<DeliveryAddress>,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleLanguage: () -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onSaveAddress: (String?, String, String, String, String, String, String, Boolean) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenSellerHub: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenPolicies: () -> Unit,
    onSignOut: () -> Unit,
) {
    var showEditProfile by remember { mutableStateOf(false) }
    var showWishlistDialog by remember { mutableStateOf(false) }
    var showAddressesDialog by remember { mutableStateOf(false) }
    var showAddAddressDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = QuonoOrange, modifier = Modifier.size(30.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.displayName?.ifBlank { "QUONO Customer" } ?: "QUONO Customer",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = profile?.email ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!profile?.phone.isNullOrBlank()) {
                            Text(
                                text = profile?.phone ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { showEditProfile = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit profile")
                    }
                }
            }
        }

        // Loyalty & Referral Card
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = QuonoOrange)
                        Column {
                            Text(
                                text = strings.t("লয়্যালটি ও রেফারেল", "Loyalty & Referral"),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${strings.t("কোড:", "Code:")} ${profile?.referralCode ?: "QNO"}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Text(
                        text = "${profile?.loyaltyPoints ?: 0} pts",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = QuonoOrange
                    )
                }
            }
        }

        // Shopping Shortcuts
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    AccountMenuRow(
                        icon = Icons.Filled.Favorite,
                        title = "${strings.wishlist} (${wishlist.size})",
                        onClick = { showWishlistDialog = true }
                    )
                    HorizontalDivider()
                    AccountMenuRow(
                        icon = Icons.Filled.LocationOn,
                        title = "${strings.addresses} (${addresses.size})",
                        onClick = { showAddressesDialog = true }
                    )
                }
            }
        }

        // Preferences (Dark Mode & Language)
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.darkMode, style = MaterialTheme.typography.bodyLarge)
                        }
                        Switch(checked = isDarkMode, onCheckedChange = onToggleDarkMode)
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onToggleLanguage)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.language, style = MaterialTheme.typography.bodyLarge)
                        }
                        Text(language.label, style = MaterialTheme.typography.labelLarge, color = QuonoOrange)
                    }
                }
            }
        }

        // Seller, Admin, Support, Policies
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    AccountMenuRow(
                        icon = Icons.Filled.Storefront,
                        title = strings.sellerHub,
                        subtitle = strings.t("পণ্য বিক্রি করুন, অর্ডার ও আয় পরিচালনা করুন", "Sell on QUONO, manage inventory & earnings"),
                        onClick = onOpenSellerHub,
                        modifier = Modifier.testTag("open_seller_hub_button")
                    )
                    if (isAdmin) {
                        HorizontalDivider()
                        AccountMenuRow(
                            icon = Icons.Filled.AdminPanelSettings,
                            title = strings.adminPanel,
                            subtitle = strings.t("সেলার অনুমোদন, কুপন, কমিশন ও অর্ডার নিয়ন্ত্রণ", "Approve sellers, coupons, commissions & orders"),
                            onClick = onOpenAdminPanel,
                            modifier = Modifier.testTag("open_admin_panel_button")
                        )
                    }
                    HorizontalDivider()
                    AccountMenuRow(
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        title = strings.supportCenter,
                        subtitle = strings.t("FAQ, অভিযোগ ও সাপোর্ট টিকেট", "FAQ, order complaints & support tickets"),
                        onClick = onOpenSupport
                    )
                    HorizontalDivider()
                    AccountMenuRow(
                        icon = Icons.Filled.Gavel,
                        title = strings.legalPolicies,
                        subtitle = strings.t("প্রাইভেসি, শর্তাবলী, রিটার্ন ও শিপিং নীতি", "Privacy, Terms, Return, Refund & Shipping"),
                        onClick = onOpenPolicies
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                Spacer(modifier = Modifier.size(8.dp))
                Text(strings.signOut)
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(profile?.displayName ?: "") }
        var phone by remember { mutableStateOf(profile?.phone ?: "") }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text(strings.t("প্রোফাইল সম্পাদনা", "Edit Profile")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.t("নাম", "Display Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(strings.t("ফোন নম্বর", "Phone Number")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(name, phone)
                    showEditProfile = false
                }) { Text(strings.t("সংরক্ষণ", "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text(strings.t("বাতিল", "Cancel")) }
            }
        )
    }

    if (showWishlistDialog) {
        AlertDialog(
            onDismissRequest = { showWishlistDialog = false },
            title = { Text(strings.wishlist) },
            text = {
                if (wishlist.isEmpty()) {
                    Text(strings.t("উইশলিস্টে কোনো পণ্য নেই।", "Your wishlist is empty."))
                } else {
                    LazyColumn(
                        modifier = Modifier.height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(wishlist, key = { it.id }) { item ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showWishlistDialog = false
                                        onOpenProduct(item.productId)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (strings.isBn) item.productTitleBn else item.productTitleEn,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = item.sellerName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(formatBdt(item.priceBdt), style = MaterialTheme.typography.labelLarge, color = QuonoOrange)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWishlistDialog = false }) { Text(strings.t("বন্ধ করুন", "Close")) }
            }
        )
    }

    if (showAddressesDialog) {
        AlertDialog(
            onDismissRequest = { showAddressesDialog = false },
            title = { Text(strings.addresses) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (addresses.isEmpty()) {
                        Text(strings.t("কোনো ঠিকানা সংরক্ষিত নেই।", "No saved addresses yet."))
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(220.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(addresses, key = { it.id }) { addr ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${addr.label} • ${addr.recipientName}", style = MaterialTheme.typography.labelLarge)
                                            Text("${addr.streetAddress}, ${addr.area}, ${addr.district}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        IconButton(onClick = { onDeleteAddress(addr.id) }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFEF4444))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showAddressesDialog = false
                            showAddAddressDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(strings.addAddress) }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddressesDialog = false }) { Text(strings.t("বন্ধ করুন", "Close")) }
            }
        )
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
private fun AccountMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.i18n.AppLanguage
import com.example.data.i18n.BangladeshGeo
import com.example.data.i18n.QuonoStrings
import com.example.data.i18n.formatBdt
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.PlatformSettings
import com.example.data.model.Product
import com.example.data.model.RecentlyViewedItem
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.ProductCard
import com.example.ui.components.QuonoImage
import com.example.ui.components.QuonoWordmark
import com.example.ui.components.UiStateBox
import com.example.ui.components.categoryIconFor
import com.example.ui.theme.QuonoAmber
import com.example.ui.theme.QuonoOrange
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    strings: QuonoStrings,
    language: AppLanguage,
    userProfile: UserProfile?,
    categoriesState: UiState<List<Category>>,
    productsState: UiState<List<Product>>,
    bannersState: UiState<List<Banner>>,
    couponsState: UiState<List<Coupon>>,
    wishlist: List<WishlistItem>,
    recentlyViewed: List<RecentlyViewedItem>,
    notifications: List<UserNotification>,
    settings: PlatformSettings,
    cartCount: Int,
    searchQuery: String,
    isAdmin: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onLocationSelected: (String) -> Unit,
    onOpenCategory: (String?) -> Unit,
    onOpenProduct: (String) -> Unit,
    onToggleWishlist: (Product, Boolean) -> Unit,
    onOpenCart: () -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onSeedCatalog: () -> Unit,
) {
    var showLocationSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var countdownSeconds by remember { mutableIntStateOf(14_235) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            countdownSeconds = if (countdownSeconds > 0) countdownSeconds - 1 else 14_400
        }
    }

    val wishlistIds = remember(wishlist) { wishlist.map { it.productId }.toSet() }
    val unreadNotifications = remember(notifications) { notifications.count { !it.readFlag } }
    val allProducts = (productsState as? UiState.Success)?.data ?: emptyList()

    val searchSuggestions = remember(searchQuery, allProducts) {
        if (searchQuery.isBlank()) emptyList()
        else allProducts.filter {
            it.titleEn.contains(searchQuery, ignoreCase = true) ||
                it.titleBn.contains(searchQuery, ignoreCase = true) ||
                it.categoryName.contains(searchQuery, ignoreCase = true) ||
                it.sellerName.contains(searchQuery, ignoreCase = true)
        }.take(6)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QuonoWordmark()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LanguageTogglePill(language = language, onToggle = onToggleLanguage)
                        IconButton(
                            onClick = { showNotificationsSheet = true },
                            modifier = Modifier.testTag("notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotifications > 0) {
                                        Badge(containerColor = QuonoOrange) {
                                            Text(unreadNotifications.toString(), color = Color.White)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "Notifications"
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenCart,
                            modifier = Modifier.testTag("home_cart_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (cartCount > 0) {
                                        Badge(containerColor = QuonoOrange) {
                                            Text(cartCount.toString(), color = Color.White)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ShoppingCart,
                                    contentDescription = strings.navCart
                                )
                            }
                        }
                    }
                }

                // Delivery Location Selector
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showLocationSheet = true }
                        .testTag("delivery_location_selector"),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${strings.deliverTo} ${userProfile?.preferredLocation ?: "Dhaka - Gulshan"}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Select location",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Search bar with live suggestions
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input"),
                    placeholder = {
                        Text(
                            text = strings.searchHint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                if (searchSuggestions.isNotEmpty()) {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            searchSuggestions.forEach { prod ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenProduct(prod.id) }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Search,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (strings.isBn) prod.titleBn else prod.titleEn,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = formatBdt(prod.priceBdt),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Empty catalog prompt if Admin hasn't seeded yet
        if (productsState is UiState.Success && productsState.data.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Filled.ShoppingCart,
                        title = strings.t("মার্কেটপ্লেস ক্যাটালগ প্রস্তুত নয়", "Marketplace Catalog Not Seeded Yet"),
                        body = strings.t(
                            "সেলার বা অ্যাডমিন থেকে পণ্য যোগ করা হলে এখানে প্রদর্শিত হবে।",
                            "Products listed by verified sellers or initialized by Admin will appear here."
                        ),
                        action = if (isAdmin) {
                            {
                                androidx.compose.material3.Button(onClick = onSeedCatalog) {
                                    Text(strings.t("ক্যাটালগ সেটআপ করুন", "Initialize Marketplace Catalog"))
                                }
                            }
                        } else null
                    )
                }
            }
        }

        // Promotional Banners Carousel
        item {
            UiStateBox(state = bannersState) { banners ->
                if (banners.isNotEmpty()) {
                    val pagerState = rememberPagerState(pageCount = { banners.size })
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            pageSpacing = 12.dp
                        ) { page ->
                            val banner = banners[page]
                            PromoBannerCard(
                                banner = banner,
                                strings = strings,
                                onClick = {
                                    onOpenCategory(banner.targetCategoryId.takeIf { it.isNotBlank() })
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            repeat(banners.size) { index ->
                                val active = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(6.dp)
                                        .width(if (active) 20.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Popular Categories Strip
        item {
            UiStateBox(state = categoriesState) { categories ->
                if (categories.isNotEmpty()) {
                    Column(
                        modifier = Modifier.padding(top = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = strings.popularCategories,
                            actionLabel = strings.seeAll,
                            onAction = { onOpenCategory(null) }
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(categories, key = { it.id }) { cat ->
                                Column(
                                    modifier = Modifier
                                        .width(78.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenCategory(cat.id) }
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = categoryIconFor(cat.iconKey),
                                            contentDescription = cat.nameEn,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Text(
                                        text = if (strings.isBn) cat.nameBn else cat.nameEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Flash Sale Section
        item {
            val flashProducts = remember(allProducts) { allProducts.filter { it.flashSaleFlag } }
            if (settings.flashSaleActiveFlag && flashProducts.isNotEmpty()) {
                val hrs = countdownSeconds / 3600
                val mins = (countdownSeconds % 3600) / 60
                val secs = countdownSeconds % 60
                val timerText = "%02d:%02d:%02d".format(hrs, mins, secs)

                Column(
                    modifier = Modifier
                        .padding(top = 20.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                        .padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = QuonoOrange)
                            Text(
                                text = if (strings.isBn) settings.flashSaleTitleBn else settings.flashSaleTitleEn,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Surface(
                            color = Color(0xFF14171A),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${strings.endsIn} $timerText",
                                style = MaterialTheme.typography.labelMedium,
                                color = QuonoAmber,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(flashProducts, key = { it.id }) { prod ->
                            ProductCard(
                                product = prod,
                                strings = strings,
                                isWishlisted = prod.id in wishlistIds,
                                onClick = { onOpenProduct(prod.id) },
                                onToggleWishlist = { onToggleWishlist(prod, prod.id in wishlistIds) },
                                modifier = Modifier.width(170.dp)
                            )
                        }
                    }
                }
            }
        }

        // Special Offers & Coupons
        item {
            val coupons = (couponsState as? UiState.Success)?.data ?: emptyList()
            if (coupons.isNotEmpty()) {
                Column(
                    modifier = Modifier.padding(top = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(title = strings.specialOffers, actionLabel = null, onAction = {})
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(coupons, key = { it.id }) { coupon ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.width(230.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ConfirmationNumber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = coupon.code,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = if (strings.isBn) coupon.titleBn else coupon.titleEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${strings.t("ন্যূনতম", "Min")}: ${formatBdt(coupon.minOrderBdt)}",
                                            style = MaterialTheme.typography.labelSmall,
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

        // Featured Products
        item {
            val featured = remember(allProducts) { allProducts.filter { it.featuredFlag } }
            if (featured.isNotEmpty()) {
                ProductHorizontalSection(
                    title = strings.featuredProducts,
                    actionLabel = strings.seeAll,
                    products = featured,
                    strings = strings,
                    wishlistIds = wishlistIds,
                    onSeeAll = { onOpenCategory(null) },
                    onOpenProduct = onOpenProduct,
                    onToggleWishlist = onToggleWishlist
                )
            }
        }

        // Best Selling Products
        item {
            val bestSelling = remember(allProducts) { allProducts.sortedByDescending { it.soldCount }.take(8) }
            if (bestSelling.isNotEmpty()) {
                ProductHorizontalSection(
                    title = strings.bestSelling,
                    actionLabel = strings.seeAll,
                    products = bestSelling,
                    strings = strings,
                    wishlistIds = wishlistIds,
                    onSeeAll = { onOpenCategory(null) },
                    onOpenProduct = onOpenProduct,
                    onToggleWishlist = onToggleWishlist
                )
            }
        }

        // New Arrivals & Recommended
        item {
            val newArrivals = remember(allProducts) { allProducts.take(8) }
            if (newArrivals.isNotEmpty()) {
                ProductHorizontalSection(
                    title = strings.newArrivals,
                    actionLabel = strings.seeAll,
                    products = newArrivals,
                    strings = strings,
                    wishlistIds = wishlistIds,
                    onSeeAll = { onOpenCategory(null) },
                    onOpenProduct = onOpenProduct,
                    onToggleWishlist = onToggleWishlist
                )
            }
        }

        // Recommended for You
        item {
            val recommended = remember(allProducts) { allProducts.sortedByDescending { it.ratingAvg }.take(8) }
            if (recommended.isNotEmpty()) {
                ProductHorizontalSection(
                    title = strings.recommended,
                    actionLabel = strings.seeAll,
                    products = recommended,
                    strings = strings,
                    wishlistIds = wishlistIds,
                    onSeeAll = { onOpenCategory(null) },
                    onOpenProduct = onOpenProduct,
                    onToggleWishlist = onToggleWishlist
                )
            }
        }

        // Recently Viewed
        item {
            val recentProducts = remember(recentlyViewed, allProducts) {
                val map = allProducts.associateBy { it.id }
                recentlyViewed.mapNotNull { map[it.productId] }
            }
            if (recentProducts.isNotEmpty()) {
                ProductHorizontalSection(
                    title = strings.recentlyViewed,
                    actionLabel = null,
                    products = recentProducts,
                    strings = strings,
                    wishlistIds = wishlistIds,
                    onSeeAll = {},
                    onOpenProduct = onOpenProduct,
                    onToggleWishlist = onToggleWishlist
                )
            }
        }
    }

    if (showLocationSheet) {
        ModalBottomSheet(onDismissRequest = { showLocationSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.t("ডেলিভারি এলাকা নির্বাচন করুন", "Select Delivery Location"),
                    style = MaterialTheme.typography.titleLarge
                )
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(BangladeshGeo.deliveryZones) { zone ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onLocationSelected(zone)
                                    showLocationSheet = false
                                },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(text = zone, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showNotificationsSheet) {
        AlertDialog(
            onDismissRequest = { showNotificationsSheet = false },
            title = { Text(strings.t("নোটিফিকেশন", "Notifications")) },
            text = {
                if (notifications.isEmpty()) {
                    Text(strings.t("কোনো নতুন নোটিফিকেশন নেই।", "No notifications yet."))
                } else {
                    LazyColumn(
                        modifier = Modifier.height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(notifications, key = { it.id }) { notif ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onMarkNotificationRead(notif.id) },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (notif.readFlag) MaterialTheme.colorScheme.surface
                                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = if (strings.isBn) notif.titleBn else notif.titleEn,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (strings.isBn) notif.bodyBn else notif.bodyEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsSheet = false }) {
                    Text(strings.t("বন্ধ করুন", "Close"))
                }
            }
        )
    }
}

@Composable
private fun PromoBannerCard(
    banner: Banner,
    strings: QuonoStrings,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(166.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            QuonoImage(
                imageKey = banner.imageKey,
                contentDescription = if (strings.isBn) banner.titleBn else banner.titleEn,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF14171A).copy(alpha = 0.78f),
                                Color(0xFF14171A).copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .widthIn(max = 240.dp)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (banner.badgeText.isNotBlank()) {
                    Surface(color = QuonoOrange, shape = RoundedCornerShape(50)) {
                        Text(
                            text = banner.badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = if (strings.isBn) banner.titleBn else banner.titleEn,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2
                )
                Text(
                    text = if (strings.isBn) banner.subtitleBn else banner.subtitleEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun ProductHorizontalSection(
    title: String,
    actionLabel: String?,
    products: List<Product>,
    strings: QuonoStrings,
    wishlistIds: Set<String>,
    onSeeAll: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onToggleWishlist: (Product, Boolean) -> Unit,
) {
    Column(
        modifier = Modifier.padding(top = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeader(title = title, actionLabel = actionLabel, onAction = onSeeAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(products, key = { it.id }) { product ->
                ProductCard(
                    product = product,
                    strings = strings,
                    isWishlisted = product.id in wishlistIds,
                    onClick = { onOpenProduct(product.id) },
                    onToggleWishlist = { onToggleWishlist(product, product.id in wishlistIds) },
                    modifier = Modifier.width(172.dp)
                )
            }
        }
    }
}

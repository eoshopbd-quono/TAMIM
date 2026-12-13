package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.CatalogBootstrapper
import com.example.data.firebase.MarketplaceRepository
import com.example.data.firebase.VendorAdminRepository
import com.example.data.firebase.signOut
import com.example.data.i18n.AppLanguage
import com.example.data.i18n.QuonoStrings
import com.example.data.model.PlatformSettings
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalPoliciesScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.SellerHubScreen
import com.example.ui.screens.SupportCenterScreen
import com.example.ui.theme.QuonoOrange
import com.example.ui.theme.QuonoTheme
import com.example.ui.viewmodel.MarketplaceViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QuonoRootApp()
        }
    }
}

private enum class MainTab {
    HOME, CATEGORIES, CART, ORDERS, ACCOUNT
}

private sealed interface OverlayRoute {
    data class ProductDetail(val productId: String) : OverlayRoute
    data object SellerHub : OverlayRoute
    data object AdminDashboard : OverlayRoute
    data object SupportCenter : OverlayRoute
    data object LegalPolicies : OverlayRoute
}

@Composable
private fun QuonoRootApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        QuonoTheme {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        key(user.uid) {
            AuthenticatedQuonoApp(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedQuonoApp(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MarketplaceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MarketplaceViewModel(
                    repo = MarketplaceRepository(db),
                    vendorAdminRepo = VendorAdminRepository(db),
                    bootstrapper = CatalogBootstrapper(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val darkModeOverride by viewModel.darkModeOverride.collectAsStateWithLifecycle()
    val isDark = darkModeOverride ?: isSystemInDarkTheme()

    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val languageOverride by viewModel.languageOverride.collectAsStateWithLifecycle()
    val language = languageOverride ?: AppLanguage.fromCode(profile?.preferredLanguage)
    val strings = remember(language) { QuonoStrings(language) }

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categories.collectAsStateWithLifecycle()
    val productsState by viewModel.products.collectAsStateWithLifecycle()
    val bannersState by viewModel.banners.collectAsStateWithLifecycle()
    val couponsState by viewModel.coupons.collectAsStateWithLifecycle()
    val settingsState by viewModel.platformSettings.collectAsStateWithLifecycle()
    val cartState by viewModel.cartItems.collectAsStateWithLifecycle()
    val wishlistState by viewModel.wishlistItems.collectAsStateWithLifecycle()
    val recentlyViewedState by viewModel.recentlyViewed.collectAsStateWithLifecycle()
    val addressesState by viewModel.addresses.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val ordersState by viewModel.customerOrders.collectAsStateWithLifecycle()
    val reviewsState by viewModel.activeProductReviews.collectAsStateWithLifecycle()
    val ticketsState by viewModel.supportTickets.collectAsStateWithLifecycle()

    val sellerStoreState by viewModel.mySellerStore.collectAsStateWithLifecycle()
    val sellerKycState by viewModel.mySellerKyc.collectAsStateWithLifecycle()
    val sellerProductsState by viewModel.mySellerProducts.collectAsStateWithLifecycle()
    val sellerOrdersState by viewModel.mySellerOrders.collectAsStateWithLifecycle()
    val sellerWithdrawalsState by viewModel.mySellerWithdrawals.collectAsStateWithLifecycle()

    val adminUsersState by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminSellersState by viewModel.adminSellers.collectAsStateWithLifecycle()
    val adminProductsState by viewModel.adminProducts.collectAsStateWithLifecycle()
    val adminCategoriesState by viewModel.adminCategories.collectAsStateWithLifecycle()
    val adminOrdersState by viewModel.adminOrders.collectAsStateWithLifecycle()
    val adminCouponsState by viewModel.adminCoupons.collectAsStateWithLifecycle()
    val adminWithdrawalsState by viewModel.adminWithdrawals.collectAsStateWithLifecycle()
    val adminTicketsState by viewModel.adminTickets.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()

    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    val coupons = (couponsState as? UiState.Success)?.data ?: emptyList()
    val settings = (settingsState as? UiState.Success)?.data ?: PlatformSettings()
    val cartItems = (cartState as? UiState.Success)?.data ?: emptyList()
    val wishlist = (wishlistState as? UiState.Success)?.data ?: emptyList()
    val recentlyViewed = (recentlyViewedState as? UiState.Success)?.data ?: emptyList()
    val addresses = (addressesState as? UiState.Success)?.data ?: emptyList()
    val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var overlay by remember { mutableStateOf<OverlayRoute?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (overlay != null) {
        BackHandler { overlay = null }
    } else if (currentTab != MainTab.HOME) {
        BackHandler { currentTab = MainTab.HOME }
    }

    val isExpandedWidth = LocalConfiguration.current.screenWidthDp >= 600
    val cartBadgeCount = remember(cartItems) { cartItems.sumOf { it.quantity }.toInt() }

    QuonoTheme(darkTheme = isDark) {
        when (val activeOverlay = overlay) {
            is OverlayRoute.ProductDetail -> {
                val product = products.firstOrNull { it.id == activeOverlay.productId }
                if (product == null) {
                    LaunchedEffect(activeOverlay.productId) { overlay = null }
                } else {
                    val wishlisted = wishlist.any { it.productId == product.id }
                    ProductDetailScreen(
                        product = product,
                        strings = strings,
                        isWishlisted = wishlisted,
                        reviewsState = reviewsState,
                        onBack = { overlay = null },
                        onToggleWishlist = { viewModel.toggleWishlist(product, wishlisted) },
                        onAddToCart = { qty, size, color ->
                            viewModel.addToCart(product, qty, size, color)
                        },
                        onBuyNow = { qty, size, color ->
                            viewModel.addToCart(product, qty, size, color) {
                                overlay = null
                                currentTab = MainTab.CART
                            }
                        },
                        onSubmitReview = { rating, comment ->
                            viewModel.submitReview(product, rating, comment)
                        }
                    )
                }
            }

            OverlayRoute.SellerHub -> {
                SellerHubScreen(
                    strings = strings,
                    sellerStoreState = sellerStoreState,
                    sellerKycState = sellerKycState,
                    sellerProductsState = sellerProductsState,
                    sellerOrdersState = sellerOrdersState,
                    sellerWithdrawalsState = sellerWithdrawalsState,
                    categories = categories,
                    onBack = { overlay = null },
                    onRegisterSeller = viewModel::registerSeller,
                    onSaveProduct = viewModel::saveSellerProduct,
                    onDeleteProduct = viewModel::deleteSellerProduct,
                    onUpdateOrderDispatch = viewModel::updateSellerOrder,
                    onRequestWithdrawal = viewModel::requestWithdrawal
                )
            }

            OverlayRoute.AdminDashboard -> {
                AdminDashboardScreen(
                    strings = strings,
                    usersState = adminUsersState,
                    sellersState = adminSellersState,
                    productsState = adminProductsState,
                    categoriesState = adminCategoriesState,
                    ordersState = adminOrdersState,
                    couponsState = adminCouponsState,
                    withdrawalsState = adminWithdrawalsState,
                    ticketsState = adminTicketsState,
                    settings = settings,
                    onBack = { overlay = null },
                    onSeedCatalog = viewModel::adminSeedCatalog,
                    onUpdateSellerStatus = viewModel::adminUpdateSellerStatus,
                    onSaveCategory = viewModel::adminSaveCategory,
                    onDeleteCategory = viewModel::adminDeleteCategory,
                    onToggleProductFlashSale = viewModel::adminToggleProductFlashSale,
                    onCreateCoupon = viewModel::adminCreateCoupon,
                    onToggleCoupon = viewModel::adminToggleCoupon,
                    onUpdateOrderAndPayment = viewModel::adminUpdateOrder,
                    onUpdateWithdrawal = viewModel::adminUpdateWithdrawal,
                    onReplyTicket = viewModel::adminReplyTicket,
                    onBroadcastNotification = viewModel::adminBroadcast,
                    onSaveSettings = viewModel::adminSaveSettings
                )
            }

            OverlayRoute.SupportCenter -> {
                SupportCenterScreen(
                    strings = strings,
                    ticketsState = ticketsState,
                    onBack = { overlay = null },
                    onSubmitTicket = viewModel::submitSupportTicket
                )
            }

            OverlayRoute.LegalPolicies -> {
                LegalPoliciesScreen(
                    strings = strings,
                    settings = settings,
                    onBack = { overlay = null }
                )
            }

            null -> {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!isExpandedWidth) {
                            NavigationBar {
                                MainTab.entries.forEach { tab ->
                                    val label = when (tab) {
                                        MainTab.HOME -> strings.navHome
                                        MainTab.CATEGORIES -> strings.navCategories
                                        MainTab.CART -> strings.navCart
                                        MainTab.ORDERS -> strings.navOrders
                                        MainTab.ACCOUNT -> strings.navAccount
                                    }
                                    val icon = when (tab) {
                                        MainTab.HOME -> Icons.Filled.Home
                                        MainTab.CATEGORIES -> Icons.Filled.GridView
                                        MainTab.CART -> Icons.Filled.ShoppingCart
                                        MainTab.ORDERS -> Icons.Filled.ReceiptLong
                                        MainTab.ACCOUNT -> Icons.Filled.Person
                                    }
                                    NavigationBarItem(
                                        selected = currentTab == tab,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            if (tab == MainTab.CART && cartBadgeCount > 0) {
                                                BadgedBox(badge = {
                                                    Badge(containerColor = QuonoOrange) {
                                                        Text(cartBadgeCount.toString(), color = Color.White)
                                                    }
                                                }) {
                                                    Icon(icon, contentDescription = label)
                                                }
                                            } else {
                                                Icon(icon, contentDescription = label)
                                            }
                                        },
                                        label = { Text(label, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isExpandedWidth) {
                            NavigationRail(modifier = Modifier.padding(top = 8.dp)) {
                                MainTab.entries.forEach { tab ->
                                    val label = when (tab) {
                                        MainTab.HOME -> strings.navHome
                                        MainTab.CATEGORIES -> strings.navCategories
                                        MainTab.CART -> strings.navCart
                                        MainTab.ORDERS -> strings.navOrders
                                        MainTab.ACCOUNT -> strings.navAccount
                                    }
                                    val icon = when (tab) {
                                        MainTab.HOME -> Icons.Filled.Home
                                        MainTab.CATEGORIES -> Icons.Filled.GridView
                                        MainTab.CART -> Icons.Filled.ShoppingCart
                                        MainTab.ORDERS -> Icons.Filled.ReceiptLong
                                        MainTab.ACCOUNT -> Icons.Filled.Person
                                    }
                                    NavigationRailItem(
                                        selected = currentTab == tab,
                                        onClick = { currentTab = tab },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (currentTab) {
                                MainTab.HOME -> HomeScreen(
                                    strings = strings,
                                    language = language,
                                    userProfile = profile,
                                    categoriesState = categoriesState,
                                    productsState = productsState,
                                    bannersState = bannersState,
                                    couponsState = couponsState,
                                    wishlist = wishlist,
                                    recentlyViewed = recentlyViewed,
                                    notifications = notifications,
                                    settings = settings,
                                    cartCount = cartBadgeCount,
                                    searchQuery = searchQuery,
                                    isAdmin = isAdmin,
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    onToggleLanguage = { viewModel.toggleLanguage(language, profile) },
                                    onLocationSelected = { loc -> viewModel.updateDeliveryLocation(loc, profile) },
                                    onOpenCategory = { catId ->
                                        viewModel.selectCategory(catId)
                                        currentTab = MainTab.CATEGORIES
                                    },
                                    onOpenProduct = { prodId ->
                                        viewModel.openProduct(prodId)
                                        overlay = OverlayRoute.ProductDetail(prodId)
                                    },
                                    onToggleWishlist = viewModel::toggleWishlist,
                                    onOpenCart = { currentTab = MainTab.CART },
                                    onMarkNotificationRead = viewModel::markNotificationRead,
                                    onSeedCatalog = viewModel::adminSeedCatalog
                                )

                                MainTab.CATEGORIES -> CategoriesScreen(
                                    strings = strings,
                                    categoriesState = categoriesState,
                                    productsState = productsState,
                                    wishlist = wishlist,
                                    selectedCategoryId = selectedCategoryId,
                                    searchQuery = searchQuery,
                                    sortOption = sortOption,
                                    onSelectCategory = viewModel::selectCategory,
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    onSelectSort = viewModel::setSortOption,
                                    onOpenProduct = { prodId ->
                                        viewModel.openProduct(prodId)
                                        overlay = OverlayRoute.ProductDetail(prodId)
                                    },
                                    onToggleWishlist = viewModel::toggleWishlist
                                )

                                MainTab.CART -> CartCheckoutScreen(
                                    strings = strings,
                                    cartState = cartState,
                                    products = products,
                                    addresses = addresses,
                                    coupons = coupons,
                                    settings = settings,
                                    loyaltyPoints = profile?.loyaltyPoints ?: 0L,
                                    onUpdateQty = viewModel::updateCartQuantity,
                                    onRemoveItem = viewModel::removeCartItem,
                                    onSaveAddress = viewModel::saveAddress,
                                    onPlaceOrder = { items, addr, payMethod, ref, coupon, onDone ->
                                        viewModel.placeOrder(
                                            cartItems = items,
                                            productsList = products,
                                            address = addr,
                                            paymentMethod = payMethod,
                                            paymentReference = ref,
                                            coupon = coupon,
                                            settings = settings,
                                            currentLoyaltyPoints = profile?.loyaltyPoints ?: 0L,
                                            onSuccess = {
                                                onDone()
                                                currentTab = MainTab.ORDERS
                                            }
                                        )
                                    },
                                    onBrowseProducts = { currentTab = MainTab.HOME }
                                )

                                MainTab.ORDERS -> OrdersScreen(
                                    strings = strings,
                                    ordersState = ordersState,
                                    onCancelOrReturn = viewModel::cancelOrReturnOrder,
                                    onBrowseProducts = { currentTab = MainTab.HOME }
                                )

                                MainTab.ACCOUNT -> AccountScreen(
                                    strings = strings,
                                    language = language,
                                    isDarkMode = isDark,
                                    isAdmin = isAdmin,
                                    profile = profile,
                                    wishlist = wishlist,
                                    addresses = addresses,
                                    onToggleDarkMode = viewModel::setDarkMode,
                                    onToggleLanguage = { viewModel.toggleLanguage(language, profile) },
                                    onUpdateProfile = { name, phone -> viewModel.updateProfile(name, phone, profile) },
                                    onSaveAddress = viewModel::saveAddress,
                                    onDeleteAddress = viewModel::deleteAddress,
                                    onOpenProduct = { prodId ->
                                        viewModel.openProduct(prodId)
                                        overlay = OverlayRoute.ProductDetail(prodId)
                                    },
                                    onOpenSellerHub = { overlay = OverlayRoute.SellerHub },
                                    onOpenAdminPanel = { overlay = OverlayRoute.AdminDashboard },
                                    onOpenSupport = { overlay = OverlayRoute.SupportCenter },
                                    onOpenPolicies = { overlay = OverlayRoute.LegalPolicies },
                                    onSignOut = {
                                        signOut(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

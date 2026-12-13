package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.CatalogBootstrapper
import com.example.data.firebase.MarketplaceRepository
import com.example.data.firebase.VendorAdminRepository
import com.example.data.i18n.AppLanguage
import com.example.data.model.Banner
import com.example.data.model.CartItem
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.DeliveryAddress
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PlatformSettings
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.data.model.RecentlyViewedItem
import com.example.data.model.SellerApprovalStatus
import com.example.data.model.SellerPrivateKyc
import com.example.data.model.SellerStore
import com.example.data.model.SupportTicket
import com.example.data.model.TicketStatus
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.data.model.WithdrawalRequest
import com.example.data.model.WithdrawalStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ProductSortOption(val labelEn: String, val labelBn: String) {
    POPULAR("Popular", "জনপ্রিয়"),
    PRICE_LOW("Price: Low to High", "দাম: কম থেকে বেশি"),
    PRICE_HIGH("Price: High to Low", "দাম: বেশি থেকে কম"),
    TOP_RATED("Top Rated", "সেরা রেটিং"),
    FLASH_SALE("Flash Sale", "ফ্ল্যাশ সেল"),
}

@OptIn(ExperimentalCoroutinesApi::class)
class MarketplaceViewModel(
    private val repo: MarketplaceRepository,
    private val vendorAdminRepo: VendorAdminRepository,
    private val bootstrapper: CatalogBootstrapper,
    val currentUserId: String,
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _darkModeOverride = MutableStateFlow<Boolean?>(null)
    val darkModeOverride: StateFlow<Boolean?> = _darkModeOverride.asStateFlow()

    private val _languageOverride = MutableStateFlow<AppLanguage?>(null)
    val languageOverride: StateFlow<AppLanguage?> = _languageOverride.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _sortOption = MutableStateFlow(ProductSortOption.POPULAR)
    val sortOption: StateFlow<ProductSortOption> = _sortOption.asStateFlow()

    private val _activeProductId = MutableStateFlow<String?>(null)

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repo.observeUserProfile(currentUserId).toUiState("profile")

    val categories: StateFlow<UiState<List<Category>>> =
        repo.observeActiveCategories().toUiState("categories")

    val products: StateFlow<UiState<List<Product>>> =
        repo.observeActiveProducts().toUiState("products")

    val approvedSellers: StateFlow<UiState<List<SellerStore>>> =
        repo.observeApprovedSellers().toUiState("sellers")

    val banners: StateFlow<UiState<List<Banner>>> =
        repo.observeActiveBanners().toUiState("banners")

    val coupons: StateFlow<UiState<List<Coupon>>> =
        repo.observeActiveCoupons().toUiState("coupons")

    val platformSettings: StateFlow<UiState<PlatformSettings>> =
        repo.observePlatformSettings().toUiState("settings")

    val cartItems: StateFlow<UiState<List<CartItem>>> =
        repo.observeCart(currentUserId).toUiState("cart")

    val wishlistItems: StateFlow<UiState<List<WishlistItem>>> =
        repo.observeWishlist(currentUserId).toUiState("wishlist")

    val recentlyViewed: StateFlow<UiState<List<RecentlyViewedItem>>> =
        repo.observeRecentlyViewed(currentUserId).toUiState("recently_viewed")

    val addresses: StateFlow<UiState<List<DeliveryAddress>>> =
        repo.observeAddresses(currentUserId).toUiState("addresses")

    val notifications: StateFlow<UiState<List<UserNotification>>> =
        repo.observeNotifications(currentUserId).toUiState("notifications")

    val customerOrders: StateFlow<UiState<List<Order>>> =
        repo.observeCustomerOrders(currentUserId).toUiState("orders")

    val supportTickets: StateFlow<UiState<List<SupportTicket>>> =
        repo.observeMySupportTickets(currentUserId).toUiState("tickets")

    val activeProductReviews: StateFlow<UiState<List<ProductReview>>> =
        _activeProductId.flatMapLatest { prodId ->
            if (prodId.isNullOrBlank()) flowOf(emptyList())
            else repo.observeProductReviews(prodId)
        }.toUiState("reviews")

    // Seller Hub Streams
    val mySellerStore: StateFlow<UiState<SellerStore?>> =
        vendorAdminRepo.observeMySellerStore(currentUserId).toUiState("seller_store")

    val mySellerKyc: StateFlow<UiState<SellerPrivateKyc?>> =
        vendorAdminRepo.observeMySellerKyc(currentUserId).toUiState("seller_kyc")

    val mySellerProducts: StateFlow<UiState<List<Product>>> =
        vendorAdminRepo.observeSellerProducts(currentUserId).toUiState("seller_products")

    val mySellerOrders: StateFlow<UiState<List<Order>>> =
        vendorAdminRepo.observeSellerOrders(currentUserId).toUiState("seller_orders")

    val mySellerWithdrawals: StateFlow<UiState<List<WithdrawalRequest>>> =
        vendorAdminRepo.observeSellerWithdrawals(currentUserId).toUiState("seller_withdrawals")

    // Admin Dashboard Streams (Activated ONLY when isAdmin == true!)
    val adminUsers: StateFlow<UiState<List<UserProfile>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) vendorAdminRepo.observeAllUsers() else flowOf(emptyList())
        }.toUiState("admin_users")

    val adminSellers: StateFlow<UiState<List<SellerStore>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) vendorAdminRepo.observeAllSellers() else flowOf(emptyList())
        }.toUiState("admin_sellers")

    val adminProducts: StateFlow<UiState<List<Product>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) vendorAdminRepo.observeAllProductsAdmin() else flowOf(emptyList())
        }.toUiState("admin_products")

    val adminCategories: StateFlow<UiState<List<Category>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) vendorAdminRepo.observeAllCategoriesAdmin() else flowOf(emptyList())
        }.toUiState("admin_categories")

    val adminOrders: StateFlow<UiState<List<Order>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) vendorAdminRepo.observeAllOrdersAdmin() else flowOf(emptyList())
        }.toUiState("admin_orders")

    val adminCoupons: StateFlow<UiState<List<Coupon>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) vendorAdminRepo.observeAllCouponsAdmin() else flowOf(emptyList())
        }.toUiState("admin_coupons")

    val adminWithdrawals: StateFlow<UiState<List<WithdrawalRequest>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) vendorAdminRepo.observeAllWithdrawalsAdmin() else flowOf(emptyList())
        }.toUiState("admin_withdrawals")

    val adminTickets: StateFlow<UiState<List<SupportTicket>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) vendorAdminRepo.observeAllTicketsAdmin() else flowOf(emptyList())
        }.toUiState("admin_tickets")

    init {
        viewModelScope.launch {
            val adminRes = repo.ensureUserProfileAndAdminStatus()
            val adminStatus = adminRes.getOrDefault(false)
            _isAdmin.value = adminStatus
            if (adminStatus) {
                bootstrapper.bootstrapIfEmpty()
            }
        }
    }

    fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    fun setDarkMode(enabled: Boolean) {
        _darkModeOverride.value = enabled
    }

    fun toggleLanguage(currentLang: AppLanguage, profile: UserProfile?) {
        val next = if (currentLang == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
        _languageOverride.value = next
        viewModelScope.launch {
            repo.updateUserPreferences(
                displayName = profile?.displayName ?: "QUONO Shopper",
                phone = profile?.phone ?: "",
                preferredLanguage = next.code,
                preferredLocation = profile?.preferredLocation ?: "Dhaka - Gulshan",
            )
        }
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun selectCategory(categoryId: String?) {
        _selectedCategoryId.value = categoryId
    }

    fun setSortOption(option: ProductSortOption) {
        _sortOption.value = option
    }

    fun openProduct(productId: String) {
        _activeProductId.value = productId
        viewModelScope.launch {
            repo.recordRecentlyViewed(productId)
        }
    }

    fun updateDeliveryLocation(location: String, profile: UserProfile?) {
        viewModelScope.launch {
            val res = repo.updateUserPreferences(
                displayName = profile?.displayName ?: "QUONO Shopper",
                phone = profile?.phone ?: "",
                preferredLanguage = profile?.preferredLanguage ?: "bn",
                preferredLocation = location,
            )
            if (res.isSuccess) emitMessage("Delivery location updated: $location")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to update location")
        }
    }

    fun updateProfile(displayName: String, phone: String, profile: UserProfile?) {
        viewModelScope.launch {
            val res = repo.updateUserPreferences(
                displayName = displayName,
                phone = phone,
                preferredLanguage = profile?.preferredLanguage ?: "bn",
                preferredLocation = profile?.preferredLocation ?: "Dhaka - Gulshan",
            )
            if (res.isSuccess) emitMessage("Profile saved")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to save profile")
        }
    }

    fun addToCart(product: Product, quantity: Long, size: String, color: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repo.addToCart(product, quantity, size, color)
            if (res.isSuccess) {
                emitMessage("Added to cart")
                onDone()
            } else {
                emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Could not add to cart")
            }
        }
    }

    fun updateCartQuantity(cartItemId: String, qty: Long) {
        viewModelScope.launch {
            repo.updateCartQuantity(cartItemId, qty)
        }
    }

    fun removeCartItem(cartItemId: String) {
        viewModelScope.launch {
            repo.removeCartItem(cartItemId)
        }
    }

    fun toggleWishlist(product: Product, currentlySaved: Boolean) {
        viewModelScope.launch {
            val res = repo.toggleWishlist(product, currentlySaved)
            if (res.isSuccess) {
                emitMessage(if (currentlySaved) "Removed from wishlist" else "Saved to wishlist")
            }
        }
    }

    fun saveAddress(
        addressId: String?,
        label: String,
        recipientName: String,
        phone: String,
        district: String,
        area: String,
        streetAddress: String,
        defaultAddress: Boolean,
    ) {
        viewModelScope.launch {
            val res = repo.saveAddress(addressId, label, recipientName, phone, district, area, streetAddress, defaultAddress)
            if (res.isSuccess) emitMessage("Address saved")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Could not save address")
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            repo.deleteAddress(addressId)
        }
    }

    fun submitReview(product: Product, rating: Int, comment: String) {
        viewModelScope.launch {
            val res = repo.submitReview(product, rating, comment)
            if (res.isSuccess) emitMessage("Thank you for your review!")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to submit review")
        }
    }

    fun placeOrder(
        cartItems: List<CartItem>,
        productsList: List<Product>,
        address: DeliveryAddress,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        coupon: Coupon?,
        settings: PlatformSettings,
        currentLoyaltyPoints: Long,
        onSuccess: (List<String>) -> Unit,
    ) {
        viewModelScope.launch {
            val prodMap = productsList.associateBy { it.id }
            val res = repo.placeMultiVendorOrder(
                cartItems = cartItems,
                productsById = prodMap,
                address = address,
                paymentMethod = paymentMethod,
                paymentReference = paymentReference,
                appliedCoupon = coupon,
                settings = settings,
                currentLoyaltyPoints = currentLoyaltyPoints,
            )
            res.onSuccess { orderNumbers ->
                emitMessage("Order confirmed: ${orderNumbers.joinToString(", ")}")
                onSuccess(orderNumbers)
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Checkout failed")
            }
        }
    }

    fun cancelOrReturnOrder(orderId: String, status: OrderStatus, reason: String) {
        viewModelScope.launch {
            val res = repo.cancelOrReturnCustomerOrder(orderId, status, reason)
            if (res.isSuccess) emitMessage("Order updated: ${status.labelEn}")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to update order")
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repo.markNotificationRead(notificationId)
        }
    }

    fun submitSupportTicket(orderId: String, category: String, subject: String, message: String) {
        viewModelScope.launch {
            val res = repo.createSupportTicket(orderId, category, subject, message)
            if (res.isSuccess) emitMessage("Support ticket submitted")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to submit ticket")
        }
    }

    // --- SELLER ACTIONS ---

    fun registerSeller(
        storeName: String,
        storeNameBn: String,
        district: String,
        description: String,
        ownerName: String,
        phone: String,
        email: String,
        businessAddress: String,
        verificationDocRef: String,
        payoutMethod: String,
        payoutAccountNumber: String,
    ) {
        viewModelScope.launch {
            val res = vendorAdminRepo.registerSellerAccount(
                storeName, storeNameBn, district, description,
                ownerName, phone, email, businessAddress, verificationDocRef, payoutMethod, payoutAccountNumber
            )
            if (res.isSuccess) emitMessage("Seller application submitted for Admin approval")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Seller registration failed")
        }
    }

    fun saveSellerProduct(
        existingProductId: String?,
        sellerName: String,
        category: Category,
        titleEn: String,
        titleBn: String,
        descriptionEn: String,
        descriptionBn: String,
        specsText: String,
        originalPriceBdt: Double,
        priceBdt: Double,
        stockCount: Long,
        sizes: List<String>,
        colors: List<String>,
        imageKeys: List<String>,
        flashSaleFlag: Boolean,
    ) {
        viewModelScope.launch {
            val res = vendorAdminRepo.upsertSellerProduct(
                existingProductId, currentUserId, sellerName, category,
                titleEn, titleBn, descriptionEn, descriptionBn, specsText,
                originalPriceBdt, priceBdt, stockCount, sizes, colors, imageKeys, flashSaleFlag
            )
            if (res.isSuccess) emitMessage("Product saved to marketplace")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to save product")
        }
    }

    fun deleteSellerProduct(productId: String) {
        viewModelScope.launch {
            val res = vendorAdminRepo.deleteProduct(productId)
            if (res.isSuccess) emitMessage("Product removed")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Delete failed")
        }
    }

    fun updateSellerOrder(
        orderId: String,
        status: OrderStatus,
        courierPartner: String,
        trackingNumber: String,
        note: String,
    ) {
        viewModelScope.launch {
            val res = vendorAdminRepo.updateSellerOrderDispatch(orderId, status, courierPartner, trackingNumber, note)
            if (res.isSuccess) emitMessage("Order updated to ${status.labelEn}")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Order update failed")
        }
    }

    fun requestWithdrawal(sellerName: String, amountBdt: Double, payoutMethod: String, accountNumber: String) {
        viewModelScope.launch {
            val res = vendorAdminRepo.requestWithdrawal(sellerName, amountBdt, payoutMethod, accountNumber)
            if (res.isSuccess) emitMessage("Withdrawal request submitted")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Withdrawal request failed")
        }
    }

    // --- ADMIN ACTIONS ---

    fun adminSeedCatalog() {
        viewModelScope.launch {
            val res = bootstrapper.bootstrapIfEmpty()
            res.onSuccess { seeded ->
                emitMessage(if (seeded) "Marketplace catalog initialized" else "Catalog already initialized")
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Failed to seed catalog")
            }
        }
    }

    fun adminUpdateSellerStatus(sellerId: String, status: SellerApprovalStatus) {
        viewModelScope.launch {
            val res = vendorAdminRepo.adminSetSellerApproval(sellerId, status)
            if (res.isSuccess) emitMessage("Seller marked ${status.name}")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Seller update failed")
        }
    }

    fun adminSaveCategory(id: String?, nameEn: String, nameBn: String, iconKey: String, order: Long, active: Boolean) {
        viewModelScope.launch {
            val res = vendorAdminRepo.adminSaveCategory(id, nameEn, nameBn, iconKey, order, active)
            if (res.isSuccess) emitMessage("Category saved")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Category save failed")
        }
    }

    fun adminDeleteCategory(id: String) {
        viewModelScope.launch {
            val res = vendorAdminRepo.adminDeleteCategory(id)
            if (res.isSuccess) emitMessage("Category deleted")
        }
    }

    fun adminCreateCoupon(
        code: String,
        titleEn: String,
        titleBn: String,
        discountType: String,
        discountValue: Double,
        minOrderBdt: Double,
        maxDiscountBdt: Double,
        freeDelivery: Boolean,
    ) {
        viewModelScope.launch {
            val res = vendorAdminRepo.adminSaveCoupon(
                code, titleEn, titleBn, discountType, discountValue, minOrderBdt, maxDiscountBdt, freeDelivery
            )
            if (res.isSuccess) emitMessage("Coupon created")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Coupon creation failed")
        }
    }

    fun adminToggleCoupon(couponId: String, active: Boolean) {
        viewModelScope.launch {
            vendorAdminRepo.adminToggleCoupon(couponId, active)
        }
    }

    fun adminToggleProductFlashSale(productId: String, flashSale: Boolean) {
        viewModelScope.launch {
            vendorAdminRepo.adminToggleProductFlashSale(productId, flashSale)
        }
    }

    fun adminUpdateOrder(orderId: String, orderStatus: OrderStatus, paymentStatus: PaymentStatus, note: String) {
        viewModelScope.launch {
            val res = vendorAdminRepo.adminUpdateOrderAndPayment(orderId, orderStatus, paymentStatus, note)
            if (res.isSuccess) emitMessage("Order & payment updated")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Update failed")
        }
    }

    fun adminUpdateWithdrawal(withdrawalId: String, status: WithdrawalStatus, note: String) {
        viewModelScope.launch {
            val res = vendorAdminRepo.adminUpdateWithdrawalStatus(withdrawalId, status, note)
            if (res.isSuccess) emitMessage("Withdrawal marked ${status.name}")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Update failed")
        }
    }

    fun adminReplyTicket(ticketId: String, status: TicketStatus, reply: String) {
        viewModelScope.launch {
            val res = vendorAdminRepo.adminReplySupportTicket(ticketId, status, reply)
            if (res.isSuccess) emitMessage("Ticket reply saved")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Reply failed")
        }
    }

    fun adminBroadcast(userIds: List<String>, titleEn: String, titleBn: String, bodyEn: String, bodyBn: String) {
        viewModelScope.launch {
            val res = vendorAdminRepo.adminBroadcastNotification(userIds, titleEn, titleBn, bodyEn, bodyBn)
            if (res.isSuccess) emitMessage("Notification sent to ${userIds.size} customers")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Broadcast failed")
        }
    }

    fun adminSaveSettings(settings: PlatformSettings) {
        viewModelScope.launch {
            val res = vendorAdminRepo.adminSavePlatformSettings(settings)
            if (res.isSuccess) emitMessage("Platform settings & policies saved")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Settings save failed")
        }
    }

    companion object {
        private const val TAG = "MarketplaceVM"
    }
}

package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.Banner
import com.example.data.model.CartItem
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.DeliveryAddress
import com.example.data.model.Order
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PlatformSettings
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.data.model.RecentlyViewedItem
import com.example.data.model.SellerStore
import com.example.data.model.SupportTicket
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.data.model.serverTs
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import java.util.UUID
import kotlin.math.roundToLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google.")

    private fun <T> Flow<T>.guardStream(op: OperationType, path: String, expectedUid: String? = null): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    suspend fun ensureUserProfileAndAdminStatus(): Result<Boolean> = try {
        val user = auth.currentUser ?: throw IllegalStateException("Not signed in")
        val uid = user.uid
        val userRef = db.collection("users").document(uid)
        val snap = userRef.get().await()
        if (!snap.exists()) {
            val code = "QNO" + uid.take(6).uppercase()
            val payload = mapOf(
                "userId" to uid,
                "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "QUONO Shopper"),
                "email" to (user.email ?: ""),
                "phone" to (user.phoneNumber ?: ""),
                "preferredLanguage" to "bn",
                "preferredLocation" to "Dhaka - Gulshan",
                "loyaltyPoints" to 0L,
                "referralCode" to code,
                "createdAt" to serverTs(),
                "updatedAt" to serverTs(),
            )
            userRef.set(payload).await()
        }
        val adminRef = db.collection("admins").document(uid)
        val adminSnap = adminRef.get().await()
        var isAdmin = adminSnap.exists()
        if (!isAdmin && user.isEmailVerified && user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)) {
            adminRef.set(
                mapOf(
                    "userId" to uid,
                    "role" to "SUPER_ADMIN",
                    "createdAt" to serverTs(),
                )
            ).await()
            isAdmin = true
        }
        Result.success(isAdmin)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(OperationType.GET, "users/$uid", uid)

    suspend fun updateUserPreferences(
        displayName: String,
        phone: String,
        preferredLanguage: String,
        preferredLocation: String,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val safeName = displayName.trim().ifBlank { "QUONO Shopper" }.take(80)
        val safePhone = phone.trim().take(20)
        val safeLang = if (preferredLanguage == "en") "en" else "bn"
        val safeLoc = preferredLocation.trim().ifBlank { "Dhaka - Gulshan" }.take(80)
        db.collection("users").document(uid).update(
            mapOf(
                "displayName" to safeName,
                "phone" to safePhone,
                "preferredLanguage" to safeLang,
                "preferredLocation" to safeLoc,
                "updatedAt" to serverTs(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    fun observeActiveCategories(): Flow<List<Category>> =
        db.collection("categories")
            .whereEqualTo("activeFlag", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayOrder }
            }
            .guardStream(OperationType.LIST, "categories")

    fun observeActiveProducts(): Flow<List<Product>> =
        db.collection("products")
            .whereEqualTo("activeFlag", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardStream(OperationType.LIST, "products")

    fun observeApprovedSellers(): Flow<List<SellerStore>> =
        db.collection("sellers")
            .whereEqualTo("approvalStatus", "APPROVED")
            .snapshots()
            .map { snap ->
                snap.toObjects(SellerStore::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.rating }
            }
            .guardStream(OperationType.LIST, "sellers")

    fun observeActiveBanners(): Flow<List<Banner>> =
        db.collection("banners")
            .whereEqualTo("activeFlag", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Banner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayOrder }
            }
            .guardStream(OperationType.LIST, "banners")

    fun observeActiveCoupons(): Flow<List<Coupon>> =
        db.collection("coupons")
            .whereEqualTo("activeFlag", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .guardStream(OperationType.LIST, "coupons")

    fun observePlatformSettings(): Flow<PlatformSettings> =
        db.collection("platform_settings").document("config")
            .snapshots()
            .map { snap ->
                snap.toObject(PlatformSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: PlatformSettings()
            }
            .guardStream(OperationType.GET, "platform_settings/config")

    fun observeProductReviews(productId: String): Flow<List<ProductReview>> =
        db.collection("products").document(productId).collection("reviews")
            .whereEqualTo("productId", productId)
            .snapshots()
            .map { snap ->
                snap.toObjects(ProductReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardStream(OperationType.LIST, "products/$productId/reviews")

    suspend fun submitReview(product: Product, rating: Int, comment: String): Result<Unit> = try {
        val uid = requireUserId()
        val userName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "QUONO Customer"
        val cleanComment = comment.trim()
        require(cleanComment.length >= 2) { "Review must be at least 2 characters" }
        val boundedRating = rating.coerceIn(1, 5).toLong()
        val reviewId = "rev_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val reviewRef = db.collection("products").document(product.id).collection("reviews").document(reviewId)
        val prodRef = db.collection("products").document(product.id)

        db.runTransaction { tx ->
            val prodSnap = tx.get(prodRef)
            val oldAvg = prodSnap.getDouble("ratingAvg") ?: product.ratingAvg
            val oldCount = prodSnap.getLong("reviewCount") ?: product.reviewCount
            val newCount = oldCount + 1L
            val newAvg = ((oldAvg * oldCount) + boundedRating) / newCount.toDouble()

            tx.set(
                reviewRef,
                mapOf(
                    "productId" to product.id,
                    "userId" to uid,
                    "userName" to userName.take(80),
                    "rating" to boundedRating,
                    "comment" to cleanComment.take(600),
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs(),
                )
            )
            tx.update(
                prodRef,
                mapOf(
                    "ratingAvg" to ((newAvg * 10.0).roundToLong() / 10.0),
                    "reviewCount" to newCount,
                    "updatedAt" to serverTs(),
                )
            )
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "products/${product.id}/reviews")
        Result.failure(e)
    }

    fun observeCart(uid: String): Flow<List<CartItem>> = flow {
        emitAll(
            db.collection("users").document(uid).collection("cart")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .guardStream(OperationType.LIST, "users/$uid/cart", uid)
        )
    }

    suspend fun addToCart(
        product: Product,
        quantity: Long,
        selectedSize: String,
        selectedColor: String,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val safeQty = quantity.coerceIn(1L, 99L)
        val cleanKey = "${product.id}_${selectedSize}_${selectedColor}"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(100)
        val docRef = db.collection("users").document(uid).collection("cart").document(cleanKey)
        val existing = docRef.get().await()
        if (existing.exists()) {
            val prevQty = existing.getLong("quantity") ?: 0L
            val updatedQty = (prevQty + safeQty).coerceIn(1L, 99L)
            docRef.update(
                mapOf(
                    "quantity" to updatedQty,
                    "unitPriceBdt" to product.priceBdt,
                    "updatedAt" to serverTs(),
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "productId" to product.id,
                    "sellerId" to product.sellerId,
                    "sellerName" to product.sellerName,
                    "productTitleEn" to product.titleEn,
                    "productTitleBn" to product.titleBn,
                    "unitPriceBdt" to product.priceBdt,
                    "quantity" to safeQty,
                    "selectedSize" to selectedSize.take(30),
                    "selectedColor" to selectedColor.take(30),
                    "imageKey" to (product.imageKeys.firstOrNull() ?: "prod_default"),
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs(),
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/cart")
        Result.failure(e)
    }

    suspend fun updateCartQuantity(cartItemId: String, newQuantity: Long): Result<Unit> = try {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("cart").document(cartItemId)
        if (newQuantity <= 0L) {
            docRef.delete().await()
        } else {
            docRef.update(
                mapOf(
                    "quantity" to newQuantity.coerceIn(1L, 99L),
                    "updatedAt" to serverTs(),
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/cart/$cartItemId")
        Result.failure(e)
    }

    suspend fun removeCartItem(cartItemId: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("cart").document(cartItemId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/cart/$cartItemId")
        Result.failure(e)
    }

    fun observeWishlist(uid: String): Flow<List<WishlistItem>> =
        db.collection("users").document(uid).collection("wishlist")
            .snapshots()
            .map { snap ->
                snap.toObjects(WishlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardStream(OperationType.LIST, "users/$uid/wishlist", uid)

    suspend fun toggleWishlist(product: Product, currentlyWishlisted: Boolean): Result<Unit> = try {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("wishlist").document(product.id)
        if (currentlyWishlisted) {
            docRef.delete().await()
        } else {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "productId" to product.id,
                    "productTitleEn" to product.titleEn,
                    "productTitleBn" to product.titleBn,
                    "priceBdt" to product.priceBdt,
                    "originalPriceBdt" to product.originalPriceBdt,
                    "imageKey" to (product.imageKeys.firstOrNull() ?: "prod_default"),
                    "sellerId" to product.sellerId,
                    "sellerName" to product.sellerName,
                    "createdAt" to serverTs(),
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/wishlist/${product.id}")
        Result.failure(e)
    }

    fun observeRecentlyViewed(uid: String): Flow<List<RecentlyViewedItem>> =
        db.collection("users").document(uid).collection("recently_viewed")
            .snapshots()
            .map { snap ->
                snap.toObjects(RecentlyViewedItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.viewedAt ?: Timestamp(0, 0) }
                    .take(12)
            }
            .guardStream(OperationType.LIST, "users/$uid/recently_viewed", uid)

    suspend fun recordRecentlyViewed(productId: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("recently_viewed").document(productId)
            .set(
                mapOf(
                    "userId" to uid,
                    "productId" to productId,
                    "viewedAt" to serverTs(),
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/recently_viewed/$productId")
        Result.failure(e)
    }

    fun observeAddresses(uid: String): Flow<List<DeliveryAddress>> =
        db.collection("users").document(uid).collection("addresses")
            .snapshots()
            .map { snap ->
                snap.toObjects(DeliveryAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.defaultAddress }
            }
            .guardStream(OperationType.LIST, "users/$uid/addresses", uid)

    suspend fun saveAddress(
        addressId: String?,
        label: String,
        recipientName: String,
        phone: String,
        district: String,
        area: String,
        streetAddress: String,
        defaultAddress: Boolean,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val id = addressId?.takeIf { it.isNotBlank() } ?: "addr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val ref = db.collection("users").document(uid).collection("addresses").document(id)
        if (addressId.isNullOrBlank()) {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "label" to label.trim().ifBlank { "Home" }.take(30),
                    "recipientName" to recipientName.trim().take(80),
                    "phone" to phone.trim().take(20),
                    "district" to district.trim().take(40),
                    "area" to area.trim().take(60),
                    "streetAddress" to streetAddress.trim().take(200),
                    "defaultAddress" to defaultAddress,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs(),
                )
            ).await()
        } else {
            ref.update(
                mapOf(
                    "label" to label.trim().ifBlank { "Home" }.take(30),
                    "recipientName" to recipientName.trim().take(80),
                    "phone" to phone.trim().take(20),
                    "district" to district.trim().take(40),
                    "area" to area.trim().take(60),
                    "streetAddress" to streetAddress.trim().take(200),
                    "defaultAddress" to defaultAddress,
                    "updatedAt" to serverTs(),
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/addresses")
        Result.failure(e)
    }

    suspend fun deleteAddress(addressId: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("addresses").document(addressId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/addresses/$addressId")
        Result.failure(e)
    }

    fun observeNotifications(uid: String): Flow<List<UserNotification>> =
        db.collection("users").document(uid).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardStream(OperationType.LIST, "users/$uid/notifications", uid)

    suspend fun markNotificationRead(notificationId: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("notifications").document(notificationId)
            .update("readFlag", true).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/notifications/$notificationId")
        Result.failure(e)
    }

    fun observeCustomerOrders(uid: String): Flow<List<Order>> =
        db.collection("orders")
            .whereEqualTo("customerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardStream(OperationType.LIST, "orders", uid)

    suspend fun placeMultiVendorOrder(
        cartItems: List<CartItem>,
        productsById: Map<String, Product>,
        address: DeliveryAddress,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        appliedCoupon: Coupon?,
        settings: PlatformSettings,
        currentLoyaltyPoints: Long,
    ): Result<List<String>> = try {
        val uid = requireUserId()
        require(cartItems.isNotEmpty()) { "Cart is empty" }
        val checkoutGroupId = "grp_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val groupedBySeller = cartItems.groupBy { it.sellerId }
        val totalSubtotal = cartItems.sumOf { it.unitPriceBdt * it.quantity }
        val isDhaka = address.district.equals("Dhaka", ignoreCase = true)
        val baseDeliveryPerOrder = if (isDhaka) settings.dhakaDeliveryFeeBdt else settings.outsideDhakaFeeBdt
        val freeDeliveryEligible =
            (settings.freeDeliveryThresholdBdt > 0 && totalSubtotal >= settings.freeDeliveryThresholdBdt) ||
                (appliedCoupon?.freeDeliveryFlag == true)

        val totalCouponDiscount = computeCouponDiscount(totalSubtotal, appliedCoupon)
        val createdOrderNumbers = mutableListOf<String>()

        val batch = db.batch()
        var sellerIndex = 0
        val sellerCount = groupedBySeller.size

        for ((sellerId, sellerItems) in groupedBySeller) {
            sellerIndex++
            val sellerSubtotal = sellerItems.sumOf { it.unitPriceBdt * it.quantity }
            val sellerShareRatio = if (totalSubtotal > 0) sellerSubtotal / totalSubtotal else (1.0 / sellerCount)
            val sellerDiscount = ((totalCouponDiscount * sellerShareRatio) * 100.0).roundToLong() / 100.0
            val deliveryFee = if (freeDeliveryEligible) 0.0 else baseDeliveryPerOrder
            val orderTotal = (sellerSubtotal - sellerDiscount + deliveryFee).coerceAtLeast(0.0)
            val commissionRate = settings.commissionPercent
            val commissionBdt = ((sellerSubtotal * (commissionRate / 100.0)) * 100.0).roundToLong() / 100.0
            val sellerNetBdt = (sellerSubtotal - commissionBdt).coerceAtLeast(0.0)

            val orderId = "ord_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val orderNumber = "QNO-${System.currentTimeMillis().toString().takeLast(6)}-$sellerIndex"
            createdOrderNumbers.add(orderNumber)

            val paymentStatus = if (paymentMethod == PaymentMethod.COD) {
                PaymentStatus.COD_DUE.name
            } else {
                PaymentStatus.PENDING_VERIFICATION.name
            }

            val lineItemMaps = sellerItems.map { item ->
                OrderLineItem(
                    productId = item.productId,
                    titleEn = item.productTitleEn,
                    titleBn = item.productTitleBn,
                    priceBdt = item.unitPriceBdt,
                    quantity = item.quantity,
                    selectedSize = item.selectedSize,
                    selectedColor = item.selectedColor,
                    imageKey = item.imageKey,
                ).toMap()
            }

            val orderPayload = mapOf<String, Any?>(
                "orderNumber" to orderNumber,
                "checkoutGroupId" to checkoutGroupId,
                "customerId" to uid,
                "customerName" to address.recipientName.take(80),
                "customerPhone" to address.phone.take(20),
                "sellerId" to sellerId,
                "sellerName" to (sellerItems.firstOrNull()?.sellerName ?: "QUONO Seller"),
                "items" to lineItemMaps,
                "subtotalBdt" to sellerSubtotal,
                "deliveryChargeBdt" to deliveryFee,
                "discountBdt" to sellerDiscount,
                "totalBdt" to orderTotal,
                "couponCode" to appliedCoupon?.code,
                "deliveryDistrict" to address.district,
                "deliveryArea" to address.area,
                "deliveryAddressLine" to address.streetAddress,
                "courierPartner" to "QUONO Express",
                "trackingNumber" to "TRK-${orderNumber}",
                "paymentMethod" to paymentMethod.wireValue,
                "paymentStatus" to paymentStatus,
                "paymentReference" to paymentReference.trim().ifBlank {
                    if (paymentMethod == PaymentMethod.COD) "Cash on Delivery" else "Awaiting backend verification"
                }.take(80),
                "orderStatus" to OrderStatus.PENDING.name,
                "commissionRatePercent" to commissionRate,
                "commissionBdt" to commissionBdt,
                "sellerNetBdt" to sellerNetBdt,
                "statusNote" to if (paymentMethod == PaymentMethod.COD) {
                    "Order placed with Cash on Delivery"
                } else {
                    "${paymentMethod.wireValue} payment awaiting backend verification"
                },
                "createdAt" to serverTs(),
                "updatedAt" to serverTs(),
            ).filterValues { it != null } as Map<String, Any>

            batch.set(db.collection("orders").document(orderId), orderPayload)

            for (item in sellerItems) {
                val prod = productsById[item.productId]
                if (prod != null) {
                    val newStock = (prod.stockCount - item.quantity).coerceAtLeast(0L)
                    val newSold = prod.soldCount + item.quantity
                    batch.update(
                        db.collection("products").document(prod.id),
                        mapOf(
                            "stockCount" to newStock,
                            "soldCount" to newSold,
                            "updatedAt" to serverTs(),
                        )
                    )
                }
            }
        }

        for (item in cartItems) {
            batch.delete(db.collection("users").document(uid).collection("cart").document(item.id))
        }

        val earnedPoints = ((totalSubtotal / 100.0).toLong()).coerceIn(1L, 450L)
        batch.update(
            db.collection("users").document(uid),
            mapOf(
                "loyaltyPoints" to (currentLoyaltyPoints + earnedPoints),
                "updatedAt" to serverTs(),
            )
        )

        val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        batch.set(
            db.collection("users").document(uid).collection("notifications").document(notifId),
            mapOf(
                "userId" to uid,
                "titleEn" to "Order Placed (${createdOrderNumbers.joinToString(", ")})",
                "titleBn" to "অর্ডার সম্পন্ন হয়েছে (${createdOrderNumbers.joinToString(", ")})",
                "bodyEn" to "Your order is confirmed as Pending and you earned $earnedPoints loyalty points.",
                "bodyBn" to "আপনার অর্ডারটি গৃহীত হয়েছে এবং আপনি $earnedPoints লয়্যালটি পয়েন্ট পেয়েছেন।",
                "type" to "order",
                "readFlag" to false,
                "createdAt" to serverTs(),
            )
        )

        batch.commit().await()
        Result.success(createdOrderNumbers)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "orders")
        Result.failure(e)
    }

    suspend fun cancelOrReturnCustomerOrder(orderId: String, newStatus: OrderStatus, reason: String): Result<Unit> = try {
        requireUserId()
        require(newStatus == OrderStatus.CANCELLED || newStatus == OrderStatus.RETURNED)
        db.collection("orders").document(orderId).update(
            mapOf(
                "orderStatus" to newStatus.name,
                "statusNote" to reason.trim().ifBlank { newStatus.labelEn }.take(250),
                "updatedAt" to serverTs(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
        Result.failure(e)
    }

    fun observeMySupportTickets(uid: String): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardStream(OperationType.LIST, "support_tickets", uid)

    suspend fun createSupportTicket(
        orderId: String,
        category: String,
        subject: String,
        message: String,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val userName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "QUONO Customer"
        val ticketId = "tkt_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        db.collection("support_tickets").document(ticketId).set(
            mapOf(
                "userId" to uid,
                "userName" to userName.take(80),
                "orderId" to orderId.trim().take(128),
                "category" to category.trim().take(50),
                "subject" to subject.trim().take(120),
                "message" to message.trim().take(1000),
                "status" to "OPEN",
                "adminReply" to "",
                "createdAt" to serverTs(),
                "updatedAt" to serverTs(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "support_tickets")
        Result.failure(e)
    }

    companion object {
        private const val BOOTSTRAP_ADMIN_EMAIL = "fmd116867@gmail.com"

        fun computeCouponDiscount(subtotal: Double, coupon: Coupon?): Double {
            if (coupon == null || !coupon.activeFlag || subtotal < coupon.minOrderBdt) return 0.0
            val rawDiscount = if (coupon.discountType.equals("PERCENT", ignoreCase = true)) {
                subtotal * (coupon.discountValue / 100.0)
            } else {
                coupon.discountValue
            }
            val capped = if (coupon.maxDiscountBdt > 0) minOf(rawDiscount, coupon.maxDiscountBdt) else rawDiscount
            return ((capped.coerceAtMost(subtotal)) * 100.0).roundToLong() / 100.0
        }
    }
}

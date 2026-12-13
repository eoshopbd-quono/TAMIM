package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.PlatformSettings
import com.example.data.model.Product
import com.example.data.model.SellerApprovalStatus
import com.example.data.model.SellerPrivateKyc
import com.example.data.model.SellerStore
import com.example.data.model.SupportTicket
import com.example.data.model.TicketStatus
import com.example.data.model.UserProfile
import com.example.data.model.WithdrawalRequest
import com.example.data.model.WithdrawalStatus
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class VendorAdminRepository(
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

    private fun <T> Flow<T>.guardStream(op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser != null) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- SELLER FLOWS ---

    fun observeMySellerStore(uid: String): Flow<SellerStore?> =
        db.collection("sellers").document(uid)
            .snapshots()
            .map { it.toObject(SellerStore::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(OperationType.GET, "sellers/$uid")

    fun observeMySellerKyc(uid: String): Flow<SellerPrivateKyc?> =
        db.collection("sellers").document(uid).collection("private").document("kyc")
            .snapshots()
            .map { it.toObject(SellerPrivateKyc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(OperationType.GET, "sellers/$uid/private/kyc")

    fun observeSellerProducts(sellerId: String): Flow<List<Product>> =
        db.collection("products")
            .whereEqualTo("sellerId", sellerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardStream(OperationType.LIST, "products")

    fun observeSellerOrders(sellerId: String): Flow<List<Order>> =
        db.collection("orders")
            .whereEqualTo("sellerId", sellerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardStream(OperationType.LIST, "orders")

    fun observeSellerWithdrawals(sellerId: String): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals")
            .whereEqualTo("sellerId", sellerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardStream(OperationType.LIST, "withdrawals")

    suspend fun registerSellerAccount(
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
    ): Result<Unit> = try {
        val uid = requireUserId()
        val batch = db.batch()
        val storeRef = db.collection("sellers").document(uid)
        val kycRef = storeRef.collection("private").document("kyc")

        batch.set(
            storeRef,
            mapOf(
                "ownerUid" to uid,
                "storeName" to storeName.trim().take(80),
                "storeNameBn" to storeNameBn.trim().ifBlank { storeName.trim() }.take(80),
                "district" to district.trim().take(40),
                "description" to description.trim().take(500),
                "rating" to 5.0,
                "totalSalesCount" to 0L,
                "approvalStatus" to SellerApprovalStatus.PENDING.name,
                "createdAt" to serverTs(),
                "updatedAt" to serverTs(),
            )
        )
        batch.set(
            kycRef,
            mapOf(
                "ownerUid" to uid,
                "ownerName" to ownerName.trim().take(80),
                "phone" to phone.trim().take(20),
                "email" to email.trim().take(120),
                "businessAddress" to businessAddress.trim().take(250),
                "verificationDocRef" to verificationDocRef.trim().take(120),
                "payoutMethod" to payoutMethod,
                "payoutAccountNumber" to payoutAccountNumber.trim().take(60),
                "createdAt" to serverTs(),
                "updatedAt" to serverTs(),
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "sellers/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    suspend fun upsertSellerProduct(
        existingProductId: String?,
        sellerId: String,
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
    ): Result<Unit> = try {
        requireUserId()
        val orig = originalPriceBdt.coerceAtLeast(1.0)
        val sell = priceBdt.coerceIn(1.0, orig)
        val discountPct = (((orig - sell) / orig) * 100.0).roundToLong().coerceIn(0L, 99L)
        val safeImages = imageKeys.filter { it.isNotBlank() }.ifEmpty { listOf("prod_default") }.take(6)

        if (existingProductId.isNullOrBlank()) {
            val prodId = "prod_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            db.collection("products").document(prodId).set(
                mapOf(
                    "sellerId" to sellerId,
                    "sellerName" to sellerName.take(80),
                    "categoryId" to category.id,
                    "categoryName" to category.nameEn.take(60),
                    "titleEn" to titleEn.trim().take(140),
                    "titleBn" to titleBn.trim().ifBlank { titleEn.trim() }.take(140),
                    "descriptionEn" to descriptionEn.trim().take(1500),
                    "descriptionBn" to descriptionBn.trim().ifBlank { descriptionEn.trim() }.take(1500),
                    "specsText" to specsText.trim().take(1000),
                    "originalPriceBdt" to orig,
                    "priceBdt" to sell,
                    "discountPercent" to discountPct,
                    "stockCount" to stockCount.coerceAtLeast(0L),
                    "availableSizes" to sizes.take(10),
                    "availableColors" to colors.take(10),
                    "imageKeys" to safeImages,
                    "ratingAvg" to 5.0,
                    "reviewCount" to 0L,
                    "soldCount" to 0L,
                    "flashSaleFlag" to flashSaleFlag,
                    "featuredFlag" to false,
                    "activeFlag" to true,
                    "deliveryDaysMin" to 2L,
                    "deliveryDaysMax" to 5L,
                    "returnDays" to 7L,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs(),
                )
            ).await()
        } else {
            db.collection("products").document(existingProductId).update(
                mapOf(
                    "categoryId" to category.id,
                    "categoryName" to category.nameEn.take(60),
                    "titleEn" to titleEn.trim().take(140),
                    "titleBn" to titleBn.trim().ifBlank { titleEn.trim() }.take(140),
                    "descriptionEn" to descriptionEn.trim().take(1500),
                    "descriptionBn" to descriptionBn.trim().ifBlank { descriptionEn.trim() }.take(1500),
                    "specsText" to specsText.trim().take(1000),
                    "originalPriceBdt" to orig,
                    "priceBdt" to sell,
                    "discountPercent" to discountPct,
                    "stockCount" to stockCount.coerceAtLeast(0L),
                    "availableSizes" to sizes.take(10),
                    "availableColors" to colors.take(10),
                    "imageKeys" to safeImages,
                    "flashSaleFlag" to flashSaleFlag,
                    "updatedAt" to serverTs(),
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "products")
        Result.failure(e)
    }

    suspend fun deleteProduct(productId: String): Result<Unit> = try {
        requireUserId()
        db.collection("products").document(productId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "products/$productId")
        Result.failure(e)
    }

    suspend fun updateSellerOrderDispatch(
        orderId: String,
        newStatus: OrderStatus,
        courierPartner: String,
        trackingNumber: String,
        statusNote: String,
    ): Result<Unit> = try {
        requireUserId()
        db.collection("orders").document(orderId).update(
            mapOf(
                "orderStatus" to newStatus.name,
                "courierPartner" to courierPartner.trim().ifBlank { "QUONO Express" }.take(40),
                "trackingNumber" to trackingNumber.trim().take(60),
                "statusNote" to statusNote.trim().ifBlank { newStatus.labelEn }.take(250),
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

    suspend fun requestWithdrawal(
        sellerName: String,
        amountBdt: Double,
        payoutMethod: String,
        accountNumber: String,
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(amountBdt >= 100.0) { "Minimum withdrawal is ৳100" }
        val id = "wdr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        db.collection("withdrawals").document(id).set(
            mapOf(
                "sellerId" to uid,
                "sellerName" to sellerName.take(80),
                "amountBdt" to amountBdt,
                "payoutMethod" to payoutMethod,
                "accountNumber" to accountNumber.trim().take(60),
                "status" to WithdrawalStatus.PENDING.name,
                "adminNote" to "",
                "createdAt" to serverTs(),
                "updatedAt" to serverTs(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "withdrawals")
        Result.failure(e)
    }

    // --- ADMIN FLOWS ---

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(OperationType.LIST, "users")

    fun observeAllSellers(): Flow<List<SellerStore>> =
        db.collection("sellers")
            .snapshots()
            .map { snap ->
                snap.toObjects(SellerStore::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardStream(OperationType.LIST, "sellers")

    fun observeAllProductsAdmin(): Flow<List<Product>> =
        db.collection("products")
            .snapshots()
            .map { snap ->
                snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardStream(OperationType.LIST, "products")

    fun observeAllCategoriesAdmin(): Flow<List<Category>> =
        db.collection("categories")
            .snapshots()
            .map { snap ->
                snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayOrder }
            }
            .guardStream(OperationType.LIST, "categories")

    fun observeAllOrdersAdmin(): Flow<List<Order>> =
        db.collection("orders")
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardStream(OperationType.LIST, "orders")

    fun observeAllCouponsAdmin(): Flow<List<Coupon>> =
        db.collection("coupons")
            .snapshots()
            .map { snap -> snap.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(OperationType.LIST, "coupons")

    fun observeAllBannersAdmin(): Flow<List<Banner>> =
        db.collection("banners")
            .snapshots()
            .map { snap ->
                snap.toObjects(Banner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayOrder }
            }
            .guardStream(OperationType.LIST, "banners")

    fun observeAllWithdrawalsAdmin(): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals")
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardStream(OperationType.LIST, "withdrawals")

    fun observeAllTicketsAdmin(): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardStream(OperationType.LIST, "support_tickets")

    suspend fun adminSetSellerApproval(sellerId: String, status: SellerApprovalStatus): Result<Unit> = try {
        requireUserId()
        db.collection("sellers").document(sellerId).update(
            mapOf(
                "approvalStatus" to status.name,
                "updatedAt" to serverTs(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "sellers/$sellerId")
        Result.failure(e)
    }

    suspend fun adminSaveCategory(
        categoryId: String?,
        nameEn: String,
        nameBn: String,
        iconKey: String,
        displayOrder: Long,
        activeFlag: Boolean,
    ): Result<Unit> = try {
        requireUserId()
        if (categoryId.isNullOrBlank()) {
            val id = "cat_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            db.collection("categories").document(id).set(
                mapOf(
                    "nameEn" to nameEn.trim().take(60),
                    "nameBn" to nameBn.trim().ifBlank { nameEn.trim() }.take(60),
                    "iconKey" to iconKey.trim().ifBlank { "category" }.take(40),
                    "displayOrder" to displayOrder,
                    "activeFlag" to activeFlag,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs(),
                )
            ).await()
        } else {
            db.collection("categories").document(categoryId).update(
                mapOf(
                    "nameEn" to nameEn.trim().take(60),
                    "nameBn" to nameBn.trim().ifBlank { nameEn.trim() }.take(60),
                    "iconKey" to iconKey.trim().ifBlank { "category" }.take(40),
                    "displayOrder" to displayOrder,
                    "activeFlag" to activeFlag,
                    "updatedAt" to serverTs(),
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "categories")
        Result.failure(e)
    }

    suspend fun adminDeleteCategory(categoryId: String): Result<Unit> = try {
        requireUserId()
        db.collection("categories").document(categoryId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "categories/$categoryId")
        Result.failure(e)
    }

    suspend fun adminSaveCoupon(
        code: String,
        titleEn: String,
        titleBn: String,
        discountType: String,
        discountValue: Double,
        minOrderBdt: Double,
        maxDiscountBdt: Double,
        freeDeliveryFlag: Boolean,
    ): Result<Unit> = try {
        requireUserId()
        val normalized = code.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        require(normalized.length >= 2) { "Invalid coupon code" }
        val id = "coupon_${normalized.lowercase()}"
        db.collection("coupons").document(id).set(
            mapOf(
                "code" to normalized,
                "titleEn" to titleEn.trim().take(80),
                "titleBn" to titleBn.trim().ifBlank { titleEn.trim() }.take(80),
                "discountType" to if (discountType == "FLAT") "FLAT" else "PERCENT",
                "discountValue" to discountValue.coerceAtLeast(0.0),
                "minOrderBdt" to minOrderBdt.coerceAtLeast(0.0),
                "maxDiscountBdt" to maxDiscountBdt.coerceAtLeast(0.0),
                "freeDeliveryFlag" to freeDeliveryFlag,
                "activeFlag" to true,
                "createdAt" to serverTs(),
                "updatedAt" to serverTs(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "coupons")
        Result.failure(e)
    }

    suspend fun adminToggleCoupon(couponId: String, activeFlag: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("coupons").document(couponId).update(
            mapOf("activeFlag" to activeFlag, "updatedAt" to serverTs())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "coupons/$couponId")
        Result.failure(e)
    }

    suspend fun adminToggleProductFlashSale(productId: String, flashSaleFlag: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("products").document(productId).update(
            mapOf("flashSaleFlag" to flashSaleFlag, "updatedAt" to serverTs())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "products/$productId")
        Result.failure(e)
    }

    suspend fun adminUpdateOrderAndPayment(
        orderId: String,
        orderStatus: OrderStatus,
        paymentStatus: PaymentStatus,
        statusNote: String,
    ): Result<Unit> = try {
        requireUserId()
        db.collection("orders").document(orderId).update(
            mapOf(
                "orderStatus" to orderStatus.name,
                "paymentStatus" to paymentStatus.name,
                "statusNote" to statusNote.trim().take(250),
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

    suspend fun adminUpdateWithdrawalStatus(
        withdrawalId: String,
        status: WithdrawalStatus,
        adminNote: String,
    ): Result<Unit> = try {
        requireUserId()
        db.collection("withdrawals").document(withdrawalId).update(
            mapOf(
                "status" to status.name,
                "adminNote" to adminNote.trim().take(250),
                "updatedAt" to serverTs(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "withdrawals/$withdrawalId")
        Result.failure(e)
    }

    suspend fun adminReplySupportTicket(
        ticketId: String,
        status: TicketStatus,
        adminReply: String,
    ): Result<Unit> = try {
        requireUserId()
        db.collection("support_tickets").document(ticketId).update(
            mapOf(
                "status" to status.name,
                "adminReply" to adminReply.trim().take(1000),
                "updatedAt" to serverTs(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "support_tickets/$ticketId")
        Result.failure(e)
    }

    suspend fun adminBroadcastNotification(
        userIds: List<String>,
        titleEn: String,
        titleBn: String,
        bodyEn: String,
        bodyBn: String,
    ): Result<Unit> = try {
        requireUserId()
        val batch = db.batch()
        userIds.distinct().take(100).forEach { uid ->
            val id = "notif_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            batch.set(
                db.collection("users").document(uid).collection("notifications").document(id),
                mapOf(
                    "userId" to uid,
                    "titleEn" to titleEn.trim().take(120),
                    "titleBn" to titleBn.trim().ifBlank { titleEn.trim() }.take(120),
                    "bodyEn" to bodyEn.trim().take(400),
                    "bodyBn" to bodyBn.trim().ifBlank { bodyEn.trim() }.take(400),
                    "type" to "promo",
                    "readFlag" to false,
                    "createdAt" to serverTs(),
                )
            )
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "notifications")
        Result.failure(e)
    }

    suspend fun adminSavePlatformSettings(settings: PlatformSettings): Result<Unit> = try {
        requireUserId()
        db.collection("platform_settings").document("config").set(
            mapOf(
                "commissionPercent" to settings.commissionPercent.coerceIn(0.0, 40.0),
                "dhakaDeliveryFeeBdt" to settings.dhakaDeliveryFeeBdt.coerceIn(0.0, 1000.0),
                "outsideDhakaFeeBdt" to settings.outsideDhakaFeeBdt.coerceIn(0.0, 2000.0),
                "freeDeliveryThresholdBdt" to settings.freeDeliveryThresholdBdt.coerceAtLeast(0.0),
                "flashSaleTitleEn" to settings.flashSaleTitleEn.take(100),
                "flashSaleTitleBn" to settings.flashSaleTitleBn.take(100),
                "flashSaleActiveFlag" to settings.flashSaleActiveFlag,
                "privacyPolicyText" to settings.privacyPolicyText.take(3000),
                "termsText" to settings.termsText.take(3000),
                "returnPolicyText" to settings.returnPolicyText.take(3000),
                "refundPolicyText" to settings.refundPolicyText.take(3000),
                "sellerPolicyText" to settings.sellerPolicyText.take(3000),
                "shippingPolicyText" to settings.shippingPolicyText.take(3000),
                "updatedAt" to serverTs(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "platform_settings/config")
        Result.failure(e)
    }
}

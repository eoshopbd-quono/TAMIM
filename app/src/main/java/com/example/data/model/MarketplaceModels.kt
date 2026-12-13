package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class OrderStatus(val labelEn: String, val labelBn: String) {
    PENDING("Pending", "অপেক্ষমান"),
    CONFIRMED("Confirmed", "নিশ্চিত"),
    PROCESSING("Processing", "প্রস্তুত হচ্ছে"),
    PACKED("Packed", "প্যাক করা হয়েছে"),
    SHIPPED("Shipped", "পাঠানো হয়েছে"),
    OUT_FOR_DELIVERY("Out for Delivery", "ডেলিভারির পথে"),
    DELIVERED("Delivered", "ডেলিভারি সম্পন্ন"),
    CANCELLED("Cancelled", "বাতিল"),
    RETURNED("Returned", "রিটার্ন"),
    REFUNDED("Refunded", "রিফান্ড সম্পন্ন");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class PaymentMethod(val wireValue: String, val labelEn: String, val labelBn: String) {
    COD("COD", "Cash on Delivery", "ক্যাশ অন ডেলিভারি"),
    BKASH("bKash", "bKash", "বিকাশ"),
    NAGAD("Nagad", "Nagad", "নগদ"),
    ROCKET("Rocket", "Rocket", "রকেট"),
    SSLCOMMERZ("SSLCommerz", "SSLCommerz (Card / MFS)", "এসএসএলকমার্জ (কার্ড / ব্যাংক)");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: COD
    }
}

enum class PaymentStatus(val labelEn: String, val labelBn: String) {
    PENDING_VERIFICATION("Pending Verification", "যাচাই অপেক্ষমান"),
    COD_DUE("Due on Delivery", "ডেলিভারিতে পরিশোধযোগ্য"),
    VERIFIED("Verified", "যাচাইকৃত"),
    REFUNDED("Refunded", "রিফান্ডকৃত");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING_VERIFICATION
    }
}

enum class SellerApprovalStatus(val labelEn: String, val labelBn: String) {
    PENDING("Pending Approval", "অনুমোদনের অপেক্ষায়"),
    APPROVED("Approved Seller", "অনুমোদিত বিক্রেতা"),
    SUSPENDED("Suspended", "স্থগিত"),
    REJECTED("Rejected", "প্রত্যাখ্যাত");

    companion object {
        fun fromRaw(raw: String?): SellerApprovalStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class WithdrawalStatus(val labelEn: String, val labelBn: String) {
    PENDING("Pending", "অপেক্ষমান"),
    APPROVED("Approved", "অনুমোদিত"),
    PAID("Paid", "পরিশোধিত"),
    REJECTED("Rejected", "প্রত্যাখ্যাত");

    companion object {
        fun fromRaw(raw: String?): WithdrawalStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class TicketStatus(val labelEn: String, val labelBn: String) {
    OPEN("Open", "খোলা"),
    IN_PROGRESS("In Progress", "চলমান"),
    RESOLVED("Resolved", "সমাধানকৃত");

    companion object {
        fun fromRaw(raw: String?): TicketStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val preferredLanguage: String = "bn",
    val preferredLocation: String = "Dhaka - Gulshan",
    val loyaltyPoints: Long = 0L,
    val referralCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DeliveryAddress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "Home",
    val recipientName: String = "",
    val phone: String = "",
    val district: String = "Dhaka",
    val area: String = "Gulshan",
    val streetAddress: String = "",
    val defaultAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val nameEn: String = "",
    val nameBn: String = "",
    val iconKey: String = "category",
    val displayOrder: Long = 0L,
    val activeFlag: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val descriptionEn: String = "",
    val descriptionBn: String = "",
    val specsText: String = "",
    val originalPriceBdt: Double = 0.0,
    val priceBdt: Double = 0.0,
    val discountPercent: Long = 0L,
    val stockCount: Long = 0L,
    val availableSizes: List<String> = emptyList(),
    val availableColors: List<String> = emptyList(),
    val imageKeys: List<String> = emptyList(),
    val ratingAvg: Double = 0.0,
    val reviewCount: Long = 0L,
    val soldCount: Long = 0L,
    val flashSaleFlag: Boolean = false,
    val featuredFlag: Boolean = false,
    val activeFlag: Boolean = true,
    val deliveryDaysMin: Long = 2L,
    val deliveryDaysMax: Long = 5L,
    val returnDays: Long = 7L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ProductReview(
    @DocumentId val id: String = "",
    val productId: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val productTitleEn: String = "",
    val productTitleBn: String = "",
    val unitPriceBdt: Double = 0.0,
    val quantity: Long = 1L,
    val selectedSize: String = "",
    val selectedColor: String = "",
    val imageKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productTitleEn: String = "",
    val productTitleBn: String = "",
    val priceBdt: Double = 0.0,
    val originalPriceBdt: Double = 0.0,
    val imageKey: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RecentlyViewedItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    @ServerTimestamp val viewedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val bodyEn: String = "",
    val bodyBn: String = "",
    val type: String = "system",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SellerStore(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val storeName: String = "",
    val storeNameBn: String = "",
    val district: String = "Dhaka",
    val description: String = "",
    val rating: Double = 4.8,
    val totalSalesCount: Long = 0L,
    val approvalStatus: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SellerPrivateKyc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val phone: String = "",
    val email: String = "",
    val businessAddress: String = "",
    val verificationDocRef: String = "",
    val payoutMethod: String = "bKash",
    val payoutAccountNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val productId: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val priceBdt: Double = 0.0,
    val quantity: Long = 1L,
    val selectedSize: String = "",
    val selectedColor: String = "",
    val imageKey: String = "",
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "titleEn" to titleEn,
        "titleBn" to titleBn,
        "priceBdt" to priceBdt,
        "quantity" to quantity,
        "selectedSize" to selectedSize,
        "selectedColor" to selectedColor,
        "imageKey" to imageKey,
    )
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val checkoutGroupId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val items: List<Map<String, Any>> = emptyList(),
    val subtotalBdt: Double = 0.0,
    val deliveryChargeBdt: Double = 0.0,
    val discountBdt: Double = 0.0,
    val totalBdt: Double = 0.0,
    val couponCode: String? = null,
    val deliveryDistrict: String = "Dhaka",
    val deliveryArea: String = "",
    val deliveryAddressLine: String = "",
    val courierPartner: String = "QUONO Express",
    val trackingNumber: String = "",
    val paymentMethod: String = "COD",
    val paymentStatus: String = "COD_DUE",
    val paymentReference: String = "",
    val orderStatus: String = "PENDING",
    val commissionRatePercent: Double = 5.0,
    val commissionBdt: Double = 0.0,
    val sellerNetBdt: Double = 0.0,
    val statusNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedItems(): List<OrderLineItem> = items.map { map ->
        OrderLineItem(
            productId = map["productId"] as? String ?: "",
            titleEn = map["titleEn"] as? String ?: "",
            titleBn = map["titleBn"] as? String ?: "",
            priceBdt = (map["priceBdt"] as? Number)?.toDouble() ?: 0.0,
            quantity = (map["quantity"] as? Number)?.toLong() ?: 1L,
            selectedSize = map["selectedSize"] as? String ?: "",
            selectedColor = map["selectedColor"] as? String ?: "",
            imageKey = map["imageKey"] as? String ?: "",
        )
    }
}

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val discountType: String = "PERCENT",
    val discountValue: Double = 0.0,
    val minOrderBdt: Double = 0.0,
    val maxDiscountBdt: Double = 0.0,
    val freeDeliveryFlag: Boolean = false,
    val activeFlag: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Banner(
    @DocumentId val id: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val subtitleEn: String = "",
    val subtitleBn: String = "",
    val badgeText: String = "",
    val imageKey: String = "banner_flash",
    val targetCategoryId: String = "",
    val displayOrder: Long = 0L,
    val activeFlag: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val amountBdt: Double = 0.0,
    val payoutMethod: String = "bKash",
    val accountNumber: String = "",
    val status: String = "PENDING",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val orderId: String = "",
    val category: String = "Order Issue",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    @DocumentId val id: String = "",
    val commissionPercent: Double = 5.0,
    val dhakaDeliveryFeeBdt: Double = 60.0,
    val outsideDhakaFeeBdt: Double = 120.0,
    val freeDeliveryThresholdBdt: Double = 1500.0,
    val flashSaleTitleEn: String = "QUONO Flash Deals",
    val flashSaleTitleBn: String = "QUONO ফ্ল্যাশ সেল",
    val flashSaleActiveFlag: Boolean = true,
    val privacyPolicyText: String = "",
    val termsText: String = "",
    val returnPolicyText: String = "",
    val refundPolicyText: String = "",
    val sellerPolicyText: String = "",
    val shippingPolicyText: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

fun serverTs(): Any = FieldValue.serverTimestamp()

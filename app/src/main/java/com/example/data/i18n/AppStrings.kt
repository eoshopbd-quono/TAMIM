package com.example.data.i18n

import java.text.NumberFormat
import java.util.Locale

enum class AppLanguage(val code: String, val label: String) {
    BN("bn", "বাংলা"),
    EN("en", "EN");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            if (code.equals("en", ignoreCase = true)) EN else BN
    }
}

fun formatBdt(amount: Double): String {
    val rounded = kotlin.math.round(amount).toLong()
    val formatter = NumberFormat.getNumberInstance(Locale.US)
    return "৳${formatter.format(rounded)}"
}

data class BdDistrictInfo(
    val district: String,
    val districtBn: String,
    val areas: List<String>,
    val isDhakaMetro: Boolean,
)

object BangladeshGeo {
    val districts: List<BdDistrictInfo> = listOf(
        BdDistrictInfo("Dhaka", "ঢাকা", listOf("Gulshan", "Banani", "Dhanmondi", "Mirpur", "Uttara", "Mohammadpur", "Motijheel", "Bashundhara"), true),
        BdDistrictInfo("Chattogram", "চট্টগ্রাম", listOf("Agrabad", "Nasirabad", "GEC Circle", "Pahartali", "Halishahar"), false),
        BdDistrictInfo("Sylhet", "সিলেট", listOf("Zindabazar", "Amberkhana", "Shahjalal Upashahar", "Subid Bazar"), false),
        BdDistrictInfo("Rajshahi", "রাজশাহী", listOf("Shaheb Bazar", "Boalia", "Motihar", "Uposhohor"), false),
        BdDistrictInfo("Khulna", "খুলনা", listOf("Sonadanga", "Khalishpur", "Shib Bari", "Daulatpur"), false),
        BdDistrictInfo("Barishal", "বরিশাল", listOf("Sadar Road", "Nathullabad", "Rupatali"), false),
        BdDistrictInfo("Rangpur", "রংপুর", listOf("Jahaj Company", "Dhap", "Modern More"), false),
        BdDistrictInfo("Mymensingh", "ময়মনসিংহ", listOf("Ganginar Par", "Charpara", "Maskanda"), false),
    )

    val deliveryZones: List<String> = districts.flatMap { d ->
        d.areas.take(3).map { area -> "${d.district} - $area" }
    }
}

class QuonoStrings(val lang: AppLanguage) {
    val isBn: Boolean get() = lang == AppLanguage.BN

    fun t(bn: String, en: String): String = if (isBn) bn else en

    val brandTagline get() = t("আপনার প্রতিদিনের শপিং ঠিকানা।", "Your Everyday Shopping Destination.")
    val searchHint get() = t("QUONO-তে পণ্য, ব্র্যান্ড বা ক্যাটাগরি খুঁজুন...", "Search products, brands or categories...")
    val deliverTo get() = t("ডেলিভারি:", "Deliver to:")
    val flashSale get() = t("ফ্ল্যাশ সেল", "Flash Sale")
    val endsIn get() = t("শেষ হবে:", "Ends in:")
    val popularCategories get() = t("জনপ্রিয় ক্যাটাগরি", "Popular Categories")
    val featuredProducts get() = t("বিশেষ পণ্যসমূহ", "Featured Products")
    val bestSelling get() = t("সর্বাধিক বিক্রিত", "Best Selling")
    val newArrivals get() = t("নতুন কালেকশন", "New Arrivals")
    val recommended get() = t("আপনার জন্য প্রস্তাবিত", "Recommended for You")
    val specialOffers get() = t("বিশেষ অফার ও কুপন", "Special Offers & Coupons")
    val recentlyViewed get() = t("সম্প্রতি দেখা পণ্য", "Recently Viewed")
    val seeAll get() = t("সব দেখুন", "See All")

    val navHome get() = t("হোম", "Home")
    val navCategories get() = t("ক্যাটাগরি", "Categories")
    val navCart get() = t("কার্ট", "Cart")
    val navOrders get() = t("অর্ডার", "Orders")
    val navAccount get() = t("অ্যাকাউন্ট", "Account")

    val addToCart get() = t("কার্টে যোগ করুন", "Add to Cart")
    val buyNow get() = t("এখনই কিনুন", "Buy Now")
    val inStock get() = t("স্টকে আছে", "In Stock")
    val outOfStock get() = t("স্টক শেষ", "Out of Stock")
    val specifications get() = t("পন্যের বিবরণ ও স্পেসিফিকেশন", "Description & Specifications")
    val deliveryAndReturns get() = t("ডেলিভারি ও রিটার্ন নীতি", "Delivery & Return Policy")
    val customerReviews get() = t("ক্রেতাদের রিভিউ", "Customer Reviews")
    val writeReview get() = t("রিভিউ লিখুন", "Write a Review")
    val verifiedSeller get() = t("যাচাইকৃত বিক্রেতা", "Verified Seller")

    val myCart get() = t("আমার শপিং কার্ট", "My Shopping Cart")
    val emptyCartTitle get() = t("আপনার কার্ট খালি", "Your Cart is Empty")
    val emptyCartBody get() = t("পছন্দের পণ্য কার্টে যোগ করুন এবং একাধিক বিক্রেতার কাছ থেকে একসাথে অর্ডার করুন।", "Add products to your cart and check out across multiple sellers seamlessly.")
    val applyCoupon get() = t("কুপন কোড লিখুন", "Enter coupon code")
    val apply get() = t("প্রয়োগ", "Apply")
    val deliveryAddress get() = t("ডেলিভারি ঠিকানা", "Delivery Address")
    val addAddress get() = t("নতুন ঠিকানা যোগ করুন", "Add New Address")
    val paymentMethod get() = t("পেমেন্ট পদ্ধতি", "Payment Method")
    val subtotal get() = t("সাবটোটাল", "Subtotal")
    val deliveryFee get() = t("ডেলিভারি চার্জ", "Delivery Charge")
    val discount get() = t("কুপন ডিসকাউন্ট", "Coupon Discount")
    val total get() = t("সর্বমোট", "Total")
    val confirmOrder get() = t("অর্ডার নিশ্চিত করুন", "Confirm Order")

    val myOrders get() = t("আমার অর্ডারসমূহ", "My Orders")
    val orderTracking get() = t("অর্ডার ট্র্যাকিং", "Order Tracking")
    val cancelOrder get() = t("অর্ডার বাতিল", "Cancel Order")
    val requestReturn get() = t("রিটার্ন অনুরোধ", "Request Return")

    val wishlist get() = t("উইশলিস্ট", "Wishlist")
    val addresses get() = t("ডেলিভারি ঠিকানা", "Saved Addresses")
    val sellerHub get() = t("সেলার হাব", "Seller Hub")
    val adminPanel get() = t("অ্যাডমিন ড্যাশবোর্ড", "Admin Dashboard")
    val supportCenter get() = t("হেল্প ও সাপোর্ট", "Help & Support")
    val legalPolicies get() = t("নীতিমালা ও শর্তাবলী", "Legal & Policies")
    val darkMode get() = t("ডার্ক মোড", "Dark Mode")
    val language get() = t("ভাষা (বাংলা / English)", "Language (বাংলা / English)")
    val signOut get() = t("সাইন আউট", "Sign Out")
}

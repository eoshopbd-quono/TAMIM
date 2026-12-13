package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.serverTs
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class CatalogBootstrapper(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    suspend fun bootstrapIfEmpty(): Result<Boolean> = try {
        val configSnap = db.collection("platform_settings").document("config").get().await()
        if (configSnap.exists()) {
            return Result.success(false)
        }

        val batch = db.batch()

        batch.set(
            db.collection("platform_settings").document("config"),
            mapOf(
                "commissionPercent" to 5.0,
                "dhakaDeliveryFeeBdt" to 60.0,
                "outsideDhakaFeeBdt" to 120.0,
                "freeDeliveryThresholdBdt" to 1500.0,
                "flashSaleTitleEn" to "QUONO Flash Deals",
                "flashSaleTitleBn" to "QUONO ফ্ল্যাশ সেল",
                "flashSaleActiveFlag" to true,
                "privacyPolicyText" to "QUONO respects your privacy under Bangladesh Digital Security standards. Personal delivery addresses, phone numbers, and order records are strictly encrypted in transit via HTTPS and isolated by user authentication.",
                "termsText" to "By shopping or selling on QUONO, you agree to provide accurate delivery information, honor genuine product listings, and follow fair marketplace conduct across Bangladesh.",
                "returnPolicyText" to "Eligible items may be returned within 7 days of delivery if unused, sealed, and accompanied by original packaging and invoice.",
                "refundPolicyText" to "Verified returns and cancelled prepaid orders (bKash, Nagad, Rocket, SSLCommerz) are refunded within 5-7 working days to the original payment channel.",
                "sellerPolicyText" to "All QUONO sellers must complete KYC verification and receive Admin approval before listing products. Platform commission applies per delivered order.",
                "shippingPolicyText" to "Standard delivery across Dhaka Metro takes 1-2 days (৳60) and Nationwide Districts 2-5 days (৳120) via Pathao, Steadfast, or QUONO Express.",
                "updatedAt" to serverTs(),
            )
        )

        val categories = listOf(
            CategorySeed("cat_mens_fashion", "Men's Fashion", "পুরুষদের ফ্যাশন", "mens_fashion", 1L),
            CategorySeed("cat_womens_fashion", "Women's Fashion", "নারীদের ফ্যাশন", "womens_fashion", 2L),
            CategorySeed("cat_baby_kids", "Baby & Kids", "শিশু ও বেবি", "baby_kids", 3L),
            CategorySeed("cat_electronics", "Electronics", "ইলেকট্রনিক্স", "electronics", 4L),
            CategorySeed("cat_mobile", "Mobile & Accessories", "মোবাইল ও অ্যাক্সেসরিজ", "mobile", 5L),
            CategorySeed("cat_home_living", "Home & Living", "হোম ও লিভিং", "home_living", 6L),
            CategorySeed("cat_beauty", "Beauty & Personal Care", "সৌন্দর্য ও যত্ন", "beauty", 7L),
            CategorySeed("cat_grocery", "Grocery", "মুদি ও নিত্যপণ্য", "grocery", 8L),
            CategorySeed("cat_sports", "Sports & Fitness", "খেলাধুলা ও ফিটনেস", "sports", 9L),
            CategorySeed("cat_watches", "Watches", "ঘড়ি কালেকশন", "watches", 10L),
            CategorySeed("cat_shoes_bags", "Shoes & Bags", "জুতা ও ব্যাগ", "shoes_bags", 11L),
            CategorySeed("cat_auto", "Automotive Accessories", "অটোমোবাইল সামগ্রী", "automotive", 12L),
            CategorySeed("cat_books", "Books & Stationery", "বই ও স্টেশনারি", "books", 13L),
        )
        categories.forEach { c ->
            batch.set(
                db.collection("categories").document(c.id),
                mapOf(
                    "nameEn" to c.nameEn,
                    "nameBn" to c.nameBn,
                    "iconKey" to c.iconKey,
                    "displayOrder" to c.order,
                    "activeFlag" to true,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs(),
                )
            )
        }

        val sellers = listOf(
            SellerSeed("seller_dhaka_tech", "Dhaka Tech Hub", "ঢাকা টেক হাব", "Dhaka", "Official gadgets, smartphones & smart audio accessories across Bangladesh.", 4.9, 1280L),
            SellerSeed("seller_jamuna_fashion", "Jamuna Fashion House", "যমুনা ফ্যাশন হাউস", "Dhaka", "Authentic Deshi panjabi, Jamdani saree, and modern apparel.", 4.8, 940L),
            SellerSeed("seller_bengal_mart", "Bengal Fresh Mart", "বেঙ্গল ফ্রেশ মার্ট", "Chattogram", "Daily essentials, organic honey, tea, and home pantry.", 4.7, 760L),
            SellerSeed("seller_padma_living", "Padma Lifestyle Co.", "পদ্মা লাইফস্টাইল", "Sylhet", "Watches, leather bags, books, fitness & home decor.", 4.8, 520L),
        )
        sellers.forEach { s ->
            batch.set(
                db.collection("sellers").document(s.id),
                mapOf(
                    "ownerUid" to s.id,
                    "storeName" to s.nameEn,
                    "storeNameBn" to s.nameBn,
                    "district" to s.district,
                    "description" to s.desc,
                    "rating" to s.rating,
                    "totalSalesCount" to s.sales,
                    "approvalStatus" to "APPROVED",
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs(),
                )
            )
        }

        val banners = listOf(
            Triple("banner_01", "Flash Sale Live — Up to 45% Off!", "ফ্ল্যাশ সেল — সর্বোচ্চ ৪৫% পর্যন্ত ছাড়!") to Triple("Gadgets, Audio & Smartwatches", "স্মার্টফোন, ইয়ারবাড ও স্মার্টওয়াচ", "banner_flash" to "cat_electronics"),
            Triple("banner_02", "Heritage & Modern Fashion", "ঐতিহ্যবাহী ও আধুনিক ফ্যাশন") to Triple("Handcrafted Panjabi & Jamdani Collection", "খাঁটি কটন পাঞ্জাবি ও জামদানি শাড়ি", "banner_fashion" to "cat_mens_fashion"),
            Triple("banner_03", "Free Delivery Over ৳1,500", "৳১,৫০০+ অর্ডারে ফ্রি ডেলিভারি") to Triple("Fresh Grocery & Home Essentials", "তাজা নিত্যপণ্য ও ঘরের প্রয়োজনীয় সামগ্রী", "banner_essentials" to "cat_grocery"),
        )
        banners.forEachIndexed { idx, pair ->
            val (id, titleEn, titleBn) = pair.first
            val (subEn, subBn, imgAndCat) = pair.second
            batch.set(
                db.collection("banners").document(id),
                mapOf(
                    "titleEn" to titleEn,
                    "titleBn" to titleBn,
                    "subtitleEn" to subEn,
                    "subtitleBn" to subBn,
                    "badgeText" to if (idx == 0) "FLASH DEAL" else if (idx == 1) "NEW SEASON" else "FREE SHIPPING",
                    "imageKey" to imgAndCat.first,
                    "targetCategoryId" to imgAndCat.second,
                    "displayOrder" to (idx + 1).toLong(),
                    "activeFlag" to true,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs(),
                )
            )
        }

        val coupons = listOf(
            CouponSeed("coupon_quono10", "QUONO10", "10% Off Marketplace Deal", "১০% স্পেশাল ডিসকাউন্ট", "PERCENT", 10.0, 500.0, 400.0, false),
            CouponSeed("coupon_freedhaka", "FREEDHAKA", "Free Delivery Across BD", "সারা দেশে ফ্রি ডেলিভারি", "FLAT", 0.0, 400.0, 0.0, true),
            CouponSeed("coupon_welcome150", "WELCOME150", "Flat ৳150 Welcome Bonus", "৳১৫০ ওয়েলকাম ছাড়", "FLAT", 150.0, 1000.0, 150.0, false),
        )
        coupons.forEach { c ->
            batch.set(
                db.collection("coupons").document(c.id),
                mapOf(
                    "code" to c.code,
                    "titleEn" to c.titleEn,
                    "titleBn" to c.titleBn,
                    "discountType" to c.type,
                    "discountValue" to c.value,
                    "minOrderBdt" to c.minOrder,
                    "maxDiscountBdt" to c.maxDiscount,
                    "freeDeliveryFlag" to c.freeDelivery,
                    "activeFlag" to true,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs(),
                )
            )
        }

        val products = listOf(
            ProdSeed("prod_01", "seller_dhaka_tech", "Dhaka Tech Hub", "cat_mobile", "Mobile & Accessories", "Apex X1 5G Smartphone (8GB/128GB)", "অ্যাপেক্স X1 5G স্মার্টফোন (৮/১২৮ জিবি)", "6.7-inch 120Hz AMOLED display, 50MP OIS camera, 5000mAh fast charging.", "৬.৭ ইঞ্চি ১২০Hz AMOLED ডিসপ্লে, ৫০MP ক্যামেরা ও ৫০০০mAh ব্যাটারি।", "Display: 6.7\" AMOLED | RAM: 8GB | Storage: 128GB | Battery: 5000mAh", 28990.0, 24990.0, 14L, 35L, listOf("128GB", "256GB"), listOf("Obsidian Black", "Sunset Orange"), listOf("prod_phone", "banner_flash"), 4.9, 142L, 390L, true, true, 1L, 3L),
            ProdSeed("prod_02", "seller_dhaka_tech", "Dhaka Tech Hub", "cat_electronics", "Electronics", "QUONO SoundPro ANC Wireless Earbuds", "সাউন্ডপ্রো ANC ওয়্যারলেস ইয়ারবাডস", "Active Noise Cancellation up to 42dB with 36-hour battery case and USB-C fast charge.", "৪২dB নয়েজ ক্যান্সেলেশন ও ৩৬ ঘণ্টা ব্যাটারি ব্যাকআপ।", "Bluetooth: 5.3 | Driver: 11mm | Battery: 36H | Water Resistance: IPX5", 3490.0, 2190.0, 37L, 84L, listOf("Standard"), listOf("Matte Black", "Pearl White"), listOf("prod_earbuds", "banner_flash"), 4.8, 218L, 640L, true, true, 1L, 3L),
            ProdSeed("prod_03", "seller_padma_living", "Padma Lifestyle Co.", "cat_watches", "Watches", "ChronoFit Pro AMOLED Smartwatch", "ক্রোনোফিট প্রো AMOLED স্মার্টওয়াচ", "Always-on AMOLED display, Bluetooth calling, SpO2, and 100+ workout modes.", "AMOLED ডিসপ্লে, ব্লুটুথ কলিং ও স্বাস্থ্য মনিটরিং।", "Screen: 1.43\" AMOLED | Strap: 22mm Silicone | Battery: 10 Days", 4990.0, 3290.0, 34L, 48L, listOf("44mm"), listOf("Graphite", "Orange Band"), listOf("prod_watch", "banner_flash"), 4.7, 96L, 285L, true, false, 2L, 4L),
            ProdSeed("prod_04", "seller_jamuna_fashion", "Jamuna Fashion House", "cat_mens_fashion", "Men's Fashion", "Premium Embroidered Cotton Panjabi", "প্রিমিয়াম এমব্রয়ডারি কটন পাঞ্জাবি", "100% breathable Bangladeshi combed cotton panjabi with mandarin collar detailing.", "১০০% আরামদায়ক কটন ও নিখুঁত এমব্রয়ডারি ডিজাইন।", "Fabric: 100% Cotton | Fit: Regular Slim | Care: Gentle Wash", 2290.0, 1590.0, 31L, 62L, listOf("M", "L", "XL", "XXL"), listOf("Mustard Gold", "Ivory White", "Navy"), listOf("prod_panjabi", "banner_fashion"), 4.9, 174L, 510L, false, true, 1L, 3L),
            ProdSeed("prod_05", "seller_jamuna_fashion", "Jamuna Fashion House", "cat_womens_fashion", "Women's Fashion", "Dhakai Jamdani Festive Saree", "ঐতিহ্যবাহী ঢাকাই জামদানি শাড়ি", "Handloom half-silk Jamdani saree woven with golden zari motifs and matching blouse piece.", "হাতে বোনা হাফ-সিল্ক ঢাকাই জামদানি শাড়ি, ব্লাউজ পিসসহ।", "Length: 12 Haat | Material: Half-Silk Cotton | Origin: Narayanganj", 5500.0, 3950.0, 28L, 25L, listOf("Free Size"), listOf("Crimson Magenta", "Royal Teal"), listOf("prod_saree", "banner_fashion"), 4.9, 88L, 230L, true, true, 2L, 4L),
            ProdSeed("prod_06", "seller_padma_living", "Padma Lifestyle Co.", "cat_shoes_bags", "Shoes & Bags", "UrbanStride Mesh Running Sneakers", "আরবানস্ট্রাইড রানিং স্নিকার্স", "Featherlight breathable knit upper with cushioned EVA rebound sole.", "হালকা ও আরামদায়ক রানিং ও ক্যাজুয়াল স্নিকার্স।", "Upper: Breathable Knit | Sole: EVA Cushion | Weight: 240g", 2800.0, 1890.0, 33L, 54L, listOf("40", "41", "42", "43", "44"), listOf("White/Orange", "Charcoal"), listOf("prod_sneakers"), 4.6, 63L, 195L, false, true, 2L, 4L),
            ProdSeed("prod_07", "seller_padma_living", "Padma Lifestyle Co.", "cat_shoes_bags", "Shoes & Bags", "TechPack Anti-Theft Laptop Backpack", "টেকপ্যাক ল্যাপটপ ব্যাকপ্যাক (১৫.৬\")", "Water-repellent travel & university backpack with USB pass-through and padded 15.6\" sleeve.", "ওয়াটার-রেজিস্ট্যান্ট ও ইউএসবি চার্জিং পোর্টসহ ল্যাপটপ ব্যাগ।", "Capacity: 24L | Laptop: Up to 15.6\" | Fabric: Oxford Nylon", 1950.0, 1390.0, 29L, 70L, listOf("24L"), listOf("Slate Grey", "Black"), listOf("prod_backpack"), 4.8, 112L, 410L, false, false, 2L, 4L),
            ProdSeed("prod_08", "seller_bengal_mart", "Bengal Fresh Mart", "cat_beauty", "Beauty & Personal Care", "Botanical Vitamin C Glow Serum (30ml)", "ভিটামিন-সি গ্লো ফেস সিরাম (৩০ মিলি)", "15% Vitamin C + Hyaluronic Acid formula for bright, hydrated daily skincare.", "ত্বকের উজ্জ্বলতা ও আর্দ্রতা রক্ষায় ১৫% ভিটামিন-সি সিরাম।", "Volume: 30ml | Key Active: 15% Vitamin C + HA | Skin Type: All", 1150.0, 790.0, 31L, 95L, listOf("30ml"), listOf("Amber Dropper"), listOf("prod_skincare"), 4.7, 155L, 620L, true, false, 1L, 3L),
            ProdSeed("prod_09", "seller_bengal_mart", "Bengal Fresh Mart", "cat_grocery", "Grocery", "Sundarban Raw Mustard Honey + Sylhet Green Tea Combo", "সুন্দরবনের খাঁটি মধু ও সিলেটের গ্রিন টি কম্বো", "100% pure lab-tested Sundarban honey (500g) paired with garden-fresh Sylhet leaf tea (250g).", "শতভাগ খাঁটি সুন্দরবনের মধু (৫০০ গ্রাম) এবং সিলেটের গ্রিন টি (২৫০ গ্রাম)।", "Honey: 500g Glass Jar | Tea: 250g Tin | Origin: Bangladesh", 980.0, 760.0, 22L, 110L, listOf("750g Combo"), listOf("Natural"), listOf("prod_grocery", "banner_essentials"), 4.9, 204L, 880L, false, true, 1L, 3L),
            ProdSeed("prod_10", "seller_padma_living", "Padma Lifestyle Co.", "cat_home_living", "Home & Living", "Nordic Warm LED Study & Desk Lamp", "নর্ডিক এলইডি স্টাডি ডেস্ক ল্যাম্প", "3-level touch dimming warm/cool LED desk lamp with flexible aluminum neck.", "৩ ধাপের টাচ ডিমিং সুবিধাসহ আধুনিক স্টাডি ডেস্ক ল্যাম্প।", "Power: 8W LED | Modes: Warm/Neutral/Cool | Cable: USB-C", 1650.0, 1190.0, 28L, 42L, listOf("Standard"), listOf("Warm White", "Matte Black"), listOf("prod_lamp", "banner_essentials"), 4.7, 49L, 165L, false, false, 2L, 4L),
            ProdSeed("prod_11", "seller_jamuna_fashion", "Jamuna Fashion House", "cat_baby_kids", "Baby & Kids", "Soft Organic Cotton Baby Gift Set (5 Pcs)", "নবজাতকের অর্গানিক কটন গিফট সেট", "Hypoallergenic 100% organic cotton romper, bib, cap, mittens & blanket.", "নবজাতকের কোমল ত্বকের জন্য ১০০% অর্গানিক কটন ৫-পিস সেট।", "Age: 0-6 Months | Material: 100% Organic Cotton | Pieces: 5", 1450.0, 990.0, 32L, 45L, listOf("0-3M", "3-6M"), listOf("Peach Cream", "Sky Mint"), listOf("prod_baby"), 4.9, 77L, 240L, false, false, 2L, 4L),
            ProdSeed("prod_12", "seller_padma_living", "Padma Lifestyle Co.", "cat_sports", "Sports & Fitness", "ProGrip Non-Slip Yoga & Workout Mat (8mm)", "প্রোগ্রিপ নন-স্লিপ ইয়োগা ও ব্যায়াম ম্যাট", "High-density NBR cushioned exercise mat with carry strap for home workouts.", "ঘরে ব্যায়ামের জন্য ৮মিমি পুরু নন-স্লিপ ইয়োগা ম্যাট।", "Thickness: 8mm | Dimensions: 183x61cm | Material: NBR Foam", 1300.0, 890.0, 32L, 60L, listOf("183x61cm"), listOf("Sunset Orange", "Deep Teal"), listOf("prod_sports"), 4.6, 41L, 150L, false, false, 2L, 5L),
            ProdSeed("prod_13", "seller_dhaka_tech", "Dhaka Tech Hub", "cat_auto", "Automotive Accessories", "AeroShield Certified Bike Riding Helmet", "অ্যারোশিল্ড সার্টিফাইড বাইক হেলমেট", "ABS high-impact shell with anti-scratch dual visor and breathable washable liner.", "ডুয়াল ভাইজর ও উন্নত ভেন্টিলেশনযুক্ত সুরক্ষিত বাইক হেলমেট।", "Shell: High-Impact ABS | Visor: Anti-Scratch Dual | Weight: 1250g", 3200.0, 2450.0, 23L, 30L, listOf("M", "L", "XL"), listOf("Matte Black", "Racing Orange"), listOf("prod_auto"), 4.8, 68L, 210L, false, false, 2L, 4L),
            ProdSeed("prod_14", "seller_padma_living", "Padma Lifestyle Co.", "cat_books", "Books & Stationery", "Bangla Classic Literature & Hardcover Journal Box", "বাংলা ক্লাসিক সাহিত্য ও প্রিমিয়াম নোটবুক সেট", "Curated hardcover edition paired with a 120gsm dotted fountain-pen friendly notebook.", "ক্লাসিক সাহিত্যের হার্ডকভার সংস্করণ ও ১২০gsm প্রিমিয়াম নোটবুক।", "Pages: 240 (120gsm) | Binding: Thread-Sewn Hardcover", 850.0, 620.0, 27L, 80L, listOf("Gift Box"), listOf("Terracotta", "Forest"), listOf("prod_books"), 4.9, 93L, 310L, false, true, 1L, 3L),
        )

        products.forEach { p ->
            batch.set(
                db.collection("products").document(p.id),
                mapOf(
                    "sellerId" to p.sellerId,
                    "sellerName" to p.sellerName,
                    "categoryId" to p.categoryId,
                    "categoryName" to p.categoryName,
                    "titleEn" to p.titleEn,
                    "titleBn" to p.titleBn,
                    "descriptionEn" to p.descEn,
                    "descriptionBn" to p.descBn,
                    "specsText" to p.specs,
                    "originalPriceBdt" to p.origPrice,
                    "priceBdt" to p.price,
                    "discountPercent" to p.discountPct,
                    "stockCount" to p.stock,
                    "availableSizes" to p.sizes,
                    "availableColors" to p.colors,
                    "imageKeys" to p.images,
                    "ratingAvg" to p.rating,
                    "reviewCount" to p.reviews,
                    "soldCount" to p.sold,
                    "flashSaleFlag" to p.flashSale,
                    "featuredFlag" to p.featured,
                    "activeFlag" to true,
                    "deliveryDaysMin" to p.minDays,
                    "deliveryDaysMax" to p.maxDays,
                    "returnDays" to 7L,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs(),
                )
            )
        }

        batch.commit().await()
        Result.success(true)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "platform_settings/config")
        Result.failure(e)
    }

    private data class CategorySeed(val id: String, val nameEn: String, val nameBn: String, val iconKey: String, val order: Long)
    private data class SellerSeed(val id: String, val nameEn: String, val nameBn: String, val district: String, val desc: String, val rating: Double, val sales: Long)
    private data class CouponSeed(val id: String, val code: String, val titleEn: String, val titleBn: String, val type: String, val value: Double, val minOrder: Double, val maxDiscount: Double, val freeDelivery: Boolean)
    private data class ProdSeed(
        val id: String,
        val sellerId: String,
        val sellerName: String,
        val categoryId: String,
        val categoryName: String,
        val titleEn: String,
        val titleBn: String,
        val descEn: String,
        val descBn: String,
        val specs: String,
        val origPrice: Double,
        val price: Double,
        val discountPct: Long,
        val stock: Long,
        val sizes: List<String>,
        val colors: List<String>,
        val images: List<String>,
        val rating: Double,
        val reviews: Long,
        val sold: Long,
        val flashSale: Boolean,
        val featured: Boolean,
        val minDays: Long,
        val maxDays: Long,
    )
}

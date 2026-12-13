const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_1";
const BOB_UID = "bob_user_2";
const SELLER_UID = "seller_user_3";
const ADMIN_UID = "admin_user_9";
const BOOTSTRAP_ADMIN_EMAIL = "fmd116867@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTs = () => new Date(Date.now() - 5000);
const futureTs = () => new Date(Date.now() + 120000);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function sampleCategory(activeFlag = true) {
  const ts = pastTs();
  return {
    nameEn: "Electronics",
    nameBn: "ইলেকট্রনিক্স",
    iconKey: "electronics",
    displayOrder: 1,
    activeFlag,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleSellerStore(ownerUid, approvalStatus = "PENDING") {
  const ts = pastTs();
  return {
    ownerUid,
    storeName: "Dhaka Tech Hub",
    storeNameBn: "ঢাকা টেক হাব",
    district: "Dhaka",
    description: "Genuine gadgets and electronics",
    rating: 5.0,
    totalSalesCount: 0,
    approvalStatus,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleSellerKyc(ownerUid) {
  const ts = pastTs();
  return {
    ownerUid,
    ownerName: "Karim Rahman",
    phone: "01711000000",
    email: "karim@dhakatech.bd",
    businessAddress: "House 12, Road 4, Banani, Dhaka",
    verificationDocRef: "NID-9988776655",
    payoutMethod: "bKash",
    payoutAccountNumber: "01711000000",
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleProduct(sellerId = SELLER_UID, activeFlag = true) {
  const ts = pastTs();
  return {
    sellerId,
    sellerName: "Dhaka Tech Hub",
    categoryId: "cat_electronics",
    categoryName: "Electronics",
    titleEn: "SoundPro ANC Wireless Earbuds",
    titleBn: "সাউন্ডপ্রো ওয়্যারলেস ইয়ারবাডস",
    descriptionEn: "Active Noise Cancellation earbuds with 36H battery.",
    descriptionBn: "৪২dB নয়েজ ক্যান্সেলেশন ও ৩৬ ঘণ্টা ব্যাটারি।",
    specsText: "BT 5.3 | IPX5 | USB-C",
    originalPriceBdt: 3490,
    priceBdt: 2190,
    discountPercent: 37,
    stockCount: 50,
    availableSizes: ["Standard"],
    availableColors: ["Matte Black"],
    imageKeys: ["prod_earbuds"],
    ratingAvg: 4.8,
    reviewCount: 10,
    soldCount: 25,
    flashSaleFlag: true,
    featuredFlag: true,
    activeFlag,
    deliveryDaysMin: 1,
    deliveryDaysMax: 3,
    returnDays: 7,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleOrder(customerId = ALICE_UID, sellerId = SELLER_UID) {
  const ts = pastTs();
  return {
    orderNumber: "QNO-123456-1",
    checkoutGroupId: "grp_abc123456",
    customerId,
    customerName: "Alice Rahman",
    customerPhone: "01812345678",
    sellerId,
    sellerName: "Dhaka Tech Hub",
    items: [
      {
        productId: "prod_01",
        titleEn: "SoundPro ANC Wireless Earbuds",
        titleBn: "সাউন্ডপ্রো ওয়্যারলেস ইয়ারবাডস",
        priceBdt: 2190,
        quantity: 1,
        selectedSize: "Standard",
        selectedColor: "Matte Black",
        imageKey: "prod_earbuds",
      },
    ],
    subtotalBdt: 2190,
    deliveryChargeBdt: 0,
    discountBdt: 219,
    totalBdt: 1971,
    couponCode: "QUONO10",
    deliveryDistrict: "Dhaka",
    deliveryArea: "Gulshan",
    deliveryAddressLine: "Road 71, House 14, Gulshan 2",
    courierPartner: "QUONO Express",
    trackingNumber: "TRK-QNO-123456-1",
    paymentMethod: "bKash",
    paymentStatus: "PENDING_VERIFICATION",
    paymentReference: "TXN889900",
    orderStatus: "PENDING",
    commissionRatePercent: 5,
    commissionBdt: 109.5,
    sellerNetBdt: 2080.5,
    statusNote: "bKash payment awaiting backend verification",
    createdAt: ts,
    updatedAt: ts,
  };
}

// 1. Unauthenticated Denials
test("Unauthenticated users are denied across all marketplace collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("products").where("activeFlag", "==", true).get());
  await assertFails(unauth.collection("categories").where("activeFlag", "==", true).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("orders").where("customerId", "==", ALICE_UID).get());
  await assertFails(unauth.collection("platform_settings").doc("config").get());
  await assertFails(unauth.collection("admins").doc(ALICE_UID).get());
});

// 2. Customer Profile, Loyalty Bounds & Admin Escalation Prevention
test("User profile lifecycle, loyalty cap, and privilege escalation denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ts = pastTs();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Rahman",
      email: "alice@example.com",
      phone: "01711111111",
      preferredLanguage: "bn",
      preferredLocation: "Dhaka - Gulshan",
      loyaltyPoints: 0,
      referralCode: "QNOALICE1",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject user creating profile with pre-loaded loyalty points or extra @DocumentId 'id'
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      phone: "",
      preferredLanguage: "bn",
      preferredLocation: "Dhaka",
      loyaltyPoints: 0,
      referralCode: "QNOBOB12",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid update within loyalty bound
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice R.",
      preferredLanguage: "en",
      loyaltyPoints: 50,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject excessive loyalty jump (>500 in single update) or future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      loyaltyPoints: 5000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future User",
      updatedAt: futureTs(),
    })
  );

  // Cross-user read/list denial & non-admin self-promotion to /admins denial
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      role: "SUPER_ADMIN",
      createdAt: ts,
    })
  );
});

// 3. Bootstrapped Admin vs Spoofed Unverified Email
test("Bootstrapped admin succeeds only when email_verified is true; spoofed email_verified=false fails", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: BOOTSTRAP_ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofedAdminDb.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      role: "SUPER_ADMIN",
      createdAt: pastTs(),
    })
  );
  await assertFails(spoofedAdminDb.collection("categories").doc("cat_electronics").set(sampleCategory()));

  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: BOOTSTRAP_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    realAdminDb.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      role: "SUPER_ADMIN",
      createdAt: pastTs(),
    })
  );
  await assertSucceeds(realAdminDb.collection("categories").doc("cat_electronics").set(sampleCategory()));
  await assertSucceeds(realAdminDb.collection("categories").doc("cat_hidden").set(sampleCategory(false)));
  await assertSucceeds(realAdminDb.collection("users").get());
});

// 4. Customer Subcollections (Addresses, Cart, Wishlist, Recently Viewed, Notifications)
test("User subcollections enforce strict ownership and product existence", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("products").doc("prod_01").set(sampleProduct());
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTs();

  // Address CRUD
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("addresses").doc("addr_1").set({
      userId: ALICE_UID,
      label: "Home",
      recipientName: "Alice Rahman",
      phone: "01712345678",
      district: "Dhaka",
      area: "Dhanmondi",
      streetAddress: "Road 9/A, House 22",
      defaultAddress: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("addresses").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("addresses").get());

  // Cart CRUD requires existing productId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("prod_01_Standard_Matte_Black").set({
      userId: ALICE_UID,
      productId: "prod_01",
      sellerId: SELLER_UID,
      sellerName: "Dhaka Tech Hub",
      productTitleEn: "SoundPro ANC Wireless Earbuds",
      productTitleBn: "সাউন্ডপ্রো ওয়্যারলেস ইয়ারবাডস",
      unitPriceBdt: 2190,
      quantity: 2,
      selectedSize: "Standard",
      selectedColor: "Matte Black",
      imageKey: "prod_earbuds",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("missing_prod").set({
      userId: ALICE_UID,
      productId: "does_not_exist",
      sellerId: SELLER_UID,
      sellerName: "Dhaka Tech Hub",
      productTitleEn: "Ghost",
      productTitleBn: "ঘোস্ট",
      unitPriceBdt: 100,
      quantity: 1,
      selectedSize: "M",
      selectedColor: "Black",
      imageKey: "prod_default",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Wishlist create/delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").doc("prod_01").set({
      userId: ALICE_UID,
      productId: "prod_01",
      productTitleEn: "SoundPro ANC Wireless Earbuds",
      productTitleBn: "সাউন্ডপ্রো ওয়্যারলেস ইয়ারবাডস",
      priceBdt: 2190,
      originalPriceBdt: 3490,
      imageKey: "prod_earbuds",
      sellerId: SELLER_UID,
      sellerName: "Dhaka Tech Hub",
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").doc("prod_01").update({ priceBdt: 500 })
  );

  // Recently viewed & notifications
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recently_viewed").doc("prod_01").set({
      userId: ALICE_UID,
      productId: "prod_01",
      viewedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      titleEn: "Order Placed",
      titleBn: "অর্ডার সম্পন্ন",
      bodyEn: "Order received",
      bodyBn: "অর্ডার গৃহীত হয়েছে",
      type: "order",
      readFlag: false,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({ readFlag: true })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").get());
});

// 5. Query Alignment & Catalog Visibility (Products, Categories, Sellers, Banners, Coupons)
test("Filtered active queries succeed for shoppers while unfiltered queries fail for non-admins", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("categories").doc("cat_electronics").set(sampleCategory(true));
    await db.collection("sellers").doc(SELLER_UID).set(sampleSellerStore(SELLER_UID, "APPROVED"));
    await db.collection("products").doc("prod_01").set(sampleProduct(SELLER_UID, true));
    await db.collection("coupons").doc("coupon_quono10").set({
      code: "QUONO10",
      titleEn: "10% Off",
      titleBn: "১০% ছাড়",
      discountType: "PERCENT",
      discountValue: 10,
      minOrderBdt: 500,
      maxDiscountBdt: 400,
      freeDeliveryFlag: false,
      activeFlag: true,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
    await db.collection("banners").doc("banner_01").set({
      titleEn: "Flash Sale",
      titleBn: "ফ্ল্যাশ সেল",
      subtitleEn: "Up to 45% Off",
      subtitleBn: "সর্বোচ্চ ৪৫% ছাড়",
      badgeText: "FLASH DEAL",
      imageKey: "banner_flash",
      targetCategoryId: "cat_electronics",
      displayOrder: 1,
      activeFlag: true,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Exact Kotlin queries succeed
  await assertSucceeds(aliceDb.collection("categories").where("activeFlag", "==", true).get());
  await assertSucceeds(aliceDb.collection("products").where("activeFlag", "==", true).get());
  await assertSucceeds(aliceDb.collection("sellers").where("approvalStatus", "==", "APPROVED").get());
  await assertSucceeds(aliceDb.collection("coupons").where("activeFlag", "==", true).get());
  await assertSucceeds(aliceDb.collection("banners").where("activeFlag", "==", true).get());

  // Unfiltered collection scans fail for normal shoppers
  await assertFails(aliceDb.collection("categories").get());
  await assertFails(aliceDb.collection("products").get());
  await assertFails(aliceDb.collection("sellers").get());
  await assertFails(aliceDb.collection("coupons").get());
  await assertFails(aliceDb.collection("banners").get());
});

// 6. Seller Onboarding Gate, KYC Privacy & Product Authoring
test("Seller registration requires admin approval before listing products; KYC stays private", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: BOOTSTRAP_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Register seller + KYC
  await assertSucceeds(sellerDb.collection("sellers").doc(SELLER_UID).set(sampleSellerStore(SELLER_UID, "PENDING")));
  await assertSucceeds(
    sellerDb.collection("sellers").doc(SELLER_UID).collection("private").doc("kyc").set(sampleSellerKyc(SELLER_UID))
  );

  // Cannot self-approve
  await assertFails(
    sellerDb.collection("sellers").doc(SELLER_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Pending seller cannot create products yet
  await assertFails(sellerDb.collection("products").doc("prod_new").set(sampleProduct(SELLER_UID)));

  // Other users cannot read seller KYC
  await assertFails(aliceDb.collection("sellers").doc(SELLER_UID).collection("private").doc("kyc").get());

  // Admin approves seller -> seller can create, query own products, and update product
  await assertSucceeds(
    adminDb.collection("sellers").doc(SELLER_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(sellerDb.collection("products").doc("prod_new").set(sampleProduct(SELLER_UID)));
  await assertSucceeds(sellerDb.collection("products").where("sellerId", "==", SELLER_UID).get());
  await assertSucceeds(
    sellerDb.collection("products").doc("prod_new").update({
      stockCount: 35,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

// 7. Reviews & Multi-Role Orders Lifecycle
test("Reviews and multi-vendor order lifecycle enforce customer/seller/admin boundaries", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("products").doc("prod_01").set(sampleProduct(SELLER_UID, true));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: BOOTSTRAP_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Review creation & product review query
  await assertSucceeds(
    aliceDb.collection("products").doc("prod_01").collection("reviews").doc("rev_1").set({
      productId: "prod_01",
      userId: ALICE_UID,
      userName: "Alice Rahman",
      rating: 5,
      comment: "Fast delivery in Dhaka!",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    bobDb.collection("products").doc("prod_01").collection("reviews").where("productId", "==", "prod_01").get()
  );
  await assertFails(bobDb.collection("products").doc("prod_01").collection("reviews").doc("rev_1").delete());

  // Customer creates PENDING order (cannot create pre-DELIVERED)
  await assertFails(
    aliceDb.collection("orders").doc("ord_bad").set({
      ...sampleOrder(ALICE_UID, SELLER_UID),
      orderStatus: "DELIVERED",
    })
  );
  await assertSucceeds(aliceDb.collection("orders").doc("ord_1").set(sampleOrder(ALICE_UID, SELLER_UID)));

  // Role-filtered queries succeed; unfiltered denied for non-admins
  await assertSucceeds(aliceDb.collection("orders").where("customerId", "==", ALICE_UID).get());
  await assertSucceeds(sellerDb.collection("orders").where("sellerId", "==", SELLER_UID).get());
  await assertFails(aliceDb.collection("orders").get());
  await assertFails(bobDb.collection("orders").doc("ord_1").get());

  // Seller updates dispatch status; admin verifies payment; customer cannot mark DELIVERED directly
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      orderStatus: "DELIVERED",
      statusNote: "Fake delivery",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    sellerDb.collection("orders").doc("ord_1").update({
      orderStatus: "SHIPPED",
      courierPartner: "Pathao",
      trackingNumber: "PTH-99881",
      statusNote: "Handed to Pathao rider",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_1").update({
      paymentStatus: "VERIFIED",
      orderStatus: "DELIVERED",
      statusNote: "Delivered and verified",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer can request RETURNED on DELIVERED order, then terminal CANCELLED check on second order
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      orderStatus: "RETURNED",
      statusNote: "Wrong color",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("orders").doc("ord_2").set(sampleOrder(ALICE_UID, SELLER_UID)));
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_2").update({
      orderStatus: "CANCELLED",
      statusNote: "Changed mind",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Seller cannot reopen CANCELLED order
  await assertFails(
    sellerDb.collection("orders").doc("ord_2").update({
      orderStatus: "CONFIRMED",
      statusNote: "Reopen",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

// 8. Withdrawals & Support Tickets & Platform Settings
test("Withdrawals, support tickets, and platform settings enforce strict roles", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: BOOTSTRAP_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastTs();

  // Withdrawal request
  await assertSucceeds(
    sellerDb.collection("withdrawals").doc("wdr_1").set({
      sellerId: SELLER_UID,
      sellerName: "Dhaka Tech Hub",
      amountBdt: 2500,
      payoutMethod: "bKash",
      accountNumber: "01711000000",
      status: "PENDING",
      adminNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Seller cannot self-approve payout
  await assertFails(
    sellerDb.collection("withdrawals").doc("wdr_1").update({
      status: "PAID",
      adminNote: "Self approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(sellerDb.collection("withdrawals").where("sellerId", "==", SELLER_UID).get());
  await assertFails(aliceDb.collection("withdrawals").where("sellerId", "==", SELLER_UID).get());
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("wdr_1").update({
      status: "PAID",
      adminNote: "Sent via bKash Merchant",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Support ticket
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_1").set({
      userId: ALICE_UID,
      userName: "Alice Rahman",
      orderId: "QNO-123456-1",
      category: "Delivery",
      subject: "Track my parcel",
      message: "Please share updated Pathao rider contact.",
      status: "OPEN",
      adminReply: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("support_tickets").where("userId", "==", ALICE_UID).get());
  await assertFails(sellerDb.collection("support_tickets").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(
    adminDb.collection("support_tickets").doc("tkt_1").update({
      status: "RESOLVED",
      adminReply: "Rider will reach within 2 hours.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Platform settings readable by signed-in user, writable only by Admin
  const settingsPayload = {
    commissionPercent: 5,
    dhakaDeliveryFeeBdt: 60,
    outsideDhakaFeeBdt: 120,
    freeDeliveryThresholdBdt: 1500,
    flashSaleTitleEn: "QUONO Flash Deals",
    flashSaleTitleBn: "QUONO ফ্ল্যাশ সেল",
    flashSaleActiveFlag: true,
    privacyPolicyText: "Privacy text",
    termsText: "Terms text",
    returnPolicyText: "Return text",
    refundPolicyText: "Refund text",
    sellerPolicyText: "Seller text",
    shippingPolicyText: "Shipping text",
    updatedAt: ts,
  };
  await assertFails(aliceDb.collection("platform_settings").doc("config").set(settingsPayload));
  await assertSucceeds(adminDb.collection("platform_settings").doc("config").set(settingsPayload));
  await assertSucceeds(aliceDb.collection("platform_settings").doc("config").get());
});

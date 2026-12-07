package com.arfa_zuha.phonecleaner.ms321.billing

import android.app.Activity
import android.util.Log
import com.arfa_zuha.phonecleaner.ms321.ads.manager.SharedPreferenceUtils
import com.arfa_zuha.phonecleaner.ms321.analytics.AnalyticsHelper
import com.funsol.iap.billing.FunSolBillingHelper
import com.funsol.iap.billing.helper.BillingData
import com.funsol.iap.billing.listeners.BillingListener
import com.funsol.iap.billing.model.ErrorType
import com.funsol.iap.billing.model.FunsolPurchase
import com.funsol.iap.billing.model.ProductPriceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

/**
 * Information about the 3-day free trial subscription plan.
 */
data class SubscriptionTrialInfo(
    val basePlanId: String = FunsolBillingManager.BASE_PLAN_ID_WEEKLY,
    val offerId: String? = null,
    val weeklyPriceFormatted: String = "",
    // True only when Play returned an offer with a free (0-micros) pricing phase.
    val hasFreeTrial: Boolean = false
)

class FunsolBillingManager(
    private val prefs: SharedPreferenceUtils
) : BillingListener {

    companion object {
        private const val TAG = "FunsolBillingManager"

        // ── Google Play Console Registration Identifiers ──────────────────────
        // Product ID: weekly_5 (standard weekly subscription in Phone Cleaner)
        // Base Plan ID: weekly5 (Weekly auto-renewing subscription)
        // Offer ID: 3daysfreetrial (3-day free trial offer for new subscribers)
        const val PRODUCT_ID_WEEKLY = "weekly_5"
        const val BASE_PLAN_ID_WEEKLY = "weekly5"
        const val OFFER_ID_WEEKLY = "3daysfreetrial"

        @Volatile
        private var instance: FunsolBillingManager? = null

        fun getInstance(prefs: SharedPreferenceUtils): FunsolBillingManager {
            return instance ?: synchronized(this) {
                instance ?: FunsolBillingManager(prefs).also { instance = it }
            }
        }
    }

    private var billingHelper: FunSolBillingHelper? = null
    private var currentHostActivity: WeakReference<Activity>? = null
    // True between the user starting a purchase and its result (for funnel analytics).
    @Volatile private var purchaseFlowInFlight = false
    // The Activity the current billingHelper was constructed with.
    private var helperHost: WeakReference<Activity>? = null
    // Set when Play answers OFFER_NOT_EXIST (trial not configured / already used by this
    // account). From then on, for this process, the trial offer is never requested again.
    @Volatile private var trialOfferRejected = false

    private val _isPremium = MutableStateFlow(prefs.isAppPurchased)
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()

    private val _isBillingReady = MutableStateFlow(false)
    val isBillingReady: StateFlow<Boolean> = _isBillingReady.asStateFlow()

    private val _trialInfo = MutableStateFlow(
        SubscriptionTrialInfo(basePlanId = BASE_PLAN_ID_WEEKLY)
    )
    val trialInfo: StateFlow<SubscriptionTrialInfo> = _trialInfo.asStateFlow()

    private val _productPrices = MutableStateFlow<List<ProductPriceInfo>>(emptyList())
    val productPrices: StateFlow<List<ProductPriceInfo>> = _productPrices.asStateFlow()

    private val _lastError = MutableStateFlow<ErrorType?>(null)
    val lastError: StateFlow<ErrorType?> = _lastError.asStateFlow()

    /**
     * Bind FunSol Billing to its host Activity (MainActivity). FunSolBillingHelper requires an
     * Activity, so exactly one helper exists at a time and it belongs to one live Activity:
     *  - same host calls again (e.g. the paywall inside MainActivity): reuse, never re-create;
     *  - a new host (Activity recreated): release the old helper first, then bind to the new one.
     * Pair with [releaseIfHost] in the host's onDestroy.
     */
    fun initialize(activity: Activity) {
        currentHostActivity = WeakReference(activity)

        val existing = billingHelper
        if (existing != null && helperHost?.get() === activity) {
            Log.d(TAG, "FunSol Billing already bound to this Activity (ready=${_isBillingReady.value})")
            if (_isBillingReady.value) {
                refreshPrices()
                checkPremiumStatus()
                updateTrialInfo()
            }
            // Not ready yet: connection is in progress, onClientReady() will refresh.
            return
        }

        if (existing != null) {
            Log.d(TAG, "FunSol Billing re-binding to a new host Activity; releasing old helper")
            releaseHelper()
        }
        helperHost = WeakReference(activity)

        val allSubIds = arrayListOf(
            PRODUCT_ID_WEEKLY,
            "phonecleaner_premium_weekly",
            "mediaplayer_premium_weekly"
        ).toMutableList()

        val helper = FunSolBillingHelper(activity)
            .setSubProductIds(allSubIds)
            .setBillingListener(this)
            .enableLogging(true)

        billingHelper = helper

        try {
            helper.initialize(false)
            Log.d(TAG, "FunSol Billing Helper initialized with subscriptions: $allSubIds")
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing FunSol Billing Helper", e)
        }
    }

    override fun onClientReady() {
        Log.d(TAG, "FunSol Billing onClientReady")
        _isBillingReady.value = true
        refreshPrices()
        checkPremiumStatus()
        updateTrialInfo()
    }

    override fun onClientInitError() {
        Log.e(TAG, "FunSol Billing onClientInitError")
        _isBillingReady.value = false
    }

    override fun onClientAlreadyConnected() {
        Log.d(TAG, "FunSol Billing onClientAlreadyConnected")
        _isBillingReady.value = true
        refreshPrices()
        checkPremiumStatus()
        updateTrialInfo()
    }

    override fun onProductsPurchased(purchases: List<FunsolPurchase?>) {
        Log.d(TAG, "FunSol Billing onProductsPurchased, count: ${purchases.size}")
        if (purchaseFlowInFlight && purchases.isNotEmpty()) {
            purchaseFlowInFlight = false
            val info = _trialInfo.value
            AnalyticsHelper.logSubscriptionSuccess(planId = info.basePlanId, hasTrial = info.hasFreeTrial)
        }
        checkPremiumStatus()
    }

    override fun onPurchaseAcknowledged(purchase: FunsolPurchase) {
        Log.d(TAG, "FunSol Billing onPurchaseAcknowledged: ${purchase.products}")
        checkPremiumStatus()
    }

    override fun onPurchaseConsumed(purchase: FunsolPurchase) {
        Log.d(TAG, "FunSol Billing onPurchaseConsumed: ${purchase.products}")
    }

    override fun onBillingError(error: ErrorType) {
        Log.w(TAG, "FunSol Billing onBillingError: $error")
        _lastError.value = error

        // Only errors from a purchase the user started count toward the purchase funnel.
        if (purchaseFlowInFlight) {
            purchaseFlowInFlight = false
            if (error == ErrorType.USER_CANCELED) {
                AnalyticsHelper.logSubscriptionCancel()
            } else {
                AnalyticsHelper.logSubscriptionFail(error.name)
            }
        }

        // The trial offer isn't available (not configured, or this user already used it).
        // Never start a paid plan on the user's behalf: drop the trial claim so the paywall
        // shows the real recurring price and a plain "Subscribe" button the user must tap.
        if (error == ErrorType.OFFER_NOT_EXIST) {
            Log.w(TAG, "OFFER_NOT_EXIST: trial unavailable, showing base plan for explicit user choice")
            trialOfferRejected = true
            _trialInfo.value = _trialInfo.value.copy(offerId = null, hasFreeTrial = false)
        }
    }

    fun checkPremiumStatus() {
        val helper = billingHelper ?: return
        // Before the client is ready, purchases aren't loaded and "not premium" would be a
        // false negative that wipes the persisted flag; onClientReady() checks again.
        if (!_isBillingReady.value) return
        try {
            val premium = helper.isPremiumUser || helper.isSubsPremiumUser()
            _isPremium.value = premium
            prefs.isAppPurchased = premium
            AnalyticsHelper.setPremium(premium)
            Log.d(TAG, "FunSol Billing premium status: $premium")
        } catch (e: Exception) {
            Log.e(TAG, "Error checking premium status", e)
        }
    }

    fun refreshPrices() {
        val helper = billingHelper ?: return
        try {
            val prices = helper.getAllProductPrices()
            if (prices.isNotEmpty()) {
                _productPrices.value = prices
                Log.d(TAG, "Loaded ${prices.size} product prices from FunSol Billing")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting product prices", e)
        }
    }

    fun updateTrialInfo() {
        _trialInfo.value = effectiveTrialInfo()
    }

    /** Play's offer details, minus the trial if Play already rejected the trial offer. */
    private fun effectiveTrialInfo(): SubscriptionTrialInfo {
        val info = getWeeklySubscriptionInfo()
        return if (trialOfferRejected) info.copy(offerId = null, hasFreeTrial = false) else info
    }

    /** Clears the last billing error once the UI has shown it (or when a paywall opens). */
    fun clearLastError() {
        _lastError.value = null
    }

    /**
     * Retrieves the 3-day trial subscription details matching the media player reference implementation.
     */
    fun getWeeklySubscriptionInfo(): SubscriptionTrialInfo {
        val helper = billingHelper ?: return SubscriptionTrialInfo(basePlanId = BASE_PLAN_ID_WEEKLY)
        val allProducts = BillingData.allProductsDetailsList

        Log.i(TAG, "getWeeklySubscriptionInfo: Scanning ${allProducts.size} product details")
        for (pd in allProducts) {
            Log.i(TAG, "Product: id=${pd.productId}, type=${pd.productType}")
            for (offer in pd.subscriptionOfferDetails.orEmpty()) {
                val phases = offer.pricingPhases.pricingPhaseList.joinToString {
                    "${it.formattedPrice} (${it.billingPeriod}, ${it.priceAmountMicros} micros)"
                }
                Log.i(TAG, "  offer: basePlanId=${offer.basePlanId}, offerId=${offer.offerId}, phases=[$phases]")
            }
        }

        // 1. Look for matching product details in cached list
        val weeklyProduct = allProducts.firstOrNull { it.productId == PRODUCT_ID_WEEKLY }
            ?: allProducts.firstOrNull { it.productId in listOf("phonecleaner_premium_weekly", "mediaplayer_premium_weekly") }
            ?: allProducts.firstOrNull()

        if (weeklyProduct != null) {
            // Find offer matching OFFER_ID_WEEKLY ("3daysfreetrial")
            val exactOffer = weeklyProduct.subscriptionOfferDetails?.firstOrNull { it.offerId == OFFER_ID_WEEKLY }
            if (exactOffer != null) {
                val recurringPrice = exactOffer.pricingPhases.pricingPhaseList.firstOrNull { it.priceAmountMicros > 0L }?.formattedPrice
                    ?: getBasePlanRecurringPrice(helper, exactOffer.basePlanId)
                Log.i(TAG, "Matched exact $OFFER_ID_WEEKLY: basePlanId=${exactOffer.basePlanId}, recurringPrice=$recurringPrice")
                return SubscriptionTrialInfo(
                    basePlanId = exactOffer.basePlanId,
                    offerId = OFFER_ID_WEEKLY,
                    weeklyPriceFormatted = recurringPrice,
                    hasFreeTrial = exactOffer.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L }
                )
            }

            // Find any offer under BASE_PLAN_ID_WEEKLY with 0 micros (free trial phase)
            val basePlanOffers = weeklyProduct.subscriptionOfferDetails?.filter {
                it.basePlanId == BASE_PLAN_ID_WEEKLY || it.basePlanId == "mediaweekly"
            }.orEmpty()
            val trialOffer = basePlanOffers.firstOrNull { offer ->
                offer.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L }
            }
            if (trialOffer != null) {
                val recurringPrice = trialOffer.pricingPhases.pricingPhaseList.firstOrNull { it.priceAmountMicros > 0L }?.formattedPrice
                    ?: getBasePlanRecurringPrice(helper, trialOffer.basePlanId)
                Log.i(TAG, "Matched trial offer under ${trialOffer.basePlanId}: offerId=${trialOffer.offerId}, recurringPrice=$recurringPrice")
                return SubscriptionTrialInfo(
                    basePlanId = trialOffer.basePlanId,
                    offerId = trialOffer.offerId ?: OFFER_ID_WEEKLY,
                    weeklyPriceFormatted = recurringPrice,
                    hasFreeTrial = true
                )
            }

            val matchedBasePlanId = weeklyProduct.subscriptionOfferDetails?.firstOrNull()?.basePlanId ?: BASE_PLAN_ID_WEEKLY
            val basePrice = getBasePlanRecurringPrice(helper, matchedBasePlanId)
            if (basePrice.isNotEmpty()) {
                Log.i(TAG, "Found base plan price for $matchedBasePlanId: $basePrice")
                return SubscriptionTrialInfo(
                    basePlanId = matchedBasePlanId,
                    offerId = null,
                    weeklyPriceFormatted = basePrice,
                    hasFreeTrial = false
                )
            }
        }

        // 2. Check if helper reports offer is available
        if (helper.isSubscriptionOfferAvailable(BASE_PLAN_ID_WEEKLY, OFFER_ID_WEEKLY)) {
            val price = getBasePlanRecurringPrice(helper, BASE_PLAN_ID_WEEKLY)
            Log.i(TAG, "isSubscriptionOfferAvailable is true for basePlanId=$BASE_PLAN_ID_WEEKLY, $OFFER_ID_WEEKLY")
            return SubscriptionTrialInfo(
                basePlanId = BASE_PLAN_ID_WEEKLY,
                offerId = OFFER_ID_WEEKLY,
                weeklyPriceFormatted = price,
                hasFreeTrial = true
            )
        }

        // 3. Base plan recurring price check from helper
        val basePlanPrice = getBasePlanRecurringPrice(helper, BASE_PLAN_ID_WEEKLY)
        if (basePlanPrice.isNotEmpty()) {
            Log.i(TAG, "Found base plan price for $BASE_PLAN_ID_WEEKLY: $basePlanPrice")
            return SubscriptionTrialInfo(
                basePlanId = BASE_PLAN_ID_WEEKLY,
                offerId = null,
                weeklyPriceFormatted = basePlanPrice,
                hasFreeTrial = false
            )
        }

        // 4. Any subscription in allPrices matching our IDs
        val allPrices = helper.getAllProductPrices()
        val foundPrice = allPrices.firstOrNull {
            it.productId == PRODUCT_ID_WEEKLY ||
            it.basePlanId == BASE_PLAN_ID_WEEKLY ||
            it.offerId == OFFER_ID_WEEKLY
        }

        if (foundPrice != null) {
            val basePlanId = if (foundPrice.basePlanId.isNotEmpty()) foundPrice.basePlanId else BASE_PLAN_ID_WEEKLY
            // Price-list entries don't say whether a free phase exists, so no trial is claimed.
            return SubscriptionTrialInfo(
                basePlanId = basePlanId,
                offerId = null,
                weeklyPriceFormatted = foundPrice.price,
                hasFreeTrial = false
            )
        }

        // 5. Fallback if offline or not loaded yet: no price known, no trial claimed
        return SubscriptionTrialInfo(basePlanId = BASE_PLAN_ID_WEEKLY)
    }

    private fun getBasePlanRecurringPrice(helper: FunSolBillingHelper, basePlanId: String): String {
        val priceInfo = helper.getSubscriptionProductPriceById(basePlanId)
        if (priceInfo != null && !priceInfo.price.isNullOrEmpty() && priceInfo.priceMicro > 0L) {
            return priceInfo.price
        }

        for (pd in BillingData.allProductsDetailsList) {
            for (offer in pd.subscriptionOfferDetails.orEmpty()) {
                if (offer.basePlanId == basePlanId) {
                    val recurringPhase = offer.pricingPhases.pricingPhaseList.firstOrNull { it.priceAmountMicros > 0L }
                    if (recurringPhase != null && recurringPhase.formattedPrice.isNotEmpty()) {
                        return recurringPhase.formattedPrice
                    }
                }
            }
        }
        return ""
    }

    /**
     * Subscribes using the 3-day free trial offer as in the reference app.
     */
    fun subscribeWithTrial(activity: Activity) {
        currentHostActivity = WeakReference(activity)
        val helper = billingHelper ?: run {
            Log.e(TAG, "Cannot subscribe: Billing helper is null")
            return
        }

        // Same view the paywall shows: once Play rejected the trial, buy the base plan only.
        val info = effectiveTrialInfo()
        _trialInfo.value = info
        Log.i(TAG, "Subscribing with trial: basePlanId=${info.basePlanId}, offerId=${info.offerId}, hasFreeTrial=${info.hasFreeTrial}")

        purchaseFlowInFlight = true
        try {
            if (info.hasFreeTrial && !info.offerId.isNullOrEmpty()) {
                // Launches Google Play subscription flow with 3-day free trial offer
                helper.subscribe(activity, info.basePlanId, info.offerId)
            } else {
                // Launches Google Play subscription flow for base plan
                helper.subscribe(activity, info.basePlanId)
            }
        } catch (e: Exception) {
            // No purchase sheet opened, so no result will arrive for this attempt.
            purchaseFlowInFlight = false
            Log.e(TAG, "Error launching subscription flow for trial", e)
        }
    }

    /** Call when the paywall leaves: any purchase result after this isn't from its flow. */
    fun endPurchaseFlow() {
        purchaseFlowInFlight = false
    }

    /**
     * Opens Google Play Store subscription management / unsubscribe page.
     */
    fun unsubscribe(activity: Activity) {
        val helper = billingHelper ?: return
        try {
            helper.unsubscribe(activity, PRODUCT_ID_WEEKLY)
        } catch (e: Exception) {
            Log.e(TAG, "Error opening unsubscribe flow", e)
        }
    }

    fun restorePurchases() {
        val helper = billingHelper ?: return
        try {
            helper.checkAndRetryForPurchaseAcknowledgement()
            checkPremiumStatus()
            refreshPrices()
            updateTrialInfo()
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring purchases", e)
        }
    }

    fun setPremiumManually(isPurchased: Boolean) {
        prefs.isAppPurchased = isPurchased
        _isPremium.value = isPurchased
    }

    /** Call from the host's onDestroy: releases only if [activity] owns the helper. */
    fun releaseIfHost(activity: Activity) {
        if (helperHost?.get() === activity) release()
    }

    fun release() {
        releaseHelper()
        currentHostActivity = null
        Log.d(TAG, "FunSol Billing released")
    }

    private fun releaseHelper() {
        try {
            billingHelper?.release()
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing FunSol Billing Helper", e)
        }
        billingHelper = null
        helperHost = null
        _isBillingReady.value = false
    }
}

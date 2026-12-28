package com.example.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * AdMob integration contract ready for Google Mobile Ads SDK (`play-services-ads`).
 * While running 100% offline with zero ad SDK bloat, test unit IDs are cleanly configured
 * and rewarded unlocks complete immediately without dead-end UI prompts.
 */
object AdMobConfig {
    // Official Google AdMob test IDs — replace with production IDs before Play release
    const val BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    const val IS_LIVE_SDK_ENABLED = false
}

interface AdMobService {
    val bannerUnitId: String
    val isRewardedReady: StateFlow<Boolean>
    val isBannerEnabled: Boolean

    fun initialize()
    fun showRewardedAd(onRewardEarned: () -> Unit, onDismissed: () -> Unit = {})
}

class OfflineAdMobService : AdMobService {
    override val bannerUnitId: String = AdMobConfig.BANNER_AD_UNIT_ID
    override val isBannerEnabled: Boolean = AdMobConfig.IS_LIVE_SDK_ENABLED

    private val _isRewardedReady = MutableStateFlow(true)
    override val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    override fun initialize() {
        // Wire MobileAds.initialize(context) here when enabling live AdMob SDK.
    }

    override fun showRewardedAd(onRewardEarned: () -> Unit, onDismissed: () -> Unit) {
        // In offline mode, immediately grant the bonus deep reflection smoothly.
        // Swap with RewardedAd.show(activity) { onRewardEarned() } when AdMob SDK is enabled.
        onRewardEarned()
        onDismissed()
    }
}

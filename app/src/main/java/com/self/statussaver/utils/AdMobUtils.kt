package com.self.statussaver.utils

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.*
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback

// ─────────────────────────────────────────────────────────────────────────────
//  Ad Unit IDs
// ─────────────────────────────────────────────────────────────────────────────
object AdMobConstants {
    const val BANNER_AD_ID         = "ca-app-pub-8615789090438802/9864534886"
    const val INTERSTITIAL_AD_ID   = "ca-app-pub-8615789090438802/6627997459"
    const val APP_OPEN_AD_ID       = "ca-app-pub-8615789090438802/4225195396"
    const val REWARDED_INTER_AD_ID = "ca-app-pub-8615789090438802/1599032052"
}

// ─────────────────────────────────────────────────────────────────────────────
//  Banner Ad — placed at bottom of content lists
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AdBanner(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = AdMobConstants.BANNER_AD_ID
                loadAd(AdRequest.Builder().build())
            }
        }
    )
}

// ─────────────────────────────────────────────────────────────────────────────
//  Interstitial Ad — shown after every save (max once per 3 min)
// ─────────────────────────────────────────────────────────────────────────────
class InterstitialAdManager(private val context: Context) {
    private var interstitialAd: InterstitialAd? = null
    private var lastShownTime: Long = 0L
    private val minIntervalMs = 3 * 60 * 1000L // 3 minutes between interstitials

    fun loadAd() {
        InterstitialAd.load(
            context,
            AdMobConstants.INTERSTITIAL_AD_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdFailedToLoad(error: LoadAdError) { interstitialAd = null }
                override fun onAdLoaded(ad: InterstitialAd) { interstitialAd = ad }
            }
        )
    }

    fun showAd(activity: Activity, onDone: () -> Unit) {
        val now = System.currentTimeMillis()
        // Respect rate limit
        if (now - lastShownTime < minIntervalMs || interstitialAd == null) {
            onDone()
            loadAd()
            return
        }
        interstitialAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                loadAd()
                onDone()
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitialAd = null
                onDone()
            }
        }
        lastShownTime = now
        interstitialAd?.show(activity)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Rewarded Interstitial Ad — "Save All Videos" reward
// ─────────────────────────────────────────────────────────────────────────────
class RewardedInterstitialAdManager(private val context: Context) {
    private var rewardedAd: RewardedInterstitialAd? = null
    var isLoaded = false
        private set

    fun loadAd() {
        RewardedInterstitialAd.load(
            context,
            AdMobConstants.REWARDED_INTER_AD_ID,
            AdRequest.Builder().build(),
            object : RewardedInterstitialAdLoadCallback() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    isLoaded = false
                }
                override fun onAdLoaded(ad: RewardedInterstitialAd) {
                    rewardedAd = ad
                    isLoaded = true
                }
            }
        )
    }

    /** Shows the rewarded interstitial. [onRewarded] fires when user earns the reward. */
    fun showAd(activity: Activity, onRewarded: () -> Unit, onDismissed: () -> Unit) {
        if (rewardedAd == null) {
            onRewarded() // No ad loaded — grant reward anyway so UX is not blocked
            loadAd()
            return
        }
        rewardedAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                isLoaded = false
                loadAd()
                onDismissed()
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                isLoaded = false
                onRewarded()
            }
        }
        rewardedAd?.show(activity) { rewardItem: com.google.android.gms.ads.rewarded.RewardItem ->
            // RewardItem received — user watched the ad
            onRewarded()
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  App Open Ad — shown when user opens app from background/cold start
// ─────────────────────────────────────────────────────────────────────────────
class AppOpenAdManager(private val application: Application) {

    private var appOpenAd: AppOpenAd? = null
    private var isLoadingAd = false
    private var loadTime: Long = 0
    private val AD_EXPIRY_MS = 4 * 60 * 60 * 1000L // 4 hours

    private val isAdAvailable: Boolean
        get() = appOpenAd != null && wasLoadTimeLessThanNHoursAgo()

    private fun wasLoadTimeLessThanNHoursAgo(): Boolean =
        (System.currentTimeMillis() - loadTime) < AD_EXPIRY_MS

    fun loadAd() {
        if (isLoadingAd || isAdAvailable) return
        isLoadingAd = true
        AppOpenAd.load(
            application,
            AdMobConstants.APP_OPEN_AD_ID,
            AdRequest.Builder().build(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenAd = ad
                    isLoadingAd = false
                    loadTime = System.currentTimeMillis()
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoadingAd = false
                }
            }
        )
    }

    fun showAdIfAvailable(activity: Activity, onComplete: () -> Unit = {}) {
        if (!isAdAvailable) {
            onComplete()
            loadAd()
            return
        }
        appOpenAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                appOpenAd = null
                onComplete()
                loadAd() // Pre-load next
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                appOpenAd = null
                onComplete()
            }
            override fun onAdShowedFullScreenContent() { /* ad is showing */ }
        }
        appOpenAd?.show(activity)
    }
}

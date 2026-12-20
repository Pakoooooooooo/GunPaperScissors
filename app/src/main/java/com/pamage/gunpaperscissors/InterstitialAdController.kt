package com.pamage.gunpaperscissors

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

object AdUnitIds {
    const val APPLICATION = "ca-app-pub-3940256099942544~3347511713"
    const val BANNER = "ca-app-pub-3940256099942544/6300978111"
    const val INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
    const val REWARDED = "ca-app-pub-3940256099942544/5224354917"
    const val NATIVE = "ca-app-pub-3940256099942544/2247696110"
}

class InterstitialAdController(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("ad_preferences", Context.MODE_PRIVATE)
    private var interstitial: InterstitialAd? = null
    private var isLoading = false

    init {
        if (!BuildConfig.ADMOB_DISABLED) {
            MobileAds.initialize(appContext) {
                loadAd()
            }
        }
    }

    fun recordGameStarted(gameKey: String) {
        if (BuildConfig.ADMOB_DISABLED) return
        val now = System.currentTimeMillis()
        val recentStarts = preferences.getStringSet(KEY_RECENT_GAME_STARTS, emptySet())
            .orEmpty()
            .filterTo(mutableSetOf()) { entry ->
                val timestamp = entry.substringAfterLast('|').toLongOrNull() ?: return@filterTo false
                now - timestamp < COOLDOWN_MILLIS
            }
        if (recentStarts.none { it.substringBeforeLast('|') == gameKey }) {
            recentStarts += "$gameKey|$now"
        }
        preferences.edit().putStringSet(KEY_RECENT_GAME_STARTS, recentStarts).apply()
    }

    fun showIfEligible(activity: Activity, gamesStarted: Int, onComplete: () -> Unit) {
        if (BuildConfig.ADMOB_DISABLED) {
            onComplete()
            return
        }
        val lastImpression = preferences.getLong(KEY_LAST_IMPRESSION, 0L)
        val isFrequencyEligible = gamesStarted >= FIRST_AD_GAME &&
            (gamesStarted - FIRST_AD_GAME) % GAMES_BETWEEN_ADS == 0
        val now = System.currentTimeMillis()
        val recentGameCount = preferences.getStringSet(KEY_RECENT_GAME_STARTS, emptySet())
            .orEmpty()
            .count { entry ->
                val timestamp = entry.substringAfterLast('|').toLongOrNull()
                timestamp != null && now - timestamp < COOLDOWN_MILLIS
            }
        val cooldownElapsed = now - lastImpression >= COOLDOWN_MILLIS ||
            recentGameCount > MAX_GAMES_PER_COOLDOWN
        if (!isFrequencyEligible || !cooldownElapsed) {
            onComplete()
            return
        }

        val ad = interstitial
        if (ad == null) {
            loadAd()
            onComplete()
            return
        }
        interstitial = null

        var completed = false
        fun completeOnce() {
            if (completed) return
            completed = true
            onComplete()
            loadAd()
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = completeOnce()

            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                Log.w(TAG, "Interstitial ad failed to show: ${error.message}")
                completeOnce()
            }

            override fun onAdImpression() {
                preferences.edit()
                    .putLong(KEY_LAST_IMPRESSION, System.currentTimeMillis())
                    .apply()
            }
        }
        try {
            ad.show(activity)
        } catch (error: IllegalStateException) {
            Log.w(TAG, "Interstitial ad could not be shown", error)
            completeOnce()
        }
    }

    private fun loadAd() {
        if (isLoading || interstitial != null) return
        isLoading = true
        InterstitialAd.load(
            appContext,
            AdUnitIds.INTERSTITIAL,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    isLoading = false
                    interstitial = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoading = false
                    interstitial = null
                    Log.w(TAG, "Interstitial ad failed to load: ${error.message}")
                }
            }
        )
    }

    private companion object {
        const val TAG = "InterstitialAd"
        const val KEY_LAST_IMPRESSION = "last_interstitial_impression"
        const val KEY_RECENT_GAME_STARTS = "recent_game_starts"
        const val FIRST_AD_GAME = 4
        const val GAMES_BETWEEN_ADS = 4
        const val MAX_GAMES_PER_COOLDOWN = 5
        const val COOLDOWN_MILLIS = 3 * 60 * 1000L
    }
}

package com.chinesedictionary.app.ads

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.chinesedictionary.app.R
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * Manages modern Google Mobile Ads Interstitial loading with frequency capping
 * so users aren't interrupted on every single dictionary tap.
 */
class InterstitialAdController(
    private val context: Context,
    private val showEveryNOpens: Int = 5,
) {
    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    private var openCount = 0

    fun preload() {
        if (interstitialAd != null || isLoading) return
        isLoading = true
        val adUnitId = context.getString(R.string.admob_interstitial_id)
        InterstitialAd.load(
            context.applicationContext,
            adUnitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    isLoading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    isLoading = false
                }
            }
        )
    }

    /**
     * Shows an interstitial if frequency cap is reached and an ad is ready,
     * then invokes [onComplete]. Always invokes [onComplete] immediately if no ad is shown.
     */
    fun maybeShowAndProceed(activity: Activity?, onComplete: () -> Unit) {
        openCount++
        val ad = interstitialAd
        if (activity == null || ad == null || openCount % showEveryNOpens != 0) {
            if (ad == null) preload()
            onComplete()
            return
        }

        interstitialAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preload()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                preload()
                onComplete()
            }
        }
        ad.show(activity)
    }
}

/**
 * Jetpack Compose wrapper for Google Mobile Ads banner [AdView].
 */
@Composable
fun AdMobBanner(modifier: Modifier = Modifier) {
    if (LocalInspectionMode.current) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(50.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Ad Banner Preview",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val context = LocalContext.current
    val adView = remember(context) {
        AdView(context).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = context.getString(R.string.banner_ad_unit_id)
            loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(adView) {
        onDispose {
            adView.destroy()
        }
    }

    AndroidView(
        factory = { adView },
        modifier = modifier.fillMaxWidth(),
    )
}

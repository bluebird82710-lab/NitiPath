package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.InkNavyDeep
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "AdMobManager"
private const val INTERSTITIAL_COOLDOWN_MS = 180_000L

object AdMobManager {
    private val initialized = AtomicBoolean(false)

    fun initialize(context: Context) {
        if (!initialized.compareAndSet(false, true)) return
        try {
            MobileAds.initialize(context.applicationContext) { status ->
                Log.d(TAG, "AdMob initialized: ${status.adapterStatusMap.size} adapters")
            }
        } catch (e: Exception) {
            initialized.set(false)
            Log.e(TAG, "AdMob initialization failed", e)
        }
    }
}

class InterstitialAdController(private val context: Context) {
    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    private var lastShownAtMs = 0L
    private var lastErrorCode: Int? = null

    fun isNetworkOrDnsBlocked(): Boolean = lastErrorCode == AdRequest.ERROR_CODE_NETWORK_ERROR

    fun lastFailureReasonMessage(): String = when (lastErrorCode) {
        AdRequest.ERROR_CODE_NETWORK_ERROR ->
            "Ad couldn't load due to a network or Private DNS / ad-blocker restriction. Check your connection or turn off ad-blocking Private DNS, then tap again."
        AdRequest.ERROR_CODE_NO_FILL ->
            "No ad is currently available from Google AdMob. Please try again in a moment."
        else ->
            "Ad is still loading or blocked. If you use a Private DNS or ad blocker, turn it off temporarily and tap again."
    }

    fun preload() {
        if (isLoading || interstitialAd != null) return
        val unitId = try {
            context.getString(R.string.admob_interstitial_unit_id)
        } catch (_: Exception) {
            return
        }
        isLoading = true
        try {
            InterstitialAd.load(
                context.applicationContext,
                unitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isLoading = false
                        lastErrorCode = null
                        Log.d(TAG, "Interstitial ad loaded")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                        isLoading = false
                        lastErrorCode = error.code
                        Log.w(
                            TAG,
                            "Interstitial ad failed (code=${error.code}, domain=${error.domain}): ${error.message}"
                        )
                    }
                }
            )
        } catch (e: Exception) {
            isLoading = false
            Log.e(TAG, "Interstitial preload error", e)
        }
    }

    fun showIfReady(activity: Activity?) {
        val now = System.currentTimeMillis()
        if (activity == null || now - lastShownAtMs < INTERSTITIAL_COOLDOWN_MS) return
        val ad = interstitialAd
        if (ad == null) {
            preload()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                preload()
            }

            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                interstitialAd = null
                Log.w(TAG, "Interstitial failed to show: ${error.message}")
                preload()
            }

            override fun onAdShowedFullScreenContent() {
                lastShownAtMs = System.currentTimeMillis()
            }
        }
        try {
            ad.show(activity)
        } catch (e: Exception) {
            Log.e(TAG, "Error showing interstitial ad", e)
            interstitialAd = null
        }
    }

    /**
     * Explicit user-initiated ad unlock for another 10-minute AI session (bypasses passive cooldown).
     */
    fun showForAiUnlock(
        activity: Activity?,
        onUnlocked: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        if (activity == null) {
            onUnavailable()
            return
        }
        val ad = interstitialAd
        if (ad == null) {
            preload()
            onUnavailable()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                lastShownAtMs = System.currentTimeMillis()
                preload()
                onUnlocked()
            }

            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                interstitialAd = null
                Log.w(TAG, "AI unlock interstitial failed to show: ${error.message}")
                preload()
                onUnavailable()
            }

            override fun onAdShowedFullScreenContent() {
                lastShownAtMs = System.currentTimeMillis()
            }
        }
        try {
            ad.show(activity)
        } catch (e: Exception) {
            Log.e(TAG, "Error showing AI unlock interstitial", e)
            interstitialAd = null
            onUnavailable()
        }
    }
}

/**
 * Compact docked Google AdMob banner placed cleanly above the bottom NavigationBar.
 */
@Composable
fun AdMobBannerBar(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var adLoaded by remember { mutableStateOf(false) }
    var adFailed by remember { mutableStateOf(false) }

    val adUnitId = remember(context) {
        try {
            context.getString(R.string.admob_banner_unit_id)
        } catch (_: Exception) {
            ""
        }
    }

    if (adUnitId.isBlank() || adFailed) return

    val adView = remember(context, adUnitId) {
        AdMobManager.initialize(context)
        AdView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setAdSize(AdSize.BANNER)
            setAdUnitId(adUnitId)
            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    adLoaded = true
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(
                        TAG,
                        "Banner failed (code=${error.code}, domain=${error.domain}): ${error.message}"
                    )
                    adFailed = true
                }
            }
            loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(lifecycleOwner, adView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> adView.resume()
                Lifecycle.Event.ON_PAUSE -> adView.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            adView.destroy()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admob_bottom_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center
        ) {
            if (!adLoaded) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Surface(shape = RoundedCornerShape(4.dp), color = AntiqueGold) {
                        Text(
                            text = "AD",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkNavyDeep,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = "  Loading ad…",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            AndroidView(
                factory = { adView },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Inline large banner AdMob slot used inside feed lists. Collapses cleanly if no ad fills.
 */
@Composable
fun AdMobInlineBanner(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var adLoaded by remember { mutableStateOf(false) }
    var adFailed by remember { mutableStateOf(false) }

    val adUnitId = remember(context) {
        try {
            context.getString(R.string.admob_banner_unit_id)
        } catch (_: Exception) {
            ""
        }
    }

    if (adUnitId.isBlank() || adFailed) return

    val adView = remember(context, adUnitId) {
        AdMobManager.initialize(context)
        AdView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setAdSize(AdSize.LARGE_BANNER)
            setAdUnitId(adUnitId)
            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    adLoaded = true
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(
                        TAG,
                        "Inline banner failed (code=${error.code}, domain=${error.domain}): ${error.message}"
                    )
                    adFailed = true
                }
            }
            loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(lifecycleOwner, adView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> adView.resume()
                Lifecycle.Event.ON_PAUSE -> adView.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            adView.destroy()
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admob_inline_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "AD",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!adLoaded) {
                    Text(
                        text = "Loading ad…",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AndroidView(
                    factory = { adView },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

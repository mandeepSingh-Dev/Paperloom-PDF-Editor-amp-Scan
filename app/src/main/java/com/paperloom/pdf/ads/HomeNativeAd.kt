/**
 * Home native ad (:app). Loads one SDK-owned card while the Home destination permits ads.
 */
package com.paperloom.pdf.ads

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import com.paperloom.pdf.BuildConfig
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.coroutines.launch

/**
 * Home native placement. It occupies no space when an ad is unavailable.
 *
 * @param activity current host for the UMP form.
 * @param consent ownership and consent gate.
 * @param freeLoaded whether the current account's ownership has loaded and is Free.
 * @param isHomeActive checks that Home is still the current destination.
 * @param modifier applied to the native card when loaded.
 */
@Composable
internal fun HomeNativeAd(
    activity: Activity,
    consent: AdConsent,
    freeLoaded: Boolean,
    isHomeActive: () -> Boolean,
    modifier: Modifier = Modifier
) {
    val status by consent.status.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val currentHomeCheck by rememberUpdatedState(isHomeActive)
    LifecycleResumeEffect(activity, freeLoaded) {
        val request = if (freeLoaded) {
            scope.launch { consent.prepare(activity) { currentHomeCheck() } }
        } else {
            null
        }
        onPauseOrDispose { request?.cancel() }
    }

    if (freeLoaded && status.ready && consent.canServeAds) {
        NativeAdPlacement(activity, consent, isHomeActive, modifier)
    }
}

@Composable
private fun NativeAdPlacement(
    activity: Activity,
    consent: AdConsent,
    isHomeActive: () -> Boolean,
    modifier: Modifier = Modifier
) {
    var loaded by remember { mutableStateOf<NativeAd?>(null) }
    val currentHomeCheck by rememberUpdatedState(isHomeActive)
    var resumed by remember { mutableStateOf(false) }
    LifecycleResumeEffect(activity) {
        resumed = true
        onPauseOrDispose { resumed = false }
    }
    DisposableEffect(activity, resumed) {
        var released = false
        var owned: NativeAd? = null
        if (resumed && consent.canServeAds && currentHomeCheck()) {
            AdLoader.Builder(activity, BuildConfig.HOME_NATIVE_AD_ID).forNativeAd { ad ->
                if (released || !consent.canServeAds || !currentHomeCheck()) {
                    ad.destroy()
                } else {
                    owned?.destroy()
                    owned = ad
                    loaded = ad
                }
            }.build().loadAd(AdRequest.Builder().build())
        }
        onDispose {
            released = true
            loaded = null
            owned?.destroy()
        }
    }
    loaded?.let { NativeAdCard(it, modifier) }
}

@Composable
private fun NativeAdCard(ad: NativeAd, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val density = LocalDensity.current
    val padding = with(density) { spacing.md.roundToPx() }
    val mediaHeight = with(density) { (sizes.illustration + spacing.md).roundToPx() }
    val touchTarget = with(density) { spacing.minTouchTarget.roundToPx() }
    val adChoiceInset = with(density) { spacing.xl.roundToPx() }
    val shape = RoundedCornerShape(PaperloomTheme.radii.tile)
    AndroidView(
        // Leave a gutter so Home's floating create button cannot cover ad assets as the card scrolls.
        modifier = modifier.fillMaxWidth().padding(end = sizes.fab + spacing.xs).clip(shape).background(colors.surface),
        factory = { context ->
            val view = LayoutInflater.from(context).inflate(R.layout.paperloom_home_native_ad, null) as NativeAdView
            bindAd(view, ad)
            view
        },
        onRelease = { it.destroy() },
        update = { view ->
            val assets = view.findViewById<LinearLayout>(R.id.native_ad_assets)
            assets.setPaddingRelative(padding, padding, padding, padding)
            view.findViewById<TextView>(R.id.native_ad_attribution).apply {
                setTextColor(colors.contentMuted.toArgb())
                setPaddingRelative(0, 0, adChoiceInset, padding)
            }
            view.findViewById<ImageView>(R.id.native_ad_icon).apply {
                layoutParams.width = touchTarget
                layoutParams.height = touchTarget
            }
            view.findViewById<TextView>(R.id.native_ad_headline).setTextColor(colors.content.toArgb())
            view.findViewById<TextView>(R.id.native_ad_body).setTextColor(colors.contentMuted.toArgb())
            view.findViewById<TextView>(R.id.native_ad_action).apply {
                setTextColor(colors.primaryStrong.toArgb())
                minHeight = touchTarget
            }
            view.findViewById<MediaView>(R.id.native_ad_media).minimumHeight = mediaHeight
        }
    )
}

private fun bindAd(view: NativeAdView, ad: NativeAd) {
    val headline = view.findViewById<TextView>(R.id.native_ad_headline)
    val body = view.findViewById<TextView>(R.id.native_ad_body)
    val action = view.findViewById<TextView>(R.id.native_ad_action)
    val media = view.findViewById<MediaView>(R.id.native_ad_media)
    val icon = view.findViewById<ImageView>(R.id.native_ad_icon)
    val drawable = ad.icon?.drawable
    icon.setImageDrawable(drawable)
    icon.visibility = if (drawable == null) View.GONE else View.VISIBLE
    headline.text = ad.headline
    body.text = ad.body
    action.text = ad.callToAction
    body.visibility = if (ad.body == null) View.GONE else View.VISIBLE
    action.visibility = if (ad.callToAction == null) View.GONE else View.VISIBLE
    val content = ad.mediaContent
    media.visibility = if (content == null) View.GONE else View.VISIBLE
    view.iconView = icon
    view.headlineView = headline
    view.bodyView = body
    view.callToActionView = action
    view.mediaView = media
    content?.let(media::setMediaContent)
    view.setNativeAd(ad)
}

/**
 * A fixed adaptive AdMob banner with a standalone dismissal control and no empty ad card.
 */
package com.paperloom.pdf.ads

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.R as UiR

/** Ad placements with independent process-session dismissal state. */
internal enum class BannerPlacement { Home, Result, Search }

/**
 * Renders an eligible banner spanning full width with a height around 100dp or less.
 * Callers remove the slot when consent, ownership or its route changes.
 *
 * @param activity the activity for the Google Mobile Ads view.
 * @param unitId ad unit for this placement.
 * @param onDismiss hides this placement for this app session.
 * @param modifier positions the slot away from app actions.
 */
@Composable
internal fun DismissibleBannerAd(
    activity: Activity,
    unitId: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val width = maxWidth.value.toInt()
        if (width > 0) {
            val size = remember(activity, width) { AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, width) }
            if (size != AdSize.INVALID) {
                key(activity, unitId, size) { BannerContent(activity, unitId, size, onDismiss) }
            }
        }
    }
}

@Composable
private fun BannerContent(activity: Activity, unitId: String, size: AdSize, onDismiss: () -> Unit) {
    val view = remember(activity, unitId, size) {
        AdView(activity).apply {
            adUnitId = unitId
            setAdSize(size)
        }
    }
    val owner = LocalLifecycleOwner.current
    var loaded by remember(view) { mutableStateOf(false) }
    DisposableEffect(view, owner) {
        var disposed = false
        val lifecycle = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> view.resume()
                Lifecycle.Event.ON_PAUSE -> view.pause()
                else -> Unit
            }
        }
        view.adListener = object : AdListener() {
            override fun onAdLoaded() {
                if (!disposed) loaded = true
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                if (!disposed) loaded = false
            }
        }
        owner.lifecycle.addObserver(lifecycle)
        view.loadAd(AdRequest.Builder().build())
        onDispose {
            disposed = true
            owner.lifecycle.removeObserver(lifecycle)
            view.destroy()
        }
    }

    val spacing = PaperloomTheme.spacing
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 100.dp)
            .padding(vertical = if (loaded) spacing.xs else 0.dp),
        color = PaperloomTheme.colors.surface,
        shape = RectangleShape
    ) {
        Column {
            if (loaded) {
                BannerHeader(onDismiss)
            }
            AndroidView(
                factory = { view },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (loaded) size.height.dp else 0.dp)
                    .clipToBounds()
            )
            if (loaded) {
                Spacer(Modifier.height(spacing.xs))
            }
        }
    }
}

@Composable
private fun BannerHeader(onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    Row(
        modifier = modifier.fillMaxWidth().padding(start = spacing.md, bottom = spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.ad_banner_label),
            style = PaperloomTheme.typography.labelMedium,
            color = PaperloomTheme.colors.contentMuted
        )
        AppIconButton(
            icon = painterResource(UiR.drawable.ic_close),
            contentDescription = stringResource(R.string.ad_banner_dismiss),
            onClick = onDismiss
        )
    }
}

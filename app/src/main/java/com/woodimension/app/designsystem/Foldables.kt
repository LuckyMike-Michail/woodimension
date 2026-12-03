package com.woodimension.app.designsystem

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

/**
 * How a foldable is being held, with where its fold is (in window pixels). Flat on every other
 * phone and tablet, and on a foldable opened flat.
 */
sealed interface FoldPosture {
    data object Flat : FoldPosture

    /** Half open with a horizontal fold, like a laptop: the top half stands up, the bottom lies flat. */
    data class Tabletop(val foldTop: Int, val foldBottom: Int) : FoldPosture

    /** Half open with a vertical fold, like a book. */
    data class Book(val foldLeft: Int, val foldRight: Int) : FoldPosture

    companion object {
        /**
         * Only a half-opened fold counts, or a hinge that hides part of the screen (two screens side by side).
         * A foldable opened flat is treated like a tablet.
         */
        fun from(feature: FoldingFeature?): FoldPosture {
            feature ?: return Flat
            val covers = feature.occlusionType == FoldingFeature.OcclusionType.FULL
            if (feature.state != FoldingFeature.State.HALF_OPENED && !covers) return Flat
            val b = feature.bounds
            return if (feature.orientation == FoldingFeature.Orientation.HORIZONTAL) Tabletop(b.top, b.bottom) else Book(b.left, b.right)
        }
    }
}

/** The current fold posture, following the phone as it's folded and unfolded. */
@Composable
fun rememberFoldPosture(): FoldPosture {
    val activity = LocalContext.current as? Activity ?: return FoldPosture.Flat
    var posture by remember { mutableStateOf<FoldPosture>(FoldPosture.Flat) }
    LaunchedEffect(activity) {
        WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { info ->
            posture = FoldPosture.from(info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull())
        }
    }
    return posture
}

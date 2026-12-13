package com.woodimension.wear

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonColors
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.wear.compose.material3.curvedText

/**
 * A scrolling watch screen: items morph as they reach the round edges, the crown and bezel scroll it (with haptic
 * ticks unless they're off), and on the main screens the half ring floats at the bottom.
 */
@Composable
fun ListScreen(
    ring: RingDestination? = null,
    onRing: (RingDestination) -> Unit = {},
    /** The screen's main action, curved along the bottom edge (Material 3 Expressive). Not on ring screens: the ring is there. */
    edgeButton: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
    content: TransformingLazyColumnScope.(TransformationSpec) -> Unit,
) {
    val state = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val haptics = LocalWatchHaptics.current
    Box(Modifier.fillMaxSize()) {
        val list: @Composable (PaddingValues) -> Unit = { padding ->
            TransformingLazyColumn(
                state = state,
                contentPadding = padding,
                rotaryScrollableBehavior = RotaryScrollableDefaults.behavior(state, hapticFeedbackEnabled = haptics),
            ) { content(spec) }
        }
        if (edgeButton != null) {
            // The scaffold works out the bottom padding itself, so the last item ends just above the button.
            ScreenScaffold(scrollState = state, edgeButton = edgeButton, contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 30.dp)) { padding -> list(padding) }
        } else ScreenScaffold(
            scrollState = state,
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 30.dp, bottom = if (ring != null && !LocalSwipeTabs.current) 78.dp else 40.dp),
        ) { padding -> list(padding) }
        if (ring != null && !LocalSwipeTabs.current) {
            val visible = rememberRingVisible(state)
            val host = LocalRingHost.current
            // Inside the main tabs one shared ring is drawn over every tab, so its bubble can travel between them;
            // the list only says when it should step aside.
            if (host == null) RingNav(ring, visible, onRing) else LaunchedEffect(visible) { host.visible = visible }
        }
    }
}

/**
 * For list items that aren't cards or buttons (text, the festive banner, pictures, rows): the same shrink, slide and
 * fade at the top and bottom of the screen that cards get from SurfaceTransformation. Without it, the list squeezes
 * the item's space while it keeps drawing at full size, so it slides over its neighbours and then vanishes at once.
 */
fun Modifier.edgeTransform(scope: TransformingLazyColumnItemScope, spec: TransformationSpec): Modifier =
    transformedHeight(scope, spec).graphicsLayer {
        val progress = with(scope) { scrollProgress }
        with(spec) {
            applyContainerTransformation(progress) // slides and shrinks
            applyContentTransformation(progress) // fades, as the text in a card does
        }
    }

@Composable
fun TransformingLazyColumnItemScope.Header(spec: TransformationSpec, text: String) {
    ListHeader(modifier = Modifier.fillMaxWidth().transformedHeight(this, spec).semantics { heading() }, transformation = SurfaceTransformation(spec)) {
        Text(text, textAlign = TextAlign.Center)
    }
}

@Composable
fun TransformingLazyColumnItemScope.WatchButton(
    spec: TransformationSpec,
    label: String,
    detail: String? = null,
    icon: ImageVector? = null,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    iconContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        border = LocalWatchBorder.current,
        modifier = modifier.fillMaxWidth().transformedHeight(this, spec),
        transformation = SurfaceTransformation(spec),
        colors = colors,
        enabled = enabled,
        icon = when {
            iconContent != null -> ({ iconContent() })
            icon != null -> ({ Icon(icon, contentDescription = null) })
            else -> null
        },
        secondaryLabel = detail?.let { { Text(it, maxLines = 2) } },
        label = { Text(label, maxLines = 2) },
    )
}

@Composable
fun TransformingLazyColumnItemScope.Paragraph(spec: TransformationSpec, text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text, style = MaterialTheme.typography.bodySmall, color = color, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().edgeTransform(this, spec).padding(horizontal = 8.dp),
    )
}

/** A label and its value, centred. */
@Composable
fun TransformingLazyColumnItemScope.Fact(spec: TransformationSpec, label: String, value: String) {
    Column(Modifier.fillMaxWidth().edgeTransform(this, spec).padding(horizontal = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

/** A gentle, endless pulse (scale), or none with reduced motion. */
@Composable
fun pulseScale(on: Boolean = true): Float {
    if (!on || LocalWatchReduceMotion.current) return 1f
    val t = rememberInfiniteTransition(label = "pulse")
    val s by t.animateFloat(1f, 1.04f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulseScale")
    return s
}

/** A number that counts up from zero the first time it's shown (straight to the value with reduced motion). */
@Composable
fun countUp(target: Int): Int {
    val reduce = LocalWatchReduceMotion.current
    var shown by remember { mutableIntStateOf(if (reduce) target else 0) }
    LaunchedEffect(target) {
        if (reduce || target <= shown) { shown = target; return@LaunchedEffect }
        val start = shown
        val steps = (target - start).coerceAtMost(12)
        for (i in 1..steps) { delay(45); shown = start + (target - start) * i / steps }
    }
    return shown
}

/** An order's progress as one segment per stage; the segments fill one after another when it first appears. */
@Composable
fun StepBar(step: Int, steps: Int, stopped: Boolean, modifier: Modifier = Modifier) {
    val reduce = LocalWatchReduceMotion.current
    val filled = remember { Animatable(if (reduce) step.toFloat() else 0f) }
    LaunchedEffect(step) { if (reduce) filled.snapTo(step.toFloat()) else filled.animateTo(step.toFloat(), tween(110 * step.coerceAtLeast(1))) }
    val done = MaterialTheme.colorScheme.primary
    val todo = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
    Canvas(modifier.fillMaxWidth().height(7.dp).semantics { contentDescription = "Step $step of $steps" }) {
        val count = steps.coerceAtLeast(1)
        val gap = 3.dp.toPx()
        val w = (size.width - gap * (count - 1)) / count
        for (i in 0 until count) {
            val part = (filled.value - i).coerceIn(0f, 1f)
            val x = i * (w + gap)
            drawRoundRect(todo, Offset(x, 0f), Size(w, size.height), CornerRadius(size.height / 2))
            if (part > 0f) drawRoundRect(if (stopped) todo.copy(alpha = 0.55f) else done, Offset(x, 0f), Size(w * part, size.height), CornerRadius(size.height / 2))
        }
    }
}

/** A small round swatch in a wood's colour. */
@Composable
fun WoodSwatch(wood: String, size: Int = 24) {
    Box(
        Modifier.size(size.dp).background(woodColor(wood), CircleShape).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
    )
}

/** A news tag as a small coloured label. */
@Composable
fun TagChip(text: String) {
    Text(
        text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** Keeps the screen on and at full brightness while shown (for the pickup code at the counter). */
@Composable
fun KeepBrightAndAwake() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
        val before = window?.attributes?.screenBrightness
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window?.attributes = window?.attributes?.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window?.attributes = window?.attributes?.apply { screenBrightness = before ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** A big round icon that springs in when it first appears (used by the tour and the guide). */
@Composable
fun HeroIcon(icon: ImageVector, key: Any = Unit) {
    val reduce = LocalWatchReduceMotion.current
    val motion = LocalWatchMotion.current
    val scale = remember(key) { Animatable(if (reduce) 1f else 0.4f) }
    LaunchedEffect(key) { if (!reduce) scale.animateTo(1f, motion.spring(0.45f, 300f)) }
    Box(
        Modifier.size(54.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(28.dp)) }
}

/** A screen's main action as a Material 3 Expressive edge button (pass it to [ListScreen]'s edgeButton). */
@Composable
fun WatchEdgeButton(label: String, colors: ButtonColors = ButtonDefaults.buttonColors(), icon: ImageVector? = null, onClick: () -> Unit) {
    androidx.wear.compose.material3.EdgeButton(
        onClick = onClick, buttonSize = androidx.wear.compose.material3.EdgeButtonSize.Medium,
        colors = colors, border = LocalWatchBorder.current,
    ) {
        // An icon says what the short label is about (a phone for "Open on phone").
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
        }
        Text(label, maxLines = 1, textAlign = TextAlign.Center)
    }
}

/**
 * Two small buttons side by side as a Material 3 Expressive button group: the main one ([first]) filled, the other
 * outlined. The pressed one grows a little wider while the other gives way.
 */
@Composable
fun TwoButtons(first: String, onFirst: () -> Unit, second: String, onSecond: () -> Unit, modifier: Modifier = Modifier) {
    androidx.wear.compose.material3.ButtonGroup(modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        val a = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        val b = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        // The quieter choice first (left), the main one on the right, as in the phone's dialogs.
        androidx.wear.compose.material3.CompactButton(
            onClick = onSecond, modifier = Modifier.animateWidth(b), interactionSource = b, border = LocalWatchBorder.current,
            colors = ButtonDefaults.outlinedButtonColors(), label = { Text(second, maxLines = 1, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        )
        androidx.wear.compose.material3.CompactButton(
            onClick = onFirst, modifier = Modifier.animateWidth(a), interactionSource = a, border = LocalWatchBorder.current,
            label = { Text(first, maxLines = 1, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        )
    }
}

/**
 * The clock for a little moving scene (the Christmas banner's snow, the shelf lamp), in seconds from [start]. On
 * Quality it runs all the time; on Balanced for [balancedSeconds] after it appears, then rests where it is; with
 * Reduce motion or Performance it stays still. Read `.value` while drawing, so only the drawing repeats.
 */
@Composable
fun sceneTime(start: Float, enabled: Boolean = true, balancedSeconds: Float = 12f): androidx.compose.runtime.State<Float> {
    val reduce = LocalWatchReduceMotion.current
    val performance = LocalWatchPerformance.current
    val t = remember { androidx.compose.runtime.mutableFloatStateOf(start) }
    val limit = when {
        !enabled || reduce || performance == WatchPerformance.Performance -> 0f
        performance == WatchPerformance.HighQuality -> Float.POSITIVE_INFINITY
        else -> balancedSeconds
    }
    if (limit > 0f) {
        LaunchedEffect(limit) {
            val from = t.floatValue
            val begin = androidx.compose.runtime.withFrameNanos { it }
            var elapsed = 0f
            while (elapsed < limit) {
                elapsed = androidx.compose.runtime.withFrameNanos { (it - begin) / 1_000_000_000f }
                t.floatValue = from + elapsed
            }
        }
    }
    return t
}

/** The sync arrows, turning only while [spinning] (nothing runs while they're still). */
@Composable
fun SyncIcon(spinning: Boolean) {
    if (spinning && !LocalWatchReduceMotion.current) {
        val turn by rememberInfiniteTransition(label = "sync").animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = androidx.compose.animation.core.LinearEasing)), label = "syncTurn")
        Icon(androidx.compose.material.icons.Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.graphicsLayer { rotationZ = turn })
    } else Icon(androidx.compose.material.icons.Icons.Rounded.Sync, contentDescription = null)
}

/** "Open on phone" for one screen: [open] sends a link to the phone; [Dialogs] shows how it went. */
class OpenOnPhone(private val context: android.content.Context, private val scope: kotlinx.coroutines.CoroutineScope) {
    /** The Material 3 Expressive "Continue on phone" dialog, shown straight away while the phone opens it. */
    var opening by androidx.compose.runtime.mutableStateOf(false)
    var failed by androidx.compose.runtime.mutableStateOf(false)

    fun open(link: String) {
        opening = true
        scope.launch {
            if (!PhoneLink.openOnPhone(context, link)) { opening = false; failed = true }
        }
    }

    @Composable
    fun Dialogs() {
        val openingStyle = androidx.wear.compose.material3.OpenOnPhoneDialogDefaults.curvedTextStyle
        androidx.wear.compose.material3.OpenOnPhoneDialog(
            visible = opening, onDismissRequest = { opening = false },
            curvedText = { // The standard "Check your phone" is cut off at larger text sizes; this fits.
            curvedText("On phone", style = openingStyle) },
        )
        val failedStyle = androidx.wear.compose.material3.ConfirmationDialogDefaults.curvedTextStyle
        androidx.wear.compose.material3.FailureConfirmationDialog(
            visible = failed, onDismissRequest = { failed = false }, colors = failureDialogColors(),
            curvedText = { curvedText("No phone", style = failedStyle) },
        ) { androidx.wear.compose.material3.ConfirmationDialogDefaults.ConnectionFailureIcon() }
    }
}

/** True in Light mode (a light background). */
@Composable
fun isLightTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f

/**
 * A success dialog's colours. The standard white disc is made for black screens and disappears on Light mode's
 * white: there it's the theme's strong colour with a white tick.
 */
@Composable
fun successDialogColors(): androidx.wear.compose.material3.ConfirmationDialogColors =
    if (isLightTheme()) androidx.wear.compose.material3.ConfirmationDialogDefaults.successColors(
        iconColor = MaterialTheme.colorScheme.onPrimary, iconContainerColor = MaterialTheme.colorScheme.primary,
    ) else androidx.wear.compose.material3.ConfirmationDialogDefaults.successColors()

/** A failure dialog's colours: a soft red disc in Light mode. */
@Composable
fun failureDialogColors(): androidx.wear.compose.material3.ConfirmationDialogColors =
    if (isLightTheme()) androidx.wear.compose.material3.ConfirmationDialogDefaults.failureColors(
        iconColor = MaterialTheme.colorScheme.onErrorContainer, iconContainerColor = MaterialTheme.colorScheme.errorContainer,
    ) else androidx.wear.compose.material3.ConfirmationDialogDefaults.failureColors()

@Composable
fun rememberOpenOnPhone(): OpenOnPhone {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    return remember { OpenOnPhone(context, scope) }
}

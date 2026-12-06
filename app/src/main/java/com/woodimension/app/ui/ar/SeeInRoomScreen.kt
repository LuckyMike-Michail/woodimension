package com.woodimension.app.ui.ar

import com.google.ar.core.TrackingState
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.ar.core.Anchor
import com.google.ar.core.Config
import com.google.ar.core.Session
import com.google.ar.core.DepthPoint
import com.google.ar.core.Point
import com.google.ar.core.Pose
import com.google.ar.core.HitResult
import com.google.ar.core.Plane
import com.google.ar.core.TrackingFailureReason
import com.woodimension.app.designsystem.component.CircleBackButton
import io.github.sceneview.ar.ARSceneView
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Size

/**
 * "See it in your room": the design from Creative Studio, at its real size, on a table or shelf.
 *
 * The camera is used only while this screen is open. Its picture goes to Google Play Services for AR on this phone to
 * find surfaces; Woodimension records nothing, saves nothing and sends nothing.
 */
@Composable
fun SeeInRoomScreen(onBack: () -> Unit) {
    val piece = remember { ArPieces.pending }
    val context = LocalContext.current
    var cameraAllowed by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var asked by remember { mutableStateOf(false) }
    val askCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { cameraAllowed = it; asked = true }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { Box(Modifier.fillMaxSize()) {
        when {
            piece == null -> Message("Open a design in Creative Studio first.", Modifier.align(Alignment.Center))
            !cameraAllowed -> CameraExplainer(asked, onAllow = { askCamera.launch(Manifest.permission.CAMERA) }, Modifier.align(Alignment.Center))
            else -> RoomScene(piece)
        }
        Box(Modifier.statusBarsPadding().padding(12.dp)) { CircleBackButton(onBack) }
    } }
}

@Composable
private fun RoomScene(piece: ArPiece) {
    var viewSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    var aimed by remember { mutableStateOf<Spot?>(null) }
    var blocked by remember { mutableStateOf(false) }
    var anchor by remember { mutableStateOf<Anchor?>(null) }
    var turn by remember { mutableFloatStateOf(0f) }
    var trouble by remember { mutableStateOf<TrackingFailureReason?>(null) }
    // Where the piece is drawn: the anchor's position, held still against ARCore's tiny corrections.
    var shownAt by remember { mutableStateOf<Position?>(null) }
    val steadier = remember { PieceSteadier() }
    // Whether the anchor sits on a mapped surface (steady), or on a depth reading until one is found under it.
    var onSurface by remember { mutableStateOf(false) }
    var lastGroundCheck by remember { mutableStateOf(0L) }
    var light by remember { mutableStateOf<LightLevel?>(null) }
    var lastLightCheck by remember { mutableStateOf(0L) }
    var showTips by remember { mutableStateOf(false) }
    // Everything under the circle is closer than ARCore can be trusted: ask for the phone to be lifted.
    var tooClose by remember { mutableStateOf(false) }
    // Demo builds only: what AR measures, to find why a piece sits above or below the table.
    var measure by remember { mutableStateOf("") }
    var lastMeasure by remember { mutableStateOf(0L) }

    fun place(newAnchor: Anchor, grounded: Boolean) {
        anchor?.detach()
        anchor = newAnchor
        onSurface = grounded
    }

    // Let ARCore forget the spot when the screen closes.
    DisposableEffect(Unit) { onDispose { anchor?.detach() } }

    Box(Modifier.fillMaxSize().onSizeChanged { viewSize = it }) {
        ARSceneView(
            modifier = Modifier.fillMaxSize(),
            planeFindingMode = Config.PlaneFindingMode.HORIZONTAL,
            // Depth lets the circle land on what's really nearest (the desk), not only on surfaces ARCore has already
            // mapped as planes (often the floor first). Phones without depth fall back to planes and feature points.
            depthMode = Config.DepthMode.AUTOMATIC,
            // ARCore's own camera mode: depth doesn't work with the highest-resolution mode on some phones.
            sessionCameraConfig = null,
            // Our own circle shows the spot; SceneView's dots and rings over every found surface only clutter the view.
            planeRenderer = false,
            sessionConfiguration = { _, config -> config.lightEstimationMode = Config.LightEstimationMode.ENVIRONMENTAL_HDR },
            onTrackingFailureChanged = { trouble = it },
            onSessionUpdated = { session, frame ->
                val now = frame.timestamp
                // About once a second: how bright is the camera picture?
                if (now - lastLightCheck > 1_000_000_000L) {
                    lastLightCheck = now
                    light = runCatching {
                        frame.acquireCameraImage().use { image ->
                            val y = image.planes[0]
                            LightMeter.level(LightMeter.mean(y.buffer, image.width, image.height, y.rowStride, y.pixelStride))
                        }
                    }.getOrNull() ?: light
                }
                val placed = anchor
                if (com.woodimension.app.data.content.isDemoBuild && now - lastMeasure > 1_000_000_000L && viewSize.width > 0) {
                    lastMeasure = now
                    measure = arMeasurements(session, frame, placed, onSurface, viewSize.width / 2f, viewSize.height / 2f)
                    android.util.Log.i("WoodimensionAR", measure.lines().joinToString(" | "))
                }
                if (placed != null) {
                    if (placed.trackingState == TrackingState.TRACKING) {
                        val p = steadier.update(placed.pose.translation)
                        val next = Position(p[0], p[1], p[2])
                        if (next != shownAt) shownAt = next
                    }
                    // Placed on a depth reading: as soon as ARCore maps the surface under it, move the anchor onto
                    // that surface. Plane anchors hold still and sit exactly on the wood.
                    if (!onSurface && now - lastGroundCheck > 500_000_000L) {
                        lastGroundCheck = now
                        surfaceUnder(session, placed.pose, frame.camera.pose.ty())?.let { (plane, pose) -> place(plane.createAnchor(pose), grounded = true) }
                    }
                }
                if (anchor == null && viewSize.width > 0) {
                    val cx = viewSize.width / 2f
                    val cy = viewSize.height / 2f
                    val camY = frame.camera.pose.ty()
                    // Not too near the camera, and (for mapped surfaces) far enough below it to be the real table.
                    val allHits = frame.hitTest(cx, cy)
                    val hits = allHits.filter { h ->
                        h.distance >= SpotPicker.MIN_DISTANCE_M &&
                            ((h.trackable as? Plane)?.let { camY - h.hitPose.ty() >= SpotPicker.MIN_DROP_M } ?: true)
                    }
                    tooClose = hits.isEmpty() && allHits.isNotEmpty()
                    // The nearest real point a little around the circle, to measure the surface's slope.
                    fun around(x: Float, y: Float): FloatArray? = frame.hitTest(x, y)
                        .firstOrNull { it.distance >= SpotPicker.MIN_DISTANCE_M && it.toSurfaceHit().kind.let { k -> k == SurfaceKind.Depth || k == SurfaceKind.Tabletop } }
                        ?.hitPose?.translation
                    val d = viewSize.width * 0.06f
                    val corners = listOf(around(cx - d, cy), around(cx + d, cy), around(cx, cy - d), around(cx, cy + d))
                    val fitted = if (corners.all { it != null }) levelness(corners[0]!!, corners[1]!!, corners[2]!!, corners[3]!!) else null
                    when (val pick = SpotPicker.pick(hits.map { it.toSurfaceHit() }, fitted)) {
                        is SpotPicker.Pick.At -> { aimed = Spot(hits[pick.index], session, camY); blocked = false }
                        SpotPicker.Pick.Wall -> { aimed = null; blocked = true }
                        SpotPicker.Pick.Nothing -> { aimed = null; blocked = false }
                    }
                }
            },
        ) {
            val placed = anchor
            if (placed == null) {
                aimed?.let { spot ->
                    val disc = remember(materialLoader) { materialLoader.createColorInstance(Color(0xCCFFFFFF)) }
                    DisposableEffect(materialLoader, disc) { onDispose { materialLoader.destroyMaterialInstance(disc) } }
                    CylinderNode(radius = 0.03f, height = 0.001f, materialInstance = disc, position = spot.position)
                }
            } else {
                shownAt?.let { at ->
                    Node(position = at, rotation = Rotation(y = turn)) { WoodPiece(piece) }
                }
            }
        }

        if (measure.isNotEmpty()) {
            Text(
                measure, color = Color.White, style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(start = 64.dp, top = 12.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(8.dp),
            )
        }
        Column(
            Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                light?.let { LightChip(it) }
                Surface(onClick = { showTips = !showTips }, shape = CircleShape, color = Color.Black.copy(alpha = 0.6f), contentColor = Color.White) {
                    Icon(Icons.Rounded.Info, contentDescription = if (showTips) "Hide tips" else "Tips for AR", modifier = Modifier.padding(10.dp))
                }
            }
            androidx.compose.animation.AnimatedVisibility(showTips) { TipsCard(Modifier.widthIn(max = 320.dp)) }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val hint = when {
                trouble == TrackingFailureReason.INSUFFICIENT_LIGHT || light == LightLevel.TooDark ->
                    "It's too dark to see the surface. Turn on a light or open the curtains."
                trouble == TrackingFailureReason.EXCESSIVE_MOTION -> "Move the phone more slowly."
                anchor == null && tooClose -> "Lift the phone a little: hold it at least 20 cm from the table."
                trouble == TrackingFailureReason.INSUFFICIENT_FEATURES -> "Point at a surface with some texture, like wood or a cloth."
                anchor != null -> "${piece.design.name.ifBlank { "Your design" }} at real size: ${sizeWords(piece)}."
                blocked -> "That's a wall or the side of something. Aim at the top of a table."
                aimed == null -> "Move your phone slowly over a table, desk or shelf."
                else -> "Found a surface. Place your piece where the circle is."
            }
            if (light == LightLevel.Low && trouble == null) {
                Surface(shape = RoundedCornerShape(20.dp), color = Color(0xCC6B4A00), contentColor = Color.White) {
                    Text(
                        "The light is low, so the piece may wobble a little. More light keeps it steady.",
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Surface(shape = RoundedCornerShape(20.dp), color = Color.Black.copy(alpha = 0.6f), contentColor = Color.White) {
                Text(hint, Modifier.padding(horizontal = 16.dp, vertical = 10.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
            }
            if (anchor == null) {
                Button(
                    onClick = { aimed?.let { spot -> spot.anchor().let { (a, grounded) -> steadier.reset(); shownAt = null; place(a, grounded) } } },
                    enabled = aimed != null,
                ) { Text("Place here") }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(onClick = { turn = (turn + 45f) % 360f }) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null)
                        Text("  Turn")
                    }
                    FilledTonalButton(onClick = { anchor?.detach(); anchor = null; shownAt = null; steadier.reset() }) {
                        Icon(Icons.Rounded.OpenWith, contentDescription = null)
                        Text("  Move")
                    }
                }
            }
        }
    }
}

/**
 * Where the circle is: the hit's position, laid flat with gravity (ARCore's world Y is straight up), so the piece
 * lies level even where the depth reading's tilt is rough.
 */
private class Spot(private val hit: HitResult, private val session: Session, private val cameraY: Float) {
    private val level = Pose.makeTranslation(hit.hitPose.tx(), hit.hitPose.ty(), hit.hitPose.tz())
    val position = Position(level.tx(), level.ty(), level.tz())
    /**
     * The anchor, and whether it's on a mapped surface. On a mapped plane (or a depth reading at a plane's height)
     * the anchor belongs to the plane, at exactly the plane's height: steadier, and the piece touches the surface.
     * Elsewhere it's a level point in the room until a surface is mapped under it.
     */
    fun anchor(): Pair<Anchor, Boolean> {
        val plane = hit.trackable as? Plane
        if (plane != null) return plane.createAnchor(level) to true
        surfaceUnder(session, level, cameraY)?.let { (p, pose) -> return p.createAnchor(pose) to true }
        return session.createAnchor(level) to false
    }
}

/**
 * A mapped, level surface right under [pose], and the spot on it. Depth readings on a table tend to come out a few
 * centimetres too high (nearer the camera), which left the piece floating, so a surface up to [GROUND_SNAP_BELOW_M]
 * below the reading counts, and one just above it ([GROUND_SNAP_ABOVE_M]) too. The nearest one wins, preferring the
 * one below.
 */
private fun surfaceUnder(session: Session, pose: Pose, cameraY: Float): Pair<Plane, Pose>? =
    session.getAllTrackables(Plane::class.java)
        .filter { it.trackingState == TrackingState.TRACKING && it.type == Plane.Type.HORIZONTAL_UPWARD_FACING && it.subsumedBy == null }
        // A "surface" just under the phone is ARCore guessing at close range, not the table.
        .filter { cameraY - it.centerPose.ty() >= SpotPicker.MIN_DROP_M }
        .map { it to Pose.makeTranslation(pose.tx(), it.centerPose.ty(), pose.tz()) }
        .filter { (plane, onPlane) ->
            val dy = onPlane.ty() - pose.ty()
            dy in -GROUND_SNAP_BELOW_M..GROUND_SNAP_ABOVE_M && plane.isPoseInPolygon(onPlane)
        }
        .minByOrNull { (_, onPlane) -> (onPlane.ty() - pose.ty()).let { if (it > 0f) it * 2f else -it } }

/** How far below or above a depth reading a mapped surface can be and still be the surface it's on. */
private const val GROUND_SNAP_BELOW_M = 0.12f
private const val GROUND_SNAP_ABOVE_M = 0.03f

@Composable
private fun LightChip(level: LightLevel) {
    val (dot, words) = when (level) {
        LightLevel.Good -> Color(0xFF6BCB77) to "Light: good"
        LightLevel.Low -> Color(0xFFF4B740) to "Light: low"
        LightLevel.TooDark -> Color(0xFFE5534B) to "Too dark"
    }
    Surface(shape = RoundedCornerShape(20.dp), color = Color.Black.copy(alpha = 0.6f), contentColor = Color.White) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LightMode, contentDescription = null, tint = dot, modifier = Modifier.size(18.dp))
            Text("  $words", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun TipsCard(modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(20.dp), color = Color.Black.copy(alpha = 0.72f), contentColor = Color.White) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("For the steadiest view", style = MaterialTheme.typography.titleSmall)
            listOf(
                "Use a well-lit room. In dim light the piece wobbles and drifts.",
                "Surfaces with some pattern (wood grain, a cloth) are easier to find than plain white ones.",
                "Move the phone slowly at first, so the whole table gets mapped.",
                "Keep part of the table in view. If the piece jumps, tap Move and place it again.",
                "Shiny or glass tables are hard for the camera to see.",
            ).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
        }
    }
}

private fun HitResult.toSurfaceHit(): SurfaceHit {
    val up = hitPose.getTransformedAxis(1, 1f)[1]
    val kind = when (val t = trackable) {
        is Plane -> when {
            t.type != Plane.Type.HORIZONTAL_UPWARD_FACING -> if (t.type == Plane.Type.VERTICAL) SurfaceKind.Wall else SurfaceKind.Other
            t.isPoseInPolygon(hitPose) && t.subsumedBy == null -> SurfaceKind.Tabletop
            else -> SurfaceKind.TabletopBeyond
        }
        is DepthPoint -> SurfaceKind.Depth
        is Point -> if (t.orientationMode == Point.OrientationMode.ESTIMATED_SURFACE_NORMAL) SurfaceKind.Depth else SurfaceKind.Other
        else -> SurfaceKind.Other
    }
    return SurfaceHit(kind, distance, up, hitPose.ty())
}

/** The piece lying flat: a stack of thin outline layers for the wood's edge, with the engraved face on top. */
@Composable
private fun io.github.sceneview.NodeScope.WoodPiece(piece: ArPiece) {
    val w = piece.size.widthMm / 1000f
    val h = piece.size.heightMm / 1000f
    val thick = (piece.size.thicknessMm / 1000f).coerceAtLeast(0.002f)
    val layers = (thick / LAYER_STEP).toInt().coerceIn(2, 16)
    val flat = Rotation(x = -90f)
    // A soft shadow right under the piece, where it meets the table: what makes it look like it's resting there.
    ContactShadow(
        size = Size(w * 1.5f, 0f, h * 1.5f),
        context = io.github.sceneview.node.ContactShadowContext.TableTop,
        apply = { footprint = io.github.sceneview.node.ContactShadowFootprint(halfU = 0.34f, halfV = 0.34f, fade = 0.12f, cornerRadius = 0.08f) },
    )
    for (i in 0 until layers) {
        ImageNode(bitmap = piece.edge, size = Size(w, h, 0f), position = Position(y = thick * i / layers), rotation = flat)
    }
    ImageNode(bitmap = piece.top, size = Size(w, h, 0f), position = Position(y = thick), rotation = flat)
}

private const val LAYER_STEP = 0.0006f

internal fun sizeWords(piece: ArPiece): String {
    fun cm(mm: Float) = if (mm >= 100f) "%.0f".format(mm / 10f) else "%.1f".format(mm / 10f)
    // Keychains have real sizes; the other products are still estimates.
    val about = if (piece.design.category == com.woodimension.app.data.model.ProductCategory.Keychain) "" else "about "
    return "$about${cm(piece.size.widthMm)} × ${cm(piece.size.heightMm)} cm"
}

@Composable
private fun CameraExplainer(asked: Boolean, onAllow: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("See it in your room", style = MaterialTheme.typography.titleLarge)
        Text(
            "To place your design on a table at its real size, Woodimension needs the camera while this screen is open. " +
                "Nothing is recorded, saved or sent: the picture stays on your phone.",
            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            if (asked) "The camera is off for Woodimension. You can allow it here, or in your phone's settings." else "",
            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onAllow) { Text("Allow the camera") }
        Text(
            "This feature runs on Google Play Services for AR (ARCore), which is provided by Google and governed by the Google Privacy Policy.",
            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Message(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(32.dp), textAlign = TextAlign.Center)
}

/**
 * Demo builds only: the heights AR is working with, in centimetres. "piece" is where the piece's bottom is; "table"
 * the nearest mapped level surface under it; "aim" what the centre of the screen hits (plane or depth reading).
 */
private fun arMeasurements(session: Session, frame: com.google.ar.core.Frame, placed: Anchor?, onSurface: Boolean, cx: Float, cy: Float): String {
    fun cm(m: Float) = String.format(java.util.Locale.ROOT, "%+.1f", m * 100f)
    val camY = frame.camera.pose.ty()
    val planes = session.getAllTrackables(Plane::class.java)
        .filter { it.trackingState == TrackingState.TRACKING && it.type == Plane.Type.HORIZONTAL_UPWARD_FACING && it.subsumedBy == null }
    val lines = mutableListOf<String>()
    lines += "planes: " + planes.sortedByDescending { it.centerPose.ty() }.take(3).joinToString { cm(it.centerPose.ty() - camY) } + " (below camera)"
    frame.hitTest(cx, cy).take(3).forEach { h ->
        val kind = when (val t = h.trackable) { is Plane -> "plane"; is com.google.ar.core.DepthPoint -> "depth"; is com.google.ar.core.Point -> "point"; else -> t.javaClass.simpleName }
        lines += "aim $kind: ${cm(h.hitPose.ty() - camY)} at ${String.format(java.util.Locale.ROOT, "%.2f", h.distance)} m"
    }
    if (placed != null) {
        val p = placed.pose
        val under = planes.filter { it.isPoseInPolygon(Pose.makeTranslation(p.tx(), it.centerPose.ty(), p.tz())) }
            .minByOrNull { kotlin.math.abs(it.centerPose.ty() - p.ty()) }
        lines += "piece: ${cm(p.ty() - camY)}, " + (if (onSurface) "on a mapped surface" else "on a depth reading") +
            (under?.let { ", ${cm(p.ty() - it.centerPose.ty())} vs the surface under it" } ?: ", no mapped surface under it")
    }
    return lines.joinToString(separator = System.lineSeparator())
}

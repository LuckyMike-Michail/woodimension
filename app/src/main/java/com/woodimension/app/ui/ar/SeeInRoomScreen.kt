package com.woodimension.app.ui.ar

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
                if (anchor == null && viewSize.width > 0) {
                    val cx = viewSize.width / 2f
                    val cy = viewSize.height / 2f
                    val hits = frame.hitTest(cx, cy)
                    // The nearest real point a little around the circle, to measure the surface's slope.
                    fun around(x: Float, y: Float): FloatArray? = frame.hitTest(x, y)
                        .firstOrNull { it.distance >= SpotPicker.MIN_DISTANCE_M && it.toSurfaceHit().kind.let { k -> k == SurfaceKind.Depth || k == SurfaceKind.Tabletop } }
                        ?.hitPose?.translation
                    val d = viewSize.width * 0.06f
                    val corners = listOf(around(cx - d, cy), around(cx + d, cy), around(cx, cy - d), around(cx, cy + d))
                    val fitted = if (corners.all { it != null }) levelness(corners[0]!!, corners[1]!!, corners[2]!!, corners[3]!!) else null
                    when (val pick = SpotPicker.pick(hits.map { it.toSurfaceHit() }, fitted)) {
                        is SpotPicker.Pick.At -> { aimed = Spot(hits[pick.index], session); blocked = false }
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
                AnchorNode(anchor = placed) {
                    Node(rotation = Rotation(y = turn)) { WoodPiece(piece) }
                }
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val hint = when {
                trouble == TrackingFailureReason.INSUFFICIENT_LIGHT -> "It's a bit dark here. Turn on a light."
                trouble == TrackingFailureReason.EXCESSIVE_MOTION -> "Move the phone more slowly."
                trouble == TrackingFailureReason.INSUFFICIENT_FEATURES -> "Point at a surface with some texture, like wood or a cloth."
                anchor != null -> "${piece.design.name.ifBlank { "Your design" }} at real size: ${sizeWords(piece)}."
                blocked -> "That's a wall or the side of something. Aim at the top of a table."
                aimed == null -> "Move your phone slowly over a table, desk or shelf."
                else -> "Found a surface. Place your piece where the circle is."
            }
            Surface(shape = RoundedCornerShape(20.dp), color = Color.Black.copy(alpha = 0.6f), contentColor = Color.White) {
                Text(hint, Modifier.padding(horizontal = 16.dp, vertical = 10.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
            }
            if (anchor == null) {
                Button(onClick = { aimed?.let { anchor = it.anchor() } }, enabled = aimed != null) { Text("Place here") }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(onClick = { turn = (turn + 45f) % 360f }) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null)
                        Text("  Turn")
                    }
                    FilledTonalButton(onClick = { anchor?.detach(); anchor = null }) {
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
private class Spot(private val hit: HitResult, private val session: Session) {
    private val level = Pose.makeTranslation(hit.hitPose.tx(), hit.hitPose.ty(), hit.hitPose.tz())
    val position = Position(level.tx(), level.ty(), level.tz())
    /** On a mapped plane the anchor follows the plane; elsewhere it's a level point in the room. */
    fun anchor(): Anchor = if (hit.trackable is Plane) hit.trackable.createAnchor(level) else session.createAnchor(level)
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
    for (i in 0 until layers) {
        ImageNode(bitmap = piece.edge, size = Size(w, h, 0f), position = Position(y = thick * i / layers), rotation = flat)
    }
    ImageNode(bitmap = piece.top, size = Size(w, h, 0f), position = Position(y = thick), rotation = flat)
}

private const val LAYER_STEP = 0.0006f

internal fun sizeWords(piece: ArPiece): String {
    fun cm(mm: Float) = if (mm >= 100f) "%.0f".format(mm / 10f) else "%.1f".format(mm / 10f)
    return "about ${cm(piece.size.widthMm)} × ${cm(piece.size.heightMm)} cm"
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

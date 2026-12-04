package com.woodimension.app.ui.orders

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.orders.CollectionCode
import com.woodimension.app.designsystem.component.QrCode

/** On an order that's ready to collect: the QR code to show at pickup, with a full-screen version. */
@Composable
internal fun CollectionCodeCard(order: Order, modifier: Modifier = Modifier) {
    var fullScreen by rememberSaveable { mutableStateOf(false) }
    val contents = CollectionCode.contents(order)
    val reference = order.reference
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Show this when you collect", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Box(
                Modifier
                    .widthIn(max = 260.dp)
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(20.dp))
                    .clickable(onClickLabel = "Show the code full screen") { fullScreen = true }
                    .padding(12.dp),
            ) {
                QrCode(contents, "QR code for order $reference")
            }
            Text(reference, style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, letterSpacing = 1.sp))
            Text(
                "Woodimension scans it and checks your piece with you before handing it over. It holds your order reference and a one-time pickup code, and works without internet.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
            Button(onClick = { fullScreen = true }) {
                Icon(Icons.Rounded.Fullscreen, contentDescription = null)
                Text("  Show full screen")
            }
        }
    }
    if (fullScreen) CollectionCodeFullScreen(contents, reference, onDismiss = { fullScreen = false })
}

/** The code big and bright on white, with the screen kept on, for the scanner at pickup. */
@Composable
private fun CollectionCodeFullScreen(contents: String, reference: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val view = LocalView.current
        val activity = LocalContext.current as? Activity
        // Full brightness and no screen timeout while the code is showing; back to normal after.
        DisposableEffect(Unit) {
            // No grey shade over the status bar: the whole screen stays white.
            (view.parent as? DialogWindowProvider)?.window?.setDimAmount(0f)
            val windows = listOfNotNull((view.parent as? DialogWindowProvider)?.window, activity?.window)
            val before = windows.map { it.attributes.screenBrightness }
            windows.forEach { window ->
                window.attributes = window.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL }
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            onDispose {
                windows.forEachIndexed { i, window ->
                    window.attributes = window.attributes.apply { screenBrightness = before[i] }
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        }
        Surface(Modifier.fillMaxSize(), color = Color.White, contentColor = Color.Black) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            ) {
                Text("Order ready to collect", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.Black)
                QrCode(contents, "QR code for order $reference", Modifier.widthIn(max = 480.dp).fillMaxWidth())
                Text(reference, style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace, letterSpacing = 2.sp), color = Color.Black)
                Text("Screen brightness is turned up while this shows.", style = MaterialTheme.typography.bodyMedium, color = Color.DarkGray)
                OutlinedButton(onClick = onDismiss) { Text("Done", color = Color.Black) }
            }
        }
    }
}

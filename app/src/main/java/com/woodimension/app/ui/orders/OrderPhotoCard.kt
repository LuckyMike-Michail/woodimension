package com.woodimension.app.ui.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.RequestChannel
import com.woodimension.app.data.orders.OrdersConfig
import com.woodimension.app.data.photos.DesignPhotos
import kotlinx.coroutines.launch

/**
 * A request whose design has the customer's photo: the photo was never uploaded, so the customer sends it to
 * Woodimension themselves, from here, in their own email app.
 */
@Composable
fun OrderPhotoCard(order: Order) {
    if (!order.design.hasPhoto && !order.design.hasBackPhoto) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val photos = remember(order.localId) { DesignPhotos.orderPhotos(context, order.localId) }
    var problem by remember { mutableStateOf<String?>(null) }
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Photo, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text("Your photo", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                when {
                    photos.isEmpty() -> "This design has your photo, but it isn't on this phone any more. Email it to ${OrdersConfig.EMAIL_ADDRESS} with your order reference ${order.reference}."
                    order.sentVia == RequestChannel.Email -> "Your photo was attached to your email. If you didn't send it, send it again here."
                    else -> "Woodimension doesn't collect photos, so it wasn't sent with your request. Send it by email so it can be engraved. Woodimension checks every photo before engraving, and deletes it once your request ends."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            if (photos.isNotEmpty() && OrdersConfig.emailAvailable) {
                FilledTonalButton(
                    onClick = {
                        problem = null
                        scope.launch {
                            val ok = DesignPhotos.email(
                                context, order.reference, photos,
                                subject = "Photo for Woodimension request ${order.reference}",
                                body = "The photo for my request ${order.reference} (${order.productName}).",
                            )
                            if (!ok) problem = "No email app was found. Email the photo to ${OrdersConfig.EMAIL_ADDRESS} with your order reference."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (photos.size > 1) "Email my photos" else "Email my photo") }
            }
            problem?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        }
    }
}

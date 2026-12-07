package com.woodimension.app.ui.collection

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.woodimension.app.WoodimensionApplication
import com.woodimension.app.data.content.WoodCare
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.ExpressiveButtonStyle
import java.text.DateFormat
import java.util.Date

/**
 * Care reminders for one piece: a switch, when care was last done, "Mark care as done", and the
 * way to the care guide for its wood. Reminders are scheduled on this phone only.
 */
@Composable
internal fun CareRemindersCard(
    product: RegisteredProduct,
    onToggle: (Boolean) -> Unit,
    onDone: () -> Unit,
    onOpenGuide: (woodId: String) -> Unit,
) {
    val context = LocalContext.current
    val notifier = (context.applicationContext as WoodimensionApplication).container.notifier
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val guide = WoodCare.forWood(product.woodType)
    val plan = WoodCare.planFor(product.category, product.woodType)
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Care reminders", style = MaterialTheme.typography.titleMedium)
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(
                        value = product.careRemindersOn, role = Role.Switch,
                        onValueChange = { on ->
                            onToggle(on)
                            if (on && Build.VERSION.SDK_INT >= 33 && !notifier.permissionGranted()) askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Remind me to care for this ${product.category.shortName.lowercase()}")
                    Text(
                        "${plan.summary} Reminders come from this phone only.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = product.careRemindersOn, onCheckedChange = null)
            }
            product.careLastDone?.let {
                Text(
                    "Care last done ${com.woodimension.app.ui.common.IrishDates.dateInstance().format(Date(it.toEpochMilli()))}.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            ExpressiveButton(text = "Mark care as done", onClick = onDone, style = ExpressiveButtonStyle.Tonal, modifier = Modifier.fillMaxWidth())
            ExpressiveButton(text = "Read the ${guide.wood.displayName.lowercase()} care guide", onClick = { onOpenGuide(guide.wood.id) }, style = ExpressiveButtonStyle.Outlined, modifier = Modifier.fillMaxWidth())
        }
    }
}

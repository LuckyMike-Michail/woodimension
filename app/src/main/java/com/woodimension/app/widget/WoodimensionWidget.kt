package com.woodimension.app.widget

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.woodimension.app.MainActivity
import com.woodimension.app.R
import com.woodimension.app.WoodimensionApplication
import com.woodimension.app.designsystem.theme.WoodDarkColors
import com.woodimension.app.designsystem.theme.WoodLightColors
import kotlinx.coroutines.flow.first
import java.time.Instant

/**
 * Home-screen widget: the latest order still in progress, or the next care reminder, or a plain
 * "nothing right now". Everything comes from what's saved on the phone; the widget never goes online.
 */
class WoodimensionWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as WoodimensionApplication).container
        val content = runCatching {
            WidgetContent.from(container.orders.orders.first(), container.collection.products.first(), Instant.now())
        }.getOrDefault(WidgetContent.Nothing)
        provideContent {
            // The phone's wallpaper colours on Android 12+, Woodimension's own wood colours before that; both follow dark mode.
            GlanceTheme(colors = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GlanceTheme.colors else woodColors) {
                WidgetBody(context, content)
            }
        }
    }

    companion object {
        private val woodColors: androidx.glance.color.ColorProviders = ColorProviders(light = WoodLightColors, dark = WoodDarkColors)

        /** Redraws every Woodimension widget on the home screen (after orders or pieces change). */
        suspend fun refresh(context: Context) {
            if (GlanceAppWidgetManager(context).getGlanceIds(WoodimensionWidget::class.java).isNotEmpty()) {
                WoodimensionWidget().updateAll(context)
            }
        }
    }
}

class WoodimensionWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WoodimensionWidget()
}

@Composable
private fun WidgetBody(context: Context, content: WidgetContent) {
    val open = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK).apply {
        content.route?.let { putExtra(MainActivity.EXTRA_ROUTE, it) }
    }
    val (label, title, detail) = when (content) {
        is WidgetContent.ActiveOrder -> Triple("Your order", content.productName, "${content.status} · ${content.reference}")
        is WidgetContent.CareDue -> Triple(content.whenText, content.productName, content.task)
        WidgetContent.Nothing -> Triple("Woodimension", "Nothing to show right now", "No order in progress and no care reminders.")
    }
    Column(
        GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(24.dp)
            .padding(16.dp)
            .clickable(actionStartActivity(open))
            .semantics { contentDescription = "$label. $title. $detail" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                provider = ImageProvider(R.drawable.ic_stat_woodimension),
                contentDescription = null,
                modifier = GlanceModifier.size(18.dp),
                colorFilter = androidx.glance.ColorFilter.tint(GlanceTheme.colors.primary),
            )
            Spacer(GlanceModifier.width(8.dp))
            Text(label, style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium), maxLines = 1)
        }
        Spacer(GlanceModifier.height(6.dp))
        Text(title, style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Bold), maxLines = 2)
        Spacer(GlanceModifier.height(2.dp))
        Text(detail, style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp), maxLines = 2)
    }
}


package com.woodimension.app.ui.discover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.woodimension.app.data.content.WoodCare
import com.woodimension.app.designsystem.component.CircleBackButton
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.ui.rememberScreenFade

/** The care guide for one wood, reached from a piece's passport and from My collection. */
@Composable
fun WoodCareScreen(woodId: String, onBack: () -> Unit) {
    val guide = WoodCare.forWoodId(woodId)
    val fade = rememberScreenFade()
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text(guide?.title ?: "Wood care", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().fadingContent(fade).paddingExceptTop(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = padding.calculateTopPadding())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (guide == null) {
                    Text("There's no care guide for this wood yet.")
                } else {
                    Text(guide.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    Text(guide.intro, style = MaterialTheme.typography.bodyLarge)
                    guide.steps.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
                    Text("Care reminders", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp).semantics { heading() })
                    Text(
                        "Switch them on in a piece's passport. They come from this phone only.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    listOf(
                        com.woodimension.app.data.model.ProductCategory.Keychain,
                        com.woodimension.app.data.model.ProductCategory.Coaster,
                        com.woodimension.app.data.model.ProductCategory.Bookmark,
                    ).forEach { category ->
                        Text("•  ${category.displayName}s: ${WoodCare.planFor(category, guide.wood).summary.replaceFirstChar { it.lowercase() }}", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (guide.wood != com.woodimension.app.data.model.WoodType.Birch) {
                        DemoNotice("Reminders for other ${guide.wood.displayName.lowercase()} pieces come about every ${guide.reminderIntervalDays} days.")
                    }
                }
            }
        }
    }
}

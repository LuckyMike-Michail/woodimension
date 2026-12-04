package com.woodimension.studio.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Where the screen's round back button goes (null on the Overview, which has none). Set by Studio's shell. */
val LocalSectionBack = staticCompositionLocalOf<(() -> Unit)?> { null }

/** The customer app's round back button (CircleBackButton): a filled tonal circle with an arrow. */
@Composable
fun RoundBackButton(onClick: () -> Unit, label: String = "Back", enabled: Boolean = true) {
    FilledTonalIconButton(onClick = onClick, enabled = enabled, shape = CircleShape) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = label)
    }
}

/** The back button before a screen's title, when there's somewhere to go back to. */
@Composable
fun SectionBack() {
    val back = LocalSectionBack.current ?: return
    RoundBackButton(onClick = back)
    Spacer(Modifier.width(10.dp))
}

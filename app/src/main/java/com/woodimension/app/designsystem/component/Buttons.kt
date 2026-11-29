package com.woodimension.app.designsystem.component

import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.WoodMotion

enum class ExpressiveButtonStyle { Filled, Tonal, Outlined }

/**
 * A pill button that squashes into a rounder square and scales down while pressed,
 * with a gentle haptic click: Material 3 Expressive shape-morph feedback.
 */
@Composable
fun ExpressiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: ExpressiveButtonStyle = ExpressiveButtonStyle.Filled,
    enabled: Boolean = true,
    large: Boolean = false,
    /**
     * Fixed colours for buttons on artwork that keeps the same colours in every theme (such as
     * the Spruce card), so the button stays readable in light, dark and high-contrast modes.
     * Applies to the Filled style; leave unspecified to follow the theme.
     */
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    /** Shown before the text instead of [icon], e.g. a loading indicator. */
    leading: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val restRadius = if (large) 32.dp else 28.dp
    val radius by animateDpAsState(
        targetValue = if (pressed) 14.dp else restRadius,
        animationSpec = WoodMotion.spatial(),
        label = "buttonRadius",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = WoodMotion.spatial(),
        label = "buttonScale",
    )
    val haptics = rememberWoodHaptics()
    val shape = RoundedCornerShape(radius)
    val padding = if (large) PaddingValues(horizontal = 32.dp, vertical = 18.dp) else PaddingValues(horizontal = 24.dp, vertical = 12.dp)
    val buttonModifier = modifier
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .heightIn(min = if (large) 64.dp else 52.dp)
    val content: @Composable RowScope.() -> Unit = {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(if (large) 24.dp else 20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = if (large) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge)
    }
    val click = {
        haptics.click()
        onClick()
    }
    when (style) {
        ExpressiveButtonStyle.Filled -> Button(
            onClick = click, modifier = buttonModifier, enabled = enabled, shape = shape,
            colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
            contentPadding = padding, interactionSource = interaction, content = content,
        )
        ExpressiveButtonStyle.Tonal -> FilledTonalButton(
            onClick = click, modifier = buttonModifier, enabled = enabled, shape = shape,
            contentPadding = padding, interactionSource = interaction, content = content,
        )
        ExpressiveButtonStyle.Outlined -> OutlinedButton(
            onClick = click, modifier = buttonModifier, enabled = enabled, shape = shape,
            contentPadding = padding, interactionSource = interaction, content = content,
        )
    }
}

/**
 * The back arrow in a filled circle, used at the top left of Settings screens. The circle keeps
 * it easy to see and tap, also when content fades under the bar.
 */
@Composable
fun CircleBackButton(onBack: () -> Unit) {
    FilledTonalIconButton(onClick = onBack, shape = CircleShape) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
    }
}

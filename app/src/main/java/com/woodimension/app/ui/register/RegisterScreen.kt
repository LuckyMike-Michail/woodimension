package com.woodimension.app.ui.register

import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.WoodLoadingIndicator
import com.woodimension.app.designsystem.component.woodGrain
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.WoodBrand
import com.woodimension.app.ui.AppViewModelProvider

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onViewProduct: (Long) -> Unit,
    onReceiveGift: () -> Unit = {},
    viewModel: RegisterViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = rememberWoodHaptics()

    LaunchedEffect(state) {
        if (state is RegisterUiState.Failure) haptics.reject()
    }

    val fade = rememberScreenFade()

    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Register a product", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = {
                        CircleBackButton(onBack)
                    },
                )
            }
        },
    ) { padding ->
        AnimatedContent(
            targetState = state is RegisterUiState.Success,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith fadeOut() },
            label = "registerContent",
            modifier = Modifier
                .fillMaxSize()
                .fadingContent(fade)
                .paddingExceptTop(padding),
        ) { success ->
            val current = state
            if (success && current is RegisterUiState.Success) {
                Box(Modifier.padding(top = padding.calculateTopPadding())) {
                    SuccessCelebration(
                        product = current.product,
                        onViewProduct = { onViewProduct(current.product.id) },
                        onRegisterAnother = viewModel::reset,
                    )
                }
            } else {
                RegisterForm(
                    viewModel = viewModel,
                    state = state,
                    onSubmit = {
                        haptics.click()
                        viewModel.submit()
                    },
                    topInset = padding.calculateTopPadding(),
                    onReceiveGift = onReceiveGift,
                )
            }
        }
    }
}

@Composable
private fun RegisterForm(viewModel: RegisterViewModel, state: RegisterUiState, onSubmit: () -> Unit, topInset: Dp = 0.dp, onReceiveGift: () -> Unit = {}) {
    val online = com.woodimension.app.data.cloud.CloudBootstrap.identity(androidx.compose.ui.platform.LocalContext.current).isAvailable
    val verifying = state is RegisterUiState.Verifying
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                // Starts below the bar, but scrolls up under it.
                .padding(top = topInset)
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CertificateIllustration()
            Text(
                "Find the registration code on the printed certificate that came with your product, then enter it below.",
                style = MaterialTheme.typography.bodyLarge,
            )
            OutlinedTextField(
                state = viewModel.codeState,
                inputTransformation = CodeInputTransformation,
                outputTransformation = CodeOutputTransformation,
                lineLimits = TextFieldLineLimits.SingleLine,
                label = { Text("Registration code") },
                placeholder = { Text("WD-BK-1234") },
                leadingIcon = { Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null) },
                enabled = !verifying,
                isError = state is RegisterUiState.Failure || viewModel.problem != null,
                supportingText = {
                    Text(
                        (state as? RegisterUiState.Failure)?.message
                            ?: viewModel.problem?.message
                            ?: "Letters and numbers only. Dashes are added for you.",
                        // Read out when it changes, so screen reader users hear what went wrong.
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                },
                textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                onKeyboardAction = { if (viewModel.canSubmit) onSubmit() else viewModel.submit() },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            AnimatedContent(targetState = verifying, label = "submit") { isVerifying ->
                if (isVerifying) {
                    Row(
                        Modifier.fillMaxWidth().height(64.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        WoodLoadingIndicator(Modifier.size(56.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Checking your certificate…", style = MaterialTheme.typography.titleSmall)
                            Text("This can take a moment the first time.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    ExpressiveButton(
                        text = if (viewModel.waitSeconds > 0) "Try again in ${viewModel.waitSeconds} s" else "Register product",
                        onClick = onSubmit,
                        enabled = viewModel.canSubmit,
                        icon = Icons.Rounded.VerifiedUser,
                        large = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            // A piece given by someone else has a gift code instead of a certificate code.
            androidx.compose.material3.TextButton(onClick = onReceiveGift, modifier = Modifier.fillMaxWidth()) {
                Text("Received a piece as a gift? Enter a gift code")
            }
            if (viewModel.waitSeconds > 0) {
                Text(
                    "Several codes weren't found in a row, so there's a short pause before the next try. Check the code against your certificate in the meantime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = !verifying) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (viewModel.demoCodes.isEmpty() && online) {
                        // Release builds with Woodimension's service: real, verified registration.
                        DemoNotice(
                            "Your code is checked securely by Woodimension online and then belongs to you: each code works once. " +
                                "It's sent only to Woodimension's service, and never shown on shared passports, tags or QR codes.",
                        )
                    } else if (viewModel.demoCodes.isEmpty()) {
                        // Release builds without a service: nothing can be verified.
                        DemoNotice(
                            "Registering needs Woodimension's online service, which this version can't reach. You can still check that a code is typed correctly.",
                        )
                    } else {
                        DemoNotice(
                            "Demo build: codes are checked against sample data stored on this device. This is not secure verification, " +
                                "and real certificates can't be registered yet. Verified registration is still under development.",
                        )
                        Text("Demonstration codes", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            viewModel.demoCodes.forEach { demo ->
                                AssistChip(
                                    onClick = { viewModel.useDemoCode(demo) },
                                    label = { Text(demo, fontFamily = FontFamily.Monospace) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A stylised certificate so users know what to look for. */
@Composable
private fun CertificateIllustration() {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = WoodBrand.BirchCream,
        contentColor = WoodBrand.DarkWood,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box {
            Box(Modifier.matchParentSize().woodGrain(WoodBrand.BirchCream, WoodBrand.WarmBeige.copy(alpha = 0.6f), seed = 5))
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("WOODIMENSION · CERTIFICATE", style = MaterialTheme.typography.labelMedium, color = WoodBrand.Terracotta)
                Text("Engraved Bookmark · Forest Path", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.7f),
                    contentColor = WoodBrand.DarkWood,
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Registration code  ", style = MaterialTheme.typography.labelMedium)
                        Text("WD-BK-1234", style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace))
                    }
                }
            }
        }
    }
}

package com.woodimension.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.woodimension.app.R
import com.woodimension.app.data.content.isDemoBuild
import com.woodimension.app.designsystem.component.BrandMark

@Composable
private fun InfoScaffold(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                content()
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun InfoSection(title: String, body: String) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    InfoScaffold("About Woodimension", onBack) {
        Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BrandMark(size = 96.dp)
            Spacer(Modifier.height(16.dp))
            Text("Woodimension", style = MaterialTheme.typography.headlineLarge)
            Text(
                stringResource(R.string.slogan),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
        }
        InfoSection(
            "Personalised wooden products",
            "Woodimension designs and makes personalised wooden pieces: keychains, bookmarks, signs, coasters, wall art, ornaments and more, laser cut and engraved to order.",
        )
        InfoSection(
            "This app",
            "A free companion for Woodimension customers. Register your products, keep a virtual collection, design your own pieces in Creative Studio and learn how to care for wood.",
        )
        if (isDemoBuild) {
            InfoSection(
                "Prototype status",
                "This is an early prototype. Product registration uses demonstration codes checked on your device, product images are placeholder artwork, and ordering and payments are not available yet. Demonstration features are labelled in the app.",
            )
        } else {
            InfoSection(
                "Early version",
                "Product registration opens when secure online verification launches. Product images are placeholder artwork for now, and ordering and payments are not available yet.",
            )
        }
        InfoSection(
            "Typeface",
            "When the Google Sans Flex font file is included, the app uses it under the SIL Open Font License 1.1. Otherwise it uses your device's standard font.",
        )
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    InfoScaffold("Privacy information", onBack) {
        InfoSection(
            "No account, no tracking",
            "You don't need an account. The app contains no advertising, analytics or tracking libraries. It only uses the internet to check for updates (see below).",
        )
        InfoSection(
            "What is stored, and where",
            "Your display name, settings, registered products, saved designs, achievements and learning progress are stored only on this device, in the app's private storage.",
        )
        InfoSection(
            "Sharing",
            "Nothing about you leaves your device unless you choose to export a design. Exporting opens Android's share sheet, and you decide which app receives the design specification.",
        )
        InfoSection(
            "Checking for updates",
            "When you open Profile › Updates or tap Check for updates, the app asks Woodimension's public page on GitHub which version is the latest. " +
                "Like any website visit, GitHub sees your internet address; the app sends nothing else (no name, products, designs or settings). " +
                "It never checks in the background, and downloading an update opens your browser.",
        )
        InfoSection(
            "Diagnostics",
            "Profile › Settings › Send diagnostics creates a report about your phone model, Android version, screen, app version and app settings, plus totals such as how many products you've registered. " +
                "It never includes your name, registration codes, product details, designs or anything you've typed (apart from a note you choose to add). " +
                "You see the full report first, and it's sent from your own email app only if you press Send there. The app itself never sends it.",
        )
        InfoSection(
            "Deleting your data",
            "Use Profile › ${if (isDemoBuild) "Reset demo data" else "Reset app data"} to clear products, designs and achievements, or clear the app's storage in Android settings to remove everything.",
        )
        InfoSection(
            "Future versions",
            "Secure online registration and optional account sync are planned. If they are added, this page will explain what is sent, why, and how to opt out before anything leaves your device.",
        )
    }
}

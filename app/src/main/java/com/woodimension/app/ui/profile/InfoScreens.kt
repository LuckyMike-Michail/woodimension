package com.woodimension.app.ui.profile

import com.woodimension.app.data.orders.OrdersConfig
import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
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
import com.woodimension.app.data.diagnostics.DiagnosticsConfig
import com.woodimension.app.designsystem.component.BrandMark

@Composable
private fun InfoScaffold(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    val fade = rememberScreenFade()
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text(title, modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = {
                        CircleBackButton(onBack)
                    },
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().fadingContent(fade).paddingExceptTop(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    // Starts below the bar, but scrolls up under it.
                    .padding(top = padding.calculateTopPadding())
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
                "Verified product registration is still under development: it opens when secure online verification launches. Product images are placeholder artwork for now, and ordering and payments are not available yet.",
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
    // True in builds that have an online ordering service (debug against the local test backend, or release with a configured project).
    val onlineService = com.woodimension.app.data.cloud.CloudBootstrap.identity(androidx.compose.ui.platform.LocalContext.current).isAvailable
    InfoScaffold("Privacy information", onBack) {
        InfoSection(
            "No account, no tracking",
            "You don't need an account. The app contains no advertising, analytics or tracking libraries. It uses the internet to check for updates and" +
                (if (onlineService) ", to send a request to Woodimension and read your orders and the product catalogue when you use ordering (see below)." else ". Ordering and voting will use it once Woodimension's service launches (see below)."),
        )
        InfoSection(
            "What is stored, and where",
            "Your display name, settings, registered products, saved designs (with their local references), achievements, learning progress and the news you dismissed are stored only on this device, in the app's private storage. " +
                "Cloud backups and device-to-device transfers are switched off for this data, so Android's own backup copies none of it. Profile › Your data can export it to a file you choose, and restore it.",
        )
        InfoSection(
            "Sharing",
            "Nothing about you leaves your device unless you choose to export a design. Exporting opens Android's share sheet, and you decide which app receives the design picture or specification. " +
                "Saving or exporting a design is not an order: nothing is sent to Woodimension.",
        )
        if (onlineService) {
            InfoSection(
                "Sending a request to Woodimension",
                "Only when you press Send on Review & request, the app sends that one design, your short note and a random guest identity to Woodimension's online service. " +
                    "The guest identity has no name, email address or phone number, and nothing about your phone or location is sent with it. " +
                    "The service runs on Google Firebase, with the database in Europe. Woodimension uses what you send to review the design, make the piece and update your order's progress, which the app then shows in My orders. " +
                    "The app also asks the same service for the products Woodimension has published; that request carries only the guest identity. " +
                    "Please don't put personal details (addresses, phone numbers) in your note. " +
                    "Deleting your orders from Woodimension's service can't be done in the app yet: ask Woodimension to delete them. Orders are kept only as long as they're needed to make and hand over your piece.",
            )
        }
        InfoSection(
            "Your data export",
            "Profile › Your data › Export my data saves one .zip file, in a place you choose with Android's file picker, holding your designs, their pictures and your own photos in them, your collection and shelf layout, passports, badges, the saved copy of your orders and your settings. " +
                "Private registration codes are left out unless you switch them on, and the screen warns that anyone with the file could then see them. The file isn't sent anywhere by the app: keeping it safe is up to you. " +
                "Restore reads a file you pick and shows what's in it first; Delete all my data removes everything from this phone.",
        )
        InfoSection(
            "Manufacturing requests and orders",
            "When Woodimension's ordering service launches, Review & request will send the design (its product, wood, shape, text, font, pattern and reference) and any instructions you type. " +
                "No name, address, school, date of birth or location is asked for. A copy of your orders is kept on this phone so you can read them offline. " +
                "The ordering service isn't set up in this version, so the app sends nothing itself. Instead, Review & request can save the request as a PDF" +
                (if (OrdersConfig.emailAvailable) " or open your email app with that PDF attached, addressed to Woodimension. The PDF holds the design, its preview and your instructions, with no name, address or registration code; you press Send in your email app. " else ". ") +
                "A request saved this way appears in My orders, but its tracking can't update by itself" +
                (if (isDemoBuild) "; in the demo build, requests go to a sample service stored on this phone only." else "."),
        )
        InfoSection(
            "Your photos in Creative Studio",
            "You can add your own photo to a design (and to a keychain's back). You choose it with Android's photo picker, so the app sees only that one photo. " +
                "It's kept only on this phone, in the app's private storage, re-saved without its hidden details (such as location). Woodimension doesn't collect it: " +
                "it's never uploaded, and a request says only that the design has a photo. " +
                "Before a photo can be used, it's checked on this phone, by an image model built into the app, for nudity and sexual content; nothing is sent anywhere for the check. " +
                "If you request the design, you send the photo to Woodimension yourself, from the request's page, in your own email app. Woodimension checks every photo again before engraving, and deletes it (the email and any copies) once your request is collected, declined or cancelled. " +
                "Photos no design uses are deleted from the phone, and Delete all my data removes them all. Your data export includes them (it's your file); restoring one checks each photo again before it's used.",
        )
        InfoSection(
            "Woodimension Passport",
            "Each registered piece has a passport with its public serial number. Sharing a passport image never includes your private registration code, your name or anything about your account. " +
                "On the product page the registration code stays hidden until you choose to show it.",
        )
        InfoSection(
            "Woodimension for Wear OS",
            "If you pair a watch (Profile › Wear OS watch), this phone sends it a read-only copy of your orders (with the pickup code, which holds the order reference and its one-time pickup secret), your collection (names, woods and public serial numbers) and Woodimension's news. " +
                "Your private registration codes are never sent. The copy goes straight to your watch over Wear OS's own phone–watch connection, usually Bluetooth; when the two aren't close, Wear OS may pass it through Google's network, as it does for any watch app. " +
                "Nothing goes to Woodimension. Pairing needs the code shown on your watch, and unpairing (on the phone or the watch) wipes the copy on the watch.",
        )
        InfoSection(
            "Update reminders and the home-screen widget",
            "Update reminders are off unless you choose them in Check for updates. When on, the app asks GitHub for the latest Woodimension release at most once a day, " +
                "the same request Check for updates makes; nothing about you is sent. The home-screen widget shows your latest order or next care reminder from what's already " +
                "saved on this phone and never goes online itself.",
        )
        InfoSection(
            "NFC tags",
            "A Woodimension piece can carry an NFC tag holding only its public serial number, as a link. Tapping it opens that piece's passport if it's in your collection; " +
                "nothing is sent anywhere when you tap a tag. Writing a tag from a passport puts only the public serial number on it, never your private registration code. " +
                "On phones without NFC these features are hidden.",
        )
        InfoSection(
            "Giving a piece as a gift",
            "Only when you tap Make a gift code, the app sends that piece's private registration code once to Woodimension's service, with your random guest identity, " +
                "so the service can check the piece is yours (the same as when you registered it). It uses the code only to find the piece and stores nothing new about you, " +
                "and replies with a one-time gift code for you to pass on. When they enter it, the service gives them their own new registration code and yours stops working. " +
                "No name or contact details are sent. The gift codes you're waiting on are kept on this phone until they're received, cancelled or expire. " +
                (if (isDemoBuild) "In the demo build, gifting uses a sample service on this phone only and nothing is sent." else if (onlineService) "" else "This build has no online service, so gifting isn't available and nothing is sent.") +
                " The \"gift version\" of a shared design or passport image just leaves details out; it sends nothing itself.",
        )
        InfoSection(
            "Community voting",
            "Polls in Woodimension Labs are anonymous: no profiles, comments or messages. When you vote, only your choice is sent (with the random guest identity), and Woodimension's server checks one vote per person. " +
                "Voting is " + (if (onlineService) "live in this build." else "not available in this build") + (if (isDemoBuild) "; the demo build's sample polls keep your vote on this phone." else "."),
        )
        InfoSection(
            "Notifications",
            "Optional, and you choose each kind in Settings › Notifications. Nothing promotional is sent. Order and reply notifications hide their details on the lock screen. " +
                "Things that happen on this phone (a registered product, an unlocked badge, a care reminder) notify you directly. " +
                (if (onlineService) "News, new polls, order updates and replies to your messages come from Woodimension as push messages, but only for the kinds you switch on and only after you allow Android's notification permission. " +
                    "To send an order update or a reply to you, Woodimension keeps your phone's push address next to your random guest identity; it is deleted when you switch those kinds off. " +
                    "A push never contains your product, price or message: only a generic sentence." else "Notifications from Woodimension need an online service, which this build doesn't have."),
        )
        InfoSection(
            "Help & support (optional)",
            if (onlineService) "Profile › Help & support lets you write to Woodimension. It is entirely optional, and Woodimension receives only what you type and press Send on, plus the time and your random guest identity. " +
                "Nothing else is attached: no device details, logs, location, contacts or settings. Please don't put personal details like addresses or phone numbers in a message. " +
                "You can read the replies in the app, delete a conversation (and all its messages) whenever you like, and closed conversations are deleted automatically after 90 days. Just opening the screen sends nothing and doesn't create an account."
            else "Messaging Woodimension needs an online service, which this build doesn't have, so nothing can be sent from here.",
        )
        InfoSection(
            "What Woodimension does not collect",
            "No analytics, no advertising identifiers, no crash reports sent automatically, no usage statistics, no device identifiers (like IMEI or serial number) and no location. " +
                "The app doesn't report what you open or how long you use it. The only things that reach Woodimension are the ones described on this page, each started by you: a request you send, a vote you cast, a code you register, a piece you give or receive as a gift, a message you write, and a push address if you switch on notifications about orders or replies. " +
                "Reading news, polls, Labs, notices and the product catalogue sends nothing about you; like any website visit, the service can see your internet address.",
        )
        InfoSection(
            "Care reminders",
            "In a piece's passport you can switch on care reminders. They're scheduled on this phone with Android's WorkManager, using only the date you switched them on and when you last marked care as done. Nothing about them is sent anywhere, and you can turn them off for each piece or for all in Settings › Notifications.",
        )
        InfoSection(
            "Error log",
            "To help with problem reports, the app keeps a short log of recent errors and the last crash on this device. Before anything is written, registration codes, design references, email addresses, links, file paths, long numbers and anything that looks like a password or key are removed. " +
                "It keeps only the latest 20 errors, stays on this phone, is never sent automatically and is never uploaded by the app. If you choose to share a report, you copy it or send it yourself from your own email app, and you can clear the log in Send diagnostics.",
        )
        InfoSection(
            "Checking for updates",
            "When you open Profile › Updates or tap Check for updates, the app asks Woodimension's public page on GitHub which version is the latest. " +
                "Like any website visit, GitHub sees your internet address; the app sends nothing else (no name, products, designs or settings). " +
                "If an update is found, the What's new button asks GitHub for the notes of the newer versions and shows them in the app; that is one more request of the same kind, made only when you tap it. " +
                "It never checks in the background, and downloading an update opens your browser.",
        )
        InfoSection(
            "Diagnostics",
            "Profile › Settings › Send diagnostics is optional. You choose what to include: app version, Android version, device model and screen, app settings, usage totals, the error log and crash details, plus your own description of the problem. " +
                "It never includes your name, registration codes, product details, designs, passwords, files or device identifiers such as serial numbers. " +
                "You see the full report first. " +
                if (DiagnosticsConfig.isEmailConfigured) {
                    "It's sent from your own email app only if you press Send there. The app itself never sends it."
                } else {
                    "Reports aren't being sent at the moment: the diagnostics email address hasn't been set up yet, so sending is switched off. You can only copy the report."
                },
        )
        InfoSection(
            "Email",
            "Woodimension has three mailboxes: ${com.woodimension.app.data.support.SupportEmail.ADDRESS} for help (Help & support › Email us), " +
                "${DiagnosticsConfig.EMAIL_ADDRESS} for problem reports and ${com.woodimension.app.data.orders.OrdersConfig.EMAIL_ADDRESS} for order requests. " +
                "The app never sends email itself: it opens your own email app, and nothing goes until you press Send there. " +
                "An email shows Woodimension your email address and what you wrote; it's used only to answer you, and you can ask for it to be deleted. In-app messages don't include your email address.",
        )
        InfoSection(
            "Deleting your data",
            "Profile › Your data › Delete all my data removes everything from this phone and starts again with the welcome tour. Or use Profile › ${if (isDemoBuild) "Reset demo data" else "Reset app data"} to clear products, designs, the saved copy of orders, the shelf arrangement and achievements. " +
                "Settings › Experimental features › Reset only turns experiments off. Clearing the app's storage in Android settings removes everything.",
        )
        InfoSection(
            "Future versions",
            "Secure online registration and optional account sync are planned. If they are added, this page will explain what is sent, why, and how to opt out before anything leaves your device.",
        )
    }
}

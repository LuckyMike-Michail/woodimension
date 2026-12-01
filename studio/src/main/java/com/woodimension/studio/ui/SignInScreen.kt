package com.woodimension.studio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.woodimension.studio.ui.components.OrganicBadge
import com.woodimension.studio.ui.components.OrganicShapes
import com.woodimension.studio.ui.components.WoodBanner
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.woodimension.studio.auth.AdminAuthRepository
import com.woodimension.studio.auth.AuthState
import com.woodimension.studio.cloud.StudioCloud
import kotlinx.coroutines.launch

/** Sign-in for staff. There is deliberately no "create account": staff accounts are provisioned by the owner on the server. */
@Composable
fun SignInScreen(auth: AdminAuthRepository, cloud: StudioCloud) {
    val state by auth.state.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Column(Modifier.widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            WoodBanner("Woodimension Studio", "Private administration")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OrganicBadge(Icons.Rounded.Lock, size = 44.dp, polygon = OrganicShapes.Clover8Leaf)
                Text("Staff sign-in", style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                "Private administration for Woodimension. Only the owner's staff account can sign in.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            when (val s = state) {
                AuthState.NotConfigured -> Message(
                    "No backend is set up in this build yet",
                    "Studio needs Woodimension's Firebase project, which hasn't been created. Nothing can be read or changed until it exists.",
                    isError = false,
                )
                is AuthState.Failed -> Message("Couldn't sign in", s.message, isError = true)
                is AuthState.NotStaff -> Message(
                    "That account isn't staff",
                    "${s.email ?: "This account"} doesn't have staff access, so you've been signed out. Staff accounts are set up by the owner.",
                    isError = true,
                )
                else -> Unit
            }

            if (cloud.isAvailable) {
                val working = state == AuthState.Working
                if (cloud.config.environment == com.woodimension.shared.CloudEnvironment.Emulator) {
                    Text(
                        "Local test backend: ${cloud.environmentLabel}. Nothing here is real customer data.",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                if (auth.passwordAllowed) {
                    OutlinedTextField(
                        value = email, onValueChange = { email = it }, label = { Text("Staff email (test backend)") },
                        singleLine = true, enabled = !working, modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    )
                    OutlinedTextField(
                        value = password, onValueChange = { password = it }, label = { Text("Password") },
                        singleLine = true, enabled = !working, modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    Button(
                        onClick = { scope.launch { auth.signInWithPassword(email, password) } },
                        enabled = !working && email.isNotBlank() && password.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Sign in") }
                }
                if (auth.googleAllowed) {
                    FilledTonalButton(
                        onClick = { scope.launch { auth.signInWithGoogle(context) } },
                        enabled = !working, modifier = Modifier.fillMaxWidth(),
                    ) { Text("Sign in with Google") }
                }
                if (!auth.passwordAllowed && !auth.googleAllowed) {
                    Message("No sign-in method is available", "Google sign-in isn't set up in this build yet.", isError = false)
                }
                if (working) {
                    Row(Modifier.fillMaxWidth().semantics { contentDescription = "Signing in" }, horizontalArrangement = Arrangement.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Message(title: String, body: String, isError: Boolean) {
    androidx.compose.material3.Card(
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
            contentColor = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

package com.example.ui.screens.publicscreens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AuthUiState
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraPrimaryButton
import com.example.ui.components.AspirraSecondaryButton
import com.example.ui.components.AspirraSubTopBar
import com.example.ui.components.LocalAssetImage
import com.example.ui.motion.AspirraEntrance
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.CoralError

@Composable
fun WelcomeScreen(
    isSupabaseConfigured: Boolean,
    onSignInClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onContinueOffline: () -> Unit,
    onOpenPublicPage: (String) -> Unit,
) {
    val colors = AspirraThemeTokens.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AspirraEntrance(index = 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(24.dp)),
                ) {
                    LocalAssetImage(
                        resId = R.drawable.img_welcome_hero,
                        contentDescription = "ASPIRRA geometric ascending horizon artwork",
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color(0xCC0B1220),
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(20.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = "JEE PREPARATION PLATFORM",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF93C5FD),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "ASPIRRA",
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                        )
                        Text(
                            text = "Your Preparation. Your Progress.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFFCBD5E1),
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            AspirraEntrance(index = 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ValueChip(Icons.Rounded.AutoGraph, "Analytics", Modifier.weight(1f))
                    ValueChip(Icons.Rounded.Timer, "Focus Studio", Modifier.weight(1f))
                    ValueChip(Icons.Rounded.Shield, "Private", Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(20.dp))

            AspirraEntrance(index = 2) {
                Text(
                    text = "A calm, structured command centre built for Class 9–12, droppers, coaching, and self-study JEE aspirants. Zero coaching bias. Private by default.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(22.dp))

            AspirraEntrance(index = 3) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AspirraPrimaryButton(
                        text = "Enter Offline Workspace",
                        onClick = onContinueOffline,
                        icon = Icons.Rounded.CloudOff,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "welcome_offline_button",
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AspirraSecondaryButton(
                            text = "Sign In",
                            onClick = onSignInClick,
                            modifier = Modifier.weight(1f),
                            testTag = "welcome_sign_in_button",
                        )
                        AspirraSecondaryButton(
                            text = "Create Account",
                            onClick = onRegisterClick,
                            modifier = Modifier.weight(1f),
                            testTag = "welcome_register_button",
                        )
                    }
                }
            }

            if (!isSupabaseConfigured) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Cloud sync is optional. Configure SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets for multi-device accounts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(26.dp))

            AspirraEntrance(index = 4) {
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                    Text(
                        text = "Explore ASPIRRA",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textMuted,
                    )
                    Spacer(Modifier.height(10.dp))
                    val links = listOf(
                        "about" to "About ASPIRRA",
                        "features" to "Features",
                        "how_it_works" to "How It Works",
                        "founder" to "Founder",
                        "faq" to "FAQ",
                        "support" to "Contact & Support",
                        "privacy" to "Privacy Policy",
                        "terms" to "Terms & Conditions",
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        links.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { (key, label) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onOpenPublicPage(key) }
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Early Access Invitation · No fabricated reviews or scores",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ValueChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier) {
    AspirraCard(modifier = modifier, padding = 12.dp, cornerRadius = 14.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun LoginScreen(
    authState: AuthUiState,
    onBack: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onGoRegister: () -> Unit,
    onGoForgot: () -> Unit,
    onContinueOffline: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AspirraSubTopBar(title = "Sign In", subtitle = "Supabase Auth session", onBack = onBack)
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Welcome back",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Access your private JEE preparation workspace. Passwords are verified securely via Supabase Auth and never stored locally.",
                style = MaterialTheme.typography.bodyMedium,
                color = AspirraThemeTokens.colors.textMuted,
            )

            AuthFeedbackBanner(authState)

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email address") },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth().testTag("login_email_input"),
                shape = RoundedCornerShape(14.dp),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showPassword) "Hide password" else "Show password",
                        )
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
                shape = RoundedCornerShape(14.dp),
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onGoForgot) {
                    Text("Forgot password?")
                }
            }

            AspirraPrimaryButton(
                text = if (authState.isLoading) "Signing in…" else "Sign In",
                onClick = { onSignIn(email, password) },
                enabled = !authState.isLoading,
                modifier = Modifier.fillMaxWidth(),
                testTag = "login_submit_button",
            )

            if (authState.isLoading) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            }

            AspirraSecondaryButton(
                text = "Continue in Offline Workspace",
                onClick = onContinueOffline,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.CloudOff,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("New to ASPIRRA?", style = MaterialTheme.typography.bodyMedium, color = AspirraThemeTokens.colors.textMuted)
                TextButton(onClick = onGoRegister) {
                    Text("Create account")
                }
            }
        }
    }
}

@Composable
fun RegisterScreen(
    authState: AuthUiState,
    onBack: () -> Unit,
    onRegister: (String, String, String, String) -> Unit,
    onGoLogin: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AspirraSubTopBar(title = "Create Account", subtitle = "Minimal data required", onBack = onBack)
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Start your preparation",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "No phone number, home address, or date of birth required.",
                style = MaterialTheme.typography.bodyMedium,
                color = AspirraThemeTokens.colors.textMuted,
            )

            AuthFeedbackBanner(authState)

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Display name") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("register_name_input"),
                shape = RoundedCornerShape(14.dp),
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email address") },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth().testTag("register_email_input"),
                shape = RoundedCornerShape(14.dp),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password (8+ characters)") },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Toggle password visibility",
                        )
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("register_password_input"),
                shape = RoundedCornerShape(14.dp),
            )
            OutlinedTextField(
                value = confirm,
                onValueChange = { confirm = it },
                label = { Text("Confirm password") },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("register_confirm_input"),
                shape = RoundedCornerShape(14.dp),
            )

            AspirraPrimaryButton(
                text = if (authState.isLoading) "Creating account…" else "Create Account",
                onClick = { onRegister(fullName, email, password, confirm) },
                enabled = !authState.isLoading,
                modifier = Modifier.fillMaxWidth(),
                testTag = "register_submit_button",
            )

            Text(
                text = "By creating an account, you agree to keep your data private under our Privacy Policy.",
                style = MaterialTheme.typography.bodySmall,
                color = AspirraThemeTokens.colors.textMuted,
                modifier = Modifier
                    .clickable(onClick = onOpenPrivacy)
                    .padding(vertical = 4.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Already have an account?", style = MaterialTheme.typography.bodyMedium, color = AspirraThemeTokens.colors.textMuted)
                TextButton(onClick = onGoLogin) { Text("Sign in") }
            }
        }
    }
}

@Composable
fun ForgotPasswordScreen(
    authState: AuthUiState,
    onBack: () -> Unit,
    onRecover: (String) -> Unit,
) {
    var email by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AspirraSubTopBar(title = "Password Recovery", onBack = onBack)
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Reset your password",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Enter the email associated with your ASPIRRA Supabase account. We'll request a secure reset link.",
                style = MaterialTheme.typography.bodyMedium,
                color = AspirraThemeTokens.colors.textMuted,
            )
            AuthFeedbackBanner(authState)
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email address") },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            AspirraPrimaryButton(
                text = if (authState.isLoading) "Sending…" else "Send Recovery Link",
                onClick = { onRecover(email) },
                enabled = !authState.isLoading,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AuthFeedbackBanner(authState: AuthUiState) {
    val colors = AspirraThemeTokens.colors
    AnimatedVisibility(visible = authState.errorMessage != null || authState.infoMessage != null) {
        val isError = authState.errorMessage != null
        val tint = if (isError) CoralError else colors.success
        val text = authState.errorMessage ?: authState.infoMessage.orEmpty()
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = tint.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircleOutline,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
                Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

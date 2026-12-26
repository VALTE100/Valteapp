package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.data.auth.DEMO_MODE
import com.example.data.repository.LocalValteRepository
import com.example.ui.components.ValteAuthWaveHeader
import com.example.ui.components.ValteGradientButton
import com.example.ui.components.ValteSoftBottomWave
import com.example.ui.theme.ValteErrorContainer
import com.example.ui.theme.ValteErrorRed
import com.example.ui.theme.ValteLavenderBorder
import com.example.ui.theme.ValteLavenderSurface
import com.example.ui.theme.ValtePrimaryPurple
import com.example.ui.theme.ValtePrimaryText
import com.example.ui.theme.ValteSansFamily
import com.example.ui.theme.ValteSecondaryText

@Composable
private fun valteTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    focusedBorderColor = ValtePrimaryPurple,
    unfocusedBorderColor = Color(0xFFE4DFF2),
    focusedTextColor = ValtePrimaryText,
    unfocusedTextColor = ValtePrimaryText,
    cursorColor = ValtePrimaryPurple,
    focusedLeadingIconColor = ValtePrimaryPurple,
    unfocusedLeadingIconColor = ValteSecondaryText,
    focusedTrailingIconColor = ValtePrimaryPurple,
    unfocusedTrailingIconColor = ValteSecondaryText
)

@Composable
private fun DemoAuthNoticeBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = ValteLavenderSurface
    ) {
        Text(
            text = stringResource(R.string.auth_demo_banner),
            style = MaterialTheme.typography.labelMedium,
            color = ValtePrimaryPurple,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun LoginScreen(
    isBusy: Boolean,
    isGoogleBusy: Boolean,
    errorMessage: String?,
    googleErrorMessage: String?,
    loginFailureCount: Int,
    onLogin: (username: String, password: String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onNavigateRegister: () -> Unit,
    onClearError: () -> Unit,
    onClearGoogleError: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep status bar icons crisp white on the purple Login header and restore on leave.
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(view) {
        val window = (view.context as? android.app.Activity)?.window
        val controller = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        val prevLight = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (prevLight != null) {
                controller.isAppearanceLightStatusBars = prevLight
            }
        }
    }

    val reducedMotion = rememberReducedMotionEnabled()

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }

    val passwordFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    // Single light horizontal shake on failed login attempt (transform-only).
    val shakeOffset = remember { androidx.compose.animation.core.Animatable(0f) }
    val shakeDistancePx = with(androidx.compose.ui.platform.LocalDensity.current) { 7.dp.toPx() }
    androidx.compose.runtime.LaunchedEffect(loginFailureCount) {
        if (loginFailureCount > 0 && !reducedMotion) {
            listOf(1f, -1f, 0.6f, -0.6f, 0f).forEach { factor ->
                shakeOffset.animateTo(
                    targetValue = factor * shakeDistancePx,
                    animationSpec = androidx.compose.animation.core.tween(durationMillis = 48)
                )
            }
        }
    }

    val anyLoading = isBusy || isGoogleBusy
    val submitLogin: () -> Unit = {
        focusManager.clearFocus()
        onLogin(username, password)
    }

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(LoginTokens.Background)
    ) {
        val headerHeight = (maxHeight * 0.265f).coerceIn(190.dp, 240.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LoginWaveHeader(
                headerHeight = headerHeight,
                reducedMotion = reducedMotion
            )

            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .weight(1f, fill = true)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Title block (28sp / 700 + 16sp #5B6475)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .loginEntrance(stepIndex = 0, reducedMotion = reducedMotion),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.auth_login_title),
                        fontFamily = com.example.ui.theme.ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        lineHeight = 34.sp,
                        color = LoginTokens.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.auth_login_subtitle),
                        fontFamily = com.example.ui.theme.ValteSansFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 16.sp,
                        color = LoginTokens.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(if (com.example.data.auth.DEMO_MODE) 14.dp else 24.dp))

                // Demo-only pill & autofill button (hidden completely when DEMO_MODE = false)
                if (com.example.data.auth.DEMO_MODE) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .loginEntrance(stepIndex = 1, reducedMotion = reducedMotion),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(percent = 50),
                            color = LoginTokens.Purple600.copy(alpha = 0.10f)
                        ) {
                            Text(
                                text = "Demo mode",
                                fontFamily = com.example.ui.theme.ValteSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = LoginTokens.Purple600,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(enabled = !anyLoading) {
                                    username = LocalValteRepository.DEMO_USERNAME
                                    password = LocalValteRepository.DEMO_PASSWORD
                                    onClearError()
                                    onClearGoogleError()
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("login_use_demo_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Use demo account",
                                fontFamily = com.example.ui.theme.ValteSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = LoginTokens.Purple600
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Email / username floating-label input
                LoginFloatingField(
                    value = username,
                    onValueChange = {
                        username = it
                        if (errorMessage != null) onClearError()
                    },
                    label = "Email or Username",
                    leadingIcon = Icons.Outlined.PersonOutline,
                    leadingIconContentDescription = "Email or username",
                    testTag = "login_username_input",
                    isError = errorMessage != null,
                    enabled = !anyLoading,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Next
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onNext = { passwordFocusRequester.requestFocus() }
                    ),
                    modifier = Modifier
                        .loginEntrance(stepIndex = 2, reducedMotion = reducedMotion)
                        .graphicsLayer { translationX = shakeOffset.value }
                        .semantics {
                            contentType = androidx.compose.ui.autofill.ContentType.Username
                        }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Password floating-label input with eye crossfade
                LoginFloatingField(
                    value = password,
                    onValueChange = {
                        password = it
                        if (errorMessage != null) onClearError()
                    },
                    label = "Password",
                    leadingIcon = Icons.Outlined.Lock,
                    leadingIconContentDescription = "Password",
                    testTag = "login_password_input",
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
                    isError = errorMessage != null,
                    enabled = !anyLoading,
                    visualTransformation = if (passwordVisible) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Go
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onGo = { submitLogin() }
                    ),
                    modifier = Modifier
                        .loginEntrance(stepIndex = 3, reducedMotion = reducedMotion)
                        .focusRequester(passwordFocusRequester)
                        .graphicsLayer { translationX = shakeOffset.value }
                        .semantics {
                            contentType = androidx.compose.ui.autofill.ContentType.Password
                        }
                )

                InlineErrorBanner(
                    message = errorMessage,
                    testTag = "login_email_error_banner"
                )

                // Forgot Password? right-aligned directly under password field (48dp tap area)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .loginEntrance(stepIndex = 4, reducedMotion = reducedMotion),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    TextButton(
                        onClick = { showForgotDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("login_forgot_password_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_forgot_password),
                            fontFamily = com.example.ui.theme.ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = LoginTokens.Purple600
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Gradient pill Login button
                LoginGradientPillButton(
                    text = stringResource(R.string.action_login),
                    isLoading = isBusy,
                    enabled = !isGoogleBusy,
                    onClick = submitLogin,
                    modifier = Modifier.loginEntrance(stepIndex = 5, reducedMotion = reducedMotion),
                    testTag = "login_submit_button"
                )

                // Thin "or" divider with 20dp vertical spacing
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp)
                        .loginEntrance(stepIndex = 6, reducedMotion = reducedMotion),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 1.dp,
                        color = LoginTokens.Divider
                    )
                    Text(
                        text = "or",
                        fontFamily = com.example.ui.theme.ValteSansFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        color = LoginTokens.TextSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    androidx.compose.material3.HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 1.dp,
                        color = LoginTokens.Divider
                    )
                }

                // Sign in with Google button (new)
                GoogleSignInButton(
                    isLoading = isGoogleBusy,
                    enabled = !isBusy,
                    onClick = onGoogleSignIn,
                    modifier = Modifier.loginEntrance(stepIndex = 7, reducedMotion = reducedMotion),
                    testTag = "login_google_button"
                )

                InlineErrorBanner(
                    message = googleErrorMessage,
                    testTag = "login_google_error_banner"
                )

                Spacer(modifier = Modifier.weight(1f))

                // Bottom anchored "New here? Create Account" (24dp above gesture bar)
                Row(
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 24.dp)
                        .loginEntrance(stepIndex = 8, reducedMotion = reducedMotion),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "New here? ",
                        fontFamily = com.example.ui.theme.ValteSansFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        color = LoginTokens.TextSecondary
                    )
                    TextButton(
                        onClick = onNavigateRegister,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("login_create_account_button"),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_create_account),
                            fontFamily = com.example.ui.theme.ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = LoginTokens.Purple600
                        )
                    }
                }
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    text = "Demo Password Reset",
                    style = MaterialTheme.typography.titleMedium,
                    color = LoginTokens.TextPrimary
                )
            },
            text = {
                Text(
                    text = "This prototype uses local demo authentication only. Use ${LocalValteRepository.DEMO_USERNAME} with password ${LocalValteRepository.DEMO_PASSWORD}, or register a new local account.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LoginTokens.TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        username = LocalValteRepository.DEMO_USERNAME
                        password = LocalValteRepository.DEMO_PASSWORD
                        onClearError()
                        onClearGoogleError()
                        showForgotDialog = false
                    }
                ) {
                    Text("Fill Demo Login", color = LoginTokens.Purple600)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("Close", color = LoginTokens.TextSecondary)
                }
            }
        )
    }
}

@Composable
fun RegisterScreen(
    isBusy: Boolean,
    errorMessage: String?,
    onRegister: (fullName: String, username: String, password: String, confirm: String) -> Unit,
    onBackToLogin: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToLogin)

    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val registerCanvas = Color(0xFFF7F5FC)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(registerCanvas)
    ) {
        ValteSoftBottomWave(modifier = Modifier.align(Alignment.BottomCenter))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ValteAuthWaveHeader(bottomColor = registerCanvas)

            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.auth_register_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ValtePrimaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.auth_register_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ValteSecondaryText
                )

                Spacer(modifier = Modifier.height(14.dp))
                DemoAuthNoticeBanner()
                Spacer(modifier = Modifier.height(16.dp))

                if (errorMessage != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = ValteErrorContainer
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = ValteErrorRed,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        if (errorMessage != null) onClearError()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_fullname_input"),
                    placeholder = { Text("Full Name", color = ValteSecondaryText) },
                    leadingIcon = {
                        Icon(Icons.Outlined.PersonOutline, contentDescription = "Full name")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = valteTextFieldColors()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        if (errorMessage != null) onClearError()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_username_input"),
                    placeholder = { Text("Email or Username", color = ValteSecondaryText) },
                    leadingIcon = {
                        Icon(Icons.Outlined.MailOutline, contentDescription = "Email or username")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = valteTextFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        if (errorMessage != null) onClearError()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_password_input"),
                    placeholder = { Text("Password", color = ValteSecondaryText) },
                    leadingIcon = {
                        Icon(Icons.Outlined.Lock, contentDescription = "Password")
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff
                                else Icons.Outlined.Visibility,
                                contentDescription = if (passwordVisible) "Hide password"
                                else "Show password",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = valteTextFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        if (errorMessage != null) onClearError()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_confirm_input"),
                    placeholder = { Text("Confirm Password", color = ValteSecondaryText) },
                    leadingIcon = {
                        Icon(Icons.Outlined.Lock, contentDescription = "Confirm password")
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = valteTextFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )

                Spacer(modifier = Modifier.height(22.dp))

                ValteGradientButton(
                    text = if (isBusy) "Creating account..." else stringResource(R.string.action_register),
                    onClick = { onRegister(fullName, username, password, confirmPassword) },
                    enabled = !isBusy,
                    testTag = "register_submit_button"
                )

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = onBackToLogin,
                    modifier = Modifier.testTag("register_back_to_login_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_back_to_login),
                        style = MaterialTheme.typography.labelLarge,
                        color = ValtePrimaryPurple
                    )
                }
            }
        }
    }
}

package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.BuildConfig
import com.example.domain.ValteUser
import com.example.ui.components.ValteCurvedHeader
import com.example.ui.theme.ValteSansFamily

private object SettingsTokens {
    val Primary = Color(0xFF6D28D9)
    val PrimaryTint = Color(0xFFF3EEFD)
    val Danger = Color(0xFFD93843)
    val DangerTint = Color(0xFFFDEEEF)
    val Canvas = Color(0xFFF7F7FA)
    val Border = Color(0xFFE8E8EF)
    val TextPrimary = Color(0xFF1C1D29)
    val TextSecondary = Color(0xFF5F6475)
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenDeveloperSupport: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    user: ValteUser? = null,
    branchName: String = ""
) {
    BackHandler(onBack = onBack)
    var showLogoutConfirm by remember { mutableStateOf(false) }

    // Keep white status bar icons over the purple curved header.
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLight = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (prevLight != null) {
                controller.isAppearanceLightStatusBars = prevLight
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SettingsTokens.Canvas)
    ) {
        ValteCurvedHeader(
            title = "Settings",
            onBack = onBack,
            bottomColor = SettingsTokens.Canvas
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Text(
                    text = "APPLICATION",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 0.8.sp,
                    color = SettingsTokens.TextSecondary,
                    modifier = Modifier
                        .padding(start = 4.dp, bottom = 10.dp)
                        .semantics { heading() }
                )

                val cardShape = RoundedCornerShape(16.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_developer_support_row"),
                    shape = cardShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, SettingsTokens.Border),
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .clickable(
                                role = Role.Button,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = SettingsTokens.Primary.copy(alpha = 0.14f)),
                                onClick = onOpenDeveloperSupport
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SettingsTokens.PrimaryTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = SettingsTokens.Primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Developer",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = SettingsTokens.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Meet the creator of VALTE",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 13.sp,
                                color = SettingsTokens.TextSecondary
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(percent = 50),
                            color = SettingsTokens.PrimaryTint
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = SettingsTokens.Primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open Developer profile",
                            tint = SettingsTokens.TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "ACCOUNT",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 0.8.sp,
                    color = SettingsTokens.TextSecondary,
                    modifier = Modifier
                        .padding(start = 4.dp, bottom = 10.dp)
                        .semantics { heading() }
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, SettingsTokens.Border),
                    shadowElevation = 0.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (user != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SettingsTokens.PrimaryTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccountCircle,
                                        contentDescription = null,
                                        tint = SettingsTokens.Primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.fullName,
                                        fontFamily = ValteSansFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = SettingsTokens.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (branchName.isNotBlank()) "${user.email} · $branchName" else user.email,
                                        fontFamily = ValteSansFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 12.5.sp,
                                        color = SettingsTokens.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            HorizontalDivider(color = SettingsTokens.Border, thickness = 1.dp)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    role = Role.Button,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = SettingsTokens.Danger.copy(alpha = 0.14f)),
                                    onClick = { showLogoutConfirm = true }
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_sign_out_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SettingsTokens.DangerTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                                    contentDescription = null,
                                    tint = SettingsTokens.Danger,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Log out",
                                    fontFamily = ValteSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = SettingsTokens.Danger
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Sign out of your account",
                                    fontFamily = ValteSansFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 13.sp,
                                    color = SettingsTokens.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = "Log out?",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    color = SettingsTokens.TextPrimary
                )
            },
            text = {
                Text(
                    text = "Your local working cash counts and saved history remain safely stored on this device.",
                    fontFamily = ValteSansFamily,
                    color = SettingsTokens.TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirm = false
                        onSignOut()
                    },
                    modifier = Modifier.testTag("settings_confirm_logout_button")
                ) {
                    Text(
                        text = "Log out",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        color = SettingsTokens.Danger
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text(
                        text = "Cancel",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = SettingsTokens.Primary
                    )
                }
            }
        )
    }
}

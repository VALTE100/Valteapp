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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.BuildConfig
import com.example.ui.components.ValteCurvedHeader
import com.example.ui.theme.ValteSansFamily

private object SettingsTokens {
    val Purple700 = Color(0xFF4F25C8)
    val Purple600 = Color(0xFF6A35E0)
    val Purple500 = Color(0xFF7C3AED)
    val Purple400 = Color(0xFFA855F7)
    val Purple50 = Color(0xFFF4F0FF)
    val Canvas = Color(0xFFF7F5FC)
    val Border = Color(0xFFE6E1F4)
    val TextPrimary = Color(0xFF1F2430)
    val TextSecondary = Color(0xFF5B6475)
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenDeveloperSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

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
                        .padding(start = 4.dp, bottom = 12.dp)
                        .semantics { heading() }
                )

                val cardShape = RoundedCornerShape(20.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 10.dp,
                            shape = cardShape,
                            ambientColor = SettingsTokens.Purple700.copy(alpha = 0.06f),
                            spotColor = SettingsTokens.Purple700.copy(alpha = 0.10f)
                        )
                        .testTag("settings_developer_support_row"),
                    shape = cardShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, SettingsTokens.Border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .clickable(
                                role = Role.Button,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = SettingsTokens.Purple600.copy(alpha = 0.14f)),
                                onClick = onOpenDeveloperSupport
                            )
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    ambientColor = SettingsTokens.Purple700.copy(alpha = 0.24f),
                                    spotColor = SettingsTokens.Purple700.copy(alpha = 0.24f)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            SettingsTokens.Purple700,
                                            SettingsTokens.Purple500,
                                            SettingsTokens.Purple400
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(23.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Developer",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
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
                            color = SettingsTokens.Purple50
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = SettingsTokens.Purple700,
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
            }
        }
    }
}

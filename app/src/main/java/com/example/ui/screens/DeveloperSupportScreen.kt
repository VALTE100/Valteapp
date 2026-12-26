package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.BuildConfig
import com.example.R
import com.example.domain.DeveloperProfile
import com.example.domain.SupportRequestType
import com.example.ui.components.ValteLogoMark
import com.example.ui.theme.ValteSansFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DeveloperSupportScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    // Keep white status bar icons over the top purple wave header.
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

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberDevReducedMotion()

    var copiedPhone by remember { mutableStateOf(false) }
    var copiedEmail by remember { mutableStateOf(false) }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var activeSupportSheet by remember { mutableStateOf<SupportRequestType?>(null) }
    var showAboutSheet by remember { mutableStateOf(false) }

    // One-time subtle ring pulse on first load only.
    val ringPulse = remember { Animatable(1f) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            ringPulse.animateTo(1.045f, tween(380, easing = DevSupportTokens.EntranceEasing))
            ringPulse.animateTo(1f, tween(420, easing = DevSupportTokens.EntranceEasing))
        }
    }

    val showToast: (String) -> Unit = { msg ->
        scope.launch {
            toastMessage = msg
            delay(2200L)
            if (toastMessage == msg) toastMessage = null
        }
    }

    val copyToClipboard: (label: String, text: String) -> Boolean = { label, text ->
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        } catch (_: Exception) {
            false
        }
    }

    val openDialer: () -> Unit = {
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${DeveloperProfile.PHONE}"))
            context.startActivity(intent)
        } catch (_: Exception) {
            copyToClipboard("Phone", DeveloperProfile.PHONE)
            showToast("Could not open dialer. Phone copied instead.")
        }
    }

    val openEmail: (subject: String, body: String?) -> Unit = { subject, body ->
        try {
            val uriBuilder = Uri.parse("mailto:${DeveloperProfile.EMAIL}").buildUpon()
                .appendQueryParameter("subject", subject)
            if (!body.isNullOrBlank()) {
                uriBuilder.appendQueryParameter("body", body)
            }
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = uriBuilder.build()
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            copyToClipboard("Email", DeveloperProfile.EMAIL)
            showToast("Could not open email app. Email copied instead.")
        }
    }

    // Safely resolve drawable with graceful "AG" initials fallback.
    val photoResId = remember(context) {
        context.resources.getIdentifier("ambisa_girma", "drawable", context.packageName)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DevSupportTokens.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top drifting translucent purple wave header
            DevSupportWaveHeader(
                title = "Developer",
                reducedMotion = reducedMotion,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 2. Identity card slightly overlapping the top wave
                DevInfoCard(
                    modifier = Modifier
                        .offset(y = (-42).dp)
                        .devSectionEntrance(0, reducedMotion)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // 112dp circular avatar with 3dp white ring + 1.5dp #7C3AED outer ring
                        Box(
                            modifier = Modifier
                                .size(122.dp)
                                .graphicsLayer {
                                    scaleX = ringPulse.value
                                    scaleY = ringPulse.value
                                }
                                .shadow(
                                    elevation = 12.dp,
                                    shape = CircleShape,
                                    ambientColor = DevSupportTokens.Purple500.copy(alpha = 0.22f),
                                    spotColor = DevSupportTokens.Purple500.copy(alpha = 0.28f)
                                )
                                .clip(CircleShape)
                                .border(1.5.dp, DevSupportTokens.Purple500, CircleShape)
                                .padding(3.dp)
                                .border(3.dp, Color.White, CircleShape)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(DevSupportTokens.Purple50),
                            contentAlignment = Alignment.Center
                        ) {
                            if (photoResId != 0) {
                                Image(
                                    painter = painterResource(id = photoResId),
                                    contentDescription = DeveloperProfile.PHOTO_ALT,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Text(
                                    text = DeveloperProfile.INITIALS,
                                    fontFamily = ValteSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 36.sp,
                                    color = DevSupportTokens.Purple600
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = DeveloperProfile.NAME,
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = DevSupportTokens.TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() }
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = DeveloperProfile.TITLE,
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            color = DevSupportTokens.Purple600,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Surface(
                            modifier = Modifier.height(28.dp),
                            shape = RoundedCornerShape(percent = 50),
                            color = DevSupportTokens.Purple50
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = DeveloperProfile.LABEL,
                                    fontFamily = ValteSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = DevSupportTokens.Purple600
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Exact About Me paragraph 1 inside the card
                        Text(
                            text = DeveloperProfile.ABOUT_PARAGRAPH_1,
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.sp,
                            lineHeight = 24.sp,
                            color = DevSupportTokens.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Exact About Me paragraph 2 directly beneath card (no read-more toggle)
                Text(
                    text = DeveloperProfile.ABOUT_PARAGRAPH_2,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                    lineHeight = 24.sp,
                    color = DevSupportTokens.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .offset(y = (-24).dp)
                        .padding(horizontal = 4.dp)
                        .devSectionEntrance(1, reducedMotion)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 3. My Vision – 2030 highlighted gradient card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .devSectionEntrance(2, reducedMotion)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    DevSupportTokens.Purple700,
                                    DevSupportTokens.Purple500
                                ),
                                start = Offset.Zero,
                                end = Offset(900f, 500f)
                            )
                        )
                ) {
                    // Faint wave overlay at 8% opacity
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val wave = Path().apply {
                            moveTo(0f, h * 0.68f)
                            cubicTo(w * 0.34f, h * 0.48f, w * 0.68f, h * 0.90f, w, h * 0.56f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(wave, color = Color.White.copy(alpha = 0.08f))
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        Text(
                            text = DeveloperProfile.VISION_HEADING,
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Color.White,
                            modifier = Modifier.semantics { heading() }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = DeveloperProfile.VISION_STATEMENT,
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.sp,
                            lineHeight = 24.sp,
                            color = Color.White.copy(alpha = 0.92f)
                        )

                        Spacer(modifier = Modifier.height(18.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.20f), thickness = 1.dp)
                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = DeveloperProfile.VISION_MOTTO,
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            letterSpacing = 1.04.sp,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // 4. My Mission (5 staggered single-column outline icon cards)
                SectionHeader(text = "My Mission")
                val missionIcons = listOf(
                    Icons.Outlined.VerifiedUser,
                    Icons.Outlined.Lightbulb,
                    Icons.AutoMirrored.Outlined.TrendingUp,
                    Icons.Outlined.Public,
                    Icons.Outlined.Group
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DeveloperProfile.MISSIONS.forEachIndexed { idx, mission ->
                        MissionCard(
                            icon = missionIcons[idx],
                            text = mission.text,
                            modifier = Modifier.devSectionEntrance(idx, reducedMotion, staggerMs = 40L)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // 5. Skills and Projects
                SectionHeader(text = "Skills and Projects")
                SkillChipList(skills = DeveloperProfile.SKILLS)
                Spacer(modifier = Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DeveloperProfile.PROJECTS.forEach { project ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = DevSupportTokens.Background,
                            border = BorderStroke(1.dp, DevSupportTokens.Border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(DevSupportTokens.Purple50),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ValteLogoMark(size = 26.dp, lightMode = false)
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = project.name,
                                        fontFamily = ValteSansFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = DevSupportTokens.TextPrimary
                                    )
                                    Text(
                                        text = project.description,
                                        fontFamily = ValteSansFamily,
                                        fontSize = 13.sp,
                                        color = DevSupportTokens.TextSecondary
                                    )
                                }
                                Surface(
                                    modifier = Modifier.height(28.dp),
                                    shape = RoundedCornerShape(percent = 50),
                                    color = DevSupportTokens.Purple50
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = project.status,
                                            fontFamily = ValteSansFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = DevSupportTokens.Purple600
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // 6. Contact Developer (Phone card, Email card, Copy Contact Information)
                SectionHeader(text = "Contact Developer")
                ContactCard(
                    icon = Icons.Outlined.Phone,
                    label = "Phone",
                    value = DeveloperProfile.PHONE,
                    actionLabel = "Call Developer",
                    copyContentDescription = "Copy phone number",
                    isCopied = copiedPhone,
                    useTabularNumerals = true,
                    actionTestTag = "contact_call_developer_button",
                    copyTestTag = "contact_copy_phone_button",
                    onActionClick = openDialer,
                    onCopyClick = {
                        if (copyToClipboard("Phone", DeveloperProfile.PHONE)) {
                            copiedPhone = true
                            showToast("Phone copied")
                            scope.launch {
                                delay(1500L)
                                copiedPhone = false
                            }
                        } else {
                            showToast("Could not copy phone number")
                        }
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                ContactCard(
                    icon = Icons.Outlined.Email,
                    label = "Email",
                    value = DeveloperProfile.EMAIL,
                    actionLabel = "Send Email",
                    copyContentDescription = "Copy email address",
                    isCopied = copiedEmail,
                    useTabularNumerals = false,
                    actionTestTag = "contact_send_email_button",
                    copyTestTag = "contact_copy_email_button",
                    onActionClick = { openEmail("VALTE Inquiry", null) },
                    onCopyClick = {
                        if (copyToClipboard("Email", DeveloperProfile.EMAIL)) {
                            copiedEmail = true
                            showToast("Email copied")
                            scope.launch {
                                delay(1500L)
                                copiedEmail = false
                            }
                        } else {
                            showToast("Could not copy email address")
                        }
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("contact_copy_all_button"),
                    shape = RoundedCornerShape(percent = 50),
                    color = DevSupportTokens.Background,
                    border = BorderStroke(1.5.dp, DevSupportTokens.Purple600)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(percent = 50))
                            .clickable(
                                role = Role.Button,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = DevSupportTokens.Purple600.copy(alpha = 0.14f))
                            ) {
                                if (copyToClipboard("Developer Contact", DeveloperProfile.FULL_CONTACT_TEXT)) {
                                    showToast("Contact information copied")
                                } else {
                                    showToast("Could not copy contact information")
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Copy Contact Information",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = DevSupportTokens.Purple600
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // 7. Technical Support (grouped 4-row card)
                SectionHeader(text = "Technical Support")
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = DevSupportTokens.Background,
                    border = BorderStroke(1.dp, DevSupportTokens.Border)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SupportRow(
                            icon = Icons.Outlined.ErrorOutline,
                            title = SupportRequestType.PROBLEM_REPORT.title,
                            subtitle = SupportRequestType.PROBLEM_REPORT.subtitle,
                            showDivider = true,
                            testTag = "support_problem_row",
                            onClick = { activeSupportSheet = SupportRequestType.PROBLEM_REPORT }
                        )
                        SupportRow(
                            icon = Icons.Outlined.SupportAgent,
                            title = SupportRequestType.TECHNICAL_SUPPORT.title,
                            subtitle = SupportRequestType.TECHNICAL_SUPPORT.subtitle,
                            showDivider = true,
                            testTag = "support_request_row",
                            onClick = { activeSupportSheet = SupportRequestType.TECHNICAL_SUPPORT }
                        )
                        SupportRow(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            title = SupportRequestType.FEEDBACK.title,
                            subtitle = SupportRequestType.FEEDBACK.subtitle,
                            showDivider = true,
                            testTag = "support_feedback_row",
                            onClick = { activeSupportSheet = SupportRequestType.FEEDBACK }
                        )
                        SupportRow(
                            icon = Icons.Outlined.Info,
                            title = "About VALTE",
                            subtitle = "Version and app information",
                            showDivider = false,
                            testTag = "support_about_row",
                            onClick = { showAboutSheet = true }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // 8. App Information Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = DeveloperProfile.PRODUCT,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = DevSupportTokens.TextSecondary
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                        fontFamily = ValteSansFamily,
                        fontSize = 13.sp,
                        color = DevSupportTokens.TextSecondary
                    )
                    Text(
                        text = "Developed by ${DeveloperProfile.NAME}",
                        fontFamily = ValteSansFamily,
                        fontSize = 13.sp,
                        color = DevSupportTokens.TextSecondary
                    )
                }
            }
        }

        // Slide-up live-region Toast notification
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = slideInVertically(
                animationSpec = tween(200, easing = DevSupportTokens.EntranceEasing),
                initialOffsetY = { it }
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                animationSpec = tween(180),
                targetOffsetY = { it }
            ) + fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DevSupportTokens.TextPrimary,
                shadowElevation = 8.dp,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            ) {
                Text(
                    text = toastMessage.orEmpty(),
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                )
            }
        }
    }

    activeSupportSheet?.let { type ->
        SupportFormBottomSheet(
            type = type,
            onDismiss = { activeSupportSheet = null },
            onSend = { subject, userMessage ->
                activeSupportSheet = null
                val footer = buildString {
                    append("\n\n---\n")
                    append("App version: ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})\n")
                    append("Platform: Android ${Build.VERSION.RELEASE}\n")
                    append("Screen size: ${configuration.screenWidthDp}x${configuration.screenHeightDp} dp")
                }
                openEmail(subject, userMessage + footer)
            }
        )
    }

    if (showAboutSheet) {
        AboutValteBottomSheet(onDismiss = { showAboutSheet = false })
    }
}

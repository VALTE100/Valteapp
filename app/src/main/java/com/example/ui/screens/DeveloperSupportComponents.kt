package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.domain.DeveloperProfile
import com.example.domain.SupportRequestType
import com.example.ui.components.ValteLogoMark
import com.example.ui.theme.ValteSansFamily
import kotlinx.coroutines.delay

internal object DevSupportTokens {
    val Purple700 = Color(0xFF4F25C8)
    val Purple600 = Color(0xFF6A35E0)
    val Purple500 = Color(0xFF7C3AED)
    val Purple400 = Color(0xFFA855F7)
    val Purple50 = Color(0xFFF4F0FF)

    val Background = Color(0xFFFFFFFF)
    val Border = Color(0xFFECE9F5)
    val TextPrimary = Color(0xFF1F2430)
    val TextSecondary = Color(0xFF5B6475)
    val Success = Color(0xFF18B89A)
    val SuccessLight = Color(0xFFE8F8F3)
    val Error = Color(0xFFE65B62)

    val EntranceEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
}

@Composable
internal fun rememberDevReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
internal fun Modifier.devSectionEntrance(
    stepIndex: Int,
    reducedMotion: Boolean,
    staggerMs: Long = 60L
): Modifier {
    if (reducedMotion) return this
    val progress = remember { Animatable(0f) }
    val slideOffsetPx = with(LocalDensity.current) { 12.dp.toPx() }
    LaunchedEffect(Unit) {
        delay(stepIndex * staggerMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 350, easing = DevSupportTokens.EntranceEasing)
        )
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * slideOffsetPx
    }
}

@Composable
internal fun DevSupportWaveHeader(
    title: String,
    reducedMotion: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val headerHeight = statusTop + 132.dp

    val waveDrift = if (reducedMotion) {
        0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "dev_header_wave")
        val value by infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 24_000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dev_wave_drift"
        )
        value
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(headerHeight)
            .background(DevSupportTokens.Background)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val dx = waveDrift * w * 0.03f

            // Back translucent wave (8% opacity)
            val backWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.90f)
                cubicTo(
                    w * 0.68f + dx, h * 1.05f,
                    w * 0.30f - dx, h * 0.72f,
                    0f, h * 0.94f
                )
                close()
            }
            drawPath(backWave, color = DevSupportTokens.Purple500.copy(alpha = 0.08f))

            // Second translucent wave (12% opacity)
            val midWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.85f)
                cubicTo(
                    w * 0.72f - dx * 0.7f, h * 0.99f,
                    w * 0.28f + dx * 0.7f, h * 0.68f,
                    0f, h * 0.88f
                )
                close()
            }
            drawPath(midWave, color = DevSupportTokens.Purple400.copy(alpha = 0.12f))

            // Main purple gradient wave
            val mainWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.78f)
                cubicTo(
                    w * 0.70f + dx * 0.5f, h * 0.96f,
                    w * 0.28f - dx * 0.5f, h * 0.62f,
                    0f, h * 0.84f
                )
                close()
            }
            drawPath(
                path = mainWave,
                brush = Brush.linearGradient(
                    colors = listOf(
                        DevSupportTokens.Purple700,
                        DevSupportTokens.Purple600,
                        DevSupportTokens.Purple500,
                        DevSupportTokens.Purple400
                    ),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = w * 0.38f,
                center = Offset(w * 0.90f, h * 0.14f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusTop + 6.dp, start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("developer_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Text(
                text = title,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Color.White,
                modifier = Modifier.semantics { heading() }
            )
        }
    }
}

@Composable
internal fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        fontFamily = ValteSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 0.78.sp,
        color = DevSupportTokens.TextSecondary,
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .semantics { heading() }
    )
}

@Composable
internal fun DevInfoCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = DevSupportTokens.Purple700.copy(alpha = 0.06f),
                spotColor = DevSupportTokens.Purple700.copy(alpha = 0.08f)
            ),
        shape = shape,
        color = DevSupportTokens.Background,
        border = BorderStroke(1.dp, DevSupportTokens.Border),
        content = content
    )
}

@Composable
internal fun MissionCard(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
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
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = DevSupportTokens.Purple600,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = text,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                color = DevSupportTokens.TextPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SkillChipList(
    skills: List<String>,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        skills.forEach { skill ->
            Surface(
                modifier = Modifier.height(36.dp),
                shape = RoundedCornerShape(percent = 50),
                color = DevSupportTokens.Purple50
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = skill,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = DevSupportTokens.Purple600,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun ContactCard(
    icon: ImageVector,
    label: String,
    value: String,
    actionLabel: String,
    copyContentDescription: String,
    isCopied: Boolean,
    useTabularNumerals: Boolean,
    actionTestTag: String,
    copyTestTag: String,
    onActionClick: () -> Unit,
    onCopyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    val copyBg by animateColorAsState(
        targetValue = if (isCopied) DevSupportTokens.SuccessLight else DevSupportTokens.Purple50,
        animationSpec = tween(180),
        label = "copy_btn_bg"
    )
    val copyTint by animateColorAsState(
        targetValue = if (isCopied) DevSupportTokens.Success else DevSupportTokens.Purple600,
        animationSpec = tween(180),
        label = "copy_btn_tint"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = DevSupportTokens.Purple700.copy(alpha = 0.05f),
                spotColor = DevSupportTokens.Purple700.copy(alpha = 0.08f)
            ),
        shape = shape,
        color = DevSupportTokens.Background,
        border = BorderStroke(1.dp, DevSupportTokens.Border)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DevSupportTokens.Purple50),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = DevSupportTokens.Purple600,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = DevSupportTokens.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = value,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = DevSupportTokens.TextPrimary,
                        maxLines = 1,
                        style = if (useTabularNumerals) {
                            TextStyle(fontFeatureSettings = "tnum")
                        } else {
                            TextStyle.Default
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DevGradientPillButton(
                    text = actionLabel,
                    onClick = onActionClick,
                    testTag = actionTestTag,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onCopyClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(copyBg)
                        .semantics { contentDescription = copyContentDescription }
                        .testTag(copyTestTag)
                ) {
                    Icon(
                        imageVector = if (isCopied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                        contentDescription = if (isCopied) "Copied" else copyContentDescription,
                        tint = copyTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun DevGradientPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(120),
        label = "dev_pill_scale"
    )
    val shape = RoundedCornerShape(percent = 50)

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                brush = if (enabled) {
                    Brush.linearGradient(
                        colors = listOf(
                            DevSupportTokens.Purple700,
                            DevSupportTokens.Purple500,
                            DevSupportTokens.Purple400
                        ),
                        start = Offset.Zero,
                        end = Offset(600f, 180f)
                    )
                } else {
                    Brush.horizontalGradient(
                        listOf(DevSupportTokens.Border, DevSupportTokens.Border)
                    )
                }
            )
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = if (enabled) Color.White else DevSupportTokens.TextSecondary.copy(alpha = 0.6f),
            maxLines = 1
        )
    }
}

@Composable
internal fun SupportRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    showDivider: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = DevSupportTokens.Purple600.copy(alpha = 0.12f)),
                    onClick = onClick
                )
                .padding(horizontal = 16.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DevSupportTokens.Purple50),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = DevSupportTokens.Purple600,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = DevSupportTokens.TextPrimary,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    color = DevSupportTokens.TextSecondary,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = DevSupportTokens.TextSecondary
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 1.dp,
                color = DevSupportTokens.Border
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SupportFormBottomSheet(
    type: SupportRequestType,
    onDismiss: () -> Unit,
    onSend: (subject: String, message: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var message by remember(type) { mutableStateOf("") }
    var showError by remember(type) { mutableStateOf(false) }
    val maxChars = 500

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = DevSupportTokens.Background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = type.title,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = DevSupportTokens.TextPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = type.subtitle,
                fontFamily = ValteSansFamily,
                fontSize = 14.sp,
                color = DevSupportTokens.TextSecondary
            )

            Spacer(modifier = Modifier.height(18.dp))

            OutlinedTextField(
                value = type.emailSubject,
                onValueChange = {},
                readOnly = true,
                label = { Text("Subject") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DevSupportTokens.Purple500,
                    unfocusedBorderColor = DevSupportTokens.Border,
                    focusedTextColor = DevSupportTokens.TextPrimary,
                    unfocusedTextColor = DevSupportTokens.TextPrimary,
                    disabledBorderColor = DevSupportTokens.Border
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = message,
                onValueChange = { incoming ->
                    message = incoming.take(maxChars)
                    if (showError && message.isNotBlank()) showError = false
                },
                label = { Text("Message") },
                placeholder = { Text("Describe details here...") },
                minLines = 4,
                maxLines = 6,
                isError = showError,
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (showError) "Please enter a message before sending." else "No financial data is attached.",
                            color = if (showError) DevSupportTokens.Error else DevSupportTokens.TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                        Text(
                            text = "${message.length}/$maxChars",
                            color = DevSupportTokens.TextSecondary,
                            fontSize = 12.sp,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DevSupportTokens.Purple500,
                    unfocusedBorderColor = DevSupportTokens.Border,
                    errorBorderColor = DevSupportTokens.Error,
                    cursorColor = DevSupportTokens.Purple600
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("support_message_input")
            )

            Spacer(modifier = Modifier.height(18.dp))

            DevGradientPillButton(
                text = "Send via Email",
                height = 52.dp,
                testTag = "support_send_email_button",
                onClick = {
                    if (message.trim().isEmpty()) {
                        showError = true
                    } else {
                        onSend(type.emailSubject, message.trim())
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AboutValteBottomSheet(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = DevSupportTokens.Background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(DevSupportTokens.Purple50),
                contentAlignment = Alignment.Center
            ) {
                ValteLogoMark(size = 38.dp, lightMode = false)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "VALTE",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = DevSupportTokens.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Cash Management App",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                color = DevSupportTokens.Purple600
            )

            Spacer(modifier = Modifier.height(20.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = DevSupportTokens.Purple50
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AboutRow(label = "Version", value = BuildConfig.VERSION_NAME)
                    HorizontalDivider(color = DevSupportTokens.Border)
                    AboutRow(label = "Build", value = BuildConfig.VERSION_CODE.toString())
                    HorizontalDivider(color = DevSupportTokens.Border)
                    AboutRow(label = "Developer", value = "Developed by ${DeveloperProfile.NAME}")
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                fontFamily = ValteSansFamily,
                fontSize = 13.sp,
                color = DevSupportTokens.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontSize = 14.sp,
            color = DevSupportTokens.TextSecondary
        )
        Text(
            text = value,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = DevSupportTokens.TextPrimary,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

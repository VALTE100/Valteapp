package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ValteLogoMark
import com.example.ui.theme.ValteSansFamily
import kotlinx.coroutines.delay

// Scoped strictly to Login screen polish so other screens remain untouched.
internal object LoginTokens {
    val Purple700 = Color(0xFF5B21B6)
    val Purple600 = Color(0xFF6D28D9)
    val Purple500 = Color(0xFF6D28D9)
    val Purple400 = Color(0xFF8B5CF6)

    val Background = Color(0xFFFFFFFF)
    val Border = Color(0xFFDDE0E7)
    val Divider = Color(0xFFE5E7EB)
    val GoogleBorder = Color(0xFFD5D9E2)
    val GooglePressedBg = Color(0xFFF7F7FA)

    val TextPrimary = Color(0xFF161822)
    val TextSecondary = Color(0xFF5F6475)

    val Red = Color(0xFFD93843)
    val RedLight = Color(0xFFFDEEEF)

    val EntranceEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
}

@Composable
internal fun rememberReducedMotionEnabled(): Boolean {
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

/**
 * Staggered entrance animation (fade + 12dp upward translate, 60ms stagger, 350ms duration).
 * Uses graphicsLayer transform + alpha only. Respects system reduced-motion.
 */
@Composable
internal fun Modifier.loginEntrance(
    stepIndex: Int,
    reducedMotion: Boolean
): Modifier {
    if (reducedMotion) return this
    val progress = remember { Animatable(0f) }
    val slideOffsetPx = with(LocalDensity.current) { 12.dp.toPx() }
    LaunchedEffect(Unit) {
        delay(stepIndex * 60L)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 350, easing = LoginTokens.EntranceEasing)
        )
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * slideOffsetPx
    }
}

/**
 * Clean, minimalist fintech purple brand header for the Login screen.
 * Solid VALTE purple with a gentle bottom arc and crisp logo lockup — zero decorative dots or rings.
 */
@Composable
internal fun LoginWaveHeader(
    headerHeight: Dp,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(headerHeight)
            .background(LoginTokens.Background)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val curvePath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h - 18.dp.toPx())
                quadraticTo(
                    w * 0.5f, h + 6.dp.toPx(),
                    0f, h - 18.dp.toPx()
                )
                close()
            }
            drawPath(path = curvePath, color = LoginTokens.Purple600)
        }

        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = statusTop * 0.6f, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            ValteLogoMark(size = 30.dp, lightMode = true)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Valte",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = (-0.4).sp,
                color = Color.White
            )
        }
    }
}

/**
 * Polished 56dp rounded-16 white input with soft purple shadow, floating animated label,
 * 3dp 20%-opacity purple focus ring, 70%-opacity leading icon, and optional smooth eye toggle.
 */
@Composable
internal fun LoginFloatingField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector,
    leadingIconContentDescription: String,
    modifier: Modifier = Modifier,
    testTag: String,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val floated = isFocused || value.isNotEmpty()

    val labelSize by animateFloatAsState(
        targetValue = if (floated) 11.5f else 15f,
        animationSpec = tween(durationMillis = 180, easing = LoginTokens.EntranceEasing),
        label = "floating_label_size"
    )
    val labelOffsetY by animateDpAsState(
        targetValue = if (floated) (-11).dp else 0.dp,
        animationSpec = tween(durationMillis = 180, easing = LoginTokens.EntranceEasing),
        label = "floating_label_y"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> LoginTokens.Red
            isFocused -> LoginTokens.Purple500
            else -> LoginTokens.Border
        },
        animationSpec = tween(durationMillis = 160),
        label = "field_border_color"
    )
    val labelColor by animateColorAsState(
        targetValue = when {
            isError -> LoginTokens.Red
            isFocused -> LoginTokens.Purple600
            else -> LoginTokens.TextSecondary
        },
        animationSpec = tween(durationMillis = 160),
        label = "field_label_color"
    )

    val innerShape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(innerShape)
            .background(LoginTokens.Background)
            .border(
                width = if (isFocused || isError) 1.5.dp else 1.dp,
                color = borderColor,
                shape = innerShape
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = if (isPassword) 2.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = leadingIconContentDescription,
                tint = if (isFocused) LoginTokens.Purple600 else LoginTokens.TextSecondary,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = label,
                        fontFamily = ValteSansFamily,
                        fontWeight = if (floated) FontWeight.Medium else FontWeight.Normal,
                        fontSize = labelSize.sp,
                        color = labelColor,
                        maxLines = 1,
                        modifier = Modifier.graphicsLayer {
                            translationY = labelOffsetY.toPx()
                        }
                    )

                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (floated) 14.dp else 0.dp)
                            .testTag(testTag)
                            .semantics { contentDescription = label },
                        enabled = enabled,
                        singleLine = true,
                        interactionSource = interactionSource,
                        visualTransformation = visualTransformation,
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        cursorBrush = SolidColor(LoginTokens.Purple600),
                        textStyle = TextStyle(
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            color = LoginTokens.TextPrimary
                        )
                    )
                }

                    if (isPassword && onTogglePasswordVisibility != null) {
                        IconButton(
                            onClick = onTogglePasswordVisibility,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("login_password_toggle")
                        ) {
                            Crossfade(
                                targetState = passwordVisible,
                                animationSpec = tween(180),
                                label = "eye_icon_crossfade"
                            ) { visible ->
                                Icon(
                                    imageVector = if (visible) Icons.Outlined.VisibilityOff
                                    else Icons.Outlined.Visibility,
                                    contentDescription = if (visible) "Hide password" else "Show password",
                                    tint = LoginTokens.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

/**
 * Full-width gradient pill Login button with 56dp height, soft purple shadow,
 * 0.97 press scale, ripple, and inline spinner during loading.
 */
@Composable
internal fun LoginGradientPillButton(
    text: String,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "login_submit_button"
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !isLoading) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "login_button_scale"
    )
    val shape = RoundedCornerShape(12.dp)
    val interactive = enabled && !isLoading

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                if (enabled) LoginTokens.Purple600
                else LoginTokens.Purple600.copy(alpha = 0.42f)
            )
            .clickable(
                enabled = interactive,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(
            targetState = isLoading,
            animationSpec = tween(160),
            label = "login_btn_content"
        ) { loading ->
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.4.dp,
                    color = Color.White
                )
            } else {
                Text(
                    text = text,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Full-width Sign in with Google button (white fill, 1.5dp #DADCE0 border,
 * official multicolour G logo, pressed #F6F5FB + scale 0.97, loading spinner + "Connecting...").
 */
@Composable
internal fun GoogleSignInButton(
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "login_google_button"
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !isLoading) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "google_button_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (pressed && enabled) LoginTokens.GooglePressedBg else LoginTokens.Background,
        animationSpec = tween(durationMillis = 100),
        label = "google_button_bg"
    )
    val shape = RoundedCornerShape(12.dp)
    val interactive = enabled && !isLoading

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled || isLoading) 1f else 0.55f
            }
            .clip(shape)
            .clickable(
                enabled = interactive,
                interactionSource = interactionSource,
                indication = ripple(color = LoginTokens.Purple500),
                onClick = onClick
            )
            .testTag(testTag),
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.dp, LoginTokens.GoogleBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Crossfade(
                targetState = isLoading,
                animationSpec = tween(160),
                label = "google_btn_icon"
            ) { loading ->
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.2.dp,
                        color = LoginTokens.Purple600
                    )
                } else {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_google_g),
                        contentDescription = "Google logo",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = if (isLoading) "Connecting..." else "Sign in with Google",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = LoginTokens.TextPrimary
            )
        }
    }
}

@Composable
internal fun InlineErrorBanner(
    message: String?,
    modifier: Modifier = Modifier,
    testTag: String = "login_error_banner"
) {
    AnimatedVisibility(
        visible = message != null,
        enter = expandVertically(tween(200, easing = LoginTokens.EntranceEasing)) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(160)) + fadeOut(tween(140)),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag(testTag),
            shape = RoundedCornerShape(12.dp),
            color = LoginTokens.RedLight
        ) {
            Text(
                text = message.orEmpty(),
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = LoginTokens.Red,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
            )
        }
    }
}

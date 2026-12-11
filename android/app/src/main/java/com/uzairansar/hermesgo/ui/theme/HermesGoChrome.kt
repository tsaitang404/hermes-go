package com.uzairansar.hermesgo.ui.theme

import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.uzairansar.hermesgo.R
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

object HermesGoColors {
    val Gold = Color(0xFFE8A030)
    val HeaderGold = Color(0xFFFFD700)
    val GoldBright = Color(0xFFFFC24A)
    val AccentBlue = Color(0xFF007AFF)
    val AccentBlueDark = Color(0xFF0A84FF)
    val Ink = Color(0xFF09090B)
    val Paper = Color(0xFFFBFBFD)
    val SystemGray6Light = Color(0xFFF2F2F7)
    val SystemGray5Light = Color(0xFFE5E5EA)
    val SecondarySystemLight = Color(0xFFF2F2F7)
    val SecondarySystemDark = Color(0xFF1C1C1E)
    val TertiarySystemDark = Color(0xFF2C2C2E)
    val SoftLineLight = Color(0x1F000000)
    val SoftLineDark = Color(0x2EFFFFFF)
}

enum class HermesGoSurfaceLevel {
    Base,
    Raised,
    Floating,
}

@Immutable
data class HermesGoSurfaceTokens(
    val background: Color,
    val base: Color,
    val raised: Color,
    val floating: Color,
    val glassTint: Color,
    val glassBorder: Color,
    val glassShadow: Color,
    val fallbackScrimAlpha: Float,
)

internal val LightHermesGoSurfaceTokens = HermesGoSurfaceTokens(
    background = Color(0xFFF2F2F7),
    base = Color(0xFFF2F2F7),
    raised = Color(0xFFFAFAFC),
    floating = Color(0xFFFFFFFF),
    glassTint = Color(0x8AFFFFFF),
    glassBorder = Color(0x16000000),
    glassShadow = Color(0x24000000),
    fallbackScrimAlpha = 0.86f,
)

internal val DarkHermesGoSurfaceTokens = HermesGoSurfaceTokens(
    background = Color.Black,
    base = Color(0xFF08090A),
    raised = Color(0xFF111214),
    floating = Color(0xFF17191C),
    glassTint = Color(0x16FFFFFF),
    glassBorder = Color(0x18FFFFFF),
    glassShadow = Color(0xB3000000),
    fallbackScrimAlpha = 0.80f,
)

val LocalHermesGoSurfaceTokens = staticCompositionLocalOf { DarkHermesGoSurfaceTokens }
val LocalHermesGoHazeState = staticCompositionLocalOf<HazeState?> { null }

object HermesGoGlassTokens {
    val BaseBlurRadius: Dp = 18.dp
    val RaisedBlurRadius: Dp = 21.dp
    val FloatingBlurRadius: Dp = 24.dp
    val ShadowElevation: Dp = 18.dp
    val BorderWidth: Dp = 0.6.dp
    const val NoiseFactor: Float = 0.06f
}

val HermesGoCardShape: RoundedCornerShape = RoundedCornerShape(12.dp)
val HermesGoGlassShape: RoundedCornerShape = RoundedCornerShape(22.dp)
val HermesGoPillShape: RoundedCornerShape = RoundedCornerShape(999.dp)
private const val HermesLogoAspectRatio = 643f / 185f
val LocalHermesGoHapticsEnabled = staticCompositionLocalOf { true }

@Composable
fun HermesHeaderLogo(
    modifier: Modifier = Modifier,
    tint: Color = HermesGoColors.HeaderGold,
) {
    Box(
        modifier = modifier
            .aspectRatio(HermesLogoAspectRatio)
            .semantics { contentDescription = "HERMES GO" },
    ) {
        Image(
            painter = painterResource(R.drawable.hermes_fill_mask),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(tint),
        )
        Image(
            painter = painterResource(R.drawable.hermes_shading_overlay),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
        Image(
            painter = painterResource(R.drawable.hermes_highlight),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
        Image(
            painter = painterResource(R.drawable.hermes_outline_shadow),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
fun hermesgoBackgroundColor(): Color = LocalHermesGoSurfaceTokens.current.background

@Composable
fun hermesgoSurfaceColor(level: HermesGoSurfaceLevel): Color =
    LocalHermesGoSurfaceTokens.current.colorFor(level)

@Composable
fun Modifier.hermesgoHazeSource(
    zIndex: Float = 0f,
    key: Any? = null,
): Modifier {
    val state = LocalHermesGoHazeState.current ?: return this
    return hazeSource(state = state, zIndex = zIndex, key = key)
}

@Composable
fun Modifier.hermesgoGlass(
    shape: Shape = HermesGoGlassShape,
    castsShadow: Boolean = true,
    surfaceLevel: HermesGoSurfaceLevel = if (castsShadow) HermesGoSurfaceLevel.Floating else HermesGoSurfaceLevel.Raised,
    tintEnabled: Boolean = true,
    drawsBorder: Boolean = true,
    noiseFactor: Float = HermesGoGlassTokens.NoiseFactor,
    blurRadius: Dp? = null,
): Modifier {
    val state = LocalHermesGoHazeState.current
    val tokens = LocalHermesGoSurfaceTokens.current
    val surfaceColor = tokens.colorFor(surfaceLevel)
    val glassTint = remember(tokens, surfaceLevel) {
        tokens.glassTint.copy(
            alpha = (tokens.glassTint.alpha * surfaceLevel.tintAlphaMultiplier).coerceAtMost(1f),
        )
    }
    val hazeStyle = remember(tokens, surfaceLevel, tintEnabled, glassTint, noiseFactor, blurRadius) {
        HazeStyle(
            backgroundColor = tokens.background,
            tint = if (tintEnabled) HazeTint(glassTint) else HazeTint(Color.Transparent),
            blurRadius = blurRadius ?: surfaceLevel.blurRadius,
            noiseFactor = noiseFactor,
            fallbackTint = HazeTint(surfaceColor.copy(alpha = tokens.fallbackScrimAlpha)),
        )
    }
    val base = if (castsShadow) {
        shadow(
            elevation = HermesGoGlassTokens.ShadowElevation,
            shape = shape,
            ambientColor = tokens.glassShadow,
            spotColor = tokens.glassShadow,
        )
    } else {
        this
    }
    val clipped = base.clip(shape)
    val glass = if (state != null) {
        clipped.hazeEffect(state = state, style = hazeStyle)
    } else {
        clipped
            .background(surfaceColor.copy(alpha = tokens.fallbackScrimAlpha))
            .then(if (tintEnabled) Modifier.background(glassTint) else Modifier)
    }
    return if (drawsBorder) {
        glass.border(HermesGoGlassTokens.BorderWidth, tokens.glassBorder, shape)
    } else {
        glass
    }
}

@Composable
fun Modifier.hermesgoHairline(shape: Shape = HermesGoCardShape): Modifier {
    return border(
        width = HermesGoGlassTokens.BorderWidth,
        color = LocalHermesGoSurfaceTokens.current.glassBorder,
        shape = shape,
    )
}

private fun HermesGoSurfaceTokens.colorFor(level: HermesGoSurfaceLevel): Color = when (level) {
    HermesGoSurfaceLevel.Base -> base
    HermesGoSurfaceLevel.Raised -> raised
    HermesGoSurfaceLevel.Floating -> floating
}

private val HermesGoSurfaceLevel.blurRadius: Dp
    get() = when (this) {
        HermesGoSurfaceLevel.Base -> HermesGoGlassTokens.BaseBlurRadius
        HermesGoSurfaceLevel.Raised -> HermesGoGlassTokens.RaisedBlurRadius
        HermesGoSurfaceLevel.Floating -> HermesGoGlassTokens.FloatingBlurRadius
    }

private val HermesGoSurfaceLevel.tintAlphaMultiplier: Float
    get() = when (this) {
        HermesGoSurfaceLevel.Base -> 0.82f
        HermesGoSurfaceLevel.Raised -> 1f
        HermesGoSurfaceLevel.Floating -> 1.22f
    }

@Composable
fun hermesgoPrimaryActionContainerColor(
    enabled: Boolean = true,
    tintColor: Color? = null,
): Color {
    if (enabled && tintColor != null) return tintColor
    val dark = isSystemInDarkTheme()
    val base = if (dark) Color.White else Color.Black
    return if (enabled) base else base.copy(alpha = 0.14f)
}

@Composable
fun hermesgoPrimaryActionContentColor(
    enabled: Boolean = true,
    tintColor: Color? = null,
): Color {
    if (enabled && tintColor != null) return primaryActionContentColorFor(tintColor)
    val dark = isSystemInDarkTheme()
    return if (enabled) {
        if (dark) Color.Black else Color.White
    } else {
        MaterialTheme.colorScheme.secondary
    }
}

@Composable
fun HermesGoPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = false,
    filledContainerColor: Color? = null,
    filledContentColor: Color? = null,
    outlinedContainerColor: Color? = null,
    outlinedContentColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    leading: (@Composable RowScope.() -> Unit)? = null,
) {
    val view = LocalView.current
    val hapticsEnabled = LocalHermesGoHapticsEnabled.current
    val hapticClick = {
        if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        onClick()
    }
    val filledContainer = filledContainerColor ?: MaterialTheme.colorScheme.primary
    val filledContent = filledContentColor ?: MaterialTheme.colorScheme.onPrimary
    val outlinedContent = outlinedContentColor ?: MaterialTheme.colorScheme.onSurface

    if (filled) {
        androidx.compose.material3.Button(
            onClick = hapticClick,
            enabled = enabled,
            modifier = modifier.defaultMinSize(minHeight = 0.dp),
            shape = HermesGoPillShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = filledContainer,
                contentColor = filledContent,
            ),
            contentPadding = contentPadding,
        ) {
            if (leading != null) leading()
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    } else {
        val outlinedModifier = if (outlinedContainerColor == null) {
            modifier.hermesgoGlass(
                shape = HermesGoPillShape,
                castsShadow = false,
                surfaceLevel = HermesGoSurfaceLevel.Raised,
            )
        } else {
            modifier
                .clip(HermesGoPillShape)
                .background(outlinedContainerColor)
                .hermesgoHairline(HermesGoPillShape)
        }
        OutlinedButton(
            onClick = hapticClick,
            enabled = enabled,
            modifier = outlinedModifier.defaultMinSize(minHeight = 0.dp),
            shape = HermesGoPillShape,
            border = null,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.Transparent,
                contentColor = outlinedContent,
            ),
            contentPadding = contentPadding,
        ) {
            if (leading != null) leading()
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun HermesGoSelectorPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes leadingIcon: Int? = null,
    minWidth: Dp? = null,
    maxWidth: Dp? = null,
    lineLimit: Int = 1,
    glassed: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
) {
    val view = LocalView.current
    val hapticsEnabled = LocalHermesGoHapticsEnabled.current
    val content = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 0.82f else 0.42f)
    val shape = HermesGoPillShape
    val baseModifier = modifier
        .widthIn(
            min = minWidth ?: Dp.Unspecified,
            max = maxWidth ?: Dp.Unspecified,
        )
        .defaultMinSize(minWidth = 0.dp, minHeight = 0.dp)
        .semantics { contentDescription = label }
        .clip(shape)
    val styledModifier = if (glassed) {
        baseModifier.hermesgoGlass(
            shape = shape,
            castsShadow = false,
            surfaceLevel = HermesGoSurfaceLevel.Raised,
        )
    } else {
        baseModifier
    }

    TextButton(
        onClick = {
            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onClick()
        },
        enabled = enabled,
        modifier = styledModifier,
        shape = shape,
        contentPadding = contentPadding,
        colors = ButtonDefaults.textButtonColors(
            contentColor = content,
            disabledContentColor = content,
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
        ),
    ) {
        if (leadingIcon != null) {
            Image(
                painter = painterResource(leadingIcon),
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                colorFilter = ColorFilter.tint(content),
            )
            androidx.compose.foundation.layout.Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            maxLines = lineLimit,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
        )
        androidx.compose.foundation.layout.Spacer(Modifier.width(5.dp))
        Image(
            painter = painterResource(R.drawable.ic_hermesgo_chevron_down),
            contentDescription = null,
            modifier = Modifier.size(11.dp),
            colorFilter = ColorFilter.tint(content),
        )
    }
}

@Composable
fun HermesGoIconButton(
    label: String,
    symbol: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = false,
    filledContainerColor: Color? = null,
    filledContentColor: Color? = null,
    tonalContainerColor: Color? = null,
    tonalContentColor: Color? = null,
) {
    val view = LocalView.current
    val hapticsEnabled = LocalHermesGoHapticsEnabled.current
    val container = if (filled) {
        filledContainerColor ?: MaterialTheme.colorScheme.primary
    } else {
        tonalContainerColor ?: MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    }
    val content = if (filled) {
        filledContentColor ?: MaterialTheme.colorScheme.onPrimary
    } else {
        tonalContentColor ?: MaterialTheme.colorScheme.onSurface
    }
    val iconResource = hermesgoIconResource(label, symbol)
    val displaySymbol = normalizedHermesGoIconSymbol(label, symbol)
    val baseModifier = modifier
        .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
        .semantics { contentDescription = label }
    val styledModifier = when {
        filled -> baseModifier
            .clip(CircleShape)
            .background(container)
        tonalContainerColor == Color.Transparent -> baseModifier.clip(CircleShape)
        tonalContainerColor != null -> baseModifier
            .clip(CircleShape)
            .background(container)
            .hermesgoHairline(CircleShape)
        else -> baseModifier.hermesgoGlass(
            shape = CircleShape,
            castsShadow = false,
            surfaceLevel = HermesGoSurfaceLevel.Raised,
        )
    }
    TextButton(
        onClick = {
            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onClick()
        },
        enabled = enabled,
        modifier = styledModifier,
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = content),
    ) {
        Box(Modifier.padding(bottom = 1.dp)) {
            if (iconResource != null) {
                Image(
                    painter = painterResource(iconResource),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    colorFilter = ColorFilter.tint(content),
                )
            } else {
                Text(displaySymbol, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@DrawableRes
private fun hermesgoIconResource(label: String, symbol: String): Int? =
    when {
        label == "Back" -> R.drawable.ic_hermesgo_chevron_left
        label == "Refresh" -> R.drawable.ic_hermesgo_refresh
        label == "Send" -> R.drawable.ic_hermesgo_arrow_up
        label == "Stop" -> R.drawable.ic_hermesgo_stop_fill
        label == "Voice" -> R.drawable.ic_hermesgo_waveform
        label == "Files" -> R.drawable.ic_lucide_folder
        label == "Git" -> R.drawable.ic_hermesgo_git_branch
        label == "Clear" || label == "Close search" -> R.drawable.ic_hermesgo_xmark
        label == "Search sessions" || label == "Go" -> R.drawable.ic_hermesgo_search
        label == "Up" -> R.drawable.ic_hermesgo_arrow_up
        label == "Panels" -> R.drawable.ic_hermesgo_ellipsis
        label == "Attach" || label == "Add project" -> R.drawable.ic_hermesgo_plus
        label == "Session actions" || label.startsWith("Project actions") -> R.drawable.ic_hermesgo_ellipsis
        label == "Settings" && !symbol.looksLikeInitials() -> null
        else -> null
    }

private fun normalizedHermesGoIconSymbol(label: String, symbol: String): String =
    when (label) {
        "Back" -> "\u2039"
        "Refresh" -> "\u21bb"
        "Send" -> "\u2191"
        "Stop" -> "\u25a0"
        "Voice" -> "\u266a"
        "Files" -> "\u2302"
        "Settings" -> if (symbol.looksLikeInitials()) symbol.uppercase() else "\u2699"
        "Clear" -> "\u00d7"
        "Up" -> "\u2191"
        "Panels" -> "\u22ef"
        "Go" -> "\u2315"
        else -> symbol
    }

private fun String.looksLikeInitials(): Boolean {
    val trimmed = trim()
    return trimmed.length in 1..3 && trimmed.all { it.isLetterOrDigit() }
}

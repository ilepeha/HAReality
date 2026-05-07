package com.heritage.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shared slogan — must match everywhere (Auth, Home, marketing copy). */
object HeritageBrand {
    const val Slogan = "Just look. We render the rest ;)"
}

private val AuthInputBackgroundLight = Color(0xFFFAF7F0)
private val AuthError = Color(0xFFA65B5B)

@Composable
fun AuthFlowBackground(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = homeScreenBackgroundColor()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                PaperGrainOverlay(modifier = Modifier.fillMaxSize())
                content()
            }
        }
    }
}

@Composable
fun AuthBrandBlock(
    titleStyleSize: BrandTitleSize = BrandTitleSize.Medium
) {
    val sage = HomeDiscoverColors.sage
    val titleTypography = when (titleStyleSize) {
        BrandTitleSize.Medium -> MaterialTheme.typography.headlineMedium
        BrandTitleSize.Small -> MaterialTheme.typography.headlineSmall
    }
    val sloganTypography = when (titleStyleSize) {
        BrandTitleSize.Medium -> MaterialTheme.typography.headlineSmall
        BrandTitleSize.Small -> MaterialTheme.typography.titleLarge
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "History in AReality",
            style = titleTypography.copy(
                fontFamily = FontFamily.Cursive,
                fontStyle = FontStyle.Italic,
                letterSpacing = 0.25.sp
            ),
            fontWeight = FontWeight.Medium,
            color = sage,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start
        )
        Text(
            text = HeritageBrand.Slogan,
            style = sloganTypography.copy(
                fontFamily = FontFamily.Cursive,
                fontStyle = FontStyle.Italic
            ),
            color = sage.copy(alpha = 0.92f),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start
        )
    }
}

@Composable
fun SecondaryScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    centeredTitle: Boolean = false,
    /** Extra space below the back affordance before the title (non-centered layouts only). */
    belowBackSpacing: Dp = 0.dp
) {
    val sage = HomeDiscoverColors.sage
    val align = if (centeredTitle) TextAlign.Center else TextAlign.Start
    if (centeredTitle) {
        Box(modifier = Modifier.fillMaxWidth()) {
            onBack?.let { back ->
                IconButton(
                    onClick = back,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .semantics { contentDescription = "Go back" }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = null,
                        tint = sage
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 56.dp, top = 4.dp, end = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = homePrimaryTextColor(),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = homeSecondaryTextColor(),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.semantics { contentDescription = "Go back" }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = null,
                        tint = sage
                    )
                }
                if (belowBackSpacing > 0.dp) {
                    Spacer(modifier = Modifier.height(belowBackSpacing))
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = homePrimaryTextColor(),
                textAlign = align,
                modifier = Modifier.fillMaxWidth()
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = homeSecondaryTextColor(),
                    textAlign = align,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun HeritageSectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderAlpha = if (isSystemInDarkTheme()) 0.45f else 0.85f
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = homeCardSurfaceColor(),
        border = BorderStroke(1.dp, HomeDiscoverColors.borderParchment.copy(alpha = borderAlpha)),
        shadowElevation = 2.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

enum class BrandTitleSize { Medium, Small }

@Composable
fun PremiumAuthOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    val sage = HomeDiscoverColors.sage
    val border = HomeDiscoverColors.borderParchment
    val inputBg = if (isSystemInDarkTheme()) {
        HomeDiscoverColors.cardDark.copy(alpha = 0.92f)
    } else {
        AuthInputBackgroundLight
    }
    val textColor = homePrimaryTextColor()
    val placeholderColor = homeSecondaryTextColor()
    val shape = RoundedCornerShape(20.dp)

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        label = label,
        placeholder = placeholder,
        supportingText = supportingText,
        isError = isError,
        readOnly = readOnly,
        enabled = enabled,
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        keyboardOptions = keyboardOptions,
        shape = shape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = sage,
            unfocusedBorderColor = border.copy(alpha = if (isSystemInDarkTheme()) 0.5f else 0.95f),
            errorBorderColor = AuthError,
            focusedContainerColor = inputBg,
            unfocusedContainerColor = inputBg,
            disabledContainerColor = inputBg.copy(alpha = 0.85f),
            cursorColor = sage,
            focusedTextColor = textColor,
            unfocusedTextColor = textColor,
            disabledTextColor = textColor.copy(alpha = 0.6f),
            focusedLabelColor = sage,
            unfocusedLabelColor = placeholderColor,
            disabledLabelColor = placeholderColor.copy(alpha = 0.65f),
            errorLabelColor = AuthError,
            focusedPlaceholderColor = placeholderColor.copy(alpha = 0.85f),
            unfocusedPlaceholderColor = placeholderColor.copy(alpha = 0.75f),
            errorSupportingTextColor = AuthError,
            focusedSupportingTextColor = placeholderColor,
            unfocusedSupportingTextColor = placeholderColor
        )
    )
}

@Composable
fun SageAuthPrimaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val sage = HomeDiscoverColors.sage
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = sage,
            contentColor = Color.White,
            disabledContainerColor = HomeDiscoverColors.mutedGreen.copy(alpha = 0.42f),
            disabledContentColor = Color.White.copy(alpha = 0.78f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp,
            pressedElevation = 1.dp,
            disabledElevation = 0.dp
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun AuthOptionalSectionDividerLabel(text: String) {
    val border = HomeDiscoverColors.borderParchment.copy(alpha = if (isSystemInDarkTheme()) 0.4f else 0.75f)
    val secondary = homeSecondaryTextColor()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = border)
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = secondary,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.3.sp,
            modifier = Modifier.padding(horizontal = 4.dp),
            maxLines = 2
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = border)
    }
}

@Composable
fun AuthScrollableScreenColumn(
    verticalSpacingDp: Int = 16,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .widthIn(max = 520.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(verticalSpacingDp.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

@Composable
fun AuthTrustNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = homeSecondaryTextColor(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        textAlign = TextAlign.Center
    )
}

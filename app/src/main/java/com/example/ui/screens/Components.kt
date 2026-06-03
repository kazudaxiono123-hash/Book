package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.example.ui.ReaderViewModel
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Book
import com.example.ui.AuraTheme
import com.example.ui.ThemeConfig

@Composable
fun BookCover(
    book: Book,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp,
    width: Dp = 120.dp,
    titleSize: Int = 14,
    authorSize: Int = 11
) {
    val primaryColor = remember(book.coverColorHex) {
        try {
            Color(android.graphics.Color.parseColor(book.coverColorHex))
        } catch (e: Exception) {
            Color(0xFF5D4037)
        }
    }
    
    // Smooth gradient representing leather book binding texture
    val gradientBrush = Brush.verticalGradient(
        colors = listOf(
            primaryColor.copy(alpha = 0.95f),
            primaryColor,
            primaryColor.copy(alpha = 0.85f)
        )
    )

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .shadow(6.dp, RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 12.dp, bottomEnd = 12.dp))
            .background(gradientBrush, RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 12.dp, bottomEnd = 12.dp))
            .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 12.dp, bottomEnd = 12.dp))
    ) {
        if (!book.coverImageUri.isNullOrBlank()) {
            coil.compose.AsyncImage(
                model = book.coverImageUri,
                contentDescription = "Cover for ${book.title}",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Draw original placeholder title and author card
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = (width.value * 0.16).dp, end = 8.dp, top = 12.dp, bottom = 12.dp)
            ) {
                // Category tag on cover
                Text(
                    text = book.category.uppercase(),
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Gilded border around Title Frame
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .border(width = 1.dp, color = Color(0x40FFFFFF), shape = RoundedCornerShape(4.dp))
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = book.title,
                            color = Color.White,
                            fontSize = titleSize.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            textAlign = TextAlign.Center,
                            lineHeight = (titleSize + 2).sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        Text(
                            text = book.author,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = authorSize.sp,
                            fontFamily = FontFamily.Serif,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            lineHeight = (authorSize + 1).sp,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Decorative footer pattern
                Text(
                    text = "${book.totalPages} PGS",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }

        // Leather embossing overlays drawn on top
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    // Spine overlay to simulate premium book folds on edge
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.3f),
                                Color.White.copy(alpha = 0.08f),
                                Color.Black.copy(alpha = 0.15f),
                                Color.Transparent
                            )
                        ),
                        topLeft = Offset.Zero,
                        size = this.size.copy(width = this.size.width * 0.12f)
                    )
                    // Gilded footer line
                    drawLine(
                        color = Color(0x3BFFFFFF),
                        start = Offset(0f, this.size.height * 0.96f),
                        end = Offset(this.size.width, this.size.height * 0.96f),
                        strokeWidth = 2.dp.toPx()
                    )
                }
                .border(
                    width = 0.8.dp,
                    color = Color.White.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 12.dp, bottomEnd = 12.dp)
                )
        )
    }
}

@Composable
fun AuraPressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "press_scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = {
                        onClick()
                    }
                )
            }
    ) {
        content()
    }
}

@Composable
fun getThemeColors(theme: AuraTheme): ThemePalette {
    return when (theme) {
        AuraTheme.LIGHT -> ThemePalette(
            bg = ThemeConfig.LightBg,
            surface = ThemeConfig.LightSurface,
            text = ThemeConfig.LightText,
            secondaryText = ThemeConfig.LightSecondaryText,
            border = ThemeConfig.LightBorder,
            isDark = false
        )
        AuraTheme.SEPIA -> ThemePalette(
            bg = ThemeConfig.SepiaBg,
            surface = ThemeConfig.SepiaSurface,
            text = ThemeConfig.SepiaText,
            secondaryText = ThemeConfig.SepiaSecondaryText,
            border = ThemeConfig.SepiaBorder,
            isDark = false
        )
        AuraTheme.DARK -> ThemePalette(
            bg = ThemeConfig.DarkBg,
            surface = ThemeConfig.DarkSurface,
            text = ThemeConfig.DarkText,
            secondaryText = ThemeConfig.DarkSecondaryText,
            border = ThemeConfig.DarkBorder,
            isDark = true
        )
        AuraTheme.AMOLED -> ThemePalette(
            bg = ThemeConfig.AmoledBg,
            surface = ThemeConfig.AmoledSurface,
            text = ThemeConfig.AmoledText,
            secondaryText = ThemeConfig.AmoledSecondaryText,
            border = ThemeConfig.AmoledBorder,
            isDark = true
        )
        AuraTheme.GRAY_PAPER -> ThemePalette(
            bg = ThemeConfig.GrayPaperBg,
            surface = ThemeConfig.GrayPaperSurface,
            text = ThemeConfig.GrayPaperText,
            secondaryText = ThemeConfig.GrayPaperSecondaryText,
            border = ThemeConfig.GrayPaperBorder,
            isDark = false
        )
        AuraTheme.SEPIA_CONTRAST -> ThemePalette(
            bg = ThemeConfig.SepiaContrastBg,
            surface = ThemeConfig.SepiaContrastSurface,
            text = ThemeConfig.SepiaContrastText,
            secondaryText = ThemeConfig.SepiaContrastSecondaryText,
            border = ThemeConfig.SepiaContrastBorder,
            isDark = false
        )
        AuraTheme.TWILIGHT -> ThemePalette(
            bg = ThemeConfig.TwilightBg,
            surface = ThemeConfig.TwilightSurface,
            text = ThemeConfig.TwilightText,
            secondaryText = ThemeConfig.TwilightSecondaryText,
            border = ThemeConfig.TwilightBorder,
            isDark = true
        )
        AuraTheme.CONSOLE -> ThemePalette(
            bg = ThemeConfig.ConsoleBg,
            surface = ThemeConfig.ConsoleSurface,
            text = ThemeConfig.ConsoleText,
            secondaryText = ThemeConfig.ConsoleSecondaryText,
            border = ThemeConfig.ConsoleBorder,
            isDark = true
        )
    }
}

data class ThemePalette(
    val bg: Color,
    val surface: Color,
    val text: Color,
    val secondaryText: Color,
    val border: Color,
    val isDark: Boolean
)

@Composable
fun ReaderViewModel.currentThemeResolved(): AuraTheme {
    return if (this.followSystemTheme) {
        if (androidx.compose.foundation.isSystemInDarkTheme()) AuraTheme.DARK else AuraTheme.LIGHT
    } else {
        this.currentTheme
    }
}

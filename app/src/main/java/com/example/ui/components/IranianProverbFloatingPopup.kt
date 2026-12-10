package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.IranianProverbUiState
import com.example.data.model.ProverbCatalogTab
import com.example.ui.theme.LalezarFontFamily
import com.example.ui.theme.VazirmatnFontFamily
import kotlin.math.roundToInt

/**
 * Compact, unobtrusive «ضرب‌المثل روز» trigger box placed in the top bar right beside the Settings icon.
 *
 * - Displays ONLY the concise horizontal Persian label «ضرب‌المثل روز» (never wraps vertically).
 * - Features a lively, cheerful, continuously alternating vibrant glowing border around the box.
 * - Never blocks page content and never consumes a proverb until explicitly tapped by the user.
 */
@Composable
fun IranianProverbTopGlowingPill(
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    val infiniteTransition = rememberInfiniteTransition(label = "proverb_pill_vibrant_glow")

    // Continuous smooth rotation for the lively rainbow border sweep
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "proverb_border_rotation"
    )

    // Alternating bright, cheerful, festive halo colors (Hot Pink <-> Vivid Cyan <-> Sunny Gold <-> Emerald)
    val glowPrimaryColor by infiniteTransition.animateColor(
        initialValue = Color(0xFFFF2E93), // Vivid Hot Pink / Rose
        targetValue = Color(0xFF00D4FF),  // Bright Turquoise Cyan
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "proverb_glow_color_a"
    )
    val glowSecondaryColor by infiniteTransition.animateColor(
        initialValue = Color(0xFFFFB703), // Radiant Sunny Gold
        targetValue = Color(0xFF00E676),  // Vivid Spring Emerald
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "proverb_glow_color_b"
    )

    // Strong rhythmic shine pulse so the glow truly stands out and catches the eye
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.62f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "proverb_glow_pulse"
    )

    val rainbowStops = remember {
        listOf(
            Color(0xFF00E676), // Vivid Emerald
            Color(0xFF00D4FF), // Luminous Cyan
            Color(0xFF8B5CF6), // Electric Violet
            Color(0xFFFF2E93), // Vibrant Hot Pink
            Color(0xFFFFB703), // Radiant Gold
            Color(0xFF22C55E), // Fresh Lime Green
            Color(0xFF00E676)  // Seamless wrap
        )
    }

    val pillShape = RoundedCornerShape(12.dp)
    val baseFill = if (isExpanded) {
        if (isDark) Color(0xFF1E293B) else Color(0xFFECFDF5)
    } else {
        if (isDark) Color(0xFF111827) else Color.White
    }

    // 48dp accessible vertical touch target with generous outer padding so the wide glow never touches neighbors
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 7.dp)
                .testTag("iranian_proverb_top_pill")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .drawBehind {
                        val cornerPx = 12.dp.toPx()
                        val cornerRadius = CornerRadius(cornerPx, cornerPx)

                        // Layer 1 & 2: Authentic soft Gaussian blur radiant aura (alternating joyful colors)
                        val blurOuterPx = (8.5.dp.toPx() * glowPulse).coerceAtLeast(3f)
                        val blurInnerPx = (4.dp.toPx() * glowPulse).coerceAtLeast(2f)
                        val nativeCanvas = drawContext.canvas.nativeCanvas

                        val outerGlowPaint = android.graphics.Paint().apply {
                            isAntiAlias = true
                            style = android.graphics.Paint.Style.STROKE
                            strokeWidth = 5.dp.toPx()
                            color = android.graphics.Color.argb(
                                (glowPulse * 215f).toInt().coerceIn(110, 235),
                                (glowPrimaryColor.red * 255f).toInt(),
                                (glowPrimaryColor.green * 255f).toInt(),
                                (glowPrimaryColor.blue * 255f).toInt()
                            )
                            maskFilter = android.graphics.BlurMaskFilter(
                                blurOuterPx,
                                android.graphics.BlurMaskFilter.Blur.NORMAL
                            )
                        }
                        nativeCanvas.drawRoundRect(
                            -1.5.dp.toPx(),
                            -1.5.dp.toPx(),
                            size.width + 1.5.dp.toPx(),
                            size.height + 1.5.dp.toPx(),
                            cornerPx + 1.5.dp.toPx(),
                            cornerPx + 1.5.dp.toPx(),
                            outerGlowPaint
                        )

                        val innerGlowPaint = android.graphics.Paint().apply {
                            isAntiAlias = true
                            style = android.graphics.Paint.Style.STROKE
                            strokeWidth = 3.2.dp.toPx()
                            color = android.graphics.Color.argb(
                                (glowPulse * 235f).toInt().coerceIn(135, 250),
                                (glowSecondaryColor.red * 255f).toInt(),
                                (glowSecondaryColor.green * 255f).toInt(),
                                (glowSecondaryColor.blue * 255f).toInt()
                            )
                            maskFilter = android.graphics.BlurMaskFilter(
                                blurInnerPx,
                                android.graphics.BlurMaskFilter.Blur.NORMAL
                            )
                        }
                        nativeCanvas.drawRoundRect(
                            -0.5.dp.toPx(),
                            -0.5.dp.toPx(),
                            size.width + 0.5.dp.toPx(),
                            size.height + 0.5.dp.toPx(),
                            cornerPx,
                            cornerPx,
                            innerGlowPaint
                        )

                        // Layer 3: Crisp luminous secondary ring
                        val shimmerBrush = Brush.linearGradient(
                            colors = listOf(
                                glowPrimaryColor.copy(alpha = glowPulse * 0.85f),
                                glowSecondaryColor.copy(alpha = glowPulse * 0.85f)
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                        val haloExpand = 1.8.dp.toPx()
                        drawRoundRect(
                            brush = shimmerBrush,
                            topLeft = Offset(-haloExpand, -haloExpand),
                            size = Size(size.width + haloExpand * 2f, size.height + haloExpand * 2f),
                            cornerRadius = CornerRadius(13.5.dp.toPx(), 13.5.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx())
                        )

                        // Layer 4: Flowing vibrant multi-color border gliding smoothly around the stationary box
                        val rad = Math.toRadians(sweepAngle.toDouble())
                        val radius = maxOf(size.width, size.height) * 0.72f
                        val dx = (kotlin.math.cos(rad) * radius).toFloat()
                        val dy = (kotlin.math.sin(rad) * radius).toFloat()
                        val flowingBorderBrush = Brush.linearGradient(
                            colors = rainbowStops,
                            start = Offset(center.x - dx, center.y - dy),
                            end = Offset(center.x + dx, center.y + dy)
                        )
                        drawRoundRect(
                            brush = flowingBorderBrush,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = cornerRadius,
                            style = Stroke(width = 2.6.dp.toPx())
                        )
                    }
                    .clip(pillShape)
                    .background(baseFill)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                glowPrimaryColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                                glowSecondaryColor.copy(alpha = if (isDark) 0.16f else 0.10f)
                            )
                        )
                    )
                    .padding(horizontal = 9.dp, vertical = 5.5.dp)
            ) {
                Text(
                    text = "ضرب‌المثل روز",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = VazirmatnFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = if (isDark) Color(0xFFFFFFFF) else Color(0xFF0F172A),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Floating, freely draggable Persian proverb popup opened ONLY when the user taps «ضرب‌المثل روز».
 *
 * - Uses physical LTR coordinates for the drag container so [detectDragGestures] dx/dy maps 1:1 to
 *   finger movement without RTL axis inversion, while rendering all popup internals in strict RTL.
 * - Dynamically clamps position within safe screen bounds on drag and screen resize.
 * - Tapping Close (×) or pressing system Back cleanly closes the popup back to the compact top pill.
 */
@Composable
fun IranianProverbFloatingOverlay(
    state: IranianProverbUiState,
    onClose: () -> Unit,
    onNextProverb: () -> Unit,
    onPreviousProverb: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenFullReader: () -> Unit,
    onOpenCatalog: (ProverbCatalogTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val proverb = state.currentProverb ?: return
    val context = LocalContext.current
    val density = LocalDensity.current
    val colorScheme = MaterialTheme.colorScheme

    BackHandler(enabled = state.isFloatingExpanded) {
        onClose()
    }

    var parentSize by remember { mutableStateOf(IntSize.Zero) }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    var hasInitializedPosition by remember { mutableStateOf(false) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val horizontalMarginPx = with(density) { 10.dp.toPx() }
    val topMarginPx = with(density) { 8.dp.toPx() }
    val bottomMarginPx = with(density) { 14.dp.toPx() }

    fun clampX(rawX: Float): Float {
        if (parentSize.width <= 0 || cardSize.width <= 0) return rawX
        val maxX = (parentSize.width - cardSize.width - horizontalMarginPx).coerceAtLeast(horizontalMarginPx)
        return rawX.coerceIn(horizontalMarginPx, maxX)
    }

    fun clampY(rawY: Float): Float {
        if (parentSize.height <= 0 || cardSize.height <= 0) return rawY
        val maxY = (parentSize.height - cardSize.height - bottomMarginPx).coerceAtLeast(topMarginPx)
        return rawY.coerceIn(topMarginPx, maxY)
    }

    // Reset initial centered-top position whenever reopened
    LaunchedEffect(state.isFloatingExpanded) {
        if (!state.isFloatingExpanded) {
            hasInitializedPosition = false
        }
    }

    LaunchedEffect(parentSize, cardSize, state.isFloatingExpanded) {
        if (state.isFloatingExpanded && parentSize.width > 0 && parentSize.height > 0 && cardSize.width > 0 && cardSize.height > 0) {
            if (!hasInitializedPosition) {
                val centeredX = (parentSize.width - cardSize.width) / 2f
                offsetX = clampX(centeredX)
                offsetY = clampY(topMarginPx + with(density) { 6.dp.toPx() })
                hasInitializedPosition = true
            } else {
                offsetX = clampX(offsetX)
                offsetY = clampY(offsetY)
            }
        }
    }

    val cardBrush = Brush.linearGradient(
        colors = listOf(
            colorScheme.primaryContainer.copy(alpha = 0.65f),
            colorScheme.surface,
            colorScheme.tertiaryContainer.copy(alpha = 0.35f)
        )
    )

    // Physical LTR coordinate space for 1:1 drag gestures; touches outside the Card pass through naturally
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { parentSize = it }
        ) {
            AnimatedVisibility(
                visible = state.isFloatingExpanded,
                enter = fadeIn(animationSpec = tween(180)) + scaleIn(
                    initialScale = 0.92f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
                exit = fadeOut(animationSpec = tween(150)) + scaleOut(targetScale = 0.94f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            ) {
                val dragModifier = Modifier.pointerInput(parentSize, cardSize) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX = clampX(offsetX + dragAmount.x)
                        offsetY = clampY(offsetY + dragAmount.y)
                    }
                }

                Card(
                    modifier = Modifier
                        .widthIn(min = 270.dp, max = 360.dp)
                        .fillMaxWidth(0.92f)
                        .onSizeChanged { cardSize = it }
                        .testTag("iranian_proverb_floating_popup"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.5.dp, colorScheme.primary.copy(alpha = 0.50f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
                ) {
                    // Restore strict RTL layout inside the floating popup
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(cardBrush)
                        ) {
                            // Top Draggable Header Bar
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(dragModifier)
                                    .padding(top = 6.dp, start = 12.dp, end = 6.dp, bottom = 6.dp)
                            ) {
                                // Subtle drag handle pill
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .width(38.dp)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(colorScheme.onSurfaceVariant.copy(alpha = 0.34f))
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DragIndicator,
                                            contentDescription = "جابه‌جایی پاپ‌آپ با لمس و کشیدن",
                                            tint = colorScheme.primary.copy(alpha = 0.80f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.AutoStories,
                                            contentDescription = null,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Text(
                                            text = "ضرب‌المثل روز ایرانی",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontFamily = VazirmatnFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    IconButton(
                                        onClick = onClose,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("proverb_floating_close_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "بستن پاپ‌آپ ضرب‌المثل",
                                            tint = colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Featured Proverb Quote
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp)
                                        .testTag("proverb_floating_quote_box"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = colorScheme.surface.copy(alpha = 0.94f),
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "«${proverb.proverb}»",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = LalezarFontFamily,
                                            fontSize = 20.sp,
                                            lineHeight = 30.sp
                                        ),
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }

                            HorizontalDivider(
                                color = colorScheme.outlineVariant.copy(alpha = 0.55f),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )

                            // Scrollable details body
                            val detailsScroll = rememberScrollState()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 285.dp)
                                    .verticalScroll(detailsScroll)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("proverb_floating_expanded_drawer"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Metadata Row: Number + Category + Bookmark + Fullscreen
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Surface(
                                        modifier = Modifier.weight(1f, fill = false),
                                        color = colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "شماره ${proverb.id.toPersianDigits()}  •  ${proverb.category}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = VazirmatnFontFamily,
                                            color = colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = onToggleBookmark,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("proverb_floating_bookmark_button")
                                        ) {
                                            Icon(
                                                imageVector = if (state.isCurrentBookmarked) {
                                                    Icons.Rounded.Bookmark
                                                } else {
                                                    Icons.Outlined.BookmarkBorder
                                                },
                                                contentDescription = if (state.isCurrentBookmarked) {
                                                    "حذف از علاقه‌مندی‌ها"
                                                } else {
                                                    "نشان‌گذاری"
                                                },
                                                tint = if (state.isCurrentBookmarked) {
                                                    colorScheme.primary
                                                } else {
                                                    colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = onOpenFullReader,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("proverb_floating_fullscreen_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.OpenInFull,
                                                contentDescription = "نمایش کامل ضرب‌المثل",
                                                tint = colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                FloatingProverbDetailBlock(
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    title = "معنی و مفهوم",
                                    body = proverb.meaning
                                )

                                FloatingProverbDetailBlock(
                                    icon = Icons.Rounded.Forum,
                                    title = "کاربرد در گفت‌وگو",
                                    body = proverb.usage
                                )

                                FloatingProverbDetailBlock(
                                    icon = Icons.Rounded.AutoStories,
                                    title = "داستان پیدایش و ریشه مثل",
                                    body = proverb.originStory
                                )

                                // Source citation chip
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colorScheme.secondaryContainer.copy(alpha = 0.4f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "منبع",
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "منبع: ${proverb.source}",
                                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 18.sp),
                                        fontFamily = VazirmatnFontFamily,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            HorizontalDivider(
                                color = colorScheme.outlineVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )

                            // Clean Two-Row Action Footer
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onPreviousProverb,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("proverb_floating_prev_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "قبلی",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "قبلی",
                                            fontFamily = VazirmatnFontFamily,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Button(
                                        onClick = onNextProverb,
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .heightIn(min = 48.dp)
                                            .testTag("proverb_floating_next_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = "مثل بعدی",
                                            fontFamily = VazirmatnFontFamily,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = "بعدی",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { onOpenCatalog(ProverbCatalogTab.ALL_PROVERBS) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("proverb_floating_catalog_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bookmarks,
                                            contentDescription = "آرشیو و علاقه‌مندی‌ها",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "آرشیو",
                                            fontFamily = VazirmatnFontFamily,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    IconButton(
                                        onClick = { copyIranianProverbToClipboard(context, proverb) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                            .testTag("proverb_floating_copy_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "کپی ضرب‌المثل",
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { shareIranianProverb(context, proverb) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                            .testTag("proverb_floating_share_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = "اشتراک‌گذاری ضرب‌المثل",
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingProverbDetailBlock(
    icon: ImageVector,
    title: String,
    body: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.surfaceVariant.copy(alpha = 0.48f),
        border = BorderStroke(0.8.dp, colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = colorScheme.onSurface
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.5.sp,
                    lineHeight = 22.sp
                ),
                color = colorScheme.onSurface
            )
        }
    }
}

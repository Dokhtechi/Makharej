package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TopCryptoItem
import com.example.data.model.TopCryptoRatesState
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.appTextColor
import com.example.ui.theme.enDigits
import com.example.ui.theme.scaledDp
import com.example.utils.PersianDateHelper
import java.util.Locale

@Composable
fun TopCryptoRatesCard(
    state: TopCryptoRatesState,
    onRefreshAll: () -> Unit,
    onRefreshSingle: (slug: String, nameFa: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var hasAutoFetchedOnExpand by rememberSaveable { mutableStateOf(false) }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "top_crypto_chevron_rotation"
    )

    // Auto-fetch live prices the first time the user opens the drawer if not yet loaded
    LaunchedEffect(isExpanded) {
        if (isExpanded && !hasAutoFetchedOnExpand && state.loadedCount == 0 && !state.isLoading) {
            hasAutoFetchedOnExpand = true
            onRefreshAll()
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val borderColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val badgeBg = if (isDark) Color(0xFF0C4A6E) else Color(0xFFE0F2FE)
    val badgeTint = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)

    val filteredItems = remember(state.items, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) {
            state.items
        } else {
            state.items.filter { item ->
                item.nameFa.contains(q, ignoreCase = true) ||
                    item.nameEn.lowercase(Locale.US).contains(q) ||
                    item.symbol.lowercase(Locale.US).contains(q)
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("top_crypto_rates_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Collapsible Drawer Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 64.dp)
                    .clickable { isExpanded = !isExpanded }
                    .padding(horizontal = scaledDp(14f), vertical = scaledDp(12f))
                    .testTag("top_crypto_drawer_header"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = badgeBg,
                        modifier = Modifier.size(scaledDp(38f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CurrencyBitcoin,
                                contentDescription = null,
                                tint = badgeTint,
                                modifier = Modifier.size(scaledDp(22f))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = enDigits("قیمت لحظه‌ای 30 رمزارز برتر"),
                            fontSize = 15.5.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.Black,
                            color = appTextColor(MaterialTheme.colorScheme.onSurface),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val displayTime = state.lastUpdateTime.trim()
                        if (displayTime.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "نرخ دلاری (USDT) •",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appTextColor(MaterialTheme.colorScheme.onSurfaceVariant),
                                    maxLines = 1
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = PersianDateHelper.toEnglishDigits(displayTime),
                                        fontFamily = OutfitFontFamily,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = appTextColor(MaterialTheme.colorScheme.onSurface),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = enDigits("نرخ لحظه‌ای به دلار (USDT) از tgju.org"),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = appTextColor(MaterialTheme.colorScheme.onSurfaceVariant),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (!isExpanded) isExpanded = true
                            onRefreshAll()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("top_crypto_refresh_all_button")
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.2.dp,
                                color = borderColor
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "به‌روزرسانی 30 رمزارز برتر",
                                tint = borderColor,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = badgeBg,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = if (isExpanded) "بستن لیست رمزارزها" else "باز کردن لیست رمزارزها",
                                tint = badgeTint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .rotate(chevronRotation)
                            )
                        }
                    }
                }
            }

            // Expandable Drawer Body
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(animationSpec = tween(260)) + fadeIn(animationSpec = tween(220)),
                exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(animationSpec = tween(180))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = scaledDp(12f),
                            end = scaledDp(12f),
                            bottom = scaledDp(14f)
                        )
                ) {
                    HorizontalDivider(
                        color = borderColor.copy(alpha = 0.25f),
                        thickness = 1.dp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Summary status strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = badgeBg
                        ) {
                            Text(
                                text = if (state.loadedCount > 0) {
                                    enDigits("${state.loadedCount} از ${state.items.size} رمزارز فعال")
                                } else {
                                    enDigits("${state.items.size} رمزارز مهم بازار")
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeTint,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = "منبع: tgju.org (دلار / تتر)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = appTextColor(MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("top_crypto_search_input"),
                        placeholder = {
                            Text(
                                text = "جستجوی رمزارز (مثلاً بیت‌کوین، SOL، GRAM...)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "جستجوی رمزارز",
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "پاک کردن جستجو",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = borderColor,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        )
                    )

                    if (!state.errorMessage.isNullOrBlank() && state.loadedCount == 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onRefreshAll() }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = state.errorMessage,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF991B1B),
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "تلاش مجدد",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFDC2626)
                                )
                            }
                        }
                    }

                    if (state.isLoading && state.loadedCount == 0) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.4.dp,
                                color = borderColor
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "در حال دریافت قیمت لحظه‌ای 30 رمزارز از tgju.org...",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = appTextColor(MaterialTheme.colorScheme.onSurface)
                            )
                        }
                    } else if (filteredItems.isEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "رمزارزی با این نام پیدا نشد.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = appTextColor(MaterialTheme.colorScheme.onSurfaceVariant),
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(vertical = 12.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            filteredItems.forEach { crypto ->
                                TopCryptoRowItem(
                                    item = crypto,
                                    isDark = isDark,
                                    isRefreshing = state.isItemRefreshing(crypto.slug),
                                    onRefreshClick = { onRefreshSingle(crypto.slug, crypto.nameFa) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopCryptoRowItem(
    item: TopCryptoItem,
    isDark: Boolean,
    isRefreshing: Boolean,
    onRefreshClick: () -> Unit
) {
    val accent = Color(item.accentHex)
    val rowBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    } else {
        Color(0xFFF8FAFC)
    }
    val rowBorder = if (isDark) {
        accent.copy(alpha = 0.35f)
    } else {
        Color(0xFFE2E8F0)
    }

    val upColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
    val upBg = if (isDark) Color(0xFF14532D).copy(alpha = 0.45f) else Color(0xFFDCFCE7)
    val downColor = if (isDark) Color(0xFFF87171) else Color(0xFFB91C1C)
    val downBg = if (isDark) Color(0xFF7F1D1D).copy(alpha = 0.45f) else Color(0xFFFEE2E2)
    val neutralColor = appTextColor(MaterialTheme.colorScheme.onSurfaceVariant)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = rowBg,
        border = BorderStroke(1.dp, rowBorder),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!item.isLoaded) {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onRefreshClick() }
                } else Modifier
            )
            .testTag("top_crypto_row_${item.slug}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Rank + Colored Symbol Badge + Persian & English Names
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Rank number
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = item.rank.toString(),
                        fontFamily = OutfitFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = appTextColor(MaterialTheme.colorScheme.onSurfaceVariant),
                        modifier = Modifier.width(22.dp)
                    )
                }

                // Symbol Pill Badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = if (isDark) 0.25f else 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.defaultMinSize(minWidth = 46.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = item.symbol,
                            fontFamily = OutfitFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isDark) Color.White else accent,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = item.nameFa,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = appTextColor(MaterialTheme.colorScheme.onSurface),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = item.nameEn,
                            fontFamily = OutfitFontFamily,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = appTextColor(MaterialTheme.colorScheme.onSurfaceVariant),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Price in USD/USDT + Daily Change Badge + Individual Refresh Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (item.isLoaded && !item.displayPriceFormatted.isNullOrBlank()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = item.displayPriceFormatted,
                                fontFamily = OutfitFontFamily,
                                fontSize = 14.5.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = appTextColor(MaterialTheme.colorScheme.onSurface),
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        val hasChange = item.changePercent >= 0.0001 || item.changeUsd > 0.0
                        if (hasChange) {
                            val changeColor = if (item.isPositiveChange) upColor else downColor
                            val changeBg = if (item.isPositiveChange) upBg else downBg
                            val sign = if (item.isPositiveChange) "+" else "-"
                            val pctText = if (item.changePercent >= 0.01) {
                                String.format(Locale.US, "%s%.2f%%", sign, item.changePercent)
                            } else {
                                String.format(Locale.US, "%s%.4f%%", sign, item.changePercent)
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = changeBg
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.isPositiveChange) {
                                            Icons.AutoMirrored.Filled.TrendingUp
                                        } else {
                                            Icons.AutoMirrored.Filled.TrendingDown
                                        },
                                        contentDescription = null,
                                        tint = changeColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = pctText,
                                            fontFamily = OutfitFontFamily,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = changeColor,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "بدون تغییر",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = neutralColor,
                                maxLines = 1
                            )
                        }
                    } else {
                        Text(
                            text = "—",
                            fontFamily = OutfitFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = neutralColor
                        )
                        Text(
                            text = "لمس برای دریافت",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = neutralColor,
                            maxLines = 1
                        )
                    }
                }

                // Independent per-coin refresh button (48dp accessible touch target)
                IconButton(
                    onClick = onRefreshClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("refresh_top_crypto_${item.slug}")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = accent
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = if (isDark) 0.22f else 0.12f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "به‌روزرسانی ${item.nameFa}",
                                tint = if (isDark) Color.White else accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

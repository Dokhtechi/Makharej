package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.IranianProverb
import com.example.data.model.IranianProverbUiState
import com.example.data.model.ProverbCatalogTab
import com.example.data.proverbs.IranianProverbsRegistry
import com.example.ui.theme.LalezarFontFamily
import com.example.ui.theme.VazirmatnFontFamily

/**
 * Utility helper to copy a formatted proverb to the system clipboard with Persian Toast feedback.
 */
internal fun copyIranianProverbToClipboard(context: Context, proverb: IranianProverb) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val formatted = IranianProverbsRegistry.formatForShare(proverb)
    clipboard?.setPrimaryClip(ClipData.newPlainText("ضرب‌المثل ایرانی", formatted))
    Toast.makeText(context, "ضرب‌المثل با معنی و داستان کپی شد", Toast.LENGTH_SHORT).show()
}

/**
 * Utility helper to launch the Android share sheet for a formatted Iranian proverb.
 */
internal fun shareIranianProverb(context: Context, proverb: IranianProverb) {
    val formatted = IranianProverbsRegistry.formatForShare(proverb)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "ضرب‌المثل روز ایرانی: ${proverb.proverb}")
        putExtra(Intent.EXTRA_TEXT, formatted)
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "اشتراک‌گذاری ضرب‌المثل"))
    }
}

/**
 * Converts ASCII digits to Persian numerals for cohesive Persian typography.
 */
internal fun Int.toPersianDigits(): String = toString().toPersianDigits()

internal fun String.toPersianDigits(): String {
    val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    return buildString(length) {
        for (ch in this@toPersianDigits) {
            if (ch in '0'..'9') {
                append(persianDigits[ch - '0'])
            } else {
                append(ch)
            }
        }
    }
}

/**
 * Daily Iranian Proverb Card shown prominently on the Home (Dashboard) screen on every launch.
 */
@Composable
fun IranianProverbDailyCard(
    state: IranianProverbUiState,
    onOpenReader: () -> Unit,
    onNextProverb: () -> Unit,
    onPreviousProverb: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenCatalog: (ProverbCatalogTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val proverb = state.currentProverb ?: return
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    val cardBrush = Brush.linearGradient(
        colors = listOf(
            colorScheme.primaryContainer.copy(alpha = 0.55f),
            colorScheme.surface,
            colorScheme.tertiaryContainer.copy(alpha = 0.35f)
        )
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("iranian_proverb_daily_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.2.dp, colorScheme.primary.copy(alpha = 0.30f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header row: Badge + Day Number + Bookmark button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = "ضرب‌المثل روز ایرانی",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "ضرب‌المثل روز ایرانی",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "شماره ${proverb.id.toPersianDigits()} از ${state.totalCount.toPersianDigits()}  •  دوره ${state.cycleNumber.toPersianDigits()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = VazirmatnFontFamily,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = proverb.category,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = VazirmatnFontFamily,
                                color = colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        IconButton(
                            onClick = onToggleBookmark,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("proverb_daily_bookmark_button")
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
                                    "افزودن به علاقه‌مندی‌ها"
                                },
                                tint = if (state.isCurrentBookmarked) {
                                    colorScheme.primary
                                } else {
                                    colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                // Featured Proverb Quote Box (clickable to open full story dialog)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenReader)
                        .testTag("proverb_daily_quote_box"),
                    shape = RoundedCornerShape(18.dp),
                    color = colorScheme.surface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FormatQuote,
                                contentDescription = null,
                                tint = colorScheme.primary.copy(alpha = 0.70f),
                                modifier = Modifier
                                    .size(22.dp)
                                    .padding(top = 2.dp)
                            )
                            Text(
                                text = "«${proverb.proverb}»",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = LalezarFontFamily,
                                    fontSize = 21.sp,
                                    lineHeight = 32.sp
                                ),
                                color = colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = proverb.meaning,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = VazirmatnFontFamily,
                                lineHeight = 22.sp
                            ),
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Primary CTA to read full meaning, usage, story and reference
                Button(
                    onClick = onOpenReader,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("proverb_open_reader_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "مشاهده معنی، کاربرد و داستان مثل",
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Secondary Action Strip: Prev / Next + Favorites + Copy + Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPreviousProverb,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("proverb_prev_button"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "ضرب‌المثل قبلی",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "قبلی",
                            fontFamily = VazirmatnFontFamily,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onNextProverb,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("proverb_next_button"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "بعدی",
                            fontFamily = VazirmatnFontFamily,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "ضرب‌المثل بعدی",
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    FilledTonalButton(
                        onClick = { onOpenCatalog(ProverbCatalogTab.FAVORITES) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("proverb_favorites_button"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmarks,
                            contentDescription = "علاقه‌مندی‌ها و آرشیو",
                            modifier = Modifier.size(16.dp)
                        )
                        if (state.bookmarkedIds.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = state.bookmarkedIds.size.toPersianDigits(),
                                fontFamily = VazirmatnFontFamily,
                                fontSize = 12.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = { copyIranianProverbToClipboard(context, proverb) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colorScheme.surfaceVariant.copy(alpha = 0.65f))
                            .testTag("proverb_copy_button")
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
                            .testTag("proverb_share_button")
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

/**
 * Compact Entertainment-tab banner to open the 730 Offline Iranian Proverbs reader and search archive.
 */
@Composable
fun IranianProverbEntertainmentBannerCard(
    state: IranianProverbUiState,
    onOpenReader: () -> Unit,
    onOpenCatalog: (ProverbCatalogTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val proverb = state.currentProverb ?: return
    val colorScheme = MaterialTheme.colorScheme

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("proverb_entertainment_banner"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.30f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            colorScheme.primaryContainer.copy(alpha = 0.45f),
                            colorScheme.surface
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "گنجینه ۷۳۰ ضرب‌المثل ایرانی (آفلاین)",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    color = colorScheme.primary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "معنی، کاربرد و داستان پیدایش ۷۳۰ مثل اصیل",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "«${proverb.proverb}»",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = LalezarFontFamily,
                    fontSize = 18.sp
                ),
                color = colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenReader,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("proverb_banner_read_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "داستان مثل امروز",
                        fontFamily = VazirmatnFontFamily,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = { onOpenCatalog(ProverbCatalogTab.ALL_PROVERBS) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("proverb_banner_search_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "جستجو و آرشیو",
                        fontFamily = VazirmatnFontFamily,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

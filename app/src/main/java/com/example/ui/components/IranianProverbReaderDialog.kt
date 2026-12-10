package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.IranianProverb
import com.example.data.model.IranianProverbUiState
import com.example.data.model.ProverbCatalogTab
import com.example.data.proverbs.IranianProverbsRegistry
import com.example.ui.theme.LalezarFontFamily
import com.example.ui.theme.VazirmatnFontFamily

/**
 * Full-detail scrollable RTL reader dialog showing Proverb, Meaning, Usage, Origin Story, and Source.
 */
@Composable
fun IranianProverbReaderDialog(
    state: IranianProverbUiState,
    onDismiss: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenCatalog: (ProverbCatalogTab) -> Unit
) {
    val proverb = state.currentProverb ?: return
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .fillMaxHeight(0.88f)
                    .testTag("iranian_proverb_reader_dialog"),
                shape = RoundedCornerShape(28.dp),
                color = colorScheme.surface,
                tonalElevation = 6.dp,
                border = BorderStroke(1.dp, colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colorScheme.primaryContainer.copy(alpha = 0.35f))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ضرب‌المثل روز ایرانی",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "شماره ${proverb.id.toPersianDigits()} از ${state.totalCount.toPersianDigits()}  •  ${proverb.category}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = VazirmatnFontFamily,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onToggleBookmark,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("reader_bookmark_button")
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
                                        "نشان‌گذاری ضرب‌المثل"
                                    },
                                    tint = if (state.isCurrentBookmarked) {
                                        colorScheme.primary
                                    } else {
                                        colorScheme.onSurfaceVariant
                                    }
                                )
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("reader_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "بستن پنجره",
                                    tint = colorScheme.onSurface
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Smooth scrollable reading body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(scrollState)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Proverb Quote Banner
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.30f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                colorScheme.primaryContainer.copy(alpha = 0.55f),
                                                colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 18.dp, vertical = 20.dp)
                            ) {
                                Text(
                                    text = "«${proverb.proverb}»",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = LalezarFontFamily,
                                        fontSize = 24.sp,
                                        lineHeight = 36.sp
                                    ),
                                    color = colorScheme.onSurface
                                )
                            }
                        }

                        ProverbDetailSectionCard(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            title = "معنی و مفهوم",
                            body = proverb.meaning
                        )

                        ProverbDetailSectionCard(
                            icon = Icons.Rounded.Forum,
                            title = "کاربرد در گفت‌وگو",
                            body = proverb.usage
                        )

                        ProverbDetailSectionCard(
                            icon = Icons.Rounded.AutoStories,
                            title = "داستان پیدایش و ریشه ضرب‌المثل",
                            body = proverb.originStory
                        )

                        // Reference Source Card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "منبع مرجع",
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "منبع و مرجع",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = VazirmatnFontFamily,
                                        color = colorScheme.onSurface
                                    )
                                    Text(
                                        text = proverb.source,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = VazirmatnFontFamily,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Footer Controls: Prev / Next + Copy + Share + Archive
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colorScheme.surface)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPrevious,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("reader_prev_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "قبلی",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "قبلی", fontFamily = VazirmatnFontFamily)
                            }

                            Button(
                                onClick = onNext,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("reader_next_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(text = "ضرب‌المثل بعدی", fontFamily = VazirmatnFontFamily)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "بعدی",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { copyIranianProverbToClipboard(context, proverb) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("reader_copy_button"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "کپی", fontFamily = VazirmatnFontFamily, fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = { shareIranianProverb(context, proverb) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("reader_share_button"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "اشتراک", fontFamily = VazirmatnFontFamily, fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = { onOpenCatalog(ProverbCatalogTab.ALL_PROVERBS) },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .heightIn(min = 48.dp)
                                    .testTag("reader_catalog_button"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmarks,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "آرشیو ۷۳۰", fontFamily = VazirmatnFontFamily, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProverbDetailSectionCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = colorScheme.onSurface
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.5.sp,
                    lineHeight = 25.sp
                ),
                color = colorScheme.onSurface
            )
        }
    }
}

/**
 * Dual-tab dialog for browsing Bookmarked Favorites and Searching all 730 Offline Iranian Proverbs.
 */
@Composable
fun IranianProverbCatalogDialog(
    state: IranianProverbUiState,
    onDismiss: () -> Unit,
    onSelectProverb: (IranianProverb) -> Unit,
    onToggleBookmark: (Int) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var activeTab by remember(state.catalogInitialTab) { mutableStateOf(state.catalogInitialTab) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val categories = remember { IranianProverbsRegistry.allCategories }

    val displayedItems = remember(activeTab, searchQuery, selectedCategory, state.bookmarkedIds) {
        val baseList = IranianProverbsRegistry.search(searchQuery, selectedCategory)
        when (activeTab) {
            ProverbCatalogTab.FAVORITES -> baseList.filter { it.id in state.bookmarkedIds }
            ProverbCatalogTab.ALL_PROVERBS -> baseList
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.90f)
                    .testTag("iranian_proverb_catalog_dialog"),
                shape = RoundedCornerShape(28.dp),
                color = colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "آرشیو و علاقه‌مندی‌های ضرب‌المثل",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "۷۳۰ ضرب‌المثل اصیل ایرانی (کاملاً آفلاین)",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = VazirmatnFontFamily,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("catalog_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "بستن آرشیو"
                            )
                        }
                    }

                    // Tabs
                    TabRow(selectedTabIndex = activeTab.ordinal) {
                        ProverbCatalogTab.entries.forEach { tab ->
                            val title = if (tab == ProverbCatalogTab.FAVORITES) {
                                "${tab.titleFa} (${state.bookmarkedIds.size.toPersianDigits()})"
                            } else {
                                tab.titleFa
                            }
                            Tab(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                text = {
                                    Text(
                                        text = title,
                                        fontFamily = VazirmatnFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }

                    // Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("proverb_catalog_search_input"),
                        placeholder = {
                            Text(
                                text = "جستجو در متن مثل، معنی، داستان یا شماره...",
                                fontFamily = VazirmatnFontFamily,
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "جستجو"
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "پاک کردن جستجو"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    // Category Filter Chips
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "all_categories") {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = {
                                    Text(
                                        text = "همه دسته‌ها",
                                        fontFamily = VazirmatnFontFamily,
                                        fontSize = 12.sp
                                    )
                                }
                            )
                        }
                        items(categories, key = { it }) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    selectedCategory = if (selectedCategory == cat) null else cat
                                },
                                label = {
                                    Text(
                                        text = cat,
                                        fontFamily = VazirmatnFontFamily,
                                        fontSize = 12.sp
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (displayedItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmarks,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = if (activeTab == ProverbCatalogTab.FAVORITES && state.bookmarkedIds.isEmpty()) {
                                        "هنوز هیچ ضرب‌المثلی نشان‌گذاری نشده است."
                                    } else {
                                        "ضرب‌المثلی با این مشخصات یافت نشد."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = VazirmatnFontFamily,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(displayedItems, key = { it.id }) { item ->
                                val isBookmarked = item.id in state.bookmarkedIds
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectProverb(item) }
                                        .testTag("proverb_catalog_item_${item.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            color = colorScheme.primary.copy(alpha = 0.14f),
                                            shape = CircleShape,
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = item.id.toPersianDigits(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = VazirmatnFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colorScheme.primary
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "«${item.proverb}»",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontFamily = VazirmatnFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = item.meaning,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = VazirmatnFontFamily,
                                                color = colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        IconButton(
                                            onClick = { onToggleBookmark(item.id) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isBookmarked) {
                                                    Icons.Rounded.Bookmark
                                                } else {
                                                    Icons.Outlined.BookmarkBorder
                                                },
                                                contentDescription = if (isBookmarked) {
                                                    "حذف نشان"
                                                } else {
                                                    "نشان‌گذاری"
                                                },
                                                tint = if (isBookmarked) {
                                                    colorScheme.primary
                                                } else {
                                                    colorScheme.onSurfaceVariant
                                                }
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
}

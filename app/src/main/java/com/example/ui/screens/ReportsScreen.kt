package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TableChart
import com.example.utils.ReportTableExporter
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ExpenseEntity
import com.example.data.model.FolderSummary
import com.example.data.repository.FolderMatcher
import com.example.ui.components.CurrentMonthExpenseGrouper
import com.example.ui.components.ExpenseItemCard
import com.example.ui.components.ExpensePieChartCard
import com.example.ui.components.GroupedExpenseDropdownCard
import com.example.ui.components.ModernBarChart
import com.example.ui.components.MonthlyTrendsBarChart
import com.example.ui.components.PersianDatePickerDialog
import com.example.ui.theme.LalezarFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.appSecondaryTextColor
import com.example.ui.theme.appTextColor
import com.example.ui.theme.enDigits
import com.example.ui.theme.scaledDp
import com.example.ui.viewmodel.ExpenseViewModel
import com.example.ui.viewmodel.MonthlyBreakdownItem
import com.example.utils.PersianDateHelper

enum class ReportsTabSection(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    FOLDER_REPORTS("گزارش پوشه‌ها و فیلتر", Icons.Default.FilterList),
    ANNUAL_CALENDAR("تقویم سالانه", Icons.Default.CalendarMonth)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    viewModel: ExpenseViewModel,
    onEditExpense: (ExpenseEntity) -> Unit,
    onAddExpenseInMonth: (monthIndex: Int) -> Unit = {},
    initialSection: ReportsTabSection = ReportsTabSection.FOLDER_REPORTS,
    modifier: Modifier = Modifier
) {
    var currentSection by remember(initialSection) { mutableStateOf(initialSection) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isExporting by remember { mutableStateOf(false) }
    val filterState by viewModel.reportsFilter.collectAsStateWithLifecycle()
    val selectedFolder by viewModel.selectedReportFolder.collectAsStateWithLifecycle()
    val totalAmount by viewModel.reportTotalAmount.collectAsStateWithLifecycle()
    val folderTotalAmount by viewModel.folderReportTotalAmount.collectAsStateWithLifecycle()
    val folderExpenses by viewModel.folderReportExpenses.collectAsStateWithLifecycle()
    val monthlyBreakdown by viewModel.folderMonthlyBreakdown.collectAsStateWithLifecycle()
    val averageMonthlyAmount by viewModel.reportAverageMonthlyAmount.collectAsStateWithLifecycle()
    val customFoldersList by viewModel.customFolders.collectAsStateWithLifecycle()
    val folderSummaries by viewModel.reportFolderSummaries.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val allExpandedExpenses by viewModel.allExpandedExpenses.collectAsStateWithLifecycle()
    val yearMonthSummaries by viewModel.yearMonthSummaries.collectAsStateWithLifecycle()
    val annualExpenses by viewModel.annualExpenses.collectAsStateWithLifecycle()

    val isAnnualFolderSelected = remember(selectedFolder) {
        selectedFolder != null && FolderMatcher.getCanonicalGroupId(selectedFolder!!) == "ANNUAL"
    }
    val sortedAnnualCommitments = remember(annualExpenses) {
        annualExpenses
            .filter { it.isAnnual && it.amount > 0L }
            .sortedWith(compareByDescending<ExpenseEntity> { it.amount }.thenBy { it.title })
    }
    val annualCommitmentsTotal = remember(sortedAnnualCommitments) {
        sortedAnnualCommitments.sumOf { it.amount }
    }
    val annualCommitmentSummaries = remember(sortedAnnualCommitments) {
        AnnualCommitmentsReportHelper.buildAnnualCommitmentSummaries(sortedAnnualCommitments)
    }
    val selectedFolderItemSummaries = remember(selectedFolder, folderExpenses, isAnnualFolderSelected) {
        if (selectedFolder == null || isAnnualFolderSelected) {
            emptyList()
        } else {
            AnnualCommitmentsReportHelper.buildSelectedFolderItemSummaries(folderExpenses)
        }
    }

    val filteredSearchResults = remember(searchQuery, allExpandedExpenses) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            val q = normalizeReportSearchText(searchQuery)
            allExpandedExpenses.filter { item ->
                normalizeReportSearchText(item.entity.title).contains(q) ||
                normalizeReportSearchText(item.effectiveFolder).contains(q) ||
                normalizeReportSearchText(item.entity.customFolder.orEmpty()).contains(q) ||
                normalizeReportSearchText(item.entity.note).contains(q) ||
                PersianDateHelper.toEnglishDigits(item.entity.shamsiDateString).contains(q)
            }.sortedWith(
                compareByDescending<com.example.data.model.ResolvedExpense> { it.entity.shamsiDateString }
                    .thenByDescending { it.entity.timestamp }
            )
        }
    }
    val searchResultsTotal = remember(filteredSearchResults) {
        filteredSearchResults.sumOf { it.entity.amount }
    }
    val groupedSearchResults = remember(filteredSearchResults) {
        CurrentMonthExpenseGrouper.groupExpenses(filteredSearchResults)
    }
    val groupedFolderExpenses = remember(folderExpenses) {
        CurrentMonthExpenseGrouper.groupExpenses(folderExpenses)
    }
    var expandedGroupKeys by rememberSaveable { mutableStateOf(listOf<String>()) }

    val activeFolderSummaries = remember(folderSummaries) {
        folderSummaries.filter { fs ->
            val k = FolderMatcher.toKey(fs.folderName)
            !(k.contains("نگهدارىماشین") || k.contains("نگهدارىخودرو") ||
                (k.contains("نگهداری") && (k.contains("ماشین") || k.contains("خودرو"))) ||
                FolderMatcher.getCanonicalGroupId(fs.folderName) == "CAR_MAINTENANCE") &&
                fs.totalAmount > 0
        }.sortedByDescending { it.totalAmount }
    }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val presets = remember {
        listOf(
            "این ماه",
            "ماه گذشته",
            "3 ماه اخیر",
            "4 ماه اخیر",
            "5 ماه اخیر",
            "6 ماه اخیر",
            "کل سال جاری"
        )
    }

    // Combine distinct folder names from custom folders and folder summaries without duplicate tabs,
    // and sort them intelligently: Highest expense first, then descending, and folders with 0 expense at the end!
    val availableFolderNames = remember(customFoldersList, folderSummaries) {
        val rawNames = mutableListOf<String>()
        rawNames.addAll(customFoldersList.map { it.name })
        folderSummaries.forEach { fs ->
            rawNames.add(fs.folderName)
        }
        if ("اینترنت" !in rawNames) rawNames.add("اینترنت")

        // Map each canonical group to its total expense amount in the current period
        val groupAmounts = mutableMapOf<String, Long>()
        for (fs in folderSummaries) {
            val grp = FolderMatcher.getCanonicalGroupId(fs.folderName)
            groupAmounts[grp] = (groupAmounts[grp] ?: 0L) + fs.totalAmount
        }

        val seenGroups = mutableSetOf<String>()
        val distinctNames = mutableListOf<String>()
        for (name in rawNames) {
            val k = FolderMatcher.toKey(name)
            // Exclude "هزینه های نگهداری ماشین" / "هزینه های نگهداری خودرو" as requested by user
            if (k.contains("نگهدارىماشین") || k.contains("نگهدارىخودرو") ||
                (k.contains("نگهداری") && (k.contains("ماشین") || k.contains("خودرو"))) ||
                FolderMatcher.getCanonicalGroupId(name) == "CAR_MAINTENANCE"
            ) {
                continue
            }

            val group = FolderMatcher.getCanonicalGroupId(name)
            if (group !in seenGroups) {
                seenGroups.add(group)
                val displayName = if (group == "MOTOR" || k.contains("موتور")) {
                    FolderMatcher.UNIFIED_MOTOR_FOLDER_NAME
                } else {
                    val cleanedName = FolderMatcher.cleanFolderName(name)
                    if (cleanedName.isNotBlank() && FolderMatcher.getCanonicalGroupId(name) == FolderMatcher.getCanonicalGroupId(cleanedName)) {
                        cleanedName
                    } else {
                        name
                    }
                }
                distinctNames.add(displayName)
            }
        }

        // مرتب‌سازی هوشمند: هر پوشه‌ای که در این بازه هزینه بیشتری دارد اول، و پوشه‌های بدون هزینه در آخر
        distinctNames.sortedWith(
            compareByDescending<String> { name ->
                val grp = FolderMatcher.getCanonicalGroupId(name)
                groupAmounts[grp] ?: 0L
            }.thenBy { it }
        )
    }

    val reportsHeaderContent: @Composable () -> Unit = {
        Spacer(modifier = Modifier.height(4.dp))

        // Screen Title & Export Action (Export button placed horizontally underneath the main title)
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "گزارش‌گیری و تحلیل هزینه‌ها",
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = appTextColor(MaterialTheme.colorScheme.onSurface),
                softWrap = true
            )
            Text(
                text = enDigits(if (currentSection == ReportsTabSection.FOLDER_REPORTS) "گزارش مستقل هر پوشه و نمودارها" else "تقویم سالانه و تحلیل ماهانه"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = appSecondaryTextColor(MaterialTheme.colorScheme.onSurfaceVariant),
                softWrap = true
            )

            // 🔍 کادر جستجوی سریع هزینه‌ها (بالای کادرهای خروجی اکسل و PDF)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = {
                    Text(
                        text = "جستجوی هزینه‌ها",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = true,
                        color = appSecondaryTextColor(MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "جستجو",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "پاک کردن",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = Color(0xFF059669),
                    unfocusedBorderColor = Color(0xFF10B981).copy(alpha = 0.8f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp)
                    .testTag("reports_global_search_input")
            )

            // Buttons for Excel (.xlsx) and PDF Report Exports matching the reference accounting table
            if (currentSection == ReportsTabSection.FOLDER_REPORTS) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val exportExpenses = if (searchQuery.isNotBlank()) filteredSearchResults else folderExpenses
                    val exportFolderTitle = if (searchQuery.isNotBlank()) "جستجوی «$searchQuery»" else selectedFolder

                    // 1. خروجی اکسل (Excel .xlsx)
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = Color(0xFFE8FAF2),
                        border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFF6EE7B7)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(enabled = !isExporting) {
                                if (exportExpenses.isEmpty()) {
                                    Toast.makeText(context, "هیچ هزینه‌ای برای خروجی گرفتن وجود ندارد", Toast.LENGTH_SHORT).show()
                                    return@clickable
                                }
                                isExporting = true
                                val expensesSnapshot = exportExpenses.toList()
                                val startSnap = filterState.startDate
                                val endSnap = filterState.endDate
                                val folderSnap = exportFolderTitle
                                val querySnap = searchQuery
                                Toast.makeText(context, "در حال ایجاد فایل اکسل...", Toast.LENGTH_SHORT).show()
                                coroutineScope.launch {
                                    try {
                                        val (xlsxBytes, fileName) = withContext(Dispatchers.IO) {
                                            val reportData = ReportTableExporter.processExpenses(
                                                expenses = expensesSnapshot,
                                                startDate = startSnap,
                                                endDate = endSnap,
                                                selectedFolder = folderSnap
                                            )
                                            val bytes = ReportTableExporter.createExcelWorkbook(reportData)
                                            val cleanStart = startSnap.replace("/", "-")
                                            val cleanEnd = endSnap.replace("/", "-")
                                            val safeQuery = querySnap.trim().replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
                                            val name = if (querySnap.isNotBlank()) {
                                                "Gozaresh_Hazineha_Jostojoo_${safeQuery.ifBlank { "search" }}.xlsx"
                                            } else {
                                                "Gozaresh_Hazineha_${cleanStart}_ta_${cleanEnd}.xlsx"
                                            }
                                            bytes to name
                                        }
                                        ReportTableExporter.shareGeneratedFile(
                                            context = context,
                                            fileBytes = xlsxBytes,
                                            fileName = fileName,
                                            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                            chooserTitle = "اشتراک‌گذاری و باز کردن فایل اکسل"
                                        )
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "خطا در ایجاد فایل اکسل. دوباره تلاش کنید.", Toast.LENGTH_SHORT).show()
                                    } finally {
                                        isExporting = false
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.TableChart,
                                contentDescription = "خروجی Excel",
                                tint = Color(0xFF047857),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = enDigits(if (searchQuery.isNotBlank()) "اکسل نتایج (${filteredSearchResults.size})" else "خروجی Excel"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF065F46),
                                maxLines = 2,
                                softWrap = true
                            )
                        }
                    }

                    // 2. خروجی پی‌دی‌اف (PDF) با فونت B Mitra و خطوط مشخص جدول
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = Color(0xFFFFF1F2),
                        border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFFFDA4AF)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(enabled = !isExporting) {
                                if (exportExpenses.isEmpty()) {
                                    Toast.makeText(context, "هیچ هزینه‌ای برای خروجی گرفتن وجود ندارد", Toast.LENGTH_SHORT).show()
                                    return@clickable
                                }
                                isExporting = true
                                val expensesSnapshot = exportExpenses.toList()
                                val startSnap = filterState.startDate
                                val endSnap = filterState.endDate
                                val folderSnap = exportFolderTitle
                                val querySnap = searchQuery
                                val appContext = context.applicationContext
                                Toast.makeText(context, "در حال ایجاد فایل PDF...", Toast.LENGTH_SHORT).show()
                                coroutineScope.launch {
                                    try {
                                        val (pdfBytes, fileName) = withContext(Dispatchers.IO) {
                                            val reportData = ReportTableExporter.processExpenses(
                                                expenses = expensesSnapshot,
                                                startDate = startSnap,
                                                endDate = endSnap,
                                                selectedFolder = folderSnap
                                            )
                                            val bytes = ReportTableExporter.createPdfDocument(appContext, reportData)
                                            val cleanStart = startSnap.replace("/", "-")
                                            val cleanEnd = endSnap.replace("/", "-")
                                            val safeQuery = querySnap.trim().replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
                                            val name = if (querySnap.isNotBlank()) {
                                                "Gozaresh_Hazineha_Jostojoo_${safeQuery.ifBlank { "search" }}.pdf"
                                            } else {
                                                "Gozaresh_Hazineha_${cleanStart}_ta_${cleanEnd}.pdf"
                                            }
                                            bytes to name
                                        }
                                        ReportTableExporter.shareGeneratedFile(
                                            context = context,
                                            fileBytes = pdfBytes,
                                            fileName = fileName,
                                            mimeType = "application/pdf",
                                            chooserTitle = "اشتراک‌گذاری و باز کردن فایل PDF"
                                        )
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "خطا در ایجاد فایل PDF. دوباره تلاش کنید.", Toast.LENGTH_SHORT).show()
                                    } finally {
                                        isExporting = false
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "خروجی PDF",
                                tint = Color(0xFFE11D48),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = enDigits(if (searchQuery.isNotBlank()) "PDF نتایج (${filteredSearchResults.size})" else "خروجی PDF"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF9F1239),
                                maxLines = 2,
                                softWrap = true
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Section Switcher: [📊 گزارش پوشه‌ها و فیلتر] | [📅 تقویم سالانه ۱۲ ماه]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Tab 1: Folder Reports
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (currentSection == ReportsTabSection.FOLDER_REPORTS) MaterialTheme.colorScheme.primary
                        else Color.Transparent
                    )
                    .clickable { currentSection = ReportsTabSection.FOLDER_REPORTS }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = null,
                        tint = if (currentSection == ReportsTabSection.FOLDER_REPORTS) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "گزارش پوشه‌ها و فیلتر",
                        fontSize = 11.5.sp,
                        fontWeight = if (currentSection == ReportsTabSection.FOLDER_REPORTS) FontWeight.Black else FontWeight.Bold,
                        color = if (currentSection == ReportsTabSection.FOLDER_REPORTS) Color.White else appTextColor(MaterialTheme.colorScheme.onSurface)
                    )
                }
            }

            // Tab 2: Annual Calendar
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (currentSection == ReportsTabSection.ANNUAL_CALENDAR) MaterialTheme.colorScheme.primary
                        else Color.Transparent
                    )
                    .clickable { currentSection = ReportsTabSection.ANNUAL_CALENDAR }
                    .padding(vertical = scaledDp(7.dp)),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = if (currentSection == ReportsTabSection.ANNUAL_CALENDAR) Color.White else appTextColor(MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.size(scaledDp(15.dp))
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "تقویم سالانه",
                        fontSize = 11.5.sp,
                        fontWeight = if (currentSection == ReportsTabSection.ANNUAL_CALENDAR) FontWeight.Black else FontWeight.Bold,
                        color = if (currentSection == ReportsTabSection.ANNUAL_CALENDAR) Color.White else appTextColor(MaterialTheme.colorScheme.onSurface)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = scaledDp(14.dp))
            .testTag("reports_screen")
    ) {
        when (currentSection) {
            ReportsTabSection.FOLDER_REPORTS -> {
                reportsHeaderContent()
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (searchQuery.isNotBlank()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                                border = androidx.compose.foundation.BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = enDigits("نتایج جستجو برای: «$searchQuery»"),
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = appTextColor(MaterialTheme.colorScheme.onSurface)
                                        )
                                        Text(
                                            text = enDigits("${filteredSearchResults.size} مورد هزینه یافت شد • جمع مبلغ: ${PersianDateHelper.formatCurrency(searchResultsTotal)}"),
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    TextButton(onClick = { viewModel.setSearchQuery("") }) {
                                        Text("پاک کردن", fontSize = 12.sp, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (filteredSearchResults.isEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(scaledDp(28.dp)),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.size(scaledDp(40.dp))
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "هیچ هزینه‌ای منطبق با «$searchQuery» یافت نشد",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = appTextColor(MaterialTheme.colorScheme.onSurface)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "می‌توانید کلمه دیگری مانند نام شخص، نام پوشه یا عنوان هزینه را جستجو کنید",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = appSecondaryTextColor(MaterialTheme.colorScheme.onSurfaceVariant)
                                        )
                                    }
                                }
                            }
                        } else {
                            items(
                                items = groupedSearchResults,
                                key = { group ->
                                    if (!group.isAnnual && group.items.size == 1) "search_s_${group.items.first().entity.id}"
                                    else "search_g_${group.groupKey}"
                                }
                            ) { group ->
                                if (!group.isAnnual && group.items.size == 1) {
                                    val singleItem = group.items.first()
                                    ExpenseItemCard(
                                        resolvedExpense = singleItem,
                                        onDeleteClick = { viewModel.deleteExpense(singleItem.entity) },
                                        onEditClick = { onEditExpense(singleItem.entity) }
                                    )
                                } else {
                                    val isExpanded = expandedGroupKeys.contains("search_${group.groupKey}")
                                    GroupedExpenseDropdownCard(
                                        group = group,
                                        isExpanded = isExpanded,
                                        onToggleExpand = {
                                            val k = "search_${group.groupKey}"
                                            expandedGroupKeys = if (isExpanded) expandedGroupKeys - k else expandedGroupKeys + k
                                        },
                                        onEditItem = onEditExpense,
                                        onDeleteItem = { entity -> viewModel.deleteExpense(entity) }
                                    )
                                }
                            }
                        }

                        item { Spacer(modifier = Modifier.height(70.dp)) }
                    } else {
                        // Folder Selector Card (Half Thickness)
                        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, Color(0xFF0EA5E9)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = scaledDp(12.dp), vertical = scaledDp(7.dp))) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(scaledDp(16.dp))
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "انتخاب پوشه برای گزارش‌گیری مستقل:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = appTextColor(MaterialTheme.colorScheme.onSurface),
                                softWrap = true
                            )
                        }

                        if (selectedFolder != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { viewModel.selectReportFolder(null) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "لغو فیلتر",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "همه",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // "All Folders" chip
                        item {
                            val isAllSelected = selectedFolder == null
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isAllSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { viewModel.selectReportFolder(null) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "📁 همه پوشه‌ها",
                                    fontSize = 11.sp,
                                    fontWeight = if (isAllSelected) FontWeight.Black else FontWeight.Bold,
                                    color = if (isAllSelected) Color.White else appTextColor(MaterialTheme.colorScheme.onSurface)
                                )
                            }
                        }

                        // Specific Folder chips (e.g. اینترنت، سوپرمارکت، بنزین، ...)
                        items(availableFolderNames, key = { it }) { fName ->
                            val isSelected = selectedFolder != null && FolderMatcher.isSameFolder(selectedFolder!!, fName)
                            val folderColor = customFoldersList.find { FolderMatcher.isSameFolder(it.name, fName) }?.let { Color(it.colorHex) }
                                ?: MaterialTheme.colorScheme.primary

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { viewModel.selectReportFolder(fName) }
                                    .padding(horizontal = scaledDp(9.dp), vertical = scaledDp(4.dp))
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else folderColor)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = fName,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                        color = if (isSelected) Color.White else appTextColor(MaterialTheme.colorScheme.onSurface)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Date Range Selector Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, Color(0xFF8B5CF6)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(scaledDp(14.dp))) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(scaledDp(20.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "تعیین بازه زمانی گزارش:",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = appTextColor(MaterialTheme.colorScheme.onSurface)
                        )
                    }

                    Spacer(modifier = Modifier.height(scaledDp(10.dp)))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(scaledDp(8.dp)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(presets, key = { it }) { preset ->
                            val isSelected = filterState.presetName == preset
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { viewModel.setDateRangePreset(preset) }
                                    .padding(horizontal = scaledDp(12.dp), vertical = scaledDp(6.dp))
                            ) {
                                Text(
                                    text = enDigits(preset),
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                    color = if (isSelected) Color.White else appTextColor(MaterialTheme.colorScheme.onSurface)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(scaledDp(12.dp)))

                    // Custom Date Pickers Row (از تاریخ ... تا تاریخ ...)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(scaledDp(10.dp))
                    ) {
                        // Start Date Card
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showStartDatePicker = true },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            border = BorderStroke(1.2.dp, Color(0xFF8B5CF6).copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(scaledDp(10.dp))) {
                                Text(
                                    text = "از تاریخ (شمسی):",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appSecondaryTextColor(MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(scaledDp(14.dp))
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = PersianDateHelper.toEnglishDigits(filterState.startDate),
                                        fontFamily = OutfitFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = appTextColor(MaterialTheme.colorScheme.onSurface)
                                    )
                                }
                            }
                        }

                        // End Date Card
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showEndDatePicker = true },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            border = BorderStroke(1.2.dp, Color(0xFF8B5CF6).copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(scaledDp(10.dp))) {
                                Text(
                                    text = "تا تاریخ (شمسی):",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appSecondaryTextColor(MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(scaledDp(14.dp))
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = PersianDateHelper.toEnglishDigits(filterState.endDate),
                                        fontFamily = OutfitFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = appTextColor(MaterialTheme.colorScheme.onSurface)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Summary Card for this Report (Compact, Proportionate, Zero Vertical Number Wrapping)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                border = BorderStroke(1.5.dp, Color(0xFF10B981)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = scaledDp(14.dp), vertical = scaledDp(10.dp)),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val title = when {
                        isAnnualFolderSelected -> "گزارش اختصاصی «تعهدات سالانه»"
                        selectedFolder != null -> "گزارش اختصاصی «$selectedFolder»"
                        else -> "جمع کل در این بازه:"
                    }
                    val countBadgeText = if (isAnnualFolderSelected) {
                        "${sortedAnnualCommitments.size} تعهد سالانه"
                    } else {
                        "${folderExpenses.size} تراکنش"
                    }
                    val currentTotal = when {
                        isAnnualFolderSelected -> annualCommitmentsTotal
                        selectedFolder != null -> folderTotalAmount
                        else -> totalAmount
                    }
                    val secondaryMetricText = when {
                        isAnnualFolderSelected -> "سهم ماهانه: ${PersianDateHelper.formatCurrency(annualCommitmentsTotal / 12L)}/ماه"
                        selectedFolder != null -> "میانگین: ${PersianDateHelper.formatCurrency(averageMonthlyAmount)}/ماه"
                        else -> "${folderSummaries.size} پوشه فعال"
                    }

                    // Row 1: Full title (weight 1f so it never squeezes the badge) + non-wrapping count pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = appTextColor(MaterialTheme.colorScheme.onPrimaryContainer),
                            softWrap = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = enDigits(countBadgeText),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = appTextColor(MaterialTheme.colorScheme.onPrimaryContainer),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Row 2: Total amount & monthly average cleanly separated on horizontal lines (zero vertical digit breaks)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = enDigits(PersianDateHelper.formatCurrency(currentTotal)),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = enDigits(secondaryMetricText),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedFolder != null || isAnnualFolderSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                appTextColor(MaterialTheme.colorScheme.onPrimaryContainer)
                            },
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 📊 نمودار میله‌ای روند مخارج ماهانه و توزیع بودجه (Recharts-style Bar Chart)
        item {
            MonthlyTrendsBarChart(
                monthlyBreakdown = monthlyBreakdown,
                yearMonthSummaries = yearMonthSummaries,
                allExpenses = allExpandedExpenses,
                onEditExpense = onEditExpense,
                title = if (selectedFolder != null) "روند مخارج ماهانه «$selectedFolder»" else "نمودار میله‌ای روند مخارج ماهانه",
                subtitle = if (selectedFolder != null) "توزیع بودجه ماه به ماه پوشه انتخابی (با کلیک روی میله جزئیات ماه باز می‌شود)" else "توزیع بودجه و روند تغییرات ماه به ماه (با کلیک روی میله جزئیات ماه باز می‌شود)",
                modifier = Modifier.fillMaxWidth()
            )
        }

        // CRITICAL REQUIREMENT: Month-by-month breakdown (تفکیک ماه به ماه)
        // Shows e.g. how much Internet cost was in each month of the last 4-5 months!
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, Color(0xFFF43F5E)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShowChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selectedFolder != null) "تفکیک ماه به ماه پوشه «$selectedFolder»:" else "تفکیک ماه به ماه هزینه‌ها در این بازه:",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = appTextColor(MaterialTheme.colorScheme.onSurface),
                                softWrap = true
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = enDigits("${monthlyBreakdown.size} ماه"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (monthlyBreakdown.isEmpty()) {
                        Text(
                            text = "هزینه‌ای برای نمایش در این ماه‌ها ثبت نشده است",
                            fontSize = 12.sp,
                            color = appSecondaryTextColor(MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    } else {
                        monthlyBreakdown.forEach { mb ->
                            MonthBreakdownRow(
                                item = mb,
                                onEditExpense = onEditExpense,
                                onDeleteExpense = { entity -> viewModel.deleteExpense(entity) }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }
        }

        if (selectedFolder == null) {
            // وقتی همه پوشه‌ها انتخاب است: هزینه هر پوشه + نمودار میله‌ای مقایسه مخارج پوشه‌ها
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, Color(0xFF0D9488)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "هزینه به تفکیک هر پوشه:",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black,
                                        color = appTextColor(MaterialTheme.colorScheme.onSurface)
                                    )
                                    Text(
                                        text = "مجموع مخارج ثبت‌شده در هر پوشه (برای مشاهده ریز جزئیات روی پوشه بزنید)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = appSecondaryTextColor(MaterialTheme.colorScheme.onSurfaceVariant)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (activeFolderSummaries.isEmpty()) {
                            Text(
                                text = "هیچ هزینه‌ای در این بازه زمانی برای پوشه‌ها ثبت نشده است",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = appSecondaryTextColor(MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                activeFolderSummaries.forEach { folder ->
                                    val folderColor = Color(folder.colorHex)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { viewModel.selectReportFolder(folder.folderName) },
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.5.dp, folderColor),
                                        shape = RoundedCornerShape(14.dp),
                                        shadowElevation = 1.dp
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = scaledDp(14.dp), vertical = scaledDp(11.dp))
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(CircleShape)
                                                            .background(folderColor)
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                                                    val crispBlack = if (isDarkSurface) appTextColor(MaterialTheme.colorScheme.onSurface) else Color.Black
                                                    Text(
                                                        text = folder.folderName,
                                                        style = TextStyle(
                                                            fontFamily = LalezarFontFamily,
                                                            fontSize = 19.5.sp,
                                                            lineHeight = 25.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = crispBlack,
                                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                        ),
                                                        maxLines = 2,
                                                        softWrap = true
                                                    )
                                                }

                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                    contentDescription = null,
                                                    tint = folderColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(6.dp))

                                            FlowRow(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                val isDarkRowSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                                                val crispRowBlack = if (isDarkRowSurface) appTextColor(MaterialTheme.colorScheme.onSurface) else Color.Black
                                                Text(
                                                    text = enDigits(PersianDateHelper.formatCurrency(folder.totalAmount)),
                                                    fontFamily = OutfitFontFamily,
                                                    fontSize = 17.5.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = folderColor,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )

                                                Text(
                                                    text = enDigits("${folder.itemCount} تراکنش • ${folder.percentage.toInt()}% از کل"),
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = crispRowBlack,
                                                    maxLines = 1,
                                                    softWrap = false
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

            // نمودار میله‌ای مقایسه مخارج پوشه‌ها (بیشترین تا کمترین با یک نگاه)
            item {
                ModernBarChart(
                    folders = activeFolderSummaries,
                    title = "نمودار میله‌ای مقایسه مخارج پوشه‌ها (از بیشترین به کمترین)",
                    onFolderClick = { folder ->
                        viewModel.selectReportFolder(folder.folderName)
                    }
                )
            }
        } else if (isAnnualFolderSelected) {
            // وقتی «تعهدات سالانه» انتخاب شده: نمایش لیست کامل و دقیق تمام تعهدات سالانه با سهم درصدی دقیق
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = enDigits("لیست کامل تعهدات سالانه (${sortedAnnualCommitments.size} مورد):"),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black,
                            color = appTextColor(MaterialTheme.colorScheme.onSurface),
                            softWrap = true
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.selectReportFolder(null) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "بازگشت به همه پوشه‌ها",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "← بازگشت به نمایش همه پوشه‌ها و نمودار",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    softWrap = true
                                )
                            }
                        }
                    }
                }
            }

            if (sortedAnnualCommitments.isEmpty()) {
                item {
                    Text(
                        text = "هیچ تعهد سالانه‌ای ثبت نشده است",
                        fontSize = 12.5.sp,
                        color = appSecondaryTextColor(MaterialTheme.colorScheme.onSurfaceVariant),
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            } else {
                items(
                    items = sortedAnnualCommitments.indices.toList(),
                    key = { idx -> "annual_commitment_${sortedAnnualCommitments[idx].id}" }
                ) { idx ->
                    val entity = sortedAnnualCommitments[idx]
                    val sliceColor = com.example.ui.components.VibrantPieColors[idx % com.example.ui.components.VibrantPieColors.size]
                    val pct = if (annualCommitmentsTotal > 0L) {
                        (entity.amount.toDouble() / annualCommitmentsTotal.toDouble()) * 100.0
                    } else 0.0
                    val monthlyShare = entity.amount / 12L

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onEditExpense(entity) }
                            .testTag("annual_report_commitment_${entity.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.4.dp, sliceColor.copy(alpha = 0.8f)),
                        shadowElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(sliceColor)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = enDigits("${idx + 1}. ${entity.title}"),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = appTextColor(MaterialTheme.colorScheme.onSurface),
                                        maxLines = 2,
                                        softWrap = true
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = sliceColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, sliceColor.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = enDigits(com.example.ui.components.formatPiePercentage(pct)),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = sliceColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = enDigits("مبلغ سالانه: ${PersianDateHelper.formatCurrency(entity.amount)}"),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = sliceColor
                                )
                                Text(
                                    text = enDigits("ماهانه: ${PersianDateHelper.formatCurrency(monthlyShare)}"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appSecondaryTextColor(MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // وقتی یک پوشه خاص انتخاب شده است: نمایش ریز مخارج آن پوشه همراه با دکمه افقی در زیر عنوان اصلی
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        val folderCountText = if (groupedFolderExpenses.size == folderExpenses.size) {
                            "${folderExpenses.size} تراکنش"
                        } else {
                            "${groupedFolderExpenses.size} دسته (${folderExpenses.size} تراکنش)"
                        }
                        Text(
                            text = enDigits("ریز مخارج پوشه «$selectedFolder» ($folderCountText):"),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = appTextColor(MaterialTheme.colorScheme.onSurface),
                            softWrap = true
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // دکمه بازگشت افقی و خوانا در زیر عنوان اصلی (جلوگیری ۱۰۰٪ از شکستن عمودی حروف)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.selectReportFolder(null) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "بازگشت به همه پوشه‌ها",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "← بازگشت به نمایش همه پوشه‌ها و نمودار",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    softWrap = true
                                )
                            }
                        }
                    }
                }
            }

            // List of transactions in this specific folder (grouped smartly with expandable dropdowns)
            if (groupedFolderExpenses.isEmpty()) {
                item {
                    Text(
                        text = "هیچ هزینه‌ای برای این پوشه در این بازه زمانی ثبت نشده است",
                        fontSize = 12.5.sp,
                        color = appSecondaryTextColor(MaterialTheme.colorScheme.onSurfaceVariant),
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            } else {
                items(
                    items = groupedFolderExpenses,
                    key = { group ->
                        if (!group.isAnnual && group.items.size == 1) "folder_s_${group.items.first().entity.id}"
                        else "folder_g_${group.groupKey}"
                    }
                ) { group ->
                    if (!group.isAnnual && group.items.size == 1) {
                        val singleItem = group.items.first()
                        ExpenseItemCard(
                            resolvedExpense = singleItem,
                            onDeleteClick = { viewModel.deleteExpense(singleItem.entity) },
                            onEditClick = { onEditExpense(singleItem.entity) }
                        )
                    } else {
                        val k = "folder_${selectedFolder}_${group.groupKey}"
                        val isExpanded = expandedGroupKeys.contains(k)
                        GroupedExpenseDropdownCard(
                            group = group,
                            isExpanded = isExpanded,
                            onToggleExpand = {
                                expandedGroupKeys = if (isExpanded) expandedGroupKeys - k else expandedGroupKeys + k
                            },
                            onEditItem = onEditExpense,
                            onDeleteItem = { entity -> viewModel.deleteExpense(entity) }
                        )
                    }
                }
            }
        }

        // پای‌چارت دایره‌ای (Pie Chart) در انتهای تب گزارش‌ها — کاملاً منطبق با پوشه یا تعهدات سالانه انتخابی
        item {
            Spacer(modifier = Modifier.height(8.dp))
            when {
                isAnnualFolderSelected -> {
                    ExpensePieChartCard(
                        folderSummaries = annualCommitmentSummaries,
                        totalAmount = annualCommitmentsTotal,
                        title = "نمودار سهم تعهدات سالانه (پای‌چارت دایره‌ای)",
                        subtitle = "تفکیک دقیق تمام ${sortedAnnualCommitments.size} تعهد سالانه بر اساس مبلغ هر تعهد",
                        legendTitle = "لیست تعهدات سالانه و سهم درصدی هر تعهد:",
                        centerLabel = "مجموع تعهدات"
                    )
                }
                selectedFolder != null -> {
                    ExpensePieChartCard(
                        folderSummaries = selectedFolderItemSummaries,
                        totalAmount = folderTotalAmount,
                        title = "نمودار سهم مخارج پوشه «$selectedFolder»",
                        subtitle = "توزیع درصد هزینه‌های ثبت‌شده در پوشه «$selectedFolder»",
                        legendTitle = "راهنمای اقلام پوشه «$selectedFolder» و سهم درصدی:",
                        centerLabel = "مجموع پوشه"
                    )
                }
                else -> {
                    ExpensePieChartCard(
                        folderSummaries = activeFolderSummaries,
                        totalAmount = totalAmount
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(70.dp)) }
    }
}
}
ReportsTabSection.ANNUAL_CALENDAR -> {
    AnnualCalendarScreen(
        viewModel = viewModel,
        onAddExpenseInMonth = onAddExpenseInMonth,
        onEditExpense = onEditExpense,
        topHeader = reportsHeaderContent,
        modifier = Modifier.fillMaxSize()
    )
}
}
}

    if (showStartDatePicker) {
        val sClean = PersianDateHelper.toEnglishDigits(filterState.startDate)
        val parts = sClean.split("/")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: PersianDateHelper.getShamsiDate().year
        val m = parts.getOrNull(1)?.toIntOrNull() ?: PersianDateHelper.getShamsiDate().month
        val d = parts.getOrNull(2)?.toIntOrNull() ?: 1

        PersianDatePickerDialog(
            initialYear = y,
            initialMonth = m,
            initialDay = d,
            onDateSelected = { year, month, day, formatted ->
                viewModel.setCustomDateRange(formatted, filterState.endDate)
                showStartDatePicker = false
            },
            onDismissRequest = { showStartDatePicker = false }
        )
    }

    if (showEndDatePicker) {
        val eClean = PersianDateHelper.toEnglishDigits(filterState.endDate)
        val parts = eClean.split("/")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: PersianDateHelper.getShamsiDate().year
        val m = parts.getOrNull(1)?.toIntOrNull() ?: PersianDateHelper.getShamsiDate().month
        val d = parts.getOrNull(2)?.toIntOrNull() ?: PersianDateHelper.getShamsiDate().day

        PersianDatePickerDialog(
            initialYear = y,
            initialMonth = m,
            initialDay = d,
            onDateSelected = { year, month, day, formatted ->
                viewModel.setCustomDateRange(filterState.startDate, formatted)
                showEndDatePicker = false
            },
            onDismissRequest = { showEndDatePicker = false }
        )
    }
}

private fun normalizeReportSearchText(input: String): String {
    if (input.isEmpty()) return ""
    return PersianDateHelper.toEnglishDigits(input)
        .lowercase()
        .replace('ي', 'ی')
        .replace('ك', 'ک')
        .replace('ة', 'ه')
        .replace('آ', 'ا')
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .trim()
}



package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DailyWageBreakdown
import com.example.domain.JalaliCalendar
import com.example.domain.JalaliDate
import com.example.domain.JalaliYearMonth
import com.example.domain.ShiftRecord
import com.example.domain.ShiftStatus
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.components.sanitizeMoneyDigits
import com.example.ui.theme.LocalShiftStatusColors
import com.example.ui.viewmodel.PayrollUiState

@Composable
fun CalendarScreen(
    state: PayrollUiState.Ready,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToToday: () -> Unit,
    onSelectDate: (JalaliDate) -> Unit,
    onOpenMultiDayLeave: () -> Unit
) {
    val summary = state.summary
    val statusColors = LocalShiftStatusColors.current
    val firstDate = JalaliDate(state.selectedMonth.year, state.selectedMonth.month, 1)
    val leadingBlanks = JalaliCalendar.dayOfWeekIndex(firstDate)
    val totalCells = leadingBlanks + summary.dailyBreakdowns.size
    val rowsCount = (totalCells + 6) / 7

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Month Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onPreviousMonth,
                            modifier = Modifier.testTag("calendar_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "ماه قبل"
                            )
                        }
                        Text(
                            text = state.selectedMonth.formatPersianTitle(),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier.testTag("calendar_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "ماه بعد"
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onJumpToToday,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("calendar_today_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("امروز", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Multi-day Leave + Substitute Payment Banner Button
            item {
                FilledTonalButton(
                    onClick = onOpenMultiDayLeave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("calendar_multi_day_leave_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        tint = statusColors.paidLeaveAzure,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ثبت مرخصی چندروزه و مبلغ پرستار جایگزین",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Calendar Grid Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        // Weekday Headers (Saturday -> Friday)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            JalaliCalendar.WEEKDAY_SHORT_NAMES.forEachIndexed { idx, label ->
                                val isFri = idx == 6
                                Text(
                                    text = label,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFri) statusColors.fridayGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Days Matrix
                        for (row in 0 until rowsCount) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (col in 0 until 7) {
                                    val cellIdx = row * 7 + col
                                    val dayIdx = cellIdx - leadingBlanks
                                    if (dayIdx in summary.dailyBreakdowns.indices) {
                                        val breakdown = summary.dailyBreakdowns[dayIdx]
                                        val isToday = breakdown.date == state.today
                                        CalendarDayCell(
                                            breakdown = breakdown,
                                            isToday = isToday,
                                            modifier = Modifier.weight(1f),
                                            onClick = { onSelectDate(breakdown.date) }
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f).aspectRatio(0.76f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Clear 2x2 Status Legend Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "راهنمای وضعیت‌ها در تقویم (روی هر روز بزنید)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LegendStatusTile(
                                title = "حاضر",
                                subtitle = "شیفت کامل ثبت شده",
                                accentColor = statusColors.present,
                                containerColor = statusColors.presentContainer,
                                modifier = Modifier.weight(1f)
                            )
                            LegendStatusTile(
                                title = "جمعه ۱.۵×",
                                subtitle = "اضافه‌کاری روز جمعه",
                                accentColor = statusColors.fridayGold,
                                containerColor = statusColors.fridayGoldContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LegendStatusTile(
                                title = "مرخصی (جایگزین)",
                                subtitle = "کسر مبلغ پرستار جایگزین",
                                accentColor = statusColors.paidLeaveAzure,
                                containerColor = statusColors.paidLeaveAzureContainer,
                                modifier = Modifier.weight(1f)
                            )
                            LegendStatusTile(
                                title = "غایب (کسر حقوق)",
                                subtitle = "فقط کسر مزد همان ۱ روز",
                                accentColor = statusColors.absentRose,
                                containerColor = statusColors.absentRoseContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Recent Logged Days in this Month
            val notableDays = summary.dailyBreakdowns.filter {
                it.status != ShiftStatus.OFF || it.bonus > 0L || it.penalty > 0L || it.substituteCost > 0L || !it.record?.note.isNullOrBlank()
            }.reversed()

            if (notableDays.isNotEmpty()) {
                item {
                    Text(
                        text = "شیفت‌ها و مرخصی‌های ثبت‌شده این ماه (${JalaliCalendar.toPersianDigits(notableDays.size.toString())} روز)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                items(notableDays.size, key = { notableDays[it].date.dateKey }) { idx ->
                    val day = notableDays[idx]
                    LoggedShiftRowCard(
                        day = day,
                        currencyUnit = summary.currencyUnit,
                        onClick = { onSelectDate(day.date) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun CalendarDayCell(
    breakdown: DailyWageBreakdown,
    isToday: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val statusColors = LocalShiftStatusColors.current
    val isSubstituteLeave = breakdown.status == ShiftStatus.UNPAID_LEAVE ||
        breakdown.status == ShiftStatus.PAID_LEAVE ||
        breakdown.substituteCost > 0L

    val bgColor = when {
        breakdown.isFriday && breakdown.status == ShiftStatus.PRESENT -> statusColors.fridayGoldContainer
        breakdown.status == ShiftStatus.PRESENT -> statusColors.presentContainer
        breakdown.status == ShiftStatus.ABSENT -> statusColors.absentRoseContainer
        isSubstituteLeave -> statusColors.paidLeaveAzureContainer
        breakdown.isFriday -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
    }

    val textColor = when {
        breakdown.isFriday && breakdown.status == ShiftStatus.PRESENT -> statusColors.fridayGold
        breakdown.status == ShiftStatus.PRESENT -> statusColors.present
        breakdown.status == ShiftStatus.ABSENT -> statusColors.absentRose
        isSubstituteLeave -> statusColors.paidLeaveAzure
        breakdown.isFriday -> statusColors.fridayGold
        else -> MaterialTheme.colorScheme.onSurface
    }

    val microLabel = when {
        breakdown.isFriday && breakdown.status == ShiftStatus.PRESENT -> "۱.۵×"
        breakdown.status == ShiftStatus.PRESENT -> "حاضر"
        breakdown.status == ShiftStatus.ABSENT -> "غایب"
        isSubstituteLeave -> if (breakdown.substituteCost > 0L) "جایگزین" else "مرخصی"
        breakdown.isFriday -> "جمعه"
        else -> ""
    }

    Box(
        modifier = modifier
            .aspectRatio(0.76f)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .then(
                if (isToday) {
                    Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(12.dp)
                    )
                } else Modifier
            )
            .clickable { onClick() }
            .testTag("calendar_day_${breakdown.date.day}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = JalaliCalendar.toPersianDigits(breakdown.date.day.toString()),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isToday || breakdown.status != ShiftStatus.OFF) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1
            )
            if (microLabel.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (breakdown.isFriday && breakdown.status == ShiftStatus.PRESENT) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "جمعه کاری",
                            tint = statusColors.fridayGold,
                            modifier = Modifier.size(9.dp)
                        )
                    }
                    Text(
                        text = microLabel,
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        fontWeight = if (breakdown.status != ShiftStatus.OFF) FontWeight.Bold else FontWeight.Normal,
                        color = if (breakdown.status == ShiftStatus.OFF) textColor.copy(alpha = 0.7f) else textColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                }
            }
            if (breakdown.bonus > 0L || breakdown.penalty > 0L) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 1.dp)
                ) {
                    if (breakdown.bonus > 0L) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(statusColors.bonusGreen)
                        )
                    }
                    if (breakdown.penalty > 0L) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(statusColors.penaltyCoral)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendStatusTile(
    title: String,
    subtitle: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = containerColor.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LoggedShiftRowCard(
    day: DailyWageBreakdown,
    currencyUnit: String,
    onClick: () -> Unit
) {
    val statusColors = LocalShiftStatusColors.current
    val isSubstituteLeave = day.status == ShiftStatus.UNPAID_LEAVE ||
        day.status == ShiftStatus.PAID_LEAVE ||
        day.substituteCost > 0L

    val badgeColor = when {
        day.isFriday && day.status == ShiftStatus.PRESENT -> statusColors.fridayGold
        day.status == ShiftStatus.PRESENT -> statusColors.present
        day.status == ShiftStatus.ABSENT -> statusColors.absentRose
        isSubstituteLeave -> statusColors.paidLeaveAzure
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = day.date.formatPersianFull(),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val statusDesc = when {
                    day.isFriday && day.status == ShiftStatus.PRESENT -> "شیفت جمعه • اضافه‌کاری ۱.۵ برابر"
                    day.status == ShiftStatus.PRESENT -> "حاضر • شیفت کامل"
                    day.status == ShiftStatus.ABSENT -> "غایب • فقط کسر حقوق همین ۱ روز"
                    isSubstituteLeave && day.substituteCost > 0L -> {
                        val sub = day.substituteName.ifBlank { "پرستار جایگزین" }
                        "مرخصی (پرستار جایگزین: $sub)"
                    }
                    isSubstituteLeave -> "مرخصی • بدون ثبت مبلغ جایگزین"
                    else -> day.status.persianLabel
                }
                Text(
                    text = statusDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = badgeColor,
                    fontWeight = FontWeight.SemiBold
                )
                if (!day.record?.note.isNullOrBlank()) {
                    Text(
                        text = day.record!!.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                if (day.deduction > 0L) {
                    Text(
                        text = JalaliCalendar.formatMoney(-day.deduction, currencyUnit),
                        style = MaterialTheme.typography.labelLarge,
                        color = badgeColor
                    )
                    Text(
                        text = when {
                            day.status == ShiftStatus.ABSENT -> "کسر مزد ۱ روز"
                            day.substituteCost > 0L -> "کسر مبلغ جایگزین"
                            else -> "کسر مزد روزانه"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor
                    )
                } else if (day.baseOrOvertimePay > 0L) {
                    Text(
                        text = JalaliCalendar.formatMoney(day.baseOrOvertimePay, currencyUnit, showSign = true),
                        style = MaterialTheme.typography.labelLarge,
                        color = badgeColor
                    )
                }
                if (day.bonus > 0L) {
                    Text(
                        text = "پاداش ${JalaliCalendar.formatMoney(day.bonus, "", showSign = true)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColors.bonusGreen
                    )
                }
                if (day.penalty > 0L) {
                    Text(
                        text = "جریمه ${JalaliCalendar.formatMoney(-day.penalty, "")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColors.penaltyCoral
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShiftEditorBottomSheet(
    date: JalaliDate,
    existingRecord: ShiftRecord?,
    caregiverName: String,
    dailyWage: Long,
    fridayWage: Long,
    currencyUnit: String,
    onDismiss: () -> Unit,
    onSave: (
        status: ShiftStatus,
        bonus: Long,
        penalty: Long,
        substituteCost: Long,
        substituteName: String,
        note: String
    ) -> Unit,
    onDelete: () -> Unit
) {
    val isFriday = JalaliCalendar.isFriday(date)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val statusColors = LocalShiftStatusColors.current

    var selectedStatus by remember(date) {
        val initial = existingRecord?.resolvedStatus()
        mutableStateOf(
            when (initial) {
                ShiftStatus.PAID_LEAVE -> ShiftStatus.UNPAID_LEAVE
                null -> ShiftStatus.PRESENT
                else -> initial
            }
        )
    }
    var substituteCostText by remember(date) {
        mutableStateOf(
            existingRecord?.substituteCost?.takeIf { it > 0L }?.toString() ?: ""
        )
    }
    var substituteNameText by remember(date) {
        mutableStateOf(existingRecord?.substituteName ?: "")
    }
    var bonusText by remember(date) {
        mutableStateOf(
            existingRecord?.bonusAmount?.takeIf { it > 0L }?.toString() ?: ""
        )
    }
    var penaltyText by remember(date) {
        mutableStateOf(
            existingRecord?.penaltyAmount?.takeIf { it > 0L }?.toString() ?: ""
        )
    }
    var noteText by remember(date) {
        mutableStateOf(existingRecord?.note ?: "")
    }

    val moneyTransformation = remember { ThousandSeparatorVisualTransformation() }

    val subCostVal = substituteCostText.toLongOrNull() ?: 0L
    val bonusVal = bonusText.toLongOrNull() ?: 0L
    val penaltyVal = penaltyText.toLongOrNull() ?: 0L
    val isSubstituteLeave = selectedStatus == ShiftStatus.UNPAID_LEAVE
    val isAbsent = selectedStatus == ShiftStatus.ABSENT

    val previewPay = when {
        isFriday && selectedStatus == ShiftStatus.PRESENT -> fridayWage + bonusVal - penaltyVal
        isFriday && isSubstituteLeave -> -subCostVal + bonusVal - penaltyVal
        isFriday -> bonusVal - penaltyVal
        selectedStatus == ShiftStatus.PRESENT -> dailyWage + bonusVal - penaltyVal
        isSubstituteLeave -> -(if (subCostVal > 0L) subCostVal else dailyWage) + bonusVal - penaltyVal
        isAbsent -> -dailyWage + bonusVal - penaltyVal
        else -> bonusVal - penaltyVal
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = date.formatPersianFull(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isFriday) {
                        "جمعه • حضور $caregiverName با نرخ ۱.۵ برابر محاسبه می‌شود"
                    } else {
                        "روز عادی • مرخصی جایگزین: کسر مبلغ پرستار جایگزین | غایب: فقط کسر مزد همین ۱ روز"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isFriday) statusColors.fridayGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Status options (No Paid Leave — Narges has no paid leave)
            val availableStatuses = if (isFriday) {
                listOf(ShiftStatus.PRESENT, ShiftStatus.UNPAID_LEAVE, ShiftStatus.OFF)
            } else {
                listOf(
                    ShiftStatus.PRESENT,
                    ShiftStatus.UNPAID_LEAVE,
                    ShiftStatus.ABSENT,
                    ShiftStatus.OFF
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableStatuses.forEach { st ->
                    val label = if (isFriday && st == ShiftStatus.PRESENT) "حاضر جمعه (۱.۵×)" else st.persianLabel
                    val (chipBg, chipFg) = when {
                        isFriday && st == ShiftStatus.PRESENT -> statusColors.fridayGoldContainer to statusColors.fridayGold
                        st == ShiftStatus.PRESENT -> statusColors.presentContainer to statusColors.present
                        st == ShiftStatus.UNPAID_LEAVE -> statusColors.paidLeaveAzureContainer to statusColors.paidLeaveAzure
                        st == ShiftStatus.ABSENT -> statusColors.absentRoseContainer to statusColors.absentRose
                        else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                    }
                    FilterChip(
                        selected = selectedStatus == st,
                        onClick = { selectedStatus = st },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("shift_status_${st.name}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = chipBg,
                            selectedLabelColor = chipFg
                        )
                    )
                }
            }

            // Substitute Caregiver Payment Prompt ONLY for Leave with Substitute (UNPAID_LEAVE)
            if (isSubstituteLeave) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = statusColors.paidLeaveAzureContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, statusColors.paidLeaveAzure.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "مبلغ پرداختی به پرستار جایگزین چقدر بود؟",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColors.paidLeaveAzure
                        )
                        Text(
                            text = "این مبلغ دقیقاً از حقوق نهایی $caregiverName کسر می‌شود. در صورت خالی گذاشتن، مزد عادی همین روز (${JalaliCalendar.formatMoney(dailyWage, currencyUnit)}) کسر می‌گردد.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = substituteCostText,
                            onValueChange = { substituteCostText = sanitizeMoneyDigits(it, maxDigits = 10) },
                            label = { Text("مبلغ پرداختی به پرستار جایگزین ($currencyUnit)") },
                            placeholder = { Text("مثلاً: ۱,۰۰۰,۰۰۰") },
                            singleLine = true,
                            visualTransformation = moneyTransformation,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shift_substitute_cost_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = substituteNameText,
                            onValueChange = { substituteNameText = it.take(60) },
                            label = { Text("نام پرستار جایگزین (اختیاری)") },
                            placeholder = { Text("مثلاً: خانم رضایی") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shift_substitute_name_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            }

            // Clear Absence Notice (NO substitute cost input — strictly 1 day's wage deduction)
            if (isAbsent) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = statusColors.absentRoseContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, statusColors.absentRose.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = statusColors.absentRose,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "غایب — فقط کسر حقوق همین ۱ روز",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColors.absentRose
                            )
                            Text(
                                text = "مبلغ جدیدی بابت پرستار جایگزین اضافه نمی‌شود و فقط مزد عادی همین یک روز (${JalaliCalendar.formatMoney(dailyWage, currencyUnit)}) از حقوق $caregiverName کسر می‌گردد.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Bonus and Penalty inputs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = bonusText,
                    onValueChange = { bonusText = sanitizeMoneyDigits(it, maxDigits = 10) },
                    label = { Text("پاداش ($currencyUnit)") },
                    singleLine = true,
                    visualTransformation = moneyTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shift_bonus_input"),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = penaltyText,
                    onValueChange = { penaltyText = sanitizeMoneyDigits(it, maxDigits = 10) },
                    label = { Text("جریمه ($currencyUnit)") },
                    singleLine = true,
                    visualTransformation = moneyTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shift_penalty_input"),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // Note input
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it.take(300) },
                label = { Text("یادداشت (اختیاری)") },
                placeholder = { Text("مثلاً: علت مرخصی یا توضیح پاداش/جریمه...") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shift_note_input"),
                shape = RoundedCornerShape(14.dp)
            )

            // Live Wage Preview
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isSubstituteLeave && subCostVal > 0L -> "کسر مبلغ پرستار جایگزین:"
                            isAbsent -> "کسر حقوق ۱ روز غیبت:"
                            else -> "اثر مالی این روز:"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = JalaliCalendar.formatMoney(previewPay, currencyUnit, showSign = true),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (previewPay < 0L) {
                            if (isSubstituteLeave) statusColors.paidLeaveAzure else statusColors.absentRose
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingRecord != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("shift_delete_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف ثبت",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            selectedStatus,
                            bonusVal,
                            penaltyVal,
                            if (isSubstituteLeave) subCostVal else 0L,
                            if (isSubstituteLeave) substituteNameText else "",
                            noteText
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("shift_save_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ذخیره در تقویم ابری", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiDayLeaveBottomSheet(
    yearMonth: JalaliYearMonth,
    defaultStartDay: Int,
    caregiverName: String,
    currencyUnit: String,
    onDismiss: () -> Unit,
    onConfirm: (
        startDay: Int,
        dayCount: Int,
        totalSubstituteCost: Long,
        substituteName: String,
        includeFridays: Boolean,
        note: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val statusColors = LocalShiftStatusColors.current
    val maxDayInMonth = JalaliCalendar.daysInMonth(yearMonth.year, yearMonth.month)

    var startDay by remember { mutableIntStateOf(defaultStartDay.coerceIn(1, maxDayInMonth)) }
    var dayCount by remember { mutableIntStateOf(3) }
    var totalCostText by remember { mutableStateOf("") }
    var inputModePerDay by remember { mutableStateOf(false) }
    var substituteName by remember { mutableStateOf("") }
    var includeFridays by remember { mutableStateOf(false) }
    var noteText by remember { mutableStateOf("") }

    val moneyTransformation = remember { ThousandSeparatorVisualTransformation() }
    val enteredAmount = totalCostText.toLongOrNull() ?: 0L
    val computedTotal = if (inputModePerDay) enteredAmount * dayCount else enteredAmount
    val computedPerDay = if (dayCount > 0) computedTotal / dayCount else 0L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.EventBusy,
                    contentDescription = null,
                    tint = statusColors.paidLeaveAzure,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "ثبت مرخصی و هزینه پرستار جایگزین",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "مبلغ پرداختی به پرستار جایگزین از حقوق نهایی $caregiverName کسر می‌شود",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Start Day and Day Count Steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "روز شروع (${yearMonth.monthName})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = { if (startDay > 1) startDay-- },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Text("−", style = MaterialTheme.typography.titleLarge)
                            }
                            Text(
                                text = JalaliCalendar.toPersianDigits(startDay.toString()),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { if (startDay < maxDayInMonth) startDay++ },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Text("+", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "تعداد روز مرخصی",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = { if (dayCount > 1) dayCount-- },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Text("−", style = MaterialTheme.typography.titleLarge)
                            }
                            Text(
                                text = "${JalaliCalendar.toPersianDigits(dayCount.toString())} روز",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { if (dayCount < 30) dayCount++ },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Text("+", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            }

            // Total vs Per-Day Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !inputModePerDay,
                    onClick = { inputModePerDay = false },
                    label = { Text("مبلغ کل برای ${JalaliCalendar.toPersianDigits(dayCount.toString())} روز") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = inputModePerDay,
                    onClick = { inputModePerDay = true },
                    label = { Text("مبلغ هر یک روز") },
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = totalCostText,
                onValueChange = { totalCostText = sanitizeMoneyDigits(it, maxDigits = 11) },
                label = {
                    Text(
                        if (inputModePerDay) {
                            "مبلغ پرداختی هر روز به پرستار جایگزین ($currencyUnit)"
                        } else {
                            "مبلغ کل پرداختی به پرستار جایگزین برای ${JalaliCalendar.toPersianDigits(dayCount.toString())} روز ($currencyUnit)"
                        }
                    )
                },
                placeholder = { Text(if (inputModePerDay) "مثلاً: ۱,۰۰۰,۰۰۰" else "مثلاً: ۳,۰۰۰,۰۰۰") },
                singleLine = true,
                visualTransformation = moneyTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("multi_leave_cost_input"),
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = substituteName,
                onValueChange = { substituteName = it.take(60) },
                label = { Text("نام پرستار جایگزین (اختیاری)") },
                placeholder = { Text("مثلاً: خانم رضایی") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("multi_leave_sub_name_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "شامل روزهای جمعه هم بشود؟",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = includeFridays,
                    onCheckedChange = { includeFridays = it }
                )
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it.take(250) },
                label = { Text("توضیحات (اختیاری)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            // Deduction Summary Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = statusColors.paidLeaveAzureContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "جمع کسر از حقوق نهایی $caregiverName:",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = JalaliCalendar.formatMoney(-computedTotal, currencyUnit),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusColors.paidLeaveAzure
                        )
                    }
                    if (computedTotal > 0L) {
                        Text(
                            text = "میانگین هر روز جایگزین: ${JalaliCalendar.formatMoney(computedPerDay, currencyUnit)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onConfirm(
                        startDay,
                        dayCount,
                        computedTotal,
                        substituteName,
                        includeFridays,
                        noteText
                    )
                },
                enabled = computedTotal > 0L,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("multi_leave_confirm_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("ثبت مرخصی و کسر از حقوق", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

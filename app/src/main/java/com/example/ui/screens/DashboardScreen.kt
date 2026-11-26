package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.JalaliCalendar
import com.example.domain.JalaliDate
import com.example.domain.ShiftStatus
import com.example.ui.theme.LocalShiftStatusColors
import com.example.ui.viewmodel.PayrollUiState

@Composable
fun DashboardScreen(
    state: PayrollUiState.Ready,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onQuickLogToday: (ShiftStatus) -> Unit,
    onOpenDateEditor: (JalaliDate) -> Unit,
    onOpenMultiDayLeave: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val summary = state.summary
    val statusColors = LocalShiftStatusColors.current
    val todayIsFriday = JalaliCalendar.isFriday(state.today)
    val todayStatus = state.todayShift?.resolvedStatus()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar: Caregiver greeting + Cloud Sync badge
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "پرونده حقوق ${summary.caregiverName}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = state.today.formatPersianFull(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        color = statusColors.presentContainer,
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.clickable { onOpenSettings() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = "همگام‌سازی ابری فعال",
                                tint = statusColors.present,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val syncLabel = when {
                                state.syncing -> "در حال همگام‌سازی..."
                                state.sharedWorkspaceActive -> "مشترک • ${state.sharedOwnerName}"
                                state.familyMembers.isNotEmpty() -> "اشتراک خانوادگی (${JalaliCalendar.toPersianDigits(state.familyMembers.size.toString())})"
                                else -> "همگام ابری"
                            }
                            Text(
                                text = syncLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColors.present
                            )
                        }
                    }
                }
            }

            // Month Switcher Bar
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onPreviousMonth,
                            modifier = Modifier.testTag("dashboard_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "ماه قبل"
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = state.selectedMonth.formatPersianTitle(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${JalaliCalendar.toPersianDigits(summary.regularWorkingDaysInMonth.toString())} روز عادی + ${JalaliCalendar.toPersianDigits(summary.fridaysInMonth.toString())} جمعه",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier.testTag("dashboard_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "ماه بعد"
                            )
                        }
                    }
                }
            }

            // Financial Hero Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    statusColors.heroGradientStart,
                                    statusColors.heroGradientEnd
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD178),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "خالص قابل پرداخت ${state.selectedMonth.monthName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }

                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = Color(0xFFFFD178),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (state.daysUntilPayday == 0) {
                                            "امروز موعد حقوق"
                                        } else {
                                            "${JalaliCalendar.toPersianDigits(state.daysUntilPayday.toString())} روز تا حقوق"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Text(
                            text = JalaliCalendar.formatMoney(summary.netPayableSalary, summary.currencyUnit),
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HeroRatePill(
                                label = "مزد روز عادی",
                                value = JalaliCalendar.formatMoney(summary.dailyWage, summary.currencyUnit),
                                modifier = Modifier.weight(1f)
                            )
                            HeroRatePill(
                                label = "مزد جمعه (${JalaliCalendar.toPersianDigits(summary.fridayMultiplier.toString())}×)",
                                value = JalaliCalendar.formatMoney(summary.fridayDailyWage, summary.currencyUnit),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Quick Today Shift Check-in Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (todayIsFriday) {
                                        "ثبت سریع شیفت جمعه (۱.۵ برابر)"
                                    } else {
                                        "ثبت سریع شیفت امروز"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (todayStatus != null && todayStatus != ShiftStatus.OFF) {
                                        val subCost = state.todayShift?.substituteCost ?: 0L
                                        if (subCost > 0L) {
                                            "مرخصی • هزینه پرستار جایگزین: ${JalaliCalendar.formatMoney(subCost, summary.currencyUnit)}"
                                        } else {
                                            "وضعیت فعلی ${summary.caregiverName}: ${todayStatus.persianLabel}"
                                        }
                                    } else {
                                        "آیا امروز ${summary.caregiverName} شیفت بوده است؟"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            FilledTonalButton(
                                onClick = { onOpenDateEditor(state.today) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("today_details_button")
                            ) {
                                Text("جزئیات", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onQuickLogToday(ShiftStatus.PRESENT) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("quick_present_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (todayIsFriday) statusColors.fridayGold else statusColors.present
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = if (todayIsFriday) Icons.Rounded.Star else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (todayIsFriday) "حاضر (جمعه)" else "حاضر بود",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }

                            if (!todayIsFriday) {
                                OutlinedButton(
                                    onClick = { onOpenDateEditor(state.today) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("quick_leave_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BeachAccess,
                                        contentDescription = null,
                                        tint = statusColors.absentRose,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "مرخصی / جایگزین",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = statusColors.absentRose
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onQuickLogToday(ShiftStatus.OFF) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("quick_friday_off_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(
                                        text = "تعطیل (نبود)",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        // Multi-day Leave & Substitute Payment shortcut
                        FilledTonalButton(
                            onClick = onOpenMultiDayLeave,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("dashboard_multi_day_leave_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cancel,
                                contentDescription = null,
                                tint = statusColors.absentRose,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ثبت مرخصی چندروزه و مبلغ پرستار جایگزین",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // 2x2 Financial Summary Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryMetricCard(
                            title = "حقوق پایه ماهانه",
                            value = JalaliCalendar.formatMoney(summary.monthlyBaseSalary, summary.currencyUnit),
                            subtitle = "شنبه تا پنج‌شنبه",
                            icon = Icons.Rounded.EventAvailable,
                            accentColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f),
                            onClick = onOpenCalendar
                        )
                        SummaryMetricCard(
                            title = "اضافه‌کاری جمعه",
                            value = JalaliCalendar.formatMoney(summary.fridayOvertimePay, summary.currencyUnit, showSign = true),
                            subtitle = "${JalaliCalendar.toPersianDigits(summary.fridayWorkedDays.toString())} جمعه کاری",
                            icon = Icons.Rounded.Star,
                            accentColor = statusColors.fridayGold,
                            containerColor = statusColors.fridayGoldContainer.copy(alpha = 0.7f),
                            modifier = Modifier.weight(1f),
                            onClick = onOpenCalendar
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryMetricCard(
                            title = "کسر جایگزین و غیبت",
                            value = JalaliCalendar.formatMoney(-summary.totalLeaveAndAbsenceDeductions, summary.currencyUnit),
                            subtitle = if (summary.substituteDeductions > 0L) {
                                "جایگزین: ${JalaliCalendar.formatNumber(summary.substituteDeductions)} (${JalaliCalendar.toPersianDigits(summary.leaveWithSubstituteDays.toString())} روز)"
                            } else {
                                "${JalaliCalendar.toPersianDigits(summary.absentDays.toString())} روز غیبت/مرخصی"
                            },
                            icon = Icons.Rounded.RemoveCircle,
                            accentColor = statusColors.absentRose,
                            containerColor = statusColors.absentRoseContainer.copy(alpha = 0.7f),
                            modifier = Modifier.weight(1f),
                            onClick = onOpenCalendar
                        )
                        SummaryMetricCard(
                            title = "پاداش و جریمه دستی",
                            value = JalaliCalendar.formatMoney(summary.totalBonuses - summary.totalPenalties, summary.currencyUnit, showSign = true),
                            subtitle = "پاداش: ${JalaliCalendar.formatNumber(summary.totalBonuses)} | جریمه: ${JalaliCalendar.formatNumber(summary.totalPenalties)}",
                            icon = Icons.Rounded.AddCircle,
                            accentColor = if (summary.totalBonuses >= summary.totalPenalties) statusColors.bonusGreen else statusColors.penaltyCoral,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenReports
                        )
                    }
                }
            }

            // Attendance Breakdown Strip
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenReports() },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "آمار حضور ${state.selectedMonth.monthName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MiniCountChip("حاضر عادی", summary.presentRegularDays, statusColors.present)
                            MiniCountChip("جمعه کاری", summary.fridayWorkedDays, statusColors.fridayGold)
                            MiniCountChip("مرخصی جایگزین", summary.leaveWithSubstituteDays, statusColors.paidLeaveAzure)
                            MiniCountChip("غیبت", summary.absentDays, statusColors.absentRose)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HeroRatePill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.82f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SummaryMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MiniCountChip(
    label: String,
    count: Int,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = JalaliCalendar.toPersianDigits(count.toString()),
            style = MaterialTheme.typography.titleLarge,
            color = color,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

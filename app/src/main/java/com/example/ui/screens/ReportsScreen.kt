package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.JalaliCalendar
import com.example.domain.MonthlyPayrollSummary
import com.example.domain.MonthlyTrendPoint
import com.example.export.ReportExporter
import com.example.ui.theme.LocalShiftStatusColors
import com.example.ui.viewmodel.PayrollUiState

@Composable
fun ReportsScreen(
    state: PayrollUiState.Ready,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val summary = state.summary
    val statusColors = LocalShiftStatusColors.current

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Month Selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "گزارش‌ها و نمودارها",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onPreviousMonth, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "ماه قبل")
                            }
                            Text(
                                text = state.selectedMonth.formatPersianTitle(),
                                style = MaterialTheme.typography.labelLarge
                            )
                            IconButton(onClick = onNextMonth, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "ماه بعد")
                            }
                        }
                    }
                }
            }

            // Export Actions Card (Excel + PDF)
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
                        Text(
                            text = "خروجی و اشتراک‌گذاری گزارش ${state.selectedMonth.monthName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    ReportExporter.exportExcelAndShare(context, summary).fold(
                                        onSuccess = { onMessage("فایل اکسل (.xlsx) آماده اشتراک‌گذاری شد.") },
                                        onFailure = { onMessage("خطا در ساخت فایل اکسل: ${it.localizedMessage}") }
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("export_excel_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = statusColors.present)
                            ) {
                                Icon(Icons.Rounded.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.export_excel), style = MaterialTheme.typography.labelMedium)
                            }

                            FilledTonalButton(
                                onClick = {
                                    ReportExporter.exportPdfAndShare(context, summary).fold(
                                        onSuccess = { onMessage("فایل PDF آماده اشتراک‌گذاری شد.") },
                                        onFailure = { onMessage("خطا در ساخت فایل PDF: ${it.localizedMessage}") }
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("export_pdf_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PictureAsPdf,
                                    contentDescription = null,
                                    tint = statusColors.absentRose,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("گزارش PDF", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Chart 1: Donut Salary Composition Chart
            item {
                SalaryCompositionDonutCard(summary = summary)
            }

            // Chart 2: 6-Month Payroll Bar Chart
            item {
                SixMonthBarChartCard(
                    trend = state.sixMonthTrend,
                    currencyUnit = summary.currencyUnit
                )
            }

            // Chart 3: Attendance Distribution Stacked Bar
            item {
                AttendanceDistributionCard(summary = summary)
            }

            // Detailed Financial Statement
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "ریز صورتحساب ماهانه",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatementLine("حقوق پایه (شنبه تا پنج‌شنبه)", JalaliCalendar.formatMoney(summary.monthlyBaseSalary, summary.currencyUnit))
                        StatementLine("نرخ هر روز عادی", JalaliCalendar.formatMoney(summary.dailyWage, summary.currencyUnit))
                        StatementLine(
                            "اضافه‌کاری جمعه (${JalaliCalendar.toPersianDigits(summary.fridayWorkedDays.toString())} روز × ${JalaliCalendar.toPersianDigits(summary.fridayMultiplier.toString())})",
                            JalaliCalendar.formatMoney(summary.fridayOvertimePay, summary.currencyUnit, showSign = true),
                            valueColor = statusColors.fridayGold
                        )
                        StatementLine(
                            "پاداش‌های دستی",
                            JalaliCalendar.formatMoney(summary.totalBonuses, summary.currencyUnit, showSign = true),
                            valueColor = statusColors.bonusGreen
                        )
                        StatementLine(
                            "کسر مبلغ پرستار جایگزین (${JalaliCalendar.toPersianDigits(summary.leaveWithSubstituteDays.toString())} روز مرخصی)",
                            JalaliCalendar.formatMoney(-summary.substituteDeductions, summary.currencyUnit),
                            valueColor = statusColors.absentRose
                        )
                        if (summary.absenceDeductions > 0L) {
                            StatementLine(
                                "کسر غیبت بدون جایگزین (${JalaliCalendar.toPersianDigits(summary.absentDays.toString())} روز)",
                                JalaliCalendar.formatMoney(-summary.absenceDeductions, summary.currencyUnit),
                                valueColor = statusColors.absentRose
                            )
                        }
                        StatementLine(
                            "جریمه‌های دستی",
                            JalaliCalendar.formatMoney(-summary.totalPenalties, summary.currencyUnit),
                            valueColor = statusColors.penaltyCoral
                        )
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                        StatementLine(
                            "خالص قابل پرداخت",
                            JalaliCalendar.formatMoney(summary.netPayableSalary, summary.currencyUnit),
                            valueColor = MaterialTheme.colorScheme.primary,
                            bold = true
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun SalaryCompositionDonutCard(summary: MonthlyPayrollSummary) {
    val statusColors = LocalShiftStatusColors.current
    val basePart = (summary.monthlyBaseSalary - summary.totalLeaveAndAbsenceDeductions).coerceAtLeast(0L)
    val fridayPart = summary.fridayOvertimePay
    val bonusPart = summary.totalBonuses
    val deductPart = summary.totalLeaveAndAbsenceDeductions + summary.totalPenalties

    val totalVolume = (basePart + fridayPart + bonusPart + deductPart).coerceAtLeast(1L).toFloat()

    val slices = listOf(
        Triple("پایه خالص", basePart, MaterialTheme.colorScheme.primary),
        Triple("جمعه ۱.۵×", fridayPart, statusColors.fridayGold),
        Triple("پاداش‌ها", bonusPart, statusColors.bonusGreen),
        Triple("جایگزین و کسورات", deductPart, statusColors.absentRose)
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "نمودار ترکیب حقوق ${summary.yearMonth.monthName}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(144.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        val strokeW = 22.dp.toPx()
                        val arcSize = Size(size.width, size.height)
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            size = arcSize,
                            style = Stroke(width = strokeW)
                        )
                        var startAngle = -90f
                        slices.forEach { (_, amount, color) ->
                            if (amount > 0L) {
                                val sweep = (amount.toFloat() / totalVolume) * 360f
                                drawArc(
                                    color = color,
                                    startAngle = startAngle,
                                    sweepAngle = sweep.coerceAtLeast(3f),
                                    useCenter = false,
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                )
                                startAngle += sweep
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "خالص",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = JalaliCalendar.formatNumber(summary.netPayableSalary),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    slices.forEach { (label, amount, color) ->
                        val pct = ((amount.toFloat() / totalVolume) * 100f).toInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "${JalaliCalendar.toPersianDigits(pct.toString())}٪",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = color
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SixMonthBarChartCard(
    trend: List<MonthlyTrendPoint>,
    currencyUnit: String
) {
    val maxVal = trend.maxOfOrNull { it.netPayable }?.coerceAtLeast(1L) ?: 1L
    val barColor = MaterialTheme.colorScheme.primary
    val fridayColor = LocalShiftStatusColors.current.fridayGold
    val gridColor = MaterialTheme.colorScheme.outlineVariant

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
            Text(
                text = "روند ۶ ماهه حقوق پرداختی ($currencyUnit)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {
                val count = trend.size.coerceAtLeast(1)
                val slotW = size.width / count
                val barW = (slotW * 0.46f).coerceAtMost(32.dp.toPx())

                for (i in 0..3) {
                    val ly = size.height * (i / 3f)
                    drawLine(
                        color = gridColor.copy(alpha = 0.5f),
                        start = Offset(0f, ly),
                        end = Offset(size.width, ly),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                trend.forEachIndexed { idx, point ->
                    val ratio = (point.netPayable.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    val barH = (size.height - 12.dp.toPx()) * ratio
                    val x = idx * slotW + (slotW - barW) / 2f
                    val topY = size.height - barH

                    if (barH > 2f) {
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(x, topY),
                            size = Size(barW, barH),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                        if (point.fridayPay > 0L) {
                            val friH = ((point.fridayPay.toFloat() / maxVal.toFloat()) * (size.height - 12.dp.toPx()))
                                .coerceAtMost(barH)
                            drawRoundRect(
                                color = fridayColor,
                                topLeft = Offset(x, topY),
                                size = Size(barW, friH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                trend.forEach { point ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = point.yearMonth.monthName.take(5),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (point.netPayable > 0L) {
                                "${JalaliCalendar.toPersianDigits((point.netPayable / 1_000_000L).toString())}م"
                            } else "۰",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceDistributionCard(summary: MonthlyPayrollSummary) {
    val statusColors = LocalShiftStatusColors.current
    val totalDays = (summary.regularWorkingDaysInMonth + summary.fridayWorkedDays).coerceAtLeast(1)
    val items = listOf(
        Triple("حاضر عادی", summary.presentRegularDays, statusColors.present),
        Triple("جمعه ۱.۵×", summary.fridayWorkedDays, statusColors.fridayGold),
        Triple("مرخصی با جایگزین", summary.leaveWithSubstituteDays, statusColors.paidLeaveAzure),
        Triple("غیبت بدون جایگزین", summary.absentDays, statusColors.absentRose),
        Triple("ثبت‌نشده", summary.unloggedRegularDays, MaterialTheme.colorScheme.outline)
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "توزیع روزهای ماه",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                items.forEach { (_, count, color) ->
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(count.toFloat() / totalDays.toFloat())
                                .fillMaxHeight()
                                .background(color)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEach { (label, count, color) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = "${JalaliCalendar.toPersianDigits(count.toString())} روز",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatementLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

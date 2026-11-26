package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppThemeStyle
import com.example.domain.CaregiverSettings
import com.example.domain.JalaliCalendar
import com.example.notifications.ReminderScheduler
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.components.sanitizeMoneyDigits
import com.example.ui.theme.LocalShiftStatusColors
import com.example.ui.theme.themePreviewSwatches
import com.example.ui.viewmodel.PayrollUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: PayrollUiState.Ready,
    userEmail: String?,
    onSaveSettings: (CaregiverSettings) -> Unit,
    onSelectTheme: (AppThemeStyle) -> Unit,
    onCreateBackup: () -> Unit,
    onCreateOrRotateInvite: () -> Unit,
    onDisableInvite: (String) -> Unit,
    onJoinFamilyByCode: (String) -> Unit,
    onLeaveSharedWorkspace: () -> Unit,
    onRemoveFamilyMember: (memberUid: String, memberName: String) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSignOut: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val statusColors = LocalShiftStatusColors.current
    val current = state.settings

    var caregiverName by remember(current.caregiverName) { mutableStateOf(current.caregiverName) }
    var salaryText by remember(current.monthlyBaseSalary) { mutableStateOf(current.monthlyBaseSalary.toString()) }
    var fridayMultText by remember(current.fridayMultiplier) { mutableStateOf(current.fridayMultiplier.toString()) }
    var currencyUnit by remember(current.currencyUnit) { mutableStateOf(current.currencyUnit) }
    var paydayDay by remember(current.paydayDayOfMonth) { mutableFloatStateOf(current.paydayDayOfMonth.toFloat()) }
    var dailyEnabled by remember(current.dailyReminderEnabled) { mutableStateOf(current.dailyReminderEnabled) }
    var dailyHour by remember(current.dailyReminderHour) { mutableIntStateOf(current.dailyReminderHour) }
    var dailyMinute by remember(current.dailyReminderMinute) { mutableIntStateOf(current.dailyReminderMinute) }
    var paydayEnabled by remember(current.paydayReminderEnabled) { mutableStateOf(current.paydayReminderEnabled) }

    LaunchedEffect(current.updatedAt) {
        caregiverName = current.caregiverName
        salaryText = current.monthlyBaseSalary.toString()
        fridayMultText = current.fridayMultiplier.toString()
        currencyUnit = current.currencyUnit
        paydayDay = current.paydayDayOfMonth.toFloat()
        dailyEnabled = current.dailyReminderEnabled
        dailyHour = current.dailyReminderHour
        dailyMinute = current.dailyReminderMinute
        paydayEnabled = current.paydayReminderEnabled
    }

    fun commitSettings() {
        val parsedSalary = JalaliCalendar.toEnglishDigits(salaryText).filter { it.isDigit() }.toLongOrNull()
            ?: current.monthlyBaseSalary
        val parsedMult = JalaliCalendar.toEnglishDigits(fridayMultText).replace(',', '.').toDoubleOrNull()
            ?.coerceIn(1.0, 5.0) ?: 1.5
        onSaveSettings(
            current.copy(
                caregiverName = caregiverName.trim().ifBlank { "نرگس" },
                monthlyBaseSalary = parsedSalary,
                fridayMultiplier = parsedMult,
                currencyUnit = currencyUnit,
                paydayDayOfMonth = paydayDay.roundToInt().coerceIn(1, 30),
                dailyReminderEnabled = dailyEnabled,
                dailyReminderHour = dailyHour,
                dailyReminderMinute = dailyMinute,
                paydayReminderEnabled = paydayEnabled
            )
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "تنظیمات حقوق، خانواده و ابر",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Family Workspace Sharing Card (Separate Google Accounts)
            item {
                FamilySharingCard(
                    sharedWorkspaceActive = state.sharedWorkspaceActive,
                    sharedOwnerName = state.sharedOwnerName,
                    myActiveInviteCode = state.myActiveInviteCode,
                    familyMembers = state.familyMembers,
                    isBusy = state.syncing,
                    onCreateOrRotateInvite = onCreateOrRotateInvite,
                    onDisableInvite = onDisableInvite,
                    onJoinByCode = onJoinFamilyByCode,
                    onLeaveSharedWorkspace = onLeaveSharedWorkspace,
                    onRemoveFamilyMember = onRemoveFamilyMember,
                    onMessage = onMessage
                )
            }

            // Payroll Configuration Card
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تنظیمات حقوق و پرستار", style = MaterialTheme.typography.titleMedium)
                        }

                        OutlinedTextField(
                            value = caregiverName,
                            onValueChange = { caregiverName = it.take(60) },
                            label = { Text("نام پرستار (پیش‌فرض: نرگس)") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_caregiver_name"),
                            shape = RoundedCornerShape(14.dp)
                        )

                        val moneyTransformation = remember { ThousandSeparatorVisualTransformation() }

                        OutlinedTextField(
                            value = salaryText,
                            onValueChange = { salaryText = sanitizeMoneyDigits(it, maxDigits = 11) },
                            label = { Text("مبلغ کل حقوق ماهانه - شنبه تا پنج‌شنبه ($currencyUnit)") },
                            supportingText = {
                                val parsed = salaryText.toLongOrNull() ?: 0L
                                Text("معادل: ${JalaliCalendar.formatMoney(parsed, currencyUnit)}")
                            },
                            singleLine = true,
                            visualTransformation = moneyTransformation,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_monthly_salary"),
                            shape = RoundedCornerShape(14.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = fridayMultText,
                                onValueChange = { fridayMultText = it.take(5) },
                                label = { Text("ضریب روز جمعه") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_friday_multiplier"),
                                shape = RoundedCornerShape(14.dp)
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = currencyUnit == "تومان",
                                    onClick = { currencyUnit = "تومان" },
                                    label = { Text("تومان") }
                                )
                                FilterChip(
                                    selected = currencyUnit == "ریال",
                                    onClick = { currencyUnit = "ریال" },
                                    label = { Text("ریال") }
                                )
                            }
                        }

                        Button(
                            onClick = { commitSettings() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_save_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ذخیره تنظیمات حقوق و یادآورها", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Notifications & Automated Payday Reminder Card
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("یادآورهای هوشمند و هشدار حقوق", style = MaterialTheme.typography.titleMedium)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("اعلان روزانه ثبت شیفت", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "هر شب ساعت ${JalaliCalendar.formatTime(dailyHour, dailyMinute)} یادآوری حضور ${caregiverName.ifBlank { "نرگس" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = dailyEnabled,
                                onCheckedChange = { enabled ->
                                    dailyEnabled = enabled
                                    if (enabled) onRequestNotificationPermission()
                                },
                                modifier = Modifier.testTag("settings_daily_reminder_switch")
                            )
                        }

                        if (dailyEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(19 to 0, 20 to 0, 21 to 0, 22 to 0).forEach { (h, m) ->
                                    FilterChip(
                                        selected = dailyHour == h && dailyMinute == m,
                                        onClick = {
                                            dailyHour = h
                                            dailyMinute = m
                                        },
                                        label = { Text(JalaliCalendar.formatTime(h, m)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("هشدار خودکار تاریخ ثبت حقوق", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "روز ${JalaliCalendar.toPersianDigits(paydayDay.roundToInt().toString())} هر ماه شمسی (و ۲ روز قبل)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = paydayEnabled,
                                onCheckedChange = { enabled ->
                                    paydayEnabled = enabled
                                    if (enabled) onRequestNotificationPermission()
                                },
                                modifier = Modifier.testTag("settings_payday_reminder_switch")
                            )
                        }

                        if (paydayEnabled) {
                            Slider(
                                value = paydayDay,
                                onValueChange = { paydayDay = it },
                                valueRange = 1f..30f,
                                steps = 28
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onRequestNotificationPermission()
                                    ReminderScheduler.showShiftReminderNotification(
                                        context,
                                        caregiverName.ifBlank { "نرگس" },
                                        isTest = true
                                    )
                                    onMessage("اعلان آزمایشی ثبت شیفت ارسال شد.")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_test_notification_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("ارسال اعلان آزمایشی", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = { commitSettings() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("اعمال زمان‌بندی", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Multiple Light & Dark Theme Picker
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("انتخاب پوسته (تم‌های روشن و تاریک)", style = MaterialTheme.typography.titleMedium)
                        }

                        val selectedTheme = current.resolvedTheme()
                        AppThemeStyle.entries.chunked(2).forEach { rowThemes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowThemes.forEach { theme ->
                                    val isSelected = selectedTheme == theme
                                    val (primarySwatch, accentSwatch) = themePreviewSwatches(theme)
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onSelectTheme(theme) }
                                            .testTag("theme_${theme.name}"),
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(primarySwatch),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = "انتخاب شده",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(CircleShape)
                                                            .background(accentSwatch)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = theme.persianTitle.substringBefore(" ("),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = if (theme.darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(12.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (theme.darkTheme) "تاریک" else "روشن",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

            // Cloud Sync & Automatic Backup Card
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = statusColors.present)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("همگام‌سازی و پشتیبان‌گیری ابری", style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        Text(
                            text = "حساب متصل: ${userEmail ?: "کاربر گوگل"} • تمامی داده‌ها به‌صورت آنی روی چند دستگاه همگام و پشتیبان‌گیری می‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = onCreateBackup,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_manual_backup_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ثبت نسخه پشتیبان ابری جدید", style = MaterialTheme.typography.labelLarge)
                        }

                        if (state.backups.isNotEmpty()) {
                            Text(
                                text = "آخرین نسخه‌های پشتیبان ابری:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            state.backups.take(4).forEach { b ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(b.label, style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                text = "${JalaliCalendar.toPersianDigits(b.shiftCount.toString())} شیفت ثبت‌شده • خالص: ${JalaliCalendar.formatMoney(b.totalNetPayable, current.currencyUnit)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = if (b.source == "MANUAL") "دستی" else "خودکار",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColors.present
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_sign_out_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.sign_out),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

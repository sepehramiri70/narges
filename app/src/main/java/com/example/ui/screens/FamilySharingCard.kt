package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.FamilyMember
import com.example.domain.JalaliCalendar
import com.example.ui.theme.LocalShiftStatusColors

@Composable
fun FamilySharingCard(
    sharedWorkspaceActive: Boolean,
    sharedOwnerName: String,
    myActiveInviteCode: String?,
    familyMembers: List<FamilyMember>,
    isBusy: Boolean,
    onCreateOrRotateInvite: () -> Unit,
    onDisableInvite: (String) -> Unit,
    onJoinByCode: (String) -> Unit,
    onLeaveSharedWorkspace: () -> Unit,
    onRemoveFamilyMember: (memberUid: String, memberName: String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val statusColors = LocalShiftStatusColors.current
    var joinCodeInput by remember { mutableStateOf("") }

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
                Icon(
                    imageVector = Icons.Rounded.Group,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "اشتراک‌گذاری خانوادگی (حساب‌های جداگانه)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "هر عضو با جیمیل شخصی خودش وارد می‌شود و اطلاعات مشترک است",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (sharedWorkspaceActive) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = statusColors.presentContainer,
                    border = BorderStroke(1.dp, statusColors.present.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "متصل به فضای مشترک خانوادگی «$sharedOwnerName»",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColors.present
                        )
                        Text(
                            text = "تمام شیفت‌ها، مرخصی‌ها، مبلغ پرستار جایگزین و گزارش‌های این ماه به‌صورت زنده بین شما و اعضای خانواده همگام است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                OutlinedButton(
                    onClick = onLeaveSharedWorkspace,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("family_leave_workspace_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "خروج از فضای مشترک و بازگشت به فضای شخصی",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                // Section 1: Owner invites family members
                Text(
                    text = "۱. دعوت از اعضای خانواده (مثلاً خواهرتان):",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (myActiveInviteCode != null) {
                    val formattedCode = if (myActiveInviteCode.length == 8) {
                        "${myActiveInviteCode.substring(0, 4)} - ${myActiveInviteCode.substring(4)}"
                    } else {
                        myActiveInviteCode
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "کد دعوت فعال شما",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formattedCode,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    letterSpacing = 2.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("family_invite_code_text")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("کد دعوت خانوادگی", myActiveInviteCode))
                                        onMessage("کد دعوت $myActiveInviteCode کپی شد.")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("family_copy_code_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("کپی کد")
                                }
                                Button(
                                    onClick = {
                                        val shareText = "سلام! برای دسترسی مشترک به برنامه حقوق پرستار با حساب گوگل شخصی خودت، در برنامه به بخش «تنظیمات > اشتراک‌گذاری خانوادگی» برو و این کد دعوت را وارد کن:\n$myActiveInviteCode"
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(intent, "ارسال کد دعوت خانوادگی")
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("family_share_code_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ارسال کد")
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = onCreateOrRotateInvite,
                                    enabled = !isBusy
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ساخت کد جدید")
                                }
                                TextButton(
                                    onClick = { onDisableInvite(myActiveInviteCode) },
                                    enabled = !isBusy
                                ) {
                                    Text("غیرفعال کردن کد", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = onCreateOrRotateInvite,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("family_create_invite_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ساخت کد دعوت خانوادگی", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Connected family members list
                if (familyMembers.isNotEmpty()) {
                    Text(
                        text = "اعضای متصل به فضای شما (${JalaliCalendar.toPersianDigits(familyMembers.size.toString())} نفر):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    familyMembers.forEach { member ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.memberName.ifBlank { "عضو خانواده" },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "دسترسی کامل به ثبت شیفت و مشاهده گزارش‌ها",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onRemoveFamilyMember(
                                            member.memberUid,
                                            member.memberName.ifBlank { "عضو خانواده" }
                                        )
                                    },
                                    enabled = !isBusy
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonRemove,
                                        contentDescription = "لغو دسترسی عضو خانواده",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                // Section 2: Join an existing family workspace using an invite code
                Text(
                    text = "۲. کد دعوت گرفته‌اید؟ به فضای خانواده متصل شوید:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = joinCodeInput,
                        onValueChange = { joinCodeInput = it.uppercase().take(12) },
                        label = { Text("کد دعوت ۸ کاراکتری") },
                        placeholder = { Text("مثلاً A7K9M2P4") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("family_join_code_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = {
                            onJoinByCode(joinCodeInput)
                            joinCodeInput = ""
                        },
                        enabled = !isBusy && joinCodeInput.filter { it.isLetterOrDigit() }.length == 8,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("family_join_submit_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("اتصال")
                    }
                }
            }
        }
    }
}

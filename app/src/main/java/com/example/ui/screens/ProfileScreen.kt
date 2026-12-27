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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.LocalAppStrings
import com.example.data.ReferralRecord
import com.example.data.SmartEarnFormat
import com.example.data.UserProfile
import com.example.ui.components.StatusPill
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SunsetOrange

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    referrals: List<ReferralRecord>,
    isAdmin: Boolean,
    themeMode: AppThemeMode,
    language: AppLanguage,
    busy: Boolean,
    onThemeChange: (AppThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onSaveProfileKyc: (
        displayName: String,
        mobileNumber: String,
        mobileVerified: Boolean,
        upiId: String,
        upiHolderName: String,
        bankHolderName: String,
        bankAccountNumber: String,
        bankIfsc: String,
        submitKyc: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onApplyReferral: (String) -> Unit,
    onOpenKyc: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenAdmin: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showEditKyc by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var referralInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(DeepSapphire, RoyalBlue, SunsetOrange)))
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayerAvatar(
                        name = profile?.displayName.orEmpty().ifBlank { "Player" },
                        photoUrl = profile?.photoUrl.orEmpty(),
                        size = 64.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.displayName?.ifBlank { "Player" } ?: "Player",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = profile?.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "ID: ${profile?.userCode ?: "---"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onOpenKyc)
                                    .testTag("profile_kyc_badge")
                            ) {
                                StatusPill(profile?.kycStatus ?: "PENDING")
                            }
                        }
                    }
                }
            }
        }

        // Stats Summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileStatCard(strings.totalEarnings, SmartEarnFormat.formatInr(profile?.totalEarningsPaise ?: 0L), EmeraldSuccess, Modifier.weight(1f))
                ProfileStatCard(strings.totalWithdrawn, SmartEarnFormat.formatInr(profile?.withdrawnTotalPaise ?: 0L), RoyalBlue, Modifier.weight(1f))
            }
        }

        // Account Info
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.accountSettings, style = MaterialTheme.typography.titleMedium)
                        TextButton(
                            onClick = { showEditKyc = true },
                            modifier = Modifier.testTag("edit_profile_kyc_button")
                        ) {
                            Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit / KYC")
                        }
                    }
                    InfoRow("Mobile", profile?.mobileNumber?.ifBlank { "Not added" } ?: "Not added")
                    InfoRow("Joined", SmartEarnFormat.formatShortDate(profile?.createdAt))
                    InfoRow("UPI ID", profile?.upiId?.ifBlank { "Not added" } ?: "Not added")
                    InfoRow("Bank IFSC", profile?.bankIfsc?.ifBlank { "Not added" } ?: "Not added")
                }
            }
        }

        // Referral Entry
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CardGiftcard, null, tint = SunsetOrange)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.referralRewards, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Your Code: ${profile?.referralCode ?: "---"} • Referred: ${profile?.referralCount ?: 0L}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (profile?.referredByCode.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = referralInput,
                                onValueChange = { referralInput = it.uppercase().take(20) },
                                label = { Text(strings.applyReferral) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("referral_code_input")
                            )
                            Button(
                                onClick = {
                                    onApplyReferral(referralInput)
                                    referralInput = ""
                                },
                                enabled = referralInput.length >= 4 && !busy,
                                modifier = Modifier.testTag("apply_referral_button")
                            ) {
                                Text("Apply")
                            }
                        }
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Applied code: ${profile?.referredByCode}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldSuccess
                        )
                    }
                    if (referrals.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        referrals.take(3).forEach { ref ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ref.referredCode, style = MaterialTheme.typography.bodySmall)
                                StatusPill(ref.status)
                            }
                        }
                    }
                }
            }
        }

        // Theme & Language Toggles
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.language, style = MaterialTheme.typography.titleSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = language == AppLanguage.EN,
                            onClick = { onLanguageChange(AppLanguage.EN) },
                            label = { Text("English") },
                            modifier = Modifier.testTag("profile_lang_en")
                        )
                        FilterChip(
                            selected = language == AppLanguage.BN,
                            onClick = { onLanguageChange(AppLanguage.BN) },
                            label = { Text("বাংলা") },
                            modifier = Modifier.testTag("profile_lang_bn")
                        )
                    }

                    HorizontalDivider()

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DarkMode, null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.themeMode, style = MaterialTheme.typography.titleSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Navigation Items
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column {
                    ProfileActionRow(Icons.Rounded.TaskAlt, strings.taskCenter, onOpenTasks, "open_tasks_row")
                    if (isAdmin) {
                        HorizontalDivider()
                        ProfileActionRow(Icons.Rounded.AdminPanelSettings, strings.adminPanel, onOpenAdmin, "open_admin_row")
                    }
                    HorizontalDivider()
                    ProfileActionRow(Icons.Rounded.PrivacyTip, strings.privacyPolicy, { showPrivacy = true }, "privacy_row")
                    HorizontalDivider()
                    ProfileActionRow(Icons.Rounded.Description, strings.termsConditions, { showTerms = true }, "terms_row")
                    HorizontalDivider()
                    ProfileActionRow(Icons.Rounded.DeleteForever, strings.deleteAccount, { showDeleteConfirm = true }, "delete_account_row", tint = RoseError)
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.logout, style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showEditKyc) {
        EditProfileKycDialog(
            profile = profile,
            onDismiss = { showEditKyc = false },
            onSave = { name, mobile, upi, upiName, bankName, bankAcc, bankIfsc, submit ->
                onSaveProfileKyc(
                    name, mobile, mobile.length == 10, upi, upiName, bankName, bankAcc, bankIfsc, submit
                ) { showEditKyc = false }
            }
        )
    }

    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            title = { Text(strings.privacyPolicy) },
            text = {
                Text(
                    "Smart Earn stores only the account data needed to run your wallet, mini-game records, check-ins, and withdrawal requests inside Firebase Firestore isolated to your Google account. Payout identifiers (UPI/Bank) are private to you and verified admins only. We do not sell personal data or incentivize invalid ad clicks."
                )
            },
            confirmButton = { TextButton(onClick = { showPrivacy = false }) { Text("Close") } }
        )
    }

    if (showTerms) {
        AlertDialog(
            onDismissRequest = { showTerms = false },
            title = { Text(strings.termsConditions) },
            text = {
                Text(
                    "Smart Earn offers skill-based mini-games for entertainment and rewards. Automated bots, suspicious score manipulation, self-referrals, or duplicate accounts result in flagged sessions and forfeited rewards. All INR withdrawals require balance verification, KYC review, and live payment gateway confirmation."
                )
            },
            confirmButton = { TextButton(onClick = { showTerms = false }) { Text("Close") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteAccount) },
            text = {
                Text("This permanently deletes your Smart Earn profile and leaderboard entry from Firestore and signs you out. This action cannot be undone.")
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseError)
                ) { Text("Delete") }
            }
        )
    }
}

@Composable
private fun ProfileStatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.titleSmall, color = if (tint == RoseError) RoseError else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EditProfileKycDialog(
    profile: UserProfile?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(profile?.displayName.orEmpty()) }
    var mobile by remember { mutableStateOf(profile?.mobileNumber.orEmpty()) }
    var upi by remember { mutableStateOf(profile?.upiId.orEmpty()) }
    var upiHolder by remember { mutableStateOf(profile?.upiHolderName.orEmpty()) }
    var bankHolder by remember { mutableStateOf(profile?.bankHolderName.orEmpty()) }
    var bankAcc by remember { mutableStateOf(profile?.bankAccountNumber.orEmpty()) }
    var bankIfsc by remember { mutableStateOf(profile?.bankIfsc.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Profile & KYC Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Full Name") }, singleLine = true)
                OutlinedTextField(mobile, { mobile = it.filter(Char::isDigit).take(10) }, label = { Text("Mobile (10 digits)") }, singleLine = true)
                OutlinedTextField(upi, { upi = it }, label = { Text("UPI ID") }, singleLine = true)
                OutlinedTextField(upiHolder, { upiHolder = it }, label = { Text("UPI Holder Name") }, singleLine = true)
                OutlinedTextField(bankHolder, { bankHolder = it }, label = { Text("Bank Holder Name") }, singleLine = true)
                OutlinedTextField(bankAcc, { bankAcc = it.filter(Char::isDigit) }, label = { Text("Account Number") }, singleLine = true)
                OutlinedTextField(bankIfsc, { bankIfsc = it.uppercase().take(11) }, label = { Text("IFSC Code") }, singleLine = true)
                Text(
                    "Note: OTP SMS verification requires a live backend SMS provider.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(onClick = { onSave(name, mobile, upi, upiHolder, bankHolder, bankAcc, bankIfsc, true) }) {
                Text("Submit KYC")
            }
        }
    )
}

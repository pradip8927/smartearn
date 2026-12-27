package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.LocalAppStrings
import com.example.data.SmartEarnFormat
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.WithdrawalRequest
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.WalletBalanceHeroCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SunsetOrange

@Composable
fun WalletScreen(
    profile: UserProfile?,
    config: AppConfig,
    transactions: List<WalletTransaction>,
    withdrawals: List<WithdrawalRequest>,
    busy: Boolean,
    onOpenKyc: () -> Unit,
    onSubmitWithdrawal: (
        amountText: String,
        method: String,
        holderName: String,
        upiId: String,
        bankAccount: String,
        bankIfsc: String,
        onSuccess: () -> Unit
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    var method by remember { mutableStateOf("UPI") }
    var amountText by remember { mutableStateOf("") }
    var holderName by remember(profile?.id) {
        mutableStateOf(
            profile?.upiHolderName?.ifBlank { profile.bankHolderName.ifBlank { profile.displayName } }.orEmpty()
        )
    }
    var upiId by remember(profile?.id) { mutableStateOf(profile?.upiId.orEmpty()) }
    var bankAccount by remember(profile?.id) { mutableStateOf(profile?.bankAccountNumber.orEmpty()) }
    var bankIfsc by remember(profile?.id) { mutableStateOf(profile?.bankIfsc.orEmpty()) }

    val todayKey = SmartEarnFormat.todayKey()
    val todayEarned = if (profile?.todayDateKey == todayKey) profile.todayEarningsPaise else 0L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = strings.navWallet,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Balance Hero
        item {
            WalletBalanceHeroCard(
                label = strings.withdrawable,
                balancePaise = profile?.availableBalancePaise ?: 0L,
                availablePaise = profile?.totalEarningsPaise ?: 0L,
                pendingPaise = profile?.pendingBalancePaise ?: 0L,
                todayPaise = profile?.withdrawnTotalPaise ?: 0L,
                availableLabel = strings.totalEarnings,
                pendingLabel = strings.pendingBalance,
                todayLabel = strings.totalWithdrawn
            )
        }

        // Today Snapshot
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(strings.todayEarnings, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            SmartEarnFormat.formatInr(todayEarned),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldSuccess
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    onClick = onOpenKyc,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallet_kyc_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("${strings.kycStatus} (Tap)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        StatusPill(profile?.kycStatus ?: "PENDING")
                    }
                }
            }
        }

        // Withdrawal Form Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.withdrawFunds, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Min ${SmartEarnFormat.formatInr(config.minWithdrawalPaise)} • Max ${SmartEarnFormat.formatInr(config.maxWithdrawalPaise)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = method == "UPI",
                            onClick = { method = "UPI" },
                            leadingIcon = { Icon(Icons.Rounded.QrCode2, null, Modifier.size(18.dp)) },
                            label = { Text(strings.upiId) },
                            modifier = Modifier.testTag("withdraw_method_upi"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalBlue,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = method == "BANK",
                            onClick = { method = "BANK" },
                            leadingIcon = { Icon(Icons.Rounded.AccountBalance, null, Modifier.size(18.dp)) },
                            label = { Text(strings.bankTransfer) },
                            modifier = Modifier.testTag("withdraw_method_bank"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalBlue,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            )
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount (INR ₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_amount_input")
                    )

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = holderName,
                        onValueChange = { holderName = it },
                        label = { Text(strings.accountHolder) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_holder_input")
                    )

                    Spacer(Modifier.height(10.dp))

                    if (method == "UPI") {
                        OutlinedTextField(
                            value = upiId,
                            onValueChange = { upiId = it },
                            label = { Text("${strings.upiId} (e.g. name@okaxis)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_upi_input")
                        )
                    } else {
                        OutlinedTextField(
                            value = bankAccount,
                            onValueChange = { bankAccount = it.filter(Char::isDigit) },
                            label = { Text(strings.accountNumber) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_account_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = bankIfsc,
                            onValueChange = { bankIfsc = it.uppercase().take(11) },
                            label = { Text(strings.ifscCode) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_ifsc_input")
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(
                                Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.sandboxNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    val kycVerified = profile?.kycStatus == "VERIFIED"
                    if (!kycVerified) {
                        Button(
                            onClick = onOpenKyc,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("wallet_complete_kyc_button")
                        ) {
                            Text(
                                text = when (profile?.kycStatus) {
                                    "SUBMITTED" -> "KYC Submitted (View Status)"
                                    "REJECTED" -> "KYC Rejected — Re-upload Now"
                                    else -> "Complete KYC (Aadhaar + PAN + Selfie)"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    Button(
                        onClick = {
                            onSubmitWithdrawal(
                                amountText,
                                method,
                                holderName,
                                upiId,
                                bankAccount,
                                bankIfsc
                            ) { amountText = "" }
                        },
                        enabled = !busy && profile != null && kycVerified,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SunsetOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_withdrawal_button")
                    ) {
                        Text(strings.submitWithdrawal, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Withdrawal Requests List
        item {
            SectionHeader(title = strings.withdrawHistory)
        }
        if (withdrawals.isEmpty()) {
            item {
                EmptyStateCard(
                    title = strings.noWithdrawals,
                    subtitle = "Submitted requests appear here with real backend status."
                )
            }
        } else {
            items(withdrawals) { req ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${req.method} • ${SmartEarnFormat.formatInr(req.amountPaise)}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (req.method == "UPI") req.upiId else "IFSC ${req.bankIfsc}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(req.status)
                        }
                        if (req.note.isNotBlank() || req.providerRefId.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = listOfNotNull(
                                    req.providerRefId.takeIf { it.isNotBlank() }?.let { "Ref: $it" },
                                    req.note.takeIf { it.isNotBlank() }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = SmartEarnFormat.formatDateTime(req.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Transaction Ledger
        item {
            SectionHeader(title = strings.transactionHistory)
        }
        if (transactions.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No transactions yet",
                    subtitle = strings.noTransactions
                )
            }
        } else {
            items(transactions) { tx ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (tx.credit) EmeraldSuccess.copy(alpha = 0.14f) else RoseError.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (tx.credit) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = if (tx.credit) EmeraldSuccess else RoseError,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Text(
                                text = tx.subtitle.ifBlank { SmartEarnFormat.formatDateTime(tx.createdAt) },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${if (tx.credit) "+" else "-"}${SmartEarnFormat.formatInr(tx.amountPaise)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (tx.credit) EmeraldSuccess else RoseError
                            )
                            Spacer(Modifier.height(2.dp))
                            StatusPill(tx.status)
                        }
                    }
                }
            }
        }
    }
}

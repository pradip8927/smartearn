package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.AuditLog
import com.example.data.MiniGameType
import com.example.data.SmartEarnFormat
import com.example.data.TaskDefinition
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SunsetOrange

@Composable
fun AdminScreen(
    users: List<UserProfile>,
    withdrawals: List<WithdrawalRequest>,
    tasks: List<TaskDefinition>,
    config: AppConfig,
    auditLogs: List<AuditLog>,
    onToggleBlock: (String, Boolean) -> Unit,
    onSetKyc: (String, String, String) -> Unit,
    onUpdateWithdrawal: (WithdrawalRequest, String, String, String) -> Unit,
    onSaveConfig: (AppConfig) -> Unit,
    onCreateTask: (String, String, String, String, String, Double, String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val tabs = listOf("Overview", "KYC Queue", "Users", "Payouts", "Games", "Tasks", "Settings", "Logs")
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    var minWithdraw by remember(config) { mutableStateOf((config.minWithdrawalPaise / 100.0).toString()) }
    var maxWithdraw by remember(config) { mutableStateOf((config.maxWithdrawalPaise / 100.0).toString()) }
    var referralBonus by remember(config) { mutableStateOf((config.referralRewardPaise / 100.0).toString()) }
    var multiplier by remember(config) { mutableStateOf(config.gameRewardMultiplier.toString()) }
    var announcement by remember(config) { mutableStateOf(config.announcement) }
    var maintMode by remember(config) { mutableStateOf(config.maintenanceMode) }

    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskDesc by remember { mutableStateOf("") }
    var newTaskReward by remember { mutableStateOf("5") }
    var newTaskCat by remember { mutableStateOf("ENGAGEMENT") }

    var rejectTargetUser by remember { mutableStateOf<UserProfile?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    var paidDialogReq by remember { mutableStateOf<WithdrawalRequest?>(null) }
    var utrInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Admin Control Center", style = MaterialTheme.typography.headlineMedium)
                    Text("Exclusive administrator access", style = MaterialTheme.typography.labelSmall, color = SunsetOrange)
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tabs.size) { idx ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(tabs[idx]) }
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> { // Overview
                val totalEarned = users.sumOf { it.totalEarningsPaise }
                val totalWithdrawn = users.sumOf { it.withdrawnTotalPaise }
                val pendingCount = withdrawals.count { it.status == "PENDING" }
                val pendingKycCount = users.count { it.kycStatus == "SUBMITTED" }
                val successCount = withdrawals.count { it.status == "SUCCESS" }
                val failedCount = withdrawals.count { it.status == "FAILED" || it.status == "REVERSED" }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminKpiCard("Users", "${users.size}", RoyalBlue, Modifier.weight(1f))
                        AdminKpiCard("KYC Pending", "$pendingKycCount", SunsetOrange, Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminKpiCard("Pending Payouts", "$pendingCount", SunsetOrange, Modifier.weight(1f))
                        AdminKpiCard("Paid / Failed", "$successCount / $failedCount", EmeraldSuccess, Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminKpiCard("Total Earned", SmartEarnFormat.formatInr(totalEarned), EmeraldSuccess, Modifier.weight(1f))
                        AdminKpiCard("Withdrawn", SmartEarnFormat.formatInr(totalWithdrawn), RoyalBlue, Modifier.weight(1f))
                    }
                }
            }
            1 -> { // KYC Review Queue
                val kycList = users.sortedBy {
                    when (it.kycStatus) {
                        "SUBMITTED" -> 0
                        "REJECTED" -> 1
                        "PENDING" -> 2
                        else -> 3
                    }
                }
                if (kycList.isEmpty()) {
                    item {
                        EmptyStateCard("No KYC submissions", "Users submitting Aadhaar, PAN & Selfie will appear here.")
                    }
                } else {
                    items(kycList) { u ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(u.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(u.kycStatus)
                                }
                                Text(
                                    text = "Aadhaar: ${if (u.aadhaarUploaded) "XXXX-XXXX-${u.aadhaarLast4}" else "Not uploaded"}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "PAN: ${if (u.panUploaded) u.panMasked else "Not uploaded"} • Selfie: ${if (u.faceCaptured) "Captured" else "Missing"}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (u.kycStatus != "VERIFIED") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onSetKyc(u.userId, "VERIFIED", "") },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                                        ) { Text("Approve KYC") }
                                        OutlinedButton(
                                            onClick = {
                                                rejectTargetUser = u
                                                rejectReason = ""
                                            },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError)
                                        ) { Text("Reject") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> { // Users
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search name, email, or code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                val filtered = users.filter {
                    searchQuery.isBlank() ||
                        it.displayName.contains(searchQuery, true) ||
                        it.email.contains(searchQuery, true) ||
                        it.userCode.contains(searchQuery, true)
                }
                items(filtered) { u ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text("${u.email} • ${u.userCode}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Bal: ${SmartEarnFormat.formatInr(u.availableBalancePaise)} • KYC: ${u.kycStatus}", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusPill(if (u.blocked) "BLOCKED" else "ACTIVE")
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onToggleBlock(u.userId, !u.blocked) }) {
                                    Text(if (u.blocked) "Unblock" else "Block")
                                }
                                if (u.kycStatus != "VERIFIED") {
                                    Button(onClick = { onSetKyc(u.userId, "VERIFIED", "") }) {
                                        Text("Verify KYC")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            3 -> { // Payouts
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Confirm real RazorpayX / Cashfree UTR reference before marking any payout SUCCESS. Rejecting automatically refunds the reserved INR balance back to the user.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                items(withdrawals) { req ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${req.userDisplayName} • ${SmartEarnFormat.formatInr(req.amountPaise)}", style = MaterialTheme.typography.titleSmall)
                                    Text("${req.method}: ${if (req.method == "UPI") req.upiId else "${req.bankAccountNumber} (${req.bankIfsc})"}", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusPill(req.status)
                            }
                            if (req.status == "PENDING" || req.status == "PROCESSING") {
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (req.status == "PENDING") {
                                        OutlinedButton(onClick = { onUpdateWithdrawal(req, "PROCESSING", "PROC-${req.id.takeLast(6)}", "Sent to payout queue") }) {
                                            Text("Process")
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            utrInput = ""
                                            paidDialogReq = req
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                                    ) { Text("Mark Paid") }
                                    OutlinedButton(
                                        onClick = { onUpdateWithdrawal(req, "FAILED", "", "Rejected & refunded to wallet") },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError)
                                    ) { Text("Reject") }
                                }
                            }
                        }
                    }
                }
            }
            4 -> { // Games
                items(MiniGameType.entries) { game ->
                    val isDisabled = game.id in config.disabledGames
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(game.titleEn, style = MaterialTheme.typography.titleSmall)
                                Text("Max ${SmartEarnFormat.formatInr(game.maxRewardPaise)} • ${game.category}", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(
                                checked = !isDisabled,
                                onCheckedChange = { enabled ->
                                    val updated = if (enabled) config.disabledGames - game.id else config.disabledGames + game.id
                                    onSaveConfig(config.copy(disabledGames = updated.distinct()))
                                }
                            )
                        }
                    }
                }
            }
            5 -> { // Tasks
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Create Verified Task", style = MaterialTheme.typography.titleSmall)
                            OutlinedTextField(newTaskTitle, { newTaskTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(newTaskDesc, { newTaskDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(newTaskReward, { newTaskReward = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Reward (INR)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("ENGAGEMENT", "SPONSORED", "PARTNER", "CAMPAIGN").forEach { cat ->
                                    FilterChip(selected = newTaskCat == cat, onClick = { newTaskCat = cat }, label = { Text(cat.take(6)) })
                                }
                            }
                            Button(
                                onClick = {
                                    onCreateTask(newTaskTitle, "", newTaskDesc, "", newTaskCat, newTaskReward.toDoubleOrNull() ?: 5.0, "7 days")
                                    newTaskTitle = ""
                                    newTaskDesc = ""
                                },
                                enabled = newTaskTitle.isNotBlank() && newTaskDesc.isNotBlank()
                            ) { Text("Publish Task") }
                        }
                    }
                }
                items(tasks) { t ->
                    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(t.title, style = MaterialTheme.typography.titleSmall)
                                Text("${t.category} • ${SmartEarnFormat.formatInr(t.rewardPaise)}", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { onDeleteTask(t.id) }) {
                                Icon(Icons.Rounded.Delete, "Delete task", tint = RoseError)
                            }
                        }
                    }
                }
            }
            6 -> { // Settings
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(minWithdraw, { minWithdraw = it }, label = { Text("Min Withdrawal (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(maxWithdraw, { maxWithdraw = it }, label = { Text("Max Withdrawal (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(referralBonus, { referralBonus = it }, label = { Text("Referral Reward (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(multiplier, { multiplier = it.filter(Char::isDigit) }, label = { Text("Game Reward Multiplier (1-5)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(announcement, { announcement = it }, label = { Text("Home Announcement") }, modifier = Modifier.fillMaxWidth())
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Maintenance Mode")
                                Switch(checked = maintMode, onCheckedChange = { maintMode = it })
                            }
                            Button(
                                onClick = {
                                    onSaveConfig(
                                        config.copy(
                                            minWithdrawalPaise = Math.round((minWithdraw.toDoubleOrNull() ?: 50.0) * 100.0).coerceIn(1000L, 100000L),
                                            maxWithdrawalPaise = Math.round((maxWithdraw.toDoubleOrNull() ?: 5000.0) * 100.0).coerceIn(1000L, 5000000L),
                                            referralRewardPaise = Math.round((referralBonus.toDoubleOrNull() ?: 5.0) * 100.0).coerceIn(0L, 5000L),
                                            gameRewardMultiplier = (multiplier.toLongOrNull() ?: 1L).coerceIn(1L, 5L),
                                            announcement = announcement,
                                            maintenanceMode = maintMode
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Save Settings") }
                        }
                    }
                }
            }
            7 -> { // Audit Logs
                items(auditLogs) { log ->
                    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(log.action, style = MaterialTheme.typography.titleSmall)
                            Text("${log.targetId} • ${log.details}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(SmartEarnFormat.formatDateTime(log.createdAt), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }

    rejectTargetUser?.let { target ->
        AlertDialog(
            onDismissRequest = { rejectTargetUser = null },
            title = { Text("Reject KYC") },
            text = {
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { rejectReason = it },
                    label = { Text("Reason (shown to user)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = { TextButton(onClick = { rejectTargetUser = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        onSetKyc(target.userId, "REJECTED", rejectReason.ifBlank { "Document mismatch or blurry photo." })
                        rejectTargetUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseError)
                ) { Text("Reject") }
            }
        )
    }

    paidDialogReq?.let { req ->
        AlertDialog(
            onDismissRequest = { paidDialogReq = null },
            title = { Text("Confirm Payout Reference") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${req.userDisplayName} • ${SmartEarnFormat.formatInr(req.amountPaise)}")
                    OutlinedTextField(
                        value = utrInput,
                        onValueChange = { utrInput = it },
                        label = { Text("RazorpayX / Cashfree UTR or Ref ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = { TextButton(onClick = { paidDialogReq = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateWithdrawal(req, "SUCCESS", utrInput.trim(), "Verified payout completed")
                        paidDialogReq = null
                    },
                    enabled = utrInput.trim().length >= 5,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                ) { Text("Confirm Paid") }
            }
        )
    }
}

@Composable
private fun AdminKpiCard(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = color)
        }
    }
}

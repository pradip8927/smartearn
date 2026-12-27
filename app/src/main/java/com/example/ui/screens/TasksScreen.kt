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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LocalAppStrings
import com.example.data.SmartEarnFormat
import com.example.data.TaskClaim
import com.example.data.TaskDefinition
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalBlue

@Composable
fun TasksScreen(
    tasks: List<TaskDefinition>,
    claims: List<TaskClaim>,
    isBengali: Boolean,
    busy: Boolean,
    onSubmitClaim: (TaskDefinition, String, () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    var selectedTask by remember { mutableStateOf<TaskDefinition?>(null) }
    var proofText by remember { mutableStateOf("") }
    val claimMap = remember(claims) { claims.associateBy { it.taskId } }
    val activeTasks = remember(tasks) { tasks.filter { it.active } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(strings.taskCenter, style = MaterialTheme.typography.headlineMedium)
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Only legitimate verified tasks earn rewards. Invalid ad clicks or fake submissions are prohibited.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (activeTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No tasks published yet",
                    subtitle = "Admins can publish Sponsored, Engagement, Partner, and Campaign tasks from the Admin Console."
                )
            }
        } else {
            items(activeTasks) { task ->
                val claim = claimMap[task.id]
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.TaskAlt, null, tint = RoyalBlue)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (isBengali && task.titleBn.isNotBlank()) task.titleBn else task.title,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${task.category} • Due: ${task.deadlineLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = SmartEarnFormat.formatInr(task.rewardPaise),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldSuccess
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (isBengali && task.descriptionBn.isNotBlank()) task.descriptionBn else task.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (claim != null) {
                                StatusPill(claim.status)
                            } else {
                                Button(
                                    onClick = {
                                        proofText = ""
                                        selectedTask = task
                                    },
                                    enabled = !busy
                                ) {
                                    Text("Submit Completion")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedTask?.let { task ->
        AlertDialog(
            onDismissRequest = { selectedTask = null },
            title = { Text("Verify Task Completion") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(task.title, style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = proofText,
                        onValueChange = { proofText = it },
                        label = { Text("Completion note / reference ID") },
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = { TextButton(onClick = { selectedTask = null }) { Text("Cancel") } },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitClaim(task, proofText) { selectedTask = null }
                    },
                    enabled = proofText.trim().length >= 3 && !busy
                ) {
                    Text("Submit")
                }
            }
        )
    }
}

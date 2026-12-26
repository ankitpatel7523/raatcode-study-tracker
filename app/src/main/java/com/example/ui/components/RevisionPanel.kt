package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.QuizHistoryItem
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun RevisionPanel(
    quizHistory: List<QuizHistoryItem>,
    aiQuizLoading: Boolean,
    onAskAiTutor: (String, String) -> Unit,
    onGenerateAiQuiz: (String) -> Unit,
    onRetryItem: (QuizHistoryItem) -> Unit
) {
    var weakOnly by remember { mutableStateOf(true) }
    var customDoubt by remember { mutableStateOf("") }

    val totalCount = quizHistory.size
    val rightCount = quizHistory.count { it.answeredCorrectly }
    val weakCount = totalCount - rightCount
    val accuracy = if (totalCount > 0) (rightCount * 100) / totalCount else 0

    val filtered = remember(quizHistory, weakOnly) {
        if (weakOnly) quizHistory.filter { !it.answeredCorrectly } else quizHistory
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // AI Tutor Doubt Bar + Fresh AI Quiz generator
        item(key = "ai_bar") {
            RaatCodeCard(
                containerColor = MaterialTheme.colorScheme.surface,
                borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "AI Coding Tutor & Fresh Quiz",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    OutlinedTextField(
                        value = customDoubt,
                        onValueChange = { if (it.length <= 200) customDoubt = it },
                        label = { Text("Doubt ya topic likho (e.g. decorators, recursion)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_doubt_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val topic = customDoubt.trim().ifBlank { "Python fundamentals" }
                                onAskAiTutor(topic, customDoubt.trim())
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ask_ai_tutor_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.tertiary
                            )
                        ) {
                            Text("Samjhao")
                        }
                        OutlinedButton(
                            onClick = {
                                val topic = customDoubt.trim().ifBlank { "Python coding interview basics" }
                                onGenerateAiQuiz(topic)
                            },
                            enabled = !aiQuizLoading,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("generate_ai_quiz_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (aiQuizLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AI Fresh Quiz")
                            }
                        }
                    }
                }
            }
        }

        // Accuracy Metrics Strip
        item(key = "accuracy_strip") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricBadge(
                    label = "Accuracy",
                    value = "$accuracy%",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricBadge(
                    label = "Mastered",
                    value = "$rightCount",
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                MetricBadge(
                    label = "Weak",
                    value = "$weakCount",
                    accent = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Filter Chips
        item(key = "filters") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = weakOnly,
                    onClick = { weakOnly = true },
                    label = { Text("Weak / Wrong ($weakCount)") },
                    modifier = Modifier.testTag("revision_weak_filter"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.error
                    )
                )
                FilterChip(
                    selected = !weakOnly,
                    onClick = { weakOnly = false },
                    label = { Text("All History ($totalCount)") },
                    modifier = Modifier.testTag("revision_all_filter")
                )
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty_state") {
                EmptyStatePanel(
                    icon = Icons.Rounded.HistoryEdu,
                    title = if (weakOnly) "Koi weak quiz nahi bacha!" else "Abhi quiz history khali hai",
                    subtitle = if (weakOnly) {
                        "Shabash! Ya to sab revise kar liye, ya upar 'AI Fresh Quiz' bana ke practice karo."
                    } else {
                        "Topic quiz, alarm quiz ya AI quiz attempt karo — sab revision ke liye yahan save hoga."
                    }
                )
            }
        } else {
            items(filtered, key = { it.id.ifBlank { it.questionId + it.updatedAt?.seconds } }) { item ->
                val ok = item.answeredCorrectly
                val accent = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                RaatCodeCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    borderColor = accent.copy(alpha = 0.35f),
                    onClick = { onRetryItem(item) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${item.topicHint} • ${item.source}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Icon(
                                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = if (ok) "Mastered" else "Needs revision",
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = item.question,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.codeSnippet.isNotBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = item.codeSnippet,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { onRetryItem(item) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("retry_quiz_${item.id}"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (ok) "Practice Again" else "Retry & Master")
                        }
                    }
                }
            }
        }
    }
}

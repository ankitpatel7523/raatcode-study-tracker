package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BadgeMilestone
import com.example.data.DateUtils
import com.example.data.FunnySound
import com.example.data.QuizHistoryItem
import com.example.data.StreakCalculator
import com.example.data.StreakStats
import com.example.data.StudyRoom
import com.example.data.StudyTopic
import com.example.data.WeeklyBarPoint
import com.example.export.ProgressReportExporter
import com.example.ui.components.LocalDrawableAsyncImage
import com.example.ui.components.MetricBadge
import com.example.ui.components.RaatCodeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudyRoomPanel
import com.example.ui.components.shareTextWithFriend
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun StatsShareScreen(
    stats: StreakStats,
    topics: List<StudyTopic>,
    quizHistory: List<QuizHistoryItem> = emptyList(),
    studyRooms: List<StudyRoom> = emptyList(),
    currentUserId: String = "",
    userEmail: String?,
    onCreateRoom: (String) -> Unit = {},
    onJoinRoom: (String) -> Unit = {},
    onSyncMyStats: () -> Unit = {},
    onSendNudge: (StudyRoom, String, FunnySound) -> Unit = { _, _, _ -> },
    onLeaveRoom: (StudyRoom) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Stats, 1 = Study Room
    val shareMessage = remember(stats, topics) {
        StreakCalculator.buildShareMessage(stats, topics)
    }
    val completedTopicsCount = remember(topics) { topics.count { it.completed } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionHeader(
                title = "Streak & Progress",
                subtitle = "Weekly chart, CSV/PDF export & Friends Study Room"
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedSection == 0,
                    onClick = { selectedSection = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("stats_section_tab")
                ) {
                    Text("Stats & Export")
                }
                SegmentedButton(
                    selected = selectedSection == 1,
                    onClick = { selectedSection = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("study_room_section_tab")
                ) {
                    Text("Study Room (${studyRooms.size})")
                }
            }

            if (selectedSection == 1) {
                StudyRoomPanel(
                    currentUserId = currentUserId,
                    rooms = studyRooms,
                    onCreateRoom = onCreateRoom,
                    onJoinRoom = onJoinRoom,
                    onSyncMyStats = onSyncMyStats,
                    onSendNudge = onSendNudge,
                    onLeaveRoom = onLeaveRoom
                )
            } else {
            // Streak Hero Banner
            RaatCodeCard(
                containerColor = MaterialTheme.colorScheme.surface,
                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LocalDrawableAsyncImage(
                        drawableRes = R.drawable.img_streak_trophy,
                        contentDescription = "Streak flame badge",
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "${stats.currentStreak} Din Streak",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Best: ${stats.longestStreak} din • Total ${DateUtils.formatMinutesCompact(stats.totalMinutes)} padhai",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Summary strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricBadge(
                    label = "Topics Done",
                    value = "$completedTopicsCount/${topics.size}",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricBadge(
                    label = "Sessions",
                    value = "${stats.totalSessions}",
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                MetricBadge(
                    label = "Goal Days",
                    value = "${stats.daysCompletedCount}",
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Weekly Padhai Chart (Custom Canvas Bar Chart)
            WeeklyStudyChartCard(points = stats.weeklyPoints)

            // Streak Badges (7, 14, 30, 60 din)
            SectionHeader(
                title = "Streak Badges",
                subtitle = "7, 14, 30 aur 60 lagatar din ke milestones"
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                stats.badges.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { badge ->
                            BadgeCard(
                                badge = badge,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Share with Friend Card
            RaatCodeCard(
                containerColor = MaterialTheme.colorScheme.surface,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "Dost ko Progress Share",
                        subtitle = "WhatsApp, Telegram ya Instagram DM pe flex karo"
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = shareMessage,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Button(
                        onClick = { shareTextWithFriend(context, shareMessage) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("stats_share_progress_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Share Progress Card")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                ProgressReportExporter.exportAndShareCsv(context, stats, topics, quizHistory)
                                    .onFailure { onShowMessage("CSV export failed: ${it.localizedMessage}") }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_csv_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export CSV")
                        }
                        OutlinedButton(
                            onClick = {
                                ProgressReportExporter.exportAndSharePdf(context, stats, topics, quizHistory)
                                    .onFailure { onShowMessage("PDF export failed: ${it.localizedMessage}") }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_pdf_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export PDF")
                        }
                    }
                }
            }
            }

            // Account / Sign Out Card
            RaatCodeCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cloud Sync Active",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = userEmail ?: "Google Account",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sign_out_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun WeeklyStudyChartCard(points: List<WeeklyBarPoint>) {
    var selectedIdx by remember(points.size) { mutableIntStateOf((points.size - 1).coerceAtLeast(0)) }
    val selected = points.getOrNull(selectedIdx)
    val maxChartMinutes = remember(points) {
        val peak = points.maxOfOrNull { maxOf(it.minutesStudied, it.targetMinutes) } ?: 240
        maxOf(peak, 240)
    }

    RaatCodeCard(containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Weekly Padhai Chart",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Last 7 days • Dashed line = 2h daily goal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selected != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${selected.dayLabel}: ${DateUtils.formatMinutesCompact(selected.minutesStudied)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            val barPrimary = MaterialTheme.colorScheme.primary
            val barPenalty = MaterialTheme.colorScheme.secondary
            val barMuted = MaterialTheme.colorScheme.surfaceContainerHighest
            val goalLineColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val goalY = size.height * (1f - (120f / maxChartMinutes.toFloat()))
                    drawLine(
                        color = goalLineColor,
                        start = Offset(0f, goalY),
                        end = Offset(size.width, goalY),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )

                    if (points.isNotEmpty()) {
                        val slotWidth = size.width / points.size
                        val barWidth = (slotWidth * 0.56f).coerceAtMost(38.dp.toPx())
                        points.forEachIndexed { index, pt ->
                            val ratio = (pt.minutesStudied.toFloat() / maxChartMinutes.toFloat()).coerceIn(0f, 1f)
                            val barHeight = maxOf(8.dp.toPx(), size.height * ratio)
                            val left = (index * slotWidth) + (slotWidth - barWidth) / 2f
                            val top = size.height - barHeight
                            val color = when {
                                pt.minutesStudied >= pt.targetMinutes && pt.minutesStudied > 0 -> barPrimary
                                pt.penaltyActive -> barPenalty
                                pt.minutesStudied > 0 -> barPrimary.copy(alpha = 0.55f)
                                else -> barMuted
                            }
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(left, top),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )
                        }
                    }
                }
            }

            // Interactive Day labels row (48dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                points.forEachIndexed { idx, pt ->
                    val isSel = idx == selectedIdx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedIdx = idx },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = pt.dayLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSel || pt.isToday) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = when {
                                    isSel -> MaterialTheme.colorScheme.primary
                                    pt.isToday -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = if (pt.minutesStudied == 0) "0m" else DateUtils.formatMinutesCompact(pt.minutesStudied),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (selected != null) {
                Text(
                    text = "${DateUtils.formatDisplayDate(selected.dateKey)} • Target: ${DateUtils.formatMinutesCompact(selected.targetMinutes)}" +
                        if (selected.penaltyActive) " (4h Penalty)" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BadgeCard(
    badge: BadgeMilestone,
    modifier: Modifier = Modifier
) {
    val accent = if (badge.unlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
    RaatCodeCard(
        modifier = modifier,
        containerColor = if (badge.unlocked) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        borderColor = accent.copy(alpha = if (badge.unlocked) 0.6f else 0.35f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (badge.unlocked) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (badge.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (badge.unlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "${badge.days} Din",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (badge.unlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = badge.title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            LinearProgressIndicator(
                progress = { badge.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (badge.unlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant
            )
            Text(
                text = if (badge.unlocked) "Unlocked!" else "${(badge.progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = if (badge.unlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

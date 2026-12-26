package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.FunnySound
import com.example.data.StudyRoom
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun StudyRoomPanel(
    currentUserId: String,
    rooms: List<StudyRoom>,
    onCreateRoom: (String) -> Unit,
    onJoinRoom: (String) -> Unit,
    onSyncMyStats: () -> Unit,
    onSendNudge: (StudyRoom, String, FunnySound) -> Unit,
    onLeaveRoom: (StudyRoom) -> Unit
) {
    val context = LocalContext.current
    var newRoomName by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }
    var roomToLeave by remember { mutableStateOf<StudyRoom?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Create / Join Card
        RaatCodeCard(
            containerColor = MaterialTheme.colorScheme.surface,
            borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader(
                    title = "Friends Study Room",
                    subtitle = "Invite code share karo, leaderboard mein compete karo aur funny nudge bhejo!"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newRoomName,
                        onValueChange = { if (it.length <= 50) newRoomName = it },
                        label = { Text("New Room Name") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("create_room_name_input")
                    )
                    Button(
                        onClick = {
                            onCreateRoom(newRoomName.trim().ifBlank { "Night Coders" })
                            newRoomName = ""
                        },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("create_room_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = { if (it.length <= 12) joinCode = it.uppercase() },
                        label = { Text("Join Code (e.g. A1B2C3)") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("join_room_code_input")
                    )
                    OutlinedButton(
                        onClick = {
                            onJoinRoom(joinCode.trim())
                            joinCode = ""
                        },
                        enabled = joinCode.trim().length >= 4,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("join_room_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Join")
                    }
                }

                if (rooms.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onSyncMyStats,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sync_room_stats_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sync My Latest Stats")
                    }
                }
            }
        }

        if (rooms.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.Groups,
                title = "Abhi koi Study Room joined nahi hai",
                subtitle = "Upar se room banao aur doston ko 6-letter code bhej ke raat 10 baje saath coding karo!"
            )
        } else {
            rooms.forEach { room ->
                StudyRoomCard(
                    room = room,
                    currentUserId = currentUserId,
                    onShareInvite = {
                        val msg = "RaatCode Study Room '${room.name}' join karo!\nInvite Code: ${room.code}\nRoz raat 10 se 12 coding challenge!"
                        shareTextWithFriend(context, msg)
                    },
                    onSendNudge = { targetUid, sound ->
                        onSendNudge(room, targetUid, sound)
                    },
                    onLeave = { roomToLeave = room }
                )
            }
        }
    }

    roomToLeave?.let { room ->
        AlertDialog(
            onDismissRequest = { roomToLeave = null },
            title = { Text("Room chhodna hai?") },
            text = { Text("'${room.name}' se exit ho jaoge.") },
            confirmButton = {
                Button(
                    onClick = {
                        onLeaveRoom(room)
                        roomToLeave = null
                    }
                ) { Text("Leave") }
            },
            dismissButton = {
                TextButton(onClick = { roomToLeave = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StudyRoomCard(
    room: StudyRoom,
    currentUserId: String,
    onShareInvite: () -> Unit,
    onSendNudge: (String, FunnySound) -> Unit,
    onLeave: () -> Unit
) {
    val leaderboard = remember(room.entries) { room.parsedEntries() }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Text(
                            text = "CODE: ${room.code} • ${room.memberUids.size} members",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onShareInvite,
                    modifier = Modifier.testTag("share_room_${room.code}")
                ) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = "Share room invite code",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onLeave,
                    modifier = Modifier.testTag("leave_room_${room.code}")
                ) {
                    Icon(
                        Icons.Rounded.Logout,
                        contentDescription = "Leave study room",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                leaderboard.forEachIndexed { idx, (uid, entry) ->
                    val isMe = uid == currentUserId
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isMe) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = if (isMe) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        } else null
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = when (idx) {
                                        0 -> MaterialTheme.colorScheme.secondary
                                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "#${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (idx == 0) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Streak: ${entry.streakDays}d • Python: ${entry.pythonDone}/60",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = DateUtils.formatMinutesCompact(entry.todayMinutes.toInt()),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            // Funny nudge row for friends
                            if (!isMe) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Nudge:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    listOf(FunnySound.HORN, FunnySound.RONA, FunnySound.GIGGLE).forEach { sound ->
                                        OutlinedButton(
                                            onClick = { onSendNudge(uid, sound) },
                                            modifier = Modifier.height(48.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(sound.displayName, style = MaterialTheme.typography.labelSmall)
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
}

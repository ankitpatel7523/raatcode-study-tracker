package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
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
import androidx.core.content.ContextCompat
import com.example.alarm.MotivationContext
import com.example.alarm.MotivationVoiceManager
import com.example.alarm.MotivationalTone
import com.example.alarm.SoundEffectManager
import com.example.alarm.StudyAlarmScheduler
import com.example.data.DateUtils
import com.example.data.FunnySound
import com.example.data.UserPreferences
import com.example.ui.components.RaatCodeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.parseSafeColor
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmSoundsScreen(
    preferences: UserPreferences?,
    onSaveAlarm: (Int, Int, Boolean) -> Unit,
    onSelectSound: (FunnySound) -> Unit,
    onTogglePenaltyTest: (Boolean) -> Unit,
    onTriggerAlarmNow: () -> Unit
) {
    val context = LocalContext.current
    val alarmHour = (preferences?.alarmHour ?: 22L).toInt()
    val alarmMinute = (preferences?.alarmMinute ?: 0L).toInt()
    val alarmEnabled = preferences?.alarmEnabled ?: true
    val selectedSound = FunnySound.fromRaw(preferences?.selectedSound)
    val penaltyOverride = preferences?.penaltyTestOverride ?: false

    var showTimePicker by remember { mutableStateOf(false) }
    var voiceEnabled by remember { mutableStateOf(MotivationVoiceManager.isVoiceEnabled(context)) }
    var lastDialogue by remember { mutableStateOf<String?>(null) }

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted && alarmEnabled) {
            StudyAlarmScheduler.scheduleDailyAlarm(context, alarmHour, alarmMinute, selectedSound)
        }
    }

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
                title = "Alarm & Funny Sounds",
                subtitle = "Roz raat 10 baje ka quiz alarm + bhaagne wala snooze"
            )

            // Main Alarm Time Card
            RaatCodeCard(
                containerColor = MaterialTheme.colorScheme.surface,
                borderColor = if (alarmEnabled) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Alarm,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = DateUtils.formatAlarmTime(alarmHour, alarmMinute),
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (alarmEnabled) "Roz active • Python Quiz lock" else "Alarm paused",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (alarmEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = alarmEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onSaveAlarm(alarmHour, alarmMinute, enabled)
                                if (enabled) {
                                    StudyAlarmScheduler.scheduleDailyAlarm(context, alarmHour, alarmMinute, selectedSound)
                                } else {
                                    StudyAlarmScheduler.cancelDailyAlarm(context)
                                }
                            },
                            modifier = Modifier.testTag("alarm_enabled_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showTimePicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("change_alarm_time_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Time Badlo")
                        }

                        Button(
                            onClick = onTriggerAlarmNow,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("trigger_alarm_preview_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Test Alarm")
                        }
                    }

                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Surface(
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "Notifications allow karo taaki raat 10 baje alarm alert aaye.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Funny Sound Studio (5 sounds: giggle, rona, squeak, boing, horn)
            SectionHeader(
                title = "Funny Alarm Sounds",
                subtitle = "Tap karke suno aur apna favorite wake-up sound select karo"
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FunnySound.entries.forEach { sound ->
                    val isSelected = sound == selectedSound
                    val accent = parseSafeColor(sound.accentHex, MaterialTheme.colorScheme.primary)
                    val icon = when (sound) {
                        FunnySound.GIGGLE -> Icons.Rounded.SentimentVerySatisfied
                        FunnySound.RONA -> Icons.Rounded.GraphicEq
                        FunnySound.SQUEAK -> Icons.Rounded.MusicNote
                        FunnySound.BOING -> Icons.Rounded.VolumeUp
                        FunnySound.HORN -> Icons.Rounded.NotificationsActive
                    }
                    RaatCodeCard(
                        containerColor = if (isSelected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                        borderColor = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant,
                        onClick = {
                            onSelectSound(sound)
                            if (alarmEnabled) {
                                StudyAlarmScheduler.scheduleDailyAlarm(context, alarmHour, alarmMinute, sound)
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accent.copy(alpha = 0.2f),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(imageVector = icon, contentDescription = null, tint = accent)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = sound.displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "• ${sound.hindiLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                }
                                Text(
                                    text = sound.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { SoundEffectManager.playEffect(context, sound) },
                                modifier = Modifier.testTag("play_sound_${sound.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = "Preview ${sound.displayName}",
                                    tint = accent
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected sound",
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Funny Motivational Voice & Energetic Boosters
            SectionHeader(
                title = "Funny Motivational Boosters",
                subtitle = "Comedy + josh! Hinglish voice lines aur energetic victory stings"
            )

            RaatCodeCard(
                containerColor = if (voiceEnabled) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                borderColor = if (voiceEnabled) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hinglish Motivation Voice",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (voiceEnabled) {
                                    "ON • Alarm, snooze, wrong quiz & timer start pe funny josh bolega"
                                } else {
                                    "OFF • Sirf funny sound effects bajenge"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = voiceEnabled,
                            onCheckedChange = { enabled ->
                                voiceEnabled = enabled
                                MotivationVoiceManager.setVoiceEnabled(context, enabled)
                                if (enabled) {
                                    lastDialogue = MotivationVoiceManager.speak(
                                        context,
                                        MotivationContext.RANDOM_JOSH,
                                        force = true
                                    )
                                } else {
                                    MotivationVoiceManager.stop()
                                }
                            },
                            modifier = Modifier.testTag("motivational_voice_switch")
                        )
                    }

                    lastDialogue?.let { line ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "\"$line\"",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MotivationalTone.entries.forEach { tone ->
                    val accent = parseSafeColor(tone.accentHex, MaterialTheme.colorScheme.primary)
                    val toneIcon = when (tone) {
                        MotivationalTone.VICTORY -> Icons.Rounded.EmojiEvents
                        MotivationalTone.POWERUP -> Icons.Rounded.Bolt
                        MotivationalTone.DRUM_PUNCH -> Icons.Rounded.NotificationsActive
                    }
                    val voiceCategory = when (tone) {
                        MotivationalTone.VICTORY -> MotivationContext.GOAL_ACHIEVED
                        MotivationalTone.POWERUP -> MotivationContext.FOCUS_START
                        MotivationalTone.DRUM_PUNCH -> MotivationContext.ALARM_WAKE
                    }
                    RaatCodeCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        borderColor = accent.copy(alpha = 0.45f),
                        onClick = {
                            lastDialogue = SoundEffectManager.playMotivational(
                                context = context,
                                tone = tone,
                                voiceCategory = voiceCategory,
                                forceVoice = true
                            )
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accent.copy(alpha = 0.2f),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(imageVector = toneIcon, contentDescription = null, tint = accent)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = tone.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "• ${tone.badge}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                }
                                Text(
                                    text = tone.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    lastDialogue = SoundEffectManager.playMotivational(
                                        context = context,
                                        tone = tone,
                                        voiceCategory = voiceCategory,
                                        forceVoice = true
                                    )
                                },
                                modifier = Modifier.testTag("play_motivation_${tone.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play ${tone.title}",
                                    tint = accent
                                )
                            }
                        }
                    }
                }

                RaatCodeCard(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                    borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f),
                    onClick = {
                        lastDialogue = SoundEffectManager.playMotivational(
                            context = context,
                            tone = MotivationalTone.DRUM_PUNCH,
                            voiceCategory = MotivationContext.RANDOM_JOSH,
                            forceVoice = true
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Random Roast / Josh Line",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap karo aur suno ek fresh funny Hinglish motivation dose",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                lastDialogue = SoundEffectManager.playMotivational(
                                    context = context,
                                    tone = MotivationalTone.DRUM_PUNCH,
                                    voiceCategory = MotivationContext.RANDOM_JOSH,
                                    forceVoice = true
                                )
                            },
                            modifier = Modifier.testTag("play_random_josh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = "Play random roast and motivation line",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            // 4-Hour Missed Day Penalty Rule Info & Preview Toggle
            RaatCodeCard(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Preview 4h Penalty Mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Automatically ON hota hai agar kal padhai miss ho. Test karne ke liye toggle karo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = penaltyOverride,
                        onCheckedChange = onTogglePenaltyTest,
                        modifier = Modifier.testTag("penalty_test_switch")
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = alarmHour,
            initialMinute = alarmMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Study Alarm Time Set Karo") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val h = timePickerState.hour
                        val m = timePickerState.minute
                        onSaveAlarm(h, m, true)
                        StudyAlarmScheduler.scheduleDailyAlarm(context, h, m, selectedSound)
                        showTimePicker = false
                    },
                    modifier = Modifier.testTag("confirm_alarm_time_button")
                ) {
                    Text("Save Time")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}

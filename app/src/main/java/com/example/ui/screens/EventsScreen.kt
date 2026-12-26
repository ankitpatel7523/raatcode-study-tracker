package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateUtils
import com.example.data.HackathonEvent
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.EventBannerAsyncImage
import com.example.ui.components.RaatCodeCard
import com.example.ui.components.SectionHeader
import java.io.File
import java.util.UUID

@Composable
fun EventsScreen(
    events: List<HackathonEvent>,
    onAddEvent: (String, String, String, String, String) -> Unit,
    onDeleteEvent: (HackathonEvent) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var eventToDelete by remember { mutableStateOf<HackathonEvent?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            SectionHeader(
                title = "Hackathons & Events",
                subtitle = "Naam, date, banner image aur registration link ek jagah"
            )

            Spacer(Modifier.height(14.dp))

            if (events.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Rounded.Event,
                    title = "Abhi koi hackathon reminder nahi hai",
                    subtitle = "+ button daba kar agla hackathon, contest ya workshop save karo — image aur link ke saath!"
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(events, key = { it.id.ifBlank { it.name + it.eventDate } }) { event ->
                        EventReminderCard(
                            context = context,
                            event = event,
                            onOpenLink = { url ->
                                openSafeExternalUrl(context, url, onShowMessage)
                            },
                            onDelete = { eventToDelete = event }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_event_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add event reminder")
        }
    }

    if (showAddDialog) {
        AddEventDialog(
            context = context,
            onDismiss = { showAddDialog = false },
            onSave = { name, date, link, imageRef, notes ->
                onAddEvent(name, date, link, imageRef, notes)
                showAddDialog = false
            },
            onImageError = onShowMessage
        )
    }

    eventToDelete?.let { event ->
        AlertDialog(
            onDismissRequest = { eventToDelete = null },
            title = { Text("Event delete karein?") },
            text = { Text("'${event.name}' reminder delete ho jayega.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEvent(event)
                        eventToDelete = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { eventToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EventReminderCard(
    context: Context,
    event: HackathonEvent,
    onOpenLink: (String) -> Unit,
    onDelete: () -> Unit
) {
    val daysLeft = DateUtils.daysUntil(event.eventDate)
    val countdownText = when {
        daysLeft == null -> event.eventDate
        daysLeft < 0 -> "Passed"
        daysLeft == 0 -> "Today!"
        daysLeft == 1 -> "Kal hai!"
        else -> "$daysLeft din baaki"
    }
    val badgeColor = when {
        daysLeft == null -> MaterialTheme.colorScheme.tertiary
        daysLeft < 0 -> MaterialTheme.colorScheme.onSurfaceVariant
        daysLeft <= 3 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    RaatCodeCard(containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                EventBannerAsyncImage(
                    context = context,
                    imageRef = event.imageRef,
                    fallbackDrawable = R.drawable.img_hackathon_banner,
                    contentDescription = "${event.name} banner",
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = countdownText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .testTag("delete_event_${event.id}")
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete event",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(8.dp).size(18.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = event.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = DateUtils.formatDisplayDate(event.eventDate),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (daysLeft != null && daysLeft >= 1) {
                        Spacer(Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "3d & 1d alerts ON",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (event.notes.isNotBlank()) {
                    Text(
                        text = event.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (event.eventLink.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onOpenLink(event.eventLink) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_event_link_${event.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Registration Link Kholo")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEventDialog(
    context: Context,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit,
    onImageError: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf(DateUtils.offsetDayKey(7)) }
    var eventLink by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var savedImageName by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = copyPickedImageToInternalStorage(context, uri)
            if (fileName != null) {
                savedImageName = fileName
            } else {
                onImageError("Image load nahi ho payi, default banner use hoga.")
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Event / Hackathon Add Karo") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 100) name = it },
                    label = { Text("Event / Hackathon Naam") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_name_input")
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("event_date_picker_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Date: ${DateUtils.formatDisplayDate(eventDate)}")
                }

                OutlinedTextField(
                    value = eventLink,
                    onValueChange = { if (it.length <= 500) eventLink = it },
                    label = { Text("Link (https://...)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_link_input")
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 400) notes = it },
                    label = { Text("Notes / Team Info (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("event_pick_image_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (savedImageName.isNotBlank()) "Banner Selected! Change?" else "Banner Image Choose Karo"
                    )
                }

                if (savedImageName.isNotBlank()) {
                    EventBannerAsyncImage(
                        context = context,
                        imageRef = savedImageName,
                        fallbackDrawable = R.drawable.img_hackathon_banner,
                        contentDescription = "Selected banner preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalizedLink = normalizeUrl(eventLink.trim())
                    onSave(name.trim(), eventDate, normalizedLink, savedImageName, notes.trim())
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_event_button")
            ) { Text("Save Event") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            eventDate = DateUtils.dateKeyFromMillis(millis)
                        }
                        showDatePicker = false
                    }
                ) { Text("Set Date") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private fun copyPickedImageToInternalStorage(context: Context, uri: Uri): String? {
    return runCatching {
        val dir = File(context.filesDir, "event_images").apply { mkdirs() }
        val fileName = "evt_${UUID.randomUUID().toString().replace("-", "").take(10)}.jpg"
        val destFile = File(dir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return null
        fileName
    }.getOrNull()
}

private fun normalizeUrl(raw: String): String {
    if (raw.isBlank()) return ""
    return if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
        raw
    } else {
        "https://$raw"
    }
}

private fun openSafeExternalUrl(
    context: Context,
    rawUrl: String,
    onError: (String) -> Unit
) {
    val clean = normalizeUrl(rawUrl.trim())
    val uri = runCatching { Uri.parse(clean) }.getOrNull()
    val scheme = uri?.scheme?.lowercase()
    if (uri == null || (scheme != "http" && scheme != "https")) {
        onError("Invalid link format")
        return
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        onError("Link kholne ke liye browser nahi mila.")
    }
}

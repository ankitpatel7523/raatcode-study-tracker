package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.example.alarm.SoundEffectManager
import com.example.data.AiTutorUiState
import com.example.data.FunnySound
import com.example.data.PythonQuizBank
import com.example.data.QuizHistoryItem
import com.example.data.QuizQuestion
import com.example.data.StudyCategory
import com.example.data.StudyTopic
import com.example.ui.components.AiTutorResponseDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.RaatCodeCard
import com.example.ui.components.RevisionPanel
import com.example.ui.components.RevisionQuizDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.TopicDetailDialog
import com.example.ui.components.TopicQuizGateDialog
import com.example.ui.components.parseSafeColor

@Composable
fun SyllabusScreen(
    categories: List<StudyCategory>,
    topics: List<StudyTopic>,
    quizHistory: List<QuizHistoryItem> = emptyList(),
    aiTutorState: AiTutorUiState = AiTutorUiState.Idle,
    aiQuizLoading: Boolean = false,
    onAddCategory: (String, String) -> Unit,
    onDeleteCategory: (StudyCategory) -> Unit,
    onAddTopic: (String, StudyCategory, Int, String) -> Unit,
    onAddTopicsBatch: (List<Pair<String, Int>>, StudyCategory, String) -> Unit = { items, cat, notes ->
        items.firstOrNull()?.let { (title, day) -> onAddTopic(title, cat, day, notes) }
    },
    onToggleTopicCompleted: (StudyTopic, Boolean, Boolean) -> Unit,
    onDeleteTopic: (StudyTopic) -> Unit,
    onSaveTopicDetails: (StudyTopic, String, String, String) -> Unit = { _, _, _, _ -> },
    onRecordQuizAttempt: (QuizQuestion, Int, Boolean, String) -> Unit = { _, _, _, _ -> },
    onMarkQuizMastered: (String, Int) -> Unit = { _, _ -> },
    onAskAiTutor: (String, String) -> Unit = { _, _ -> },
    onClearAiTutor: () -> Unit = {},
    onGenerateAiQuiz: (String, Int, (QuizQuestion) -> Unit) -> Unit = { _, _, _ -> },
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedCategoryId by remember { mutableStateOf("all") }
    var activeTabIndex by remember { mutableIntStateOf(0) } // 0=Baaki, 1=Done, 2=Revision

    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showAddTopicDialog by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<StudyCategory?>(null) }
    var topicToDelete by remember { mutableStateOf<StudyTopic?>(null) }
    var topicForDetail by remember { mutableStateOf<StudyTopic?>(null) }
    var quizGateTopic by remember { mutableStateOf<StudyTopic?>(null) }
    var customQuizOverride by remember { mutableStateOf<QuizQuestion?>(null) }
    var quizSeedOffset by remember { mutableIntStateOf(0) }
    var revisionTargetItem by remember { mutableStateOf<QuizHistoryItem?>(null) }
    var freshAiQuiz by remember { mutableStateOf<QuizQuestion?>(null) }

    val activeCategory = categories.firstOrNull { it.id == selectedCategoryId }
    val filteredByCategory = remember(topics, selectedCategoryId) {
        if (selectedCategoryId == "all") topics
        else topics.filter { it.categoryId == selectedCategoryId }
    }
    val completedCount = remember(filteredByCategory) { filteredByCategory.count { it.completed } }
    val pendingCount = filteredByCategory.size - completedCount
    val weakQuizCount = remember(quizHistory) { quizHistory.count { !it.answeredCorrectly } }

    val displayedTopics = remember(filteredByCategory, activeTabIndex) {
        if (activeTabIndex == 1) filteredByCategory.filter { it.completed }
        else filteredByCategory.filter { !it.completed }
    }

    val categoryColorMap = remember(categories) {
        categories.associate { it.id to it.colorHex }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            SectionHeader(
                title = "Syllabus",
                subtitle = "Python 60-day + Java, HTML, CSS, JS & apni categories",
                trailing = {
                    IconButton(
                        onClick = { showAddCategoryDialog = true },
                        modifier = Modifier.testTag("add_category_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CreateNewFolder,
                            contentDescription = "Add custom category",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )

            Spacer(Modifier.height(12.dp))

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedCategoryId == "all",
                    onClick = { selectedCategoryId = "all" },
                    label = { Text("All (${topics.size})") },
                    modifier = Modifier.testTag("category_chip_all"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
                categories.forEach { cat ->
                    val count = topics.count { it.categoryId == cat.id }
                    val accent = parseSafeColor(cat.colorHex, MaterialTheme.colorScheme.primary)
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { selectedCategoryId = cat.id },
                        label = { Text("${cat.name} ($count)") },
                        modifier = Modifier.testTag("category_chip_${cat.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.2f),
                            selectedLabelColor = accent
                        )
                    )
                }
            }

            // Delete button for custom category
            if (activeCategory != null && activeCategory.customCategory) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Custom category: ${activeCategory.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { categoryToDelete = activeCategory },
                        modifier = Modifier.testTag("delete_category_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Delete Category", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Active vs Completed vs Revision Segmented Toggle
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = activeTabIndex == 0,
                    onClick = { activeTabIndex = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    modifier = Modifier.testTag("syllabus_active_tab")
                ) {
                    Text("Baaki ($pendingCount)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = activeTabIndex == 1,
                    onClick = { activeTabIndex = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    modifier = Modifier.testTag("syllabus_completed_tab")
                ) {
                    Text("Done ($completedCount)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = activeTabIndex == 2,
                    onClick = { activeTabIndex = 2 },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    modifier = Modifier.testTag("syllabus_revision_tab")
                ) {
                    Text(
                        if (weakQuizCount > 0) "Rev ($weakQuizCount)" else "Revision",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (activeTabIndex == 2) {
                RevisionPanel(
                    quizHistory = quizHistory,
                    aiQuizLoading = aiQuizLoading,
                    onAskAiTutor = onAskAiTutor,
                    onGenerateAiQuiz = { topicHint ->
                        onGenerateAiQuiz(topicHint, 0) { fresh ->
                            freshAiQuiz = fresh
                        }
                    },
                    onRetryItem = { item -> revisionTargetItem = item }
                )
            } else if (displayedTopics.isEmpty()) {
                EmptyStatePanel(
                    icon = if (activeTabIndex == 1) Icons.Rounded.TaskAlt else Icons.Rounded.MenuBook,
                    title = if (activeTabIndex == 1) "Abhi koi topic complete nahi hai" else "Sab topics complete ho gaye!",
                    subtitle = if (activeTabIndex == 1) {
                        "Python topic par tick karoge to pehle quick quiz milega. Pass karo aur yahan list dekho!"
                    } else {
                        "Shabash! + button daba ke naya topic ya custom category add karo."
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(displayedTopics, key = { it.id.ifBlank { it.title } }) { topic ->
                        val catColor = parseSafeColor(
                            categoryColorMap[topic.categoryId] ?: "#00E5A3",
                            MaterialTheme.colorScheme.primary
                        )
                        val isPython = topic.categoryId == "python" ||
                            topic.categoryName.equals("Python", ignoreCase = true)
                        TopicRowCard(
                            topic = topic,
                            accent = catColor,
                            requiresQuiz = isPython && !topic.completed,
                            onToggle = {
                                if (!topic.completed && isPython) {
                                    quizSeedOffset = 0
                                    customQuizOverride = null
                                    quizGateTopic = topic
                                } else {
                                    onToggleTopicCompleted(topic, !topic.completed, topic.quizPassed)
                                }
                            },
                            onOpenDetails = { topicForDetail = topic },
                            onDelete = { topicToDelete = topic }
                        )
                    }
                }
            }
        }

        // FAB to add a new topic
        FloatingActionButton(
            onClick = { showAddTopicDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_topic_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add new topic")
        }
    }

    // Python Topic Quiz Gate Dialog
    quizGateTopic?.let { topic ->
        val question = customQuizOverride ?: remember(topic.id, quizSeedOffset) {
            PythonQuizBank.questionForDay(topic.dayNumber.toInt().coerceAtLeast(1), quizSeedOffset)
        }
        TopicQuizGateDialog(
            topic = topic,
            question = question,
            aiQuizLoading = aiQuizLoading,
            onDismiss = {
                quizGateTopic = null
                customQuizOverride = null
            },
            onWrongAnswerSound = { SoundEffectManager.playWrongAnswer(context, FunnySound.BOING) },
            onCorrectAnswerSound = { SoundEffectManager.playAchievement(context, FunnySound.GIGGLE) },
            onRequestAnotherQuestion = {
                customQuizOverride = null
                quizSeedOffset++
            },
            onGenerateAiQuestion = {
                onGenerateAiQuiz(topic.title, topic.dayNumber.toInt().coerceAtLeast(1)) { fresh ->
                    customQuizOverride = fresh
                }
            },
            onAttemptRecorded = { selectedIdx, correct ->
                onRecordQuizAttempt(
                    question,
                    selectedIdx,
                    correct,
                    if (customQuizOverride != null) "AI" else "TOPIC"
                )
            },
            onQuizPassed = {
                onToggleTopicCompleted(topic, true, true)
                quizGateTopic = null
                customQuizOverride = null
            }
        )
    }

    // Topic Notes & Code Snippet Dialog
    topicForDetail?.let { topic ->
        TopicDetailDialog(
            context = context,
            topic = topic,
            onDismiss = { topicForDetail = null },
            onSave = { notes, snippet, link ->
                onSaveTopicDetails(topic, notes, snippet, link)
                topicForDetail = null
            },
            onAskAiTutor = { title, doubt ->
                topicForDetail = null
                onAskAiTutor(title, doubt)
            },
            onShowMessage = onShowMessage
        )
    }

    // Revision Retry Quiz Dialog
    revisionTargetItem?.let { item ->
        val q = remember(item.id) { item.toQuizQuestion() }
        RevisionQuizDialog(
            title = "Revision Quiz",
            question = q,
            onDismiss = { revisionTargetItem = null },
            onAttempt = { selectedIdx, correct ->
                if (correct) {
                    onMarkQuizMastered(item.id, selectedIdx)
                }
            },
            onWrongSound = { SoundEffectManager.playWrongAnswer(context, FunnySound.RONA) },
            onCorrectSound = { SoundEffectManager.playAchievement(context, FunnySound.GIGGLE) }
        )
    }

    // Fresh AI Quiz Dialog (from Revision panel)
    freshAiQuiz?.let { quiz ->
        RevisionQuizDialog(
            title = "AI Fresh Quiz",
            question = quiz,
            onDismiss = { freshAiQuiz = null },
            onAttempt = { selectedIdx, correct ->
                onRecordQuizAttempt(quiz, selectedIdx, correct, "AI")
            },
            onWrongSound = { SoundEffectManager.playWrongAnswer(context, FunnySound.RONA) },
            onCorrectSound = { SoundEffectManager.playAchievement(context, FunnySound.GIGGLE) }
        )
    }

    // Streaming AI Tutor Response Dialog
    AiTutorResponseDialog(
        state = aiTutorState,
        onRetry = { topic -> onAskAiTutor(topic, "") },
        onDismiss = onClearAiTutor
    )

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            onDismiss = { showAddCategoryDialog = false },
            onSave = { name, hex ->
                onAddCategory(name, hex)
                showAddCategoryDialog = false
            }
        )
    }

    if (showAddTopicDialog && categories.isNotEmpty()) {
        AddTopicDialog(
            categories = categories,
            existingTopics = topics,
            defaultCategoryId = selectedCategoryId,
            onDismiss = { showAddTopicDialog = false },
            onSaveBatch = { items, cat, notes ->
                onAddTopicsBatch(items, cat, notes)
                showAddTopicDialog = false
            }
        )
    }

    categoryToDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("Category delete karein?") },
            text = { Text("'${cat.name}' aur uske andar ke saare topics delete ho jayenge.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(cat)
                        selectedCategoryId = "all"
                        categoryToDelete = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) { Text("Cancel") }
            }
        )
    }

    topicToDelete?.let { topic ->
        AlertDialog(
            onDismissRequest = { topicToDelete = null },
            title = { Text("Topic delete karein?") },
            text = { Text("'${topic.title}' ko list se hataya jayega.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTopic(topic)
                        topicToDelete = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { topicToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TopicRowCard(
    topic: StudyTopic,
    accent: Color,
    requiresQuiz: Boolean,
    onToggle: () -> Unit,
    onOpenDetails: () -> Unit,
    onDelete: () -> Unit
) {
    RaatCodeCard(
        containerColor = if (topic.completed) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        borderColor = if (topic.completed) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        onClick = onToggle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.testTag("topic_toggle_${topic.id}")
            ) {
                Icon(
                    imageVector = if (topic.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (topic.completed) "Mark incomplete" else "Mark complete",
                    tint = if (topic.completed) MaterialTheme.colorScheme.primary else accent,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = topic.categoryName,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (requiresQuiz) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Quiz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Quiz Gate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    } else if (topic.completed && topic.quizPassed) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Quiz Passed",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = topic.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (topic.completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (topic.completed) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (topic.notes.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = topic.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onOpenDetails,
                modifier = Modifier.testTag("topic_notes_${topic.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = "Open notes, code snippet and AI tutor",
                    tint = if (topic.codeSnippet.isNotBlank() || topic.resourceLink.isNotBlank()) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("topic_delete_${topic.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete topic",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    val colorOptions = listOf("#00E5A3", "#FFB020", "#4EA8FF", "#FF5A79", "#B388FF", "#22D3EE")
    var selectedHex by remember { mutableStateOf(colorOptions.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nayi Category Add Karo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 40) name = it },
                    label = { Text("Category Name (e.g. DSA, SQL, React)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_category_name_input")
                )
                Text("Color Choose Karo", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colorOptions.forEach { hex ->
                        val color = parseSafeColor(hex, MaterialTheme.colorScheme.primary)
                        val isPicked = hex == selectedHex
                        Surface(
                            onClick = { selectedHex = hex },
                            shape = CircleShape,
                            color = color,
                            border = if (isPicked) BorderStroke(3.dp, Color.White) else null,
                            modifier = Modifier.size(36.dp)
                        ) {}
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), selectedHex) },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_category_button")
            ) { Text("Add") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddTopicDialog(
    categories: List<StudyCategory>,
    existingTopics: List<StudyTopic>,
    defaultCategoryId: String,
    onDismiss: () -> Unit,
    onSaveBatch: (List<Pair<String, Int>>, StudyCategory, String) -> Unit
) {
    var rawTopics by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedCat by remember {
        mutableStateOf(
            categories.firstOrNull { it.id == defaultCategoryId } ?: categories.first()
        )
    }
    var expanded by remember { mutableStateOf(false) }

    val suggestedStartDay = remember(selectedCat.id, existingTopics) {
        val maxDay = existingTopics
            .filter { it.categoryId == selectedCat.id }
            .maxOfOrNull { it.dayNumber.toInt() } ?: 0
        (maxDay + 1).coerceIn(1, 365)
    }

    var startDayText by remember(selectedCat.id) {
        mutableStateOf(suggestedStartDay.toString())
    }
    var autoDayPrefix by remember { mutableStateOf(true) }

    val parsedRawItems = remember(rawTopics) {
        rawTopics
            .split(',', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(100)
    }

    val startDay = startDayText.toIntOrNull()?.coerceIn(1, 365) ?: 1
    val alreadyPrefixedRegex = remember { Regex("^day\\s*\\d+\\b", RegexOption.IGNORE_CASE) }

    val preparedItems = remember(parsedRawItems, startDay, autoDayPrefix) {
        parsedRawItems.mapIndexed { idx, item ->
            if (autoDayPrefix) {
                val day = (startDay + idx).coerceIn(1, 365)
                val finalTitle = if (alreadyPrefixedRegex.containsMatchIn(item)) {
                    item.take(120)
                } else {
                    "Day $day: $item".take(120)
                }
                finalTitle to day
            } else {
                item.take(120) to 0
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Topic(s) Add Karo")
                Text(
                    text = "Comma se ek saath likho: a, b, c, d",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedCat.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    selectedCat = cat
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = rawTopics,
                    onValueChange = { if (it.length <= 2000) rawTopics = it },
                    label = { Text("Topics (comma / new line separated)") },
                    placeholder = { Text("a, b, c, d") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_topic_title_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto Day numbering",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Day $startDay, Day ${(startDay + 1).coerceAtMost(365)}...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoDayPrefix,
                        onCheckedChange = { autoDayPrefix = it },
                        modifier = Modifier.testTag("auto_day_prefix_switch")
                    )
                }

                if (autoDayPrefix) {
                    OutlinedTextField(
                        value = startDayText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) startDayText = it },
                        label = { Text("Start Day (e.g. 1 ya $suggestedStartDay)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("topic_start_day_input")
                    )
                }

                if (preparedItems.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Preview (${preparedItems.size} ${if (preparedItems.size == 1) "topic" else "topics"} ready)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            preparedItems.take(6).forEach { (title, _) ->
                                Text(
                                    text = "• $title",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (preparedItems.size > 6) {
                                Text(
                                    text = "+ ${preparedItems.size - 6} aur topics...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 400) notes = it },
                    label = { Text("Common Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveBatch(preparedItems, selectedCat, notes.trim()) },
                enabled = preparedItems.isNotEmpty(),
                modifier = Modifier.testTag("save_topic_button")
            ) {
                Text(
                    if (preparedItems.size > 1) "Save ${preparedItems.size} Topics" else "Save Topic"
                )
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

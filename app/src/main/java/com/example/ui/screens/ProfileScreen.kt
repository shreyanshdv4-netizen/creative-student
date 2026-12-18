package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.BookmarkEntity
import com.example.data.local.LearningHistoryEntity
import com.example.data.local.LearningTopicEntity
import com.example.data.local.SavedNoteEntity
import com.example.data.local.StudentEntity
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.notifications.StudyReminderScheduler
import com.example.ui.components.DifficultySelectorRow
import com.example.ui.components.EmptyStateCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PROFILE_LIBRARY_TABS = listOf("Notes", "Bookmarks", "Favorites", "History")

@Composable
fun ProfileScreen(
    student: StudentEntity,
    preferences: UserPreferences,
    notes: List<SavedNoteEntity>,
    bookmarks: List<BookmarkEntity>,
    favoriteTopics: List<LearningTopicEntity>,
    history: List<LearningHistoryEntity>,
    onUpdateProfile: (String, String, Int) -> Unit,
    onSaveNote: (Long, Long, String, String, String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onOpenSavedTopic: (Long) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onClearSearchHistory: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDefaultDifficulty: (String) -> Unit,
    onSetReminder: (Boolean, Int, Int) -> Unit,
    onResetProgress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedLibraryTab by rememberSaveable { mutableStateOf("Notes") }
    var showEditProfile by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<SavedNoteEntity?>(null) }
    var showNewNoteDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            StudyReminderScheduler.scheduleDailyReminder(context, preferences.reminderHour, preferences.reminderMinute)
            onSetReminder(true, preferences.reminderHour, preferences.reminderMinute)
        } else {
            onSetReminder(false, preferences.reminderHour, preferences.reminderMinute)
        }
    }

    if (showEditProfile) {
        EditProfileDialog(
            student = student,
            onDismiss = { showEditProfile = false },
            onSave = { name, grade, goal ->
                onUpdateProfile(name, grade, goal)
                showEditProfile = false
            }
        )
    }

    if (showNewNoteDialog || editingNote != null) {
        NoteEditorDialog(
            existing = editingNote,
            onDismiss = {
                showNewNoteDialog = false
                editingNote = null
            },
            onSave = { id, topicTitle, title, content ->
                onSaveNote(id, editingNote?.topicId ?: 0L, topicTitle, title, content)
                showNewNoteDialog = false
                editingNote = null
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Learning Progress?") },
            text = {
                Text("This clears saved lessons, quiz results, notes, bookmarks, and history on this device. Your profile settings remain intact.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetProgress()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reset Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & AI Security") },
            text = {
                Text(
                    "• Local-First Storage: Your profile, saved lessons, quizzes, notes, and bookmarks stay stored locally on your Android device in Room & DataStore.\n\n" +
                        "• Secure Gemini AI: AI explanations, practice quizzes, and tutoring use Firebase AI Logic with Firebase App Check attestation—no Gemini API key is ever bundled inside this APK.\n\n" +
                        "• Minimal Permissions: Creative Student only requests Internet access and optional Daily Study Reminder notifications."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Got it") }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Student Profile Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = student.name.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(student.name, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "${student.gradeLevel} • Daily Goal: ${student.dailyGoalTopics} topics",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showEditProfile = true },
                            modifier = Modifier.testTag("profile_edit_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit student profile")
                        }
                    }
                }
            }

            // Personal Study Library Tabs
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Study Library", style = MaterialTheme.typography.titleLarge)
                        if (selectedLibraryTab == "Notes") {
                            OutlinedButton(
                                onClick = { showNewNoteDialog = true },
                                modifier = Modifier.testTag("profile_add_note_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Note")
                            }
                        } else if (selectedLibraryTab == "History" && history.isNotEmpty()) {
                            TextButton(onClick = onClearSearchHistory) {
                                Text("Clear Searches")
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PROFILE_LIBRARY_TABS) { tab ->
                            FilterChip(
                                selected = selectedLibraryTab == tab,
                                onClick = { selectedLibraryTab = tab },
                                modifier = Modifier.testTag("profile_tab_${tab.lowercase()}"),
                                label = { Text(tab) }
                            )
                        }
                    }
                }
            }

            when (selectedLibraryTab) {
                "Notes" -> {
                    if (notes.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Description,
                                title = "No personal notes yet",
                                subtitle = "Capture key takeaways from any lesson or tap New Note above."
                            )
                        }
                    } else {
                        items(notes, key = { it.id }) { note ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(note.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = note.topicTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = note.content,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { editingNote = note }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit note")
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete note")
                                    }
                                }
                            }
                        }
                    }
                }

                "Bookmarks" -> {
                    if (bookmarks.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Bookmark,
                                title = "No bookmarks saved",
                                subtitle = "Tap the bookmark icon on any lesson section to keep it handy for quick revision."
                            )
                        }
                    } else {
                        items(bookmarks, key = { it.id }) { bm ->
                            Card(
                                onClick = { onOpenSavedTopic(bm.topicId) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${bm.topicTitle} • ${bm.sectionTitle}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = bm.snippet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 3
                                        )
                                    }
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete bookmark")
                                    }
                                }
                            }
                        }
                    }
                }

                "Favorites" -> {
                    if (favoriteTopics.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Favorite,
                                title = "No favorite topics yet",
                                subtitle = "Heart any lesson you love so you can return to it offline anytime."
                            )
                        }
                    } else {
                        items(favoriteTopics, key = { it.id }) { topic ->
                            Card(
                                onClick = { onOpenSavedTopic(topic.id) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(topic.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${topic.subjectCategory} • ${topic.difficulty} • ${topic.masteryPercent}% mastery",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (history.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.History,
                                title = "No learning history yet",
                                subtitle = "Your lessons, practice quizzes, searches, and AI chats will appear here."
                            )
                        }
                    } else {
                        items(history.take(25), key = { it.id }) { entry ->
                            val dateStr = remember(entry.timestamp) {
                                SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(entry.timestamp))
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.topicTitle, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${entry.actionType}${entry.scorePercent?.let { " • $it%" } ?: ""} • $dateStr",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Settings & Privacy Card
            item {
                Text("Settings & Privacy", style = MaterialTheme.typography.titleLarge)
            }

            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Appearance
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Appearance", style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    val selected = preferences.themeMode == mode
                                    Surface(
                                        onClick = { onSetThemeMode(mode) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("theme_${mode.name.lowercase()}"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Default Difficulty
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Default AI Difficulty", style = MaterialTheme.typography.titleSmall)
                            DifficultySelectorRow(
                                options = listOf("Beginner", "Intermediate", "Advanced"),
                                selected = preferences.defaultDifficulty,
                                onSelect = onSetDefaultDifficulty
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Daily Study Reminders
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Daily Study Reminders", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (preferences.reminderEnabled) {
                                        "Scheduled daily at %02d:%02d".format(preferences.reminderHour, preferences.reminderMinute)
                                    } else {
                                        "Get a gentle daily nudge to protect your streak"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.reminderEnabled,
                                modifier = Modifier.testTag("reminder_switch"),
                                onCheckedChange = { enable ->
                                    if (enable) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS
                                            ) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            StudyReminderScheduler.scheduleDailyReminder(
                                                context,
                                                preferences.reminderHour,
                                                preferences.reminderMinute
                                            )
                                            onSetReminder(true, preferences.reminderHour, preferences.reminderMinute)
                                        }
                                    } else {
                                        StudyReminderScheduler.cancelDailyReminder(context)
                                        onSetReminder(false, preferences.reminderHour, preferences.reminderMinute)
                                    }
                                }
                            )
                        }

                        if (preferences.reminderEnabled) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(8 to "8:00 AM", 17 to "5:00 PM", 19 to "7:00 PM", 21 to "9:00 PM").forEach { (hour, label) ->
                                    FilterChip(
                                        selected = preferences.reminderHour == hour,
                                        onClick = {
                                            StudyReminderScheduler.scheduleDailyReminder(context, hour, 0)
                                            onSetReminder(true, hour, 0)
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Privacy & Reset Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showPrivacyDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("privacy_info_button")
                            ) {
                                Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Privacy Info")
                            }
                            OutlinedButton(
                                onClick = { showResetDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reset_progress_button"),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reset Progress")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun EditProfileDialog(
    student: StudentEntity,
    onDismiss: () -> Unit,
    onSave: (String, String, Int) -> Unit
) {
    var name by remember { mutableStateOf(student.name) }
    var grade by remember { mutableStateOf(student.gradeLevel) }
    var goal by remember { mutableIntStateOf(student.dailyGoalTopics) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Student Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Student Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = grade,
                    onValueChange = { grade = it },
                    label = { Text("Grade / Focus") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Daily Topic Goal: $goal", style = MaterialTheme.typography.titleSmall)
                    Row {
                        OutlinedButton(onClick = { if (goal > 1) goal-- }) { Text("-") }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(onClick = { if (goal < 10) goal++ }) { Text("+") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, grade, goal) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun NoteEditorDialog(
    existing: SavedNoteEntity?,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String) -> Unit
) {
    var topicTitle by remember { mutableStateOf(existing?.topicTitle ?: "General Study") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var content by remember { mutableStateOf(existing?.content ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Personal Note" else "Edit Note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = topicTitle,
                    onValueChange = { topicTitle = it },
                    label = { Text("Topic") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Note Content") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(existing?.id ?: 0L, topicTitle, title, content) },
                enabled = content.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

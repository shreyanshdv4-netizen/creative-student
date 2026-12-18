package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.LearningTopicEntity
import com.example.data.model.LessonContent
import com.example.data.model.TeacherChatMessage
import com.example.ui.components.DifficultySelectorRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.LessonShimmerSkeleton
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.theme.BrandEmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.LessonUiState

private val EXAMPLE_TOPICS = listOf(
    "Artificial Intelligence",
    "Photosynthesis",
    "Mathematics",
    "Physics",
    "Computer Programming",
    "History",
    "Chemistry",
    "English Grammar"
)

private val DIFFICULTY_LEVELS = listOf("Beginner", "Intermediate", "Advanced")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnScreen(
    lessonState: LessonUiState,
    topics: List<LearningTopicEntity>,
    followUpMessages: List<TeacherChatMessage>,
    followUpStreaming: String?,
    followUpError: String?,
    defaultDifficulty: String,
    isOnline: Boolean,
    onStartLearning: (String, String, Boolean) -> Unit,
    onOpenSavedTopic: (Long) -> Unit,
    onCloseLesson: () -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit,
    onBookmarkSection: (Long, String, String, String) -> Unit,
    onSaveNote: (Long, String, String, String) -> Unit,
    onAskFollowUp: (String) -> Unit,
    onOpenFullAiTeacher: (String, String) -> Unit,
    onStartPracticeForLesson: (LessonContent) -> Unit,
    modifier: Modifier = Modifier
) {
    if (lessonState !is LessonUiState.Explorer) {
        BackHandler { onCloseLesson() }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        AnimatedContent(
            targetState = lessonState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            label = "learn_state_transition"
        ) { state ->
            when (state) {
                is LessonUiState.Explorer -> TopicExplorerContent(
                    topics = topics,
                    defaultDifficulty = defaultDifficulty,
                    isOnline = isOnline,
                    onStartLearning = { t, d -> onStartLearning(t, d, false) },
                    onOpenSavedTopic = onOpenSavedTopic,
                    onToggleFavorite = onToggleFavorite
                )

                is LessonUiState.Loading -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        LessonShimmerSkeleton(topic = state.topic, difficulty = state.difficulty)
                    }
                }

                is LessonUiState.Error -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = "Error",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(42.dp)
                            )
                            Text(
                                text = "Unable to load lesson",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = onCloseLesson) {
                                    Text("Back")
                                }
                                if (state.topic.isNotBlank()) {
                                    GradientPrimaryButton(
                                        text = "Try Again",
                                        onClick = { onStartLearning(state.topic, state.difficulty, true) }
                                    )
                                }
                            }
                        }
                    }
                }

                is LessonUiState.Loaded -> {
                    val topicMeta = topics.firstOrNull { it.id == state.lesson.topicId }
                    LessonReaderContent(
                        lesson = state.lesson,
                        isFavorite = topicMeta?.isFavorite ?: false,
                        isOfflineLoaded = state.loadedOffline,
                        followUpMessages = followUpMessages,
                        followUpStreaming = followUpStreaming,
                        followUpError = followUpError,
                        onBack = onCloseLesson,
                        onToggleFavorite = {
                            onToggleFavorite(state.lesson.topicId, topicMeta?.isFavorite ?: false)
                        },
                        onRefresh = { onStartLearning(state.lesson.topicTitle, state.lesson.difficulty, true) },
                        onBookmark = { secTitle, snippet ->
                            onBookmarkSection(state.lesson.topicId, state.lesson.topicTitle, secTitle, snippet)
                        },
                        onSaveNote = { title, body ->
                            onSaveNote(state.lesson.topicId, state.lesson.topicTitle, title, body)
                        },
                        onAskFollowUp = onAskFollowUp,
                        onOpenFullTeacher = {
                            onOpenFullAiTeacher(state.lesson.topicTitle, state.lesson.difficulty)
                        },
                        onStartNextTopic = { nextTopic ->
                            onStartLearning(nextTopic, state.lesson.difficulty, false)
                        },
                        onPracticeTopic = { onStartPracticeForLesson(state.lesson) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopicExplorerContent(
    topics: List<LearningTopicEntity>,
    defaultDifficulty: String,
    isOnline: Boolean,
    onStartLearning: (String, String) -> Unit,
    onOpenSavedTopic: (Long) -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit
) {
    var topicInput by rememberSaveable { mutableStateOf("") }
    var selectedDifficulty by rememberSaveable { mutableStateOf(defaultDifficulty) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var filterFavoritesOnly by rememberSaveable { mutableStateOf(false) }

    val displayedTopics = remember(topics, filterFavoritesOnly) {
        if (filterFavoritesOnly) topics.filter { it.isFavorite } else topics
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (!isOnline) {
            item { OfflineStatusBanner() }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "AI Topic Explainer",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Enter ANY subject, concept, or question for a clear step-by-step lesson.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Input Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = topicInput,
                        onValueChange = {
                            topicInput = it
                            if (validationError != null) validationError = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("learn_topic_input"),
                        label = { Text("What would you like to learn?") },
                        placeholder = { Text("e.g., Photosynthesis, Neural Networks, Calculus…") },
                        isError = validationError != null,
                        supportingText = validationError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp)
                    )

                    Text(
                        text = "Difficulty Level",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    DifficultySelectorRow(
                        options = DIFFICULTY_LEVELS,
                        selected = selectedDifficulty,
                        onSelect = { selectedDifficulty = it }
                    )

                    GradientPrimaryButton(
                        text = "START LEARNING",
                        icon = Icons.Filled.AutoAwesome,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "start_learning_button",
                        onClick = {
                            val clean = topicInput.trim()
                            if (clean.isEmpty()) {
                                validationError = "Please enter a topic before starting."
                            } else {
                                onStartLearning(clean, selectedDifficulty)
                            }
                        }
                    )
                }
            }
        }

        // Example Topics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Popular Topics to Explore",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EXAMPLE_TOPICS.forEach { sample ->
                        AssistChip(
                            onClick = {
                                topicInput = sample
                                onStartLearning(sample, selectedDifficulty)
                            },
                            label = { Text(sample) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }
        }

        // Saved Offline & Favorite Lessons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saved Offline Lessons",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !filterFavoritesOnly,
                        onClick = { filterFavoritesOnly = false },
                        label = { Text("All (${topics.size})") }
                    )
                    FilterChip(
                        selected = filterFavoritesOnly,
                        onClick = { filterFavoritesOnly = true },
                        label = { Text("Favorites") }
                    )
                }
            }
        }

        if (displayedTopics.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.CloudDone,
                    title = if (filterFavoritesOnly) "No favorite lessons yet" else "Your offline library is empty",
                    subtitle = "Every AI lesson you generate is automatically saved locally so you can study anytime—even without internet."
                )
            }
        } else {
            items(displayedTopics, key = { it.id }) { topic ->
                Card(
                    onClick = { onOpenSavedTopic(topic.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("saved_topic_card_${topic.id}"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = topic.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${topic.subjectCategory} • ${topic.difficulty} • Saved offline",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onToggleFavorite(topic.id, topic.isFavorite) },
                            modifier = Modifier.testTag("favorite_toggle_${topic.id}")
                        ) {
                            Icon(
                                imageVector = if (topic.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (topic.isFavorite) "Remove favorite" else "Add to favorites",
                                tint = if (topic.isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LessonReaderContent(
    lesson: LessonContent,
    isFavorite: Boolean,
    isOfflineLoaded: Boolean,
    followUpMessages: List<TeacherChatMessage>,
    followUpStreaming: String?,
    followUpError: String?,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRefresh: () -> Unit,
    onBookmark: (String, String) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onAskFollowUp: (String) -> Unit,
    onOpenFullTeacher: () -> Unit,
    onStartNextTopic: (String) -> Unit,
    onPracticeTopic: () -> Unit
) {
    var followUpInput by rememberSaveable { mutableStateOf("") }
    var showNoteDialog by remember { mutableStateOf(false) }

    if (showNoteDialog) {
        AddNoteDialog(
            defaultTitle = "${lesson.topicTitle} Notes",
            onDismiss = { showNoteDialog = false },
            onSave = { title, content ->
                onSaveNote(title, content)
                showNoteDialog = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Action Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("lesson_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Topic Explorer")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lesson.topicTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${lesson.subjectCategory} • ${lesson.difficulty} • ${if (isOfflineLoaded) "Offline Copy" else "Saved Offline"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { showNoteDialog = true }, modifier = Modifier.testTag("lesson_add_note_button")) {
                    Icon(Icons.Filled.NoteAdd, contentDescription = "Add personal note")
                }
                IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("lesson_favorite_button")) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavorite) "Unfavorite lesson" else "Favorite lesson",
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("lesson_refresh_button")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Regenerate lesson")
                }
            }
        }

        // Section A: Introduction
        item {
            LessonSectionCard(
                badge = "A",
                title = "Introduction",
                onBookmark = {
                    onBookmark("A. Introduction", lesson.introductionWhat)
                }
            ) {
                IntroBlock(label = "What is it?", body = lesson.introductionWhat)
                IntroBlock(label = "Why does it matter?", body = lesson.introductionWhy)
                IntroBlock(label = "Where is it used?", body = lesson.introductionWhere)
            }
        }

        // Section B: Simple Explanation
        item {
            LessonSectionCard(
                badge = "B",
                title = "Simple Explanation",
                onBookmark = {
                    onBookmark("B. Simple Explanation", lesson.simpleExplanation)
                }
            ) {
                Text(
                    text = lesson.simpleExplanation,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Section C: Step-by-Step Learning
        item {
            LessonSectionCard(
                badge = "C",
                title = "Step-by-Step Learning",
                onBookmark = {
                    onBookmark("C. Step-by-Step", lesson.steps.firstOrNull()?.title ?: lesson.topicTitle)
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    lesson.steps.forEachIndexed { idx, step ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = step.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = step.explanation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (step.example.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Lightbulb,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Example: ${step.example}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section D: Real-Life Examples
        item {
            LessonSectionCard(
                badge = "D",
                title = "Real-Life Examples",
                onBookmark = {
                    onBookmark("D. Real-Life Examples", lesson.realLifeExamples.firstOrNull()?.description ?: "")
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    lesson.realLifeExamples.forEach { example ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = example.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = example.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section E: Important Points, Definitions & Formulas
        item {
            LessonSectionCard(
                badge = "E",
                title = "Important Points & Key Terms",
                onBookmark = {
                    onBookmark("E. Important Points", lesson.keyPoints.joinToString("; "))
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    lesson.keyPoints.forEach { point ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = BrandEmeraldSuccess,
                                modifier = Modifier.padding(top = 2.dp).size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = point,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (lesson.definitions.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Difficult Words Explained",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        lesson.definitions.forEach { def ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = def.term,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = def.meaning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (lesson.formulas.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Key Formulas & Rules",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        lesson.formulas.forEach { formula ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = formula,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section F: Revision Summary & Recommended Next
        item {
            LessonSectionCard(
                badge = "F",
                title = "Revision Summary",
                onBookmark = {
                    onBookmark("F. Summary", lesson.summary)
                }
            ) {
                Text(
                    text = lesson.summary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (lesson.recommendedNext.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "What to Study Next",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        lesson.recommendedNext.forEach { next ->
                            AssistChip(
                                onClick = { onStartNextTopic(next) },
                                label = { Text(next) }
                            )
                        }
                    }
                }
            }
        }

        // Primary Practice Quiz CTA right after lesson
        item {
            GradientPrimaryButton(
                text = "Practice Questions for ${lesson.topicTitle}",
                icon = Icons.Filled.Quiz,
                modifier = Modifier.fillMaxWidth(),
                testTag = "lesson_practice_cta",
                onClick = onPracticeTopic
            )
        }

        // Section G: Ask AI Teacher Follow-up
        item {
            LessonSectionCard(
                badge = "G",
                title = "Ask AI Teacher (Topic Context)",
                onBookmark = null
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Have a doubt about ${lesson.topicTitle}? Ask right here or open the full AI Teacher chat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    followUpMessages.forEach { msg ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (msg.isUser) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    }

                    if (followUpStreaming != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = followUpStreaming.ifBlank { "AI Teacher is thinking…" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    }

                    if (!followUpError.isNullOrBlank()) {
                        Text(
                            text = followUpError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = followUpInput,
                            onValueChange = { followUpInput = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lesson_followup_input"),
                            placeholder = { Text("Ask a follow-up question…") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        IconButton(
                            onClick = {
                                if (followUpInput.isNotBlank()) {
                                    onAskFollowUp(followUpInput)
                                    followUpInput = ""
                                }
                            },
                            enabled = followUpStreaming == null && followUpInput.isNotBlank(),
                            modifier = Modifier.testTag("lesson_followup_send")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send follow-up question",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    TextButton(
                        onClick = onOpenFullTeacher,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Open Full AI Personal Teacher Chat")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun LessonSectionCard(
    badge: String,
    title: String,
    onBookmark: (() -> Unit)?,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (onBookmark != null) {
                    IconButton(onClick = onBookmark) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdd,
                            contentDescription = "Bookmark $title",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun IntroBlock(label: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AddNoteDialog(
    defaultTitle: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember { mutableStateOf(defaultTitle) }
    var content by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Study Note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Note Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Key takeaways or thoughts") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, content) },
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

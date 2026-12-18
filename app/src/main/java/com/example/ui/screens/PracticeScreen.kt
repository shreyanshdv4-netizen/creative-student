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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.LearningTopicEntity
import com.example.data.model.PracticeQuestion
import com.example.data.model.QuizEvaluationSummary
import com.example.ui.components.DifficultySelectorRow
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.ShimmerBox
import com.example.ui.theme.BrandAmberGold
import com.example.ui.theme.BrandEmeraldSuccess
import com.example.ui.theme.BrandRoseError
import com.example.viewmodel.QuizUiState

private val QUIZ_DIFFICULTIES = listOf("Easy", "Medium", "Hard", "Mixed")
private val QUESTION_COUNTS = listOf(3, 5, 8, 10)
private val ALL_QUESTION_TYPES = listOf(
    "MCQ",
    "True or False",
    "Fill in the Blanks",
    "Short Answer",
    "Long Answer",
    "Application-Based"
)

@Composable
fun PracticeScreen(
    quizState: QuizUiState,
    prefillTopic: String,
    topics: List<LearningTopicEntity>,
    downloadedQuizSets: Map<Long, List<PracticeQuestion>>,
    isOnline: Boolean,
    onGenerateQuiz: (String, Long?, String, Int, List<String>, Boolean) -> Unit,
    onUpdateAnswer: (Int, String) -> Unit,
    onNavigateQuestion: (Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onResetToSetup: () -> Unit,
    onReviewTopic: (String) -> Unit,
    onAskTeacherAboutWeakness: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (quizState !is QuizUiState.Setup) {
        BackHandler { onResetToSetup() }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        AnimatedContent(
            targetState = quizState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            label = "practice_state"
        ) { state ->
            when (state) {
                is QuizUiState.Setup -> QuizSetupContent(
                    prefillTopic = prefillTopic,
                    topics = topics,
                    downloadedQuizSets = downloadedQuizSets,
                    isOnline = isOnline,
                    onGenerateQuiz = onGenerateQuiz
                )

                is QuizUiState.Generating -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "Generating Practice Quiz…",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Creating adaptive questions and answer explanations for \"${state.topic}\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    repeat(3) {
                        Card(shape = RoundedCornerShape(18.dp)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                ShimmerBox(Modifier.fillMaxWidth(0.7f).height(18.dp), 8)
                                ShimmerBox(Modifier.fillMaxWidth().height(42.dp), 12)
                                ShimmerBox(Modifier.fillMaxWidth().height(42.dp), 12)
                            }
                        }
                    }
                }

                is QuizUiState.Submitting -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "AI Teacher is evaluating your answers…",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                is QuizUiState.Error -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                                modifier = Modifier.size(40.dp)
                            )
                            Text("Quiz unavailable", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = onResetToSetup) {
                                Text("Back to Practice Setup")
                            }
                        }
                    }
                }

                is QuizUiState.InProgress -> ActiveQuizContent(
                    state = state,
                    onUpdateAnswer = onUpdateAnswer,
                    onNavigate = onNavigateQuestion,
                    onSubmit = onSubmitQuiz,
                    onExit = onResetToSetup
                )

                is QuizUiState.Results -> QuizResultsContent(
                    summary = state.summary,
                    onPracticeAgain = onResetToSetup,
                    onReviewTopic = onReviewTopic,
                    onAskTeacher = onAskTeacherAboutWeakness
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuizSetupContent(
    prefillTopic: String,
    topics: List<LearningTopicEntity>,
    downloadedQuizSets: Map<Long, List<PracticeQuestion>>,
    isOnline: Boolean,
    onGenerateQuiz: (String, Long?, String, Int, List<String>, Boolean) -> Unit
) {
    var topicInput by rememberSaveable { mutableStateOf(prefillTopic) }
    var selectedTopicId by rememberSaveable { mutableStateOf<Long?>(null) }
    var difficulty by rememberSaveable { mutableStateOf("Mixed") }
    var count by rememberSaveable { mutableIntStateOf(5) }
    var selectedTypes by remember { mutableStateOf(setOf("MCQ", "True or False", "Fill in the Blanks", "Short Answer")) }
    var inputError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(prefillTopic) {
        if (prefillTopic.isNotBlank()) {
            topicInput = prefillTopic
            selectedTopicId = topics.firstOrNull { it.title.equals(prefillTopic, ignoreCase = true) }?.id
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (!isOnline) {
            item { OfflineStatusBanner("Offline mode — you can retake any downloaded quiz below with instant local grading.") }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Practice Question Generator", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Test your understanding with custom AI quizzes, instant scoring, and weak-area feedback.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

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
                            selectedTopicId = topics.firstOrNull { t -> t.title.equals(it.trim(), ignoreCase = true) }?.id
                            if (inputError != null) inputError = null
                        },
                        label = { Text("Topic to Practice") },
                        placeholder = { Text("e.g., Photosynthesis, World History, Loops") },
                        isError = inputError != null,
                        supportingText = inputError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("practice_topic_input")
                    )

                    if (topics.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(topics.take(8), key = { it.id }) { t ->
                                AssistChip(
                                    onClick = {
                                        topicInput = t.title
                                        selectedTopicId = t.id
                                        inputError = null
                                    },
                                    label = { Text(t.title) }
                                )
                            }
                        }
                    }

                    Text("Difficulty", style = MaterialTheme.typography.labelLarge)
                    DifficultySelectorRow(
                        options = QUIZ_DIFFICULTIES,
                        selected = difficulty,
                        onSelect = { difficulty = it }
                    )

                    Text("Number of Questions", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QUESTION_COUNTS.forEach { n ->
                            val selected = n == count
                            Surface(
                                onClick = { count = n },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("quiz_count_$n"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = if (!selected) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$n Qs",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Text("Question Types", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ALL_QUESTION_TYPES.forEach { qType ->
                            val isSelected = qType in selectedTypes
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedTypes = if (isSelected && selectedTypes.size > 1) {
                                        selectedTypes - qType
                                    } else {
                                        selectedTypes + qType
                                    }
                                },
                                label = { Text(qType) }
                            )
                        }
                    }

                    GradientPrimaryButton(
                        text = "GENERATE PRACTICE QUIZ",
                        icon = Icons.Filled.Quiz,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "generate_quiz_button",
                        onClick = {
                            if (topicInput.isBlank()) {
                                inputError = "Enter or pick a topic first."
                            } else {
                                onGenerateQuiz(
                                    topicInput.trim(),
                                    selectedTopicId,
                                    difficulty,
                                    count,
                                    selectedTypes.toList(),
                                    false
                                )
                            }
                        }
                    )
                }
            }
        }

        // Offline Downloaded Quizzes
        if (downloadedQuizSets.isNotEmpty()) {
            item {
                Text(
                    text = "Downloaded Offline Quizzes",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(downloadedQuizSets.entries.toList(), key = { it.key }) { (tId, qs) ->
                val title = qs.firstOrNull()?.topicTitle ?: "Saved Quiz"
                Card(
                    onClick = {
                        onGenerateQuiz(title, tId, "Mixed", qs.size, ALL_QUESTION_TYPES, true)
                    },
                    modifier = Modifier.fillMaxWidth(),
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
                            imageVector = Icons.Filled.DownloadDone,
                            contentDescription = "Offline quiz",
                            tint = BrandEmeraldSuccess
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${qs.size} saved questions • Works offline",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Start",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ActiveQuizContent(
    state: QuizUiState.InProgress,
    onUpdateAnswer: (Int, String) -> Unit,
    onNavigate: (Int) -> Unit,
    onSubmit: () -> Unit,
    onExit: () -> Unit
) {
    val question = state.questions[state.currentIndex]
    val selectedAnswer = state.answers[state.currentIndex].orEmpty()
    val progress = (state.currentIndex + 1).toFloat() / state.questions.size.coerceAtLeast(1)
    val answeredCount = state.answers.count { it.value.isNotBlank() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Quiz Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onExit, modifier = Modifier.testTag("quiz_exit_button")) {
                Icon(Icons.Filled.Close, contentDescription = "Exit quiz")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.topicTitle,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Question ${state.currentIndex + 1} of ${state.questions.size} • $answeredCount answered",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = question.difficulty,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        // Question Navigator Pills
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(state.questions) { idx, _ ->
                val isCurrent = idx == state.currentIndex
                val isAnswered = !state.answers[idx].isNullOrBlank()
                Surface(
                    onClick = { onNavigate(idx) },
                    shape = CircleShape,
                    color = when {
                        isCurrent -> MaterialTheme.colorScheme.primary
                        isAnswered -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                isCurrent -> MaterialTheme.colorScheme.onPrimary
                                isAnswered -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        // Question Card + Answer Area
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${question.questionType} • ${question.conceptTag}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = question.prompt,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (question.options.isNotEmpty() && (question.questionType == "MCQ" || question.questionType == "True or False")) {
                itemsIndexed(question.options) { optIdx, optionText ->
                    val isSelected = selectedAnswer == optionText
                    val letter = ('A' + optIdx).toString()
                    Surface(
                        onClick = { onUpdateAnswer(state.currentIndex, optionText) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_option_$optIdx"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = optionText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            } else {
                item {
                    OutlinedTextField(
                        value = selectedAnswer,
                        onValueChange = { onUpdateAnswer(state.currentIndex, it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_text_answer_input"),
                        label = { Text("Your Answer") },
                        placeholder = {
                            Text(
                                when (question.questionType) {
                                    "Fill in the Blanks" -> "Type the missing word or phrase…"
                                    "Long Answer", "Application-Based" -> "Explain your reasoning clearly in a few sentences…"
                                    else -> "Write a clear, concise answer…"
                                }
                            )
                        },
                        minLines = if (question.questionType == "Long Answer" || question.questionType == "Application-Based") 5 else 2,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
        }

        // Bottom Navigation Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { onNavigate(state.currentIndex - 1) },
                enabled = state.currentIndex > 0,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("quiz_prev_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Previous")
            }

            if (state.currentIndex < state.questions.lastIndex) {
                GradientPrimaryButton(
                    text = "Next",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    modifier = Modifier.weight(1f),
                    testTag = "quiz_next_button",
                    onClick = { onNavigate(state.currentIndex + 1) }
                )
            } else {
                GradientPrimaryButton(
                    text = "Submit Quiz",
                    icon = Icons.Filled.CheckCircle,
                    modifier = Modifier.weight(1f),
                    testTag = "quiz_submit_button",
                    onClick = onSubmit
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuizResultsContent(
    summary: QuizEvaluationSummary,
    onPracticeAgain: () -> Unit,
    onReviewTopic: (String) -> Unit,
    onAskTeacher: (String) -> Unit
) {
    val badgeColor = when {
        summary.percentage >= 85 -> BrandEmeraldSuccess
        summary.percentage >= 60 -> BrandAmberGold
        else -> BrandRoseError
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Score Summary Hero Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(badgeColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "Quiz score",
                            tint = badgeColor,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        text = "${summary.percentage}%",
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "${summary.performanceLevel} • ${summary.correctCount}/${summary.totalQuestions} Correct",
                            style = MaterialTheme.typography.labelLarge,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Text(
                        text = summary.feedbackSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Weak Concepts & Recommendation
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Recommended Next Step",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = summary.recommendation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (summary.weakConcepts.isNotEmpty()) {
                        Text(
                            text = "Weak Concepts to Strengthen",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            summary.weakConcepts.forEach { weak ->
                                AssistChip(
                                    onClick = { onAskTeacher("Help me understand $weak in ${summary.topicTitle}") },
                                    label = { Text(weak) }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { onReviewTopic(summary.topicTitle) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Review Lesson")
                        }
                        GradientPrimaryButton(
                            text = "New Quiz",
                            onClick = onPracticeAgain,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Answer Breakdown",
                style = MaterialTheme.typography.titleLarge
            )
        }

        items(summary.itemEvaluations, key = { it.questionIndex }) { eval ->
            val statusColor = if (eval.isCorrect) BrandEmeraldSuccess else BrandRoseError
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Q${eval.questionIndex + 1} • ${eval.questionType}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (eval.isCorrect) "Correct" else "Needs Review",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = statusColor
                        )
                    }
                    Text(eval.prompt, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Your answer: ${eval.userAnswer}",
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor
                    )
                    if (!eval.isCorrect) {
                        Text(
                            text = "Correct answer: ${eval.correctAnswer}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = BrandEmeraldSuccess
                        )
                    }
                    Text(
                        text = eval.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CreativeStudentRepository
import com.example.data.OfflineException
import com.example.data.local.BookmarkEntity
import com.example.data.local.LearningHistoryEntity
import com.example.data.local.LearningTopicEntity
import com.example.data.local.QuizResultEntity
import com.example.data.local.SavedNoteEntity
import com.example.data.local.StudentEntity
import com.example.data.model.DailyActivityPoint
import com.example.data.model.LessonContent
import com.example.data.model.PracticeQuestion
import com.example.data.model.QuizEvaluationSummary
import com.example.data.model.SubjectPerformance
import com.example.data.model.TeacherChatMessage
import com.example.data.model.weakConcepts
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

private const val TAG = "CreativeStudentVM"

sealed interface LessonUiState {
    data object Explorer : LessonUiState
    data class Loading(val topic: String, val difficulty: String) : LessonUiState
    data class Loaded(val lesson: LessonContent, val loadedOffline: Boolean = false) : LessonUiState
    data class Error(val topic: String, val difficulty: String, val message: String) : LessonUiState
}

sealed interface QuizUiState {
    data object Setup : QuizUiState
    data class Generating(val topic: String) : QuizUiState
    data class InProgress(
        val topicId: Long,
        val topicTitle: String,
        val difficulty: String,
        val questions: List<PracticeQuestion>,
        val currentIndex: Int = 0,
        val answers: Map<Int, String> = emptyMap()
    ) : QuizUiState
    data object Submitting : QuizUiState
    data class Results(val summary: QuizEvaluationSummary) : QuizUiState
    data class Error(val message: String) : QuizUiState
}

data class TeacherChatUiState(
    val messages: List<TeacherChatMessage> = emptyList(),
    val isStreaming: Boolean = false,
    val streamingDraft: String = "",
    val difficulty: String = "Beginner",
    val topicContext: String? = null,
    val hintMode: Boolean = false,
    val error: String? = null
)

data class ProgressAnalytics(
    val totalTopicsCompleted: Int = 0,
    val totalQuestionsAttempted: Int = 0,
    val totalCorrectAnswers: Int = 0,
    val totalIncorrectAnswers: Int = 0,
    val averageScore: Int = 0,
    val streakDays: Int = 1,
    val weeklyActivity: List<DailyActivityPoint> = emptyList(),
    val subjectPerformance: List<SubjectPerformance> = emptyList(),
    val weakTopics: List<Pair<String, Int>> = emptyList(),
    val scoreTrend: List<Pair<String, Int>> = emptyList(),
    val todayTopicsCount: Int = 0
)

class CreativeStudentViewModel(
    private val repository: CreativeStudentRepository
) : ViewModel() {

    val student: StateFlow<StudentEntity> = repository.studentFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        StudentEntity()
    )

    val topics: StateFlow<List<LearningTopicEntity>> = repository.topicsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val favoriteTopics: StateFlow<List<LearningTopicEntity>> = repository.favoriteTopicsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val savedLessons: StateFlow<List<LessonContent>> = repository.lessonsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val downloadedQuizSets: StateFlow<Map<Long, List<PracticeQuestion>>> =
        repository.allQuizQuestionsFlow.combine(topics) { questions, _ ->
            questions.groupBy { it.topicId }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val quizResults: StateFlow<List<QuizResultEntity>> = repository.quizResultsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val notes: StateFlow<List<SavedNoteEntity>> = repository.notesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarksFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val learningHistory: StateFlow<List<LearningHistoryEntity>> = repository.historyFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val searchHistory: StateFlow<List<LearningHistoryEntity>> = repository.searchHistoryFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val preferences: StateFlow<UserPreferences> = repository.preferencesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UserPreferences()
    )

    val analytics: StateFlow<ProgressAnalytics> = combine(
        student,
        topics,
        quizResults,
        learningHistory
    ) { stud, allTopics, results, history ->
        computeAnalytics(stud, allTopics, results, history)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressAnalytics())

    private val _lessonState = MutableStateFlow<LessonUiState>(LessonUiState.Explorer)
    val lessonState: StateFlow<LessonUiState> = _lessonState.asStateFlow()

    private val _lessonFollowUpMessages = MutableStateFlow<List<TeacherChatMessage>>(emptyList())
    val lessonFollowUpMessages: StateFlow<List<TeacherChatMessage>> = _lessonFollowUpMessages.asStateFlow()

    private val _lessonFollowUpStreaming = MutableStateFlow<String?>(null)
    val lessonFollowUpStreaming: StateFlow<String?> = _lessonFollowUpStreaming.asStateFlow()

    private val _lessonFollowUpError = MutableStateFlow<String?>(null)
    val lessonFollowUpError: StateFlow<String?> = _lessonFollowUpError.asStateFlow()

    private val _quizState = MutableStateFlow<QuizUiState>(QuizUiState.Setup)
    val quizState: StateFlow<QuizUiState> = _quizState.asStateFlow()

    private val _quizTopicPrefill = MutableStateFlow("")
    val quizTopicPrefill: StateFlow<String> = _quizTopicPrefill.asStateFlow()

    private val _teacherChatState = MutableStateFlow(TeacherChatUiState())
    val teacherChatState: StateFlow<TeacherChatUiState> = _teacherChatState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureStudentInitialized()
        }
    }

    fun isOnline(): Boolean = repository.isOnline()

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    private fun showSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    // --- Topic Explainer & Lessons ---

    fun startLearning(topic: String, difficulty: String, forceRefresh: Boolean = false) {
        val clean = topic.trim()
        if (clean.isEmpty()) {
            _lessonState.value = LessonUiState.Error(
                topic = "",
                difficulty = difficulty,
                message = "Please enter a topic, subject, or concept before starting."
            )
            return
        }

        viewModelScope.launch {
            _lessonState.value = LessonUiState.Loading(clean, difficulty)
            _lessonFollowUpMessages.value = emptyList()
            _lessonFollowUpError.value = null
            try {
                val onlineBefore = repository.isOnline()
                val lesson = repository.learnTopic(clean, difficulty, forceRefresh)
                _lessonState.value = LessonUiState.Loaded(
                    lesson = lesson,
                    loadedOffline = !onlineBefore
                )
            } catch (e: OfflineException) {
                _lessonState.value = LessonUiState.Error(clean, difficulty, e.message ?: "No internet connection.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Lesson generation timed out", e)
                _lessonState.value = LessonUiState.Error(
                    clean,
                    difficulty,
                    "The AI teacher took too long to respond. Please check your connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Lesson generation failed", e)
                _lessonState.value = LessonUiState.Error(
                    clean,
                    difficulty,
                    friendlyAiError(e)
                )
            }
        }
    }

    fun openSavedLesson(topicId: Long) {
        viewModelScope.launch {
            val saved = repository.getSavedLessonByTopicId(topicId)
            if (saved != null) {
                _lessonFollowUpMessages.value = emptyList()
                _lessonFollowUpError.value = null
                _lessonState.value = LessonUiState.Loaded(
                    lesson = saved,
                    loadedOffline = !repository.isOnline()
                )
            } else {
                showSnackbar("Lesson is not saved offline yet. Generate it while online.")
            }
        }
    }

    fun closeLessonToExplorer() {
        _lessonState.value = LessonUiState.Explorer
    }

    fun toggleFavoriteTopic(topicId: Long, currentFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(topicId, !currentFavorite)
            showSnackbar(if (!currentFavorite) "Saved to Favorites" else "Removed from Favorites")
        }
    }

    fun askLessonFollowUp(question: String) {
        val current = _lessonState.value as? LessonUiState.Loaded ?: return
        val clean = question.trim()
        if (clean.isEmpty() || _lessonFollowUpStreaming.value != null) return

        viewModelScope.launch {
            val historySnapshot = _lessonFollowUpMessages.value
            val userMsg = TeacherChatMessage(UUID.randomUUID().toString(), isUser = true, text = clean)
            _lessonFollowUpMessages.value = historySnapshot + userMsg
            _lessonFollowUpStreaming.value = ""
            _lessonFollowUpError.value = null

            try {
                val reply = repository.streamTeacherMessage(
                    history = historySnapshot,
                    userMessage = clean,
                    difficulty = current.lesson.difficulty,
                    topicContext = "${current.lesson.topicTitle} — ${current.lesson.summary}",
                    hintMode = false,
                    onChunk = { draft -> _lessonFollowUpStreaming.value = draft }
                )
                _lessonFollowUpStreaming.value = null
                if (reply.isNotBlank()) {
                    _lessonFollowUpMessages.value = _lessonFollowUpMessages.value + TeacherChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = reply
                    )
                }
            } catch (e: CancellationException) {
                _lessonFollowUpStreaming.value = null
                throw e
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Follow-up timed out", e)
                _lessonFollowUpStreaming.value = null
                _lessonFollowUpError.value = "Response timed out. Please try asking again."
            } catch (e: Exception) {
                Log.e(TAG, "Follow-up failed", e)
                _lessonFollowUpStreaming.value = null
                _lessonFollowUpError.value = friendlyAiError(e)
            }
        }
    }

    // --- Practice Quiz Generator & Evaluation ---

    fun preparePracticeForTopic(topicTitle: String) {
        _quizTopicPrefill.value = topicTitle
        _quizState.value = QuizUiState.Setup
    }

    fun startPracticeQuiz(
        topicTitle: String,
        topicId: Long?,
        difficulty: String,
        questionCount: Int,
        selectedTypes: List<String>,
        lessonSummary: String? = null,
        offlineOnly: Boolean = false
    ) {
        val clean = topicTitle.trim()
        if (clean.isEmpty()) {
            _quizState.value = QuizUiState.Error("Please enter or select a topic first.")
            return
        }
        viewModelScope.launch {
            _quizState.value = QuizUiState.Generating(clean)
            try {
                val (resolvedTopicId, questions) = repository.generateOrLoadPracticeQuiz(
                    topicTitle = clean,
                    topicId = topicId,
                    difficulty = difficulty,
                    questionCount = questionCount,
                    selectedTypes = selectedTypes,
                    lessonSummary = lessonSummary,
                    useOfflineOnly = offlineOnly
                )
                if (questions.isEmpty()) {
                    _quizState.value = QuizUiState.Error("No questions were generated. Please try again.")
                    return@launch
                }
                _quizState.value = QuizUiState.InProgress(
                    topicId = resolvedTopicId,
                    topicTitle = clean,
                    difficulty = difficulty,
                    questions = questions,
                    currentIndex = 0,
                    answers = emptyMap()
                )
            } catch (e: OfflineException) {
                _quizState.value = QuizUiState.Error(e.message ?: "Offline: no saved quiz found.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz generation timed out", e)
                _quizState.value = QuizUiState.Error("Quiz generation timed out. Try fewer questions or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _quizState.value = QuizUiState.Error(friendlyAiError(e))
            }
        }
    }

    fun updateQuizAnswer(questionIndex: Int, answer: String) {
        val current = _quizState.value as? QuizUiState.InProgress ?: return
        _quizState.value = current.copy(
            answers = current.answers + (questionIndex to answer)
        )
    }

    fun navigateQuizQuestion(newIndex: Int) {
        val current = _quizState.value as? QuizUiState.InProgress ?: return
        val bounded = newIndex.coerceIn(0, current.questions.lastIndex)
        _quizState.value = current.copy(currentIndex = bounded)
    }

    fun submitActiveQuiz() {
        val current = _quizState.value as? QuizUiState.InProgress ?: return
        viewModelScope.launch {
            _quizState.value = QuizUiState.Submitting
            try {
                val summary = repository.submitQuizAndPersist(
                    topicId = current.topicId,
                    topicTitle = current.topicTitle,
                    difficulty = current.difficulty,
                    questions = current.questions,
                    userAnswers = current.answers
                )
                _quizState.value = QuizUiState.Results(summary)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz evaluation failed", e)
                _quizState.value = QuizUiState.Error(friendlyAiError(e))
            }
        }
    }

    fun resetQuizToSetup() {
        _quizState.value = QuizUiState.Setup
    }

    // --- Dedicated AI Personal Teacher Chat ---

    fun openTeacherWithContext(topicContext: String?, difficulty: String? = null) {
        _teacherChatState.update { state ->
            state.copy(
                topicContext = topicContext?.takeIf { it.isNotBlank() },
                difficulty = difficulty ?: state.difficulty,
                error = null
            )
        }
    }

    fun setTeacherDifficulty(difficulty: String) {
        _teacherChatState.update { it.copy(difficulty = difficulty) }
    }

    fun toggleTeacherHintMode() {
        _teacherChatState.update { it.copy(hintMode = !it.hintMode) }
    }

    fun clearTeacherChat() {
        _teacherChatState.update { it.copy(messages = emptyList(), streamingDraft = "", error = null) }
    }

    fun sendTeacherChatMessage(rawMessage: String) {
        val clean = rawMessage.trim()
        val current = _teacherChatState.value
        if (clean.isEmpty() || current.isStreaming) return

        viewModelScope.launch {
            val historySnapshot = current.messages
            val userMsg = TeacherChatMessage(UUID.randomUUID().toString(), isUser = true, text = clean)
            _teacherChatState.update {
                it.copy(
                    messages = historySnapshot + userMsg,
                    isStreaming = true,
                    streamingDraft = "",
                    error = null
                )
            }
            try {
                val reply = repository.streamTeacherMessage(
                    history = historySnapshot,
                    userMessage = clean,
                    difficulty = current.difficulty,
                    topicContext = current.topicContext,
                    hintMode = current.hintMode,
                    onChunk = { draft ->
                        _teacherChatState.update { it.copy(streamingDraft = draft) }
                    }
                )
                _teacherChatState.update { state ->
                    val updated = if (reply.isNotBlank()) {
                        state.messages + TeacherChatMessage(
                            id = UUID.randomUUID().toString(),
                            isUser = false,
                            text = reply
                        )
                    } else state.messages
                    state.copy(
                        messages = updated,
                        isStreaming = false,
                        streamingDraft = "",
                        error = if (reply.isBlank()) "AI returned an empty response. Please try again." else null
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Teacher chat timed out", e)
                _teacherChatState.update {
                    it.copy(
                        isStreaming = false,
                        streamingDraft = "",
                        error = "Response timed out. Please try sending your question again."
                    )
                }
            } catch (e: CancellationException) {
                _teacherChatState.update { it.copy(isStreaming = false, streamingDraft = "") }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Teacher chat failed", e)
                _teacherChatState.update {
                    it.copy(
                        isStreaming = false,
                        streamingDraft = "",
                        error = friendlyAiError(e)
                    )
                }
            }
        }
    }

    // --- Notes, Bookmarks, Profile, Settings ---

    fun saveNote(id: Long = 0, topicId: Long = 0, topicTitle: String, title: String, content: String) {
        viewModelScope.launch {
            repository.saveNote(id, topicId, topicTitle, title, content)
            showSnackbar("Note saved")
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
            showSnackbar("Note deleted")
        }
    }

    fun bookmarkSection(topicId: Long, topicTitle: String, sectionTitle: String, snippet: String) {
        viewModelScope.launch {
            repository.addBookmark(topicId, topicTitle, sectionTitle, snippet)
            showSnackbar("Bookmarked \"$sectionTitle\"")
        }
    }

    fun deleteBookmark(bookmarkId: Long) {
        viewModelScope.launch {
            repository.deleteBookmark(bookmarkId)
            showSnackbar("Bookmark removed")
        }
    }

    fun updateProfile(name: String, gradeLevel: String, dailyGoal: Int) {
        viewModelScope.launch {
            repository.updateStudentProfile(name, gradeLevel, dailyGoal)
            showSnackbar("Profile updated")
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearSearchHistory()
            showSnackbar("Search history cleared")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setDefaultDifficulty(difficulty: String) {
        viewModelScope.launch {
            repository.setDefaultDifficulty(difficulty)
            _teacherChatState.update { it.copy(difficulty = difficulty) }
        }
    }

    fun setReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.setReminder(enabled, hour, minute)
            showSnackbar(
                if (enabled) "Daily study reminder set for %02d:%02d".format(hour, minute)
                else "Daily study reminders turned off"
            )
        }
    }

    fun resetLearningProgress() {
        viewModelScope.launch {
            repository.resetAllLearningProgress()
            _lessonState.value = LessonUiState.Explorer
            _quizState.value = QuizUiState.Setup
            _teacherChatState.update { it.copy(messages = emptyList(), topicContext = null, error = null) }
            showSnackbar("All learning progress has been reset")
        }
    }

    private fun friendlyAiError(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        return when {
            e is OfflineException -> raw
            raw.contains("429") || raw.contains("quota", ignoreCase = true) || raw.contains("rate", ignoreCase = true) ->
                "AI tutor is momentarily busy due to high demand. Please wait a few seconds and retry."
            raw.contains("network", ignoreCase = true) || raw.contains("unable to resolve host", ignoreCase = true) ->
                "No internet connection detected. Check your network or open a saved offline lesson."
            raw.isNotBlank() -> raw
            else -> "Something went wrong while reaching the AI teacher. Please try again."
        }
    }

    private fun computeAnalytics(
        student: StudentEntity,
        topics: List<LearningTopicEntity>,
        results: List<QuizResultEntity>,
        history: List<LearningHistoryEntity>
    ): ProgressAnalytics {
        val totalTopicsCompleted = topics.count { it.isCompleted }
        val totalAttempted = results.sumOf { it.totalQuestions }
        val totalCorrect = results.sumOf { it.correctCount }
        val totalIncorrect = (totalAttempted - totalCorrect).coerceAtLeast(0)
        val avgScore = if (results.isEmpty()) 0 else results.map { it.percentage }.average().toInt()

        // 7-day weekly activity
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val todayStart = cal.timeInMillis

        val weekly = (6 downTo 0).map { daysAgo ->
            val start = todayStart - daysAgo * 86_400_000L
            val end = start + 86_400_000L
            val c = Calendar.getInstance().apply { timeInMillis = start }
            val count = history.count { it.timestamp in start until end && it.actionType != "SEARCH" }
            DailyActivityPoint(dayLabel = dayFormat.format(c.time), count = count)
        }

        val todayTopics = history
            .filter { it.timestamp >= todayStart && (it.actionType == "LESSON" || it.actionType == "QUIZ") }
            .map { it.topicTitle.lowercase() }
            .distinct()
            .size

        val subjectPerf = results
            .groupBy { it.subjectCategory.ifBlank { "General" } }
            .map { (subject, list) ->
                SubjectPerformance(
                    subject = subject,
                    averageScore = list.map { it.percentage }.average().toInt(),
                    attempts = list.size
                )
            }
            .sortedByDescending { it.averageScore }

        val weakTopicsMap = mutableMapOf<String, MutableList<Int>>()
        results.forEach { res ->
            if (res.percentage < 75) {
                weakTopicsMap.getOrPut(res.topicTitle) { mutableListOf() }.add(res.percentage)
            }
            res.weakConcepts().forEach { concept ->
                if (concept.isNotBlank() && res.percentage < 85) {
                    weakTopicsMap.getOrPut(concept) { mutableListOf() }.add(res.percentage)
                }
            }
        }
        val weakTopics = weakTopicsMap
            .map { (name, scores) -> name to scores.average().toInt() }
            .sortedBy { it.second }
            .take(5)

        val trend = results.take(8).reversed().mapIndexed { idx, res ->
            "Q${idx + 1}" to res.percentage
        }

        return ProgressAnalytics(
            totalTopicsCompleted = totalTopicsCompleted,
            totalQuestionsAttempted = totalAttempted,
            totalCorrectAnswers = totalCorrect,
            totalIncorrectAnswers = totalIncorrect,
            averageScore = avgScore,
            streakDays = student.streakDays.coerceAtLeast(1),
            weeklyActivity = weekly,
            subjectPerformance = subjectPerf,
            weakTopics = weakTopics,
            scoreTrend = trend,
            todayTopicsCount = todayTopics
        )
    }

    class Factory(private val repository: CreativeStudentRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CreativeStudentViewModel(repository) as T
        }
    }
}

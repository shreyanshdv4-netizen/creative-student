package com.example.data

import com.example.ai.AiTutorEngine
import com.example.data.local.BookmarkEntity
import com.example.data.local.CreativeStudentDatabase
import com.example.data.local.LearningHistoryEntity
import com.example.data.local.LearningTopicEntity
import com.example.data.local.QuizResultEntity
import com.example.data.local.SavedNoteEntity
import com.example.data.local.StudentEntity
import com.example.data.model.LessonContent
import com.example.data.model.LessonJsonCodec
import com.example.data.model.PracticeQuestion
import com.example.data.model.QuizEvaluationSummary
import com.example.data.model.QuizScoringEngine
import com.example.data.model.TeacherChatMessage
import com.example.data.model.toDomain
import com.example.data.model.toEntity
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CreativeStudentRepository(
    private val db: CreativeStudentDatabase,
    private val preferencesRepository: UserPreferencesRepository,
    private val aiTutorEngine: AiTutorEngine,
    private val networkMonitor: NetworkMonitor
) {
    val studentFlow: Flow<StudentEntity> = db.studentDao().observeStudent().map {
        it ?: StudentEntity()
    }
    val topicsFlow: Flow<List<LearningTopicEntity>> = db.learningTopicDao().observeAllTopics()
    val favoriteTopicsFlow: Flow<List<LearningTopicEntity>> = db.learningTopicDao().observeFavoriteTopics()
    val lessonsFlow: Flow<List<LessonContent>> = db.lessonDao().observeAllLessons().map { list ->
        list.map { it.toDomain() }
    }
    val allQuizQuestionsFlow: Flow<List<PracticeQuestion>> = db.quizQuestionDao().observeAllQuestions().map { list ->
        list.map { it.toDomain() }
    }
    val quizResultsFlow: Flow<List<QuizResultEntity>> = db.quizResultDao().observeAllResults()
    val notesFlow: Flow<List<SavedNoteEntity>> = db.savedNoteDao().observeAllNotes()
    val bookmarksFlow: Flow<List<BookmarkEntity>> = db.bookmarkDao().observeAllBookmarks()
    val historyFlow: Flow<List<LearningHistoryEntity>> = db.learningHistoryDao().observeRecentHistory()
    val searchHistoryFlow: Flow<List<LearningHistoryEntity>> = db.learningHistoryDao().observeSearchHistory()
    val preferencesFlow: Flow<UserPreferences> = preferencesRepository.preferencesFlow

    fun isOnline(): Boolean = networkMonitor.isOnline()

    suspend fun ensureStudentInitialized() {
        if (db.studentDao().getStudent() == null) {
            val today = currentEpochDay()
            db.studentDao().upsertStudent(
                StudentEntity(
                    id = 1,
                    name = "Alex Rivera",
                    gradeLevel = "High School & Beyond",
                    dailyGoalTopics = 2,
                    streakDays = 1,
                    lastStudyEpochDay = today,
                    totalTopicsLearned = 0
                )
            )
        }
    }

    suspend fun updateStudentProfile(name: String, gradeLevel: String, dailyGoal: Int) {
        val current = db.studentDao().getStudent() ?: StudentEntity()
        db.studentDao().upsertStudent(
            current.copy(
                name = name.trim().ifBlank { current.name },
                gradeLevel = gradeLevel.trim().ifBlank { current.gradeLevel },
                dailyGoalTopics = dailyGoal.coerceIn(1, 10)
            )
        )
    }

    suspend fun recordSearch(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        db.learningHistoryDao().insertHistory(
            LearningHistoryEntity(
                query = clean,
                actionType = "SEARCH",
                topicTitle = clean
            )
        )
    }

    suspend fun clearSearchHistory() {
        db.learningHistoryDao().clearSearchHistory()
    }

    suspend fun getSavedLessonByTopicId(topicId: Long): LessonContent? {
        return db.lessonDao().getLessonForTopic(topicId)?.toDomain()
    }

    suspend fun learnTopic(
        rawTopic: String,
        difficulty: String,
        forceRefresh: Boolean = false
    ): LessonContent {
        val cleanTopic = rawTopic.trim()
        require(cleanTopic.isNotBlank()) { "Please enter a topic to start learning." }

        recordSearch(cleanTopic)

        // Check offline/cached lesson first unless forcing fresh generation
        if (!forceRefresh) {
            val cached = db.lessonDao().findLesson(cleanTopic, difficulty)
            if (cached != null) {
                db.learningTopicDao().updateProgress(
                    topicId = cached.topicId,
                    isCompleted = true,
                    masteryPercent = maxOf(50, db.learningTopicDao().getTopicById(cached.topicId)?.masteryPercent ?: 50),
                    timestamp = System.currentTimeMillis()
                )
                return cached.toDomain()
            }
        }

        if (!networkMonitor.isOnline()) {
            throw OfflineException(
                "You're currently offline. Connect to the internet to generate a new AI lesson, or open one of your saved lessons below."
            )
        }

        val generated = aiTutorEngine.generateLesson(cleanTopic, difficulty)
        val now = System.currentTimeMillis()

        val existingTopic = db.learningTopicDao().findByTitleAndDifficulty(generated.topicTitle, difficulty)
        val topicId = if (existingTopic != null) {
            db.learningTopicDao().updateTopic(
                existingTopic.copy(
                    subjectCategory = generated.subjectCategory,
                    isCompleted = true,
                    masteryPercent = maxOf(existingTopic.masteryPercent, 50),
                    lastStudiedAt = now
                )
            )
            existingTopic.id
        } else {
            db.learningTopicDao().insertTopic(
                LearningTopicEntity(
                    title = generated.topicTitle,
                    subjectCategory = generated.subjectCategory,
                    difficulty = difficulty,
                    isFavorite = false,
                    isCompleted = true,
                    masteryPercent = 50,
                    lastStudiedAt = now
                )
            )
        }

        db.lessonDao().deleteByTopicId(topicId)
        val savedLessonId = db.lessonDao().insertLesson(
            generated.copy(topicId = topicId, createdAt = now).toEntity()
        )

        db.learningHistoryDao().insertHistory(
            LearningHistoryEntity(
                query = cleanTopic,
                actionType = "LESSON",
                topicTitle = generated.topicTitle,
                timestamp = now
            )
        )

        bumpDailyStreak(incrementTopicsLearned = existingTopic == null)

        return generated.copy(id = savedLessonId, topicId = topicId, createdAt = now)
    }

    suspend fun toggleFavorite(topicId: Long, isFavorite: Boolean) {
        db.learningTopicDao().setFavorite(topicId, isFavorite)
    }

    suspend fun getSavedQuestionsForTopic(topicId: Long): List<PracticeQuestion> {
        return db.quizQuestionDao().getQuestionsByTopicId(topicId).map { it.toDomain() }
    }

    suspend fun generateOrLoadPracticeQuiz(
        topicTitle: String,
        topicId: Long?,
        difficulty: String,
        questionCount: Int,
        selectedTypes: List<String>,
        lessonSummary: String? = null,
        useOfflineOnly: Boolean = false
    ): Pair<Long, List<PracticeQuestion>> {
        val cleanTitle = topicTitle.trim()
        require(cleanTitle.isNotBlank()) { "Please enter or choose a topic for your quiz." }

        if (useOfflineOnly || !networkMonitor.isOnline()) {
            val saved = if (topicId != null && topicId > 0L) {
                db.quizQuestionDao().getQuestionsByTopicId(topicId)
            } else {
                db.quizQuestionDao().getQuestionsByTopicTitle(cleanTitle)
            }
            if (saved.isNotEmpty()) {
                val resolvedId = saved.first().topicId
                return resolvedId to saved.take(questionCount).map { it.toDomain() }
            }
            throw OfflineException(
                "You're offline and no practice questions are downloaded for \"$cleanTitle\" yet. Connect to generate a quiz or pick a downloaded quiz."
            )
        }

        val resolvedTopicId = resolveOrCreateTopicId(cleanTitle, topicId, difficulty)
        val generated = aiTutorEngine.generatePracticeQuestions(
            topic = cleanTitle,
            difficulty = difficulty,
            count = questionCount,
            types = selectedTypes,
            lessonSummary = lessonSummary
        )

        val persistedQuestions = generated.map { it.copy(topicId = resolvedTopicId, topicTitle = cleanTitle) }
        db.quizQuestionDao().deleteByTopicId(resolvedTopicId)
        db.quizQuestionDao().insertQuestions(persistedQuestions.map { it.toEntity() })

        val reloaded = db.quizQuestionDao().getQuestionsByTopicId(resolvedTopicId).map { it.toDomain() }
        return resolvedTopicId to reloaded
    }

    suspend fun submitQuizAndPersist(
        topicId: Long,
        topicTitle: String,
        difficulty: String,
        questions: List<PracticeQuestion>,
        userAnswers: Map<Int, String>
    ): QuizEvaluationSummary {
        val topicEntity = db.learningTopicDao().getTopicById(topicId)
        val subjectCategory = topicEntity?.subjectCategory ?: "General"

        val summary = if (networkMonitor.isOnline()) {
            runCatching {
                aiTutorEngine.evaluateQuiz(
                    topicId = topicId,
                    topicTitle = topicTitle,
                    subjectCategory = subjectCategory,
                    difficulty = difficulty,
                    questions = questions,
                    userAnswers = userAnswers
                )
            }.getOrElse {
                QuizScoringEngine.evaluateOffline(
                    topicId = topicId,
                    topicTitle = topicTitle,
                    subjectCategory = subjectCategory,
                    difficulty = difficulty,
                    questions = questions,
                    answers = userAnswers
                )
            }
        } else {
            QuizScoringEngine.evaluateOffline(
                topicId = topicId,
                topicTitle = topicTitle,
                subjectCategory = subjectCategory,
                difficulty = difficulty,
                questions = questions,
                answers = userAnswers
            )
        }

        val now = System.currentTimeMillis()
        db.quizResultDao().insertResult(
            QuizResultEntity(
                topicId = topicId,
                topicTitle = topicTitle,
                subjectCategory = subjectCategory,
                difficulty = difficulty,
                totalQuestions = summary.totalQuestions,
                correctCount = summary.correctCount,
                percentage = summary.percentage,
                performanceLevel = summary.performanceLevel,
                weakConceptsJson = LessonJsonCodec.encodeStringList(summary.weakConcepts),
                recommendation = summary.recommendation,
                feedbackSummary = summary.feedbackSummary,
                createdAt = now
            )
        )

        if (topicEntity != null) {
            val updatedMastery = maxOf(topicEntity.masteryPercent, summary.percentage)
            db.learningTopicDao().updateProgress(
                topicId = topicId,
                isCompleted = true,
                masteryPercent = updatedMastery,
                timestamp = now
            )
        }

        db.learningHistoryDao().insertHistory(
            LearningHistoryEntity(
                query = topicTitle,
                actionType = "QUIZ",
                topicTitle = topicTitle,
                scorePercent = summary.percentage,
                timestamp = now
            )
        )

        bumpDailyStreak(incrementTopicsLearned = false)
        return summary
    }

    suspend fun streamTeacherMessage(
        history: List<TeacherChatMessage>,
        userMessage: String,
        difficulty: String,
        topicContext: String?,
        hintMode: Boolean,
        onChunk: (String) -> Unit
    ): String {
        if (!networkMonitor.isOnline()) {
            throw OfflineException("Your AI Personal Teacher needs an internet connection to answer new questions.")
        }
        val reply = aiTutorEngine.streamTeacherReply(
            history = history,
            userMessage = userMessage,
            difficulty = difficulty,
            topicContext = topicContext,
            hintMode = hintMode,
            onChunk = onChunk
        )
        db.learningHistoryDao().insertHistory(
            LearningHistoryEntity(
                query = userMessage.take(80),
                actionType = "CHAT",
                topicTitle = topicContext?.ifBlank { "AI Personal Teacher" } ?: "AI Personal Teacher"
            )
        )
        return reply
    }

    suspend fun saveNote(id: Long = 0, topicId: Long = 0, topicTitle: String, title: String, content: String) {
        if (title.isBlank() && content.isBlank()) return
        db.savedNoteDao().upsertNote(
            SavedNoteEntity(
                id = id,
                topicId = topicId,
                topicTitle = topicTitle.ifBlank { "General Study" },
                title = title.trim().ifBlank { "Untitled Note" },
                content = content.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteNote(noteId: Long) {
        db.savedNoteDao().deleteNoteById(noteId)
    }

    suspend fun addBookmark(topicId: Long, topicTitle: String, sectionTitle: String, snippet: String) {
        db.bookmarkDao().insertBookmark(
            BookmarkEntity(
                topicId = topicId,
                topicTitle = topicTitle,
                sectionTitle = sectionTitle,
                snippet = snippet.take(240),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteBookmark(bookmarkId: Long) {
        db.bookmarkDao().deleteBookmarkById(bookmarkId)
    }

    suspend fun setThemeMode(mode: ThemeMode) = preferencesRepository.setThemeMode(mode)

    suspend fun setDefaultDifficulty(difficulty: String) = preferencesRepository.setDefaultDifficulty(difficulty)

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) =
        preferencesRepository.setReminder(enabled, hour, minute)

    suspend fun resetAllLearningProgress() {
        db.learningTopicDao().clearAll()
        db.lessonDao().clearAll()
        db.quizQuestionDao().clearAll()
        db.quizResultDao().clearAll()
        db.savedNoteDao().clearAll()
        db.bookmarkDao().clearAll()
        db.learningHistoryDao().clearAll()
        val current = db.studentDao().getStudent() ?: StudentEntity()
        db.studentDao().upsertStudent(
            current.copy(
                streakDays = 1,
                lastStudyEpochDay = currentEpochDay(),
                totalTopicsLearned = 0
            )
        )
    }

    private suspend fun resolveOrCreateTopicId(title: String, existingId: Long?, difficulty: String): Long {
        if (existingId != null && existingId > 0L) return existingId
        val mappedDiff = when (difficulty) {
            "Easy" -> "Beginner"
            "Hard" -> "Advanced"
            else -> "Intermediate"
        }
        val existing = db.learningTopicDao().findByTitleAndDifficulty(title, mappedDiff)
        if (existing != null) return existing.id
        return db.learningTopicDao().insertTopic(
            LearningTopicEntity(
                title = title,
                subjectCategory = "General",
                difficulty = mappedDiff,
                isFavorite = false,
                isCompleted = false,
                masteryPercent = 0,
                lastStudiedAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun bumpDailyStreak(incrementTopicsLearned: Boolean) {
        val current = db.studentDao().getStudent() ?: StudentEntity()
        val today = currentEpochDay()
        val newStreak = when {
            current.lastStudyEpochDay == 0L -> 1
            current.lastStudyEpochDay == today -> maxOf(1, current.streakDays)
            current.lastStudyEpochDay == today - 1L -> current.streakDays + 1
            else -> 1
        }
        val newTopicsCount = if (incrementTopicsLearned) {
            current.totalTopicsLearned + 1
        } else {
            current.totalTopicsLearned
        }
        db.studentDao().upsertStudent(
            current.copy(
                streakDays = newStreak,
                lastStudyEpochDay = today,
                totalTopicsLearned = newTopicsCount
            )
        )
    }

    private fun currentEpochDay(): Long = System.currentTimeMillis() / 86_400_000L
}

class OfflineException(message: String) : Exception(message)

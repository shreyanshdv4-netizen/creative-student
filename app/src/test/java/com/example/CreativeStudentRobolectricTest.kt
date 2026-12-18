package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiTutorEngine
import com.example.data.CreativeStudentRepository
import com.example.data.NetworkMonitor
import com.example.data.local.CreativeStudentDatabase
import com.example.data.model.DefinitionItem
import com.example.data.model.LessonContent
import com.example.data.model.LessonStep
import com.example.data.model.PracticeQuestion
import com.example.data.model.QuizEvaluationSummary
import com.example.data.model.QuizScoringEngine
import com.example.data.model.RealLifeExample
import com.example.data.model.TeacherChatMessage
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferencesRepository
import com.example.viewmodel.CreativeStudentViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CreativeStudentRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: CreativeStudentDatabase
    private lateinit var repository: CreativeStudentRepository
    private lateinit var viewModel: CreativeStudentViewModel

    private val fakeAiEngine = object : AiTutorEngine {
        override suspend fun generateLesson(topic: String, difficulty: String): LessonContent {
            return LessonContent(
                topicTitle = topic,
                subjectCategory = "Science",
                difficulty = difficulty,
                introductionWhat = "$topic is a fundamental biological process.",
                introductionWhy = "It sustains life on Earth.",
                introductionWhere = "Occurs in green plants and algae.",
                simpleExplanation = "Plants turn sunlight, water, and carbon dioxide into glucose and oxygen.",
                steps = listOf(
                    LessonStep("Light Absorption", "Chlorophyll captures sunlight.", "Leaves facing morning sun.")
                ),
                realLifeExamples = listOf(
                    RealLifeExample("Forests", "Trees produce oxygen daily.")
                ),
                keyPoints = listOf("Requires sunlight", "Produces oxygen"),
                definitions = listOf(DefinitionItem("Chlorophyll", "Green light-absorbing pigment")),
                formulas = listOf("6CO2 + 6H2O + light -> C6H12O6 + 6O2"),
                summary = "Sunlight powers plant food production.",
                recommendedNext = listOf("Cellular Respiration")
            )
        }

        override suspend fun generatePracticeQuestions(
            topic: String,
            difficulty: String,
            count: Int,
            types: List<String>,
            lessonSummary: String?
        ): List<PracticeQuestion> {
            return listOf(
                PracticeQuestion(
                    topicTitle = topic,
                    questionType = "MCQ",
                    difficulty = "Easy",
                    prompt = "What gas do plants release during $topic?",
                    options = listOf("Oxygen", "Nitrogen", "Argon", "Helium"),
                    correctAnswer = "Oxygen",
                    explanation = "Oxygen is a byproduct of photosynthesis.",
                    conceptTag = "Products"
                )
            )
        }

        override suspend fun evaluateQuiz(
            topicId: Long,
            topicTitle: String,
            subjectCategory: String,
            difficulty: String,
            questions: List<PracticeQuestion>,
            userAnswers: Map<Int, String>
        ): QuizEvaluationSummary {
            return QuizScoringEngine.evaluateOffline(
                topicId, topicTitle, subjectCategory, difficulty, questions, userAnswers
            )
        }

        override suspend fun streamTeacherReply(
            history: List<TeacherChatMessage>,
            userMessage: String,
            difficulty: String,
            topicContext: String?,
            hintMode: Boolean,
            onChunk: (String) -> Unit
        ): String {
            val reply = "Great question! Let's break it down step by step."
            onChunk(reply)
            return reply
        }
    }

    private var simulatedOnline = true

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CreativeStudentDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val testNetworkMonitor = object : NetworkMonitor(context) {
            override fun isOnline(): Boolean = simulatedOnline
        }
        repository = CreativeStudentRepository(
            db = db,
            preferencesRepository = UserPreferencesRepository(context),
            aiTutorEngine = fakeAiEngine,
            networkMonitor = testNetworkMonitor
        )
        viewModel = CreativeStudentViewModel(repository)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `database persists generated lessons, quizzes, notes, bookmarks and offline access`() = runBlocking {
        simulatedOnline = true
        repository.ensureStudentInitialized()
        val lesson = repository.learnTopic("Photosynthesis", "Beginner")
        assertTrue(lesson.topicId > 0)

        // Verify full offline retrieval of saved lesson & quiz
        simulatedOnline = false
        val offlineCopy = repository.getSavedLessonByTopicId(lesson.topicId)
        assertNotNull(offlineCopy)
        assertEquals("Photosynthesis", offlineCopy?.topicTitle)

        simulatedOnline = true
        val (topicId, questions) = repository.generateOrLoadPracticeQuiz(
            topicTitle = "Photosynthesis",
            topicId = lesson.topicId,
            difficulty = "Easy",
            questionCount = 1,
            selectedTypes = listOf("MCQ")
        )
        assertEquals(1, questions.size)

        simulatedOnline = false
        val (_, offlineQuestions) = repository.generateOrLoadPracticeQuiz(
            topicTitle = "Photosynthesis",
            topicId = topicId,
            difficulty = "Easy",
            questionCount = 1,
            selectedTypes = listOf("MCQ"),
            useOfflineOnly = true
        )
        assertEquals(1, offlineQuestions.size)

        val eval = repository.submitQuizAndPersist(
            topicId = topicId,
            topicTitle = "Photosynthesis",
            difficulty = "Easy",
            questions = offlineQuestions,
            userAnswers = mapOf(0 to "Oxygen")
        )
        assertEquals(100, eval.percentage)
        assertEquals(1, repository.quizResultsFlow.first().size)

        repository.saveNote(0L, topicId, "Photosynthesis", "Leaf Note", "Chlorophyll is green")
        assertEquals(1, repository.notesFlow.first().size)

        repository.addBookmark(topicId, "Photosynthesis", "A. Introduction", "Fundamental process")
        assertEquals(1, repository.bookmarksFlow.first().size)
    }

    @Test
    fun `bottom navigation switches across all 5 tabs and dark mode toggles cleanly`() {
        composeRule.setContent {
            CreativeStudentApp(viewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_learn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("AI Topic Explainer").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_practice").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Practice Question Generator").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_progress").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Learning Progress").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Study Library").assertIsDisplayed()

        runBlocking { repository.setThemeMode(ThemeMode.DARK) }
        composeRule.waitForIdle()
        assertEquals(ThemeMode.DARK, runBlocking { repository.preferencesFlow.first().themeMode })
    }
}

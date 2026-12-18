package com.example.ai

import android.util.Log
import com.example.data.model.DefinitionItem
import com.example.data.model.LessonContent
import com.example.data.model.LessonStep
import com.example.data.model.PracticeQuestion
import com.example.data.model.QuestionEvaluation
import com.example.data.model.QuizEvaluationSummary
import com.example.data.model.QuizScoringEngine
import com.example.data.model.RealLifeExample
import com.example.data.model.TeacherChatMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiTutorService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

interface AiTutorEngine {
    suspend fun generateLesson(topic: String, difficulty: String): LessonContent

    suspend fun generatePracticeQuestions(
        topic: String,
        difficulty: String,
        count: Int,
        types: List<String>,
        lessonSummary: String? = null
    ): List<PracticeQuestion>

    suspend fun evaluateQuiz(
        topicId: Long,
        topicTitle: String,
        subjectCategory: String,
        difficulty: String,
        questions: List<PracticeQuestion>,
        userAnswers: Map<Int, String>
    ): QuizEvaluationSummary

    suspend fun streamTeacherReply(
        history: List<TeacherChatMessage>,
        userMessage: String,
        difficulty: String,
        topicContext: String?,
        hintMode: Boolean,
        onChunk: (String) -> Unit
    ): String
}

class FirebaseAiTutorService : AiTutorEngine {

    private val lessonSchema = Schema.obj(
        properties = mapOf(
            "topicTitle" to Schema.string(description = "Clean, properly capitalized title of the topic"),
            "subjectCategory" to Schema.string(
                description = "Broad subject category such as Science, Mathematics, Technology, History, Literature, Economics, Art, or General"
            ),
            "introductionWhat" to Schema.string(description = "Clear explanation of what the topic is"),
            "introductionWhy" to Schema.string(description = "Why this topic matters and why students learn it"),
            "introductionWhere" to Schema.string(description = "Where this topic is used in the real world or other fields"),
            "simpleExplanation" to Schema.string(
                description = "Beginner-friendly explanation in 2 to 3 short clear paragraphs without unnecessary jargon"
            ),
            "steps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short section title"),
                        "explanation" to Schema.string(description = "Clear step explanation"),
                        "example" to Schema.string(description = "Concrete illustrative example for this step")
                    )
                ),
                description = "3 to 5 sequential step-by-step learning sections"
            ),
            "realLifeExamples" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short name of real-life application"),
                        "description" to Schema.string(description = "How the concept works in everyday life")
                    )
                ),
                description = "2 to 3 relatable real-life examples"
            ),
            "keyPoints" to Schema.array(
                items = Schema.string(),
                description = "4 to 6 key takeaway facts"
            ),
            "definitions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "term" to Schema.string(description = "Difficult word or key term"),
                        "meaning" to Schema.string(description = "Simple plain-English definition")
                    )
                ),
                description = "3 to 5 important terms explained simply"
            ),
            "formulas" to Schema.array(
                items = Schema.string(),
                description = "Key formulas, equations, syntax rules, or mental models if relevant (empty array if none apply)"
            ),
            "summary" to Schema.string(description = "Concise revision summary paragraph"),
            "recommendedNext" to Schema.array(
                items = Schema.string(),
                description = "3 logical follow-up topics to study next"
            )
        )
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "questionType" to Schema.enumeration(
                            values = listOf(
                                "MCQ",
                                "True or False",
                                "Fill in the Blanks",
                                "Short Answer",
                                "Long Answer",
                                "Application-Based"
                            ),
                            description = "Exact question type"
                        ),
                        "difficulty" to Schema.enumeration(
                            values = listOf("Easy", "Medium", "Hard"),
                            description = "Question difficulty"
                        ),
                        "prompt" to Schema.string(description = "Clear, self-contained question prompt"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "4 answer choices for MCQ, ['True', 'False'] for True or False, or empty array for open-ended/fill-in-the-blank"
                        ),
                        "correctAnswer" to Schema.string(
                            description = "Exact matching option for MCQ/True or False, missing word for Fill in the Blanks, or ideal model answer for Short/Long/Application"
                        ),
                        "explanation" to Schema.string(description = "Clear explanation of why the correct answer is right"),
                        "conceptTag" to Schema.string(description = "Short sub-concept name (2-4 words) tested by this question")
                    )
                )
            )
        )
    )

    private val evaluationSchema = Schema.obj(
        properties = mapOf(
            "evaluations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "questionIndex" to Schema.integer(description = "0-based index of the question"),
                        "isCorrect" to Schema.boolean(description = "Whether the student's answer demonstrates understanding and is correct"),
                        "explanation" to Schema.string(description = "Encouraging, specific feedback explaining why the student's answer is correct or incorrect")
                    )
                )
            ),
            "weakConcepts" to Schema.array(
                items = Schema.string(),
                description = "List of weak concepts needing review (empty if perfect score)"
            ),
            "recommendation" to Schema.string(description = "Actionable next study recommendation tailored to the student's results"),
            "feedbackSummary" to Schema.string(description = "Warm, encouraging 1-2 sentence summary of performance")
        )
    )

    private fun teacherSystemInstruction(
        difficulty: String,
        topicContext: String?,
        hintMode: Boolean
    ): Content = content {
        val contextLine = if (!topicContext.isNullOrBlank()) {
            "Current study topic context: $topicContext."
        } else {
            "Help the student learn any educational topic they bring up."
        }
        val hintLine = if (hintMode) {
            "HINT MODE IS ON: Give a helpful guiding hint and ask a leading question first instead of immediately giving away the final answer."
        } else {
            "If the student asks for a hint, provide a hint before revealing the answer."
        }
        text(
            """
            You are Creative Student's Personal AI Teacher — warm, patient, encouraging, and crystal clear.
            $contextLine
            Target explanation level: $difficulty.
            $hintLine
            Strict teaching rules:
            1. Never intentionally confuse beginners. Keep paragraphs short and readable.
            2. Explain step-by-step and use real-life examples whenever helpful.
            3. Explain difficult vocabulary simply.
            4. Never invent facts; if something is uncertain or outside verified knowledge, admit uncertainty honestly.
            5. Adapt depth and terminology to the $difficulty level.
            """.trimIndent()
        )
    }

    private fun createLessonModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = lessonSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content {
                text(
                    "You are an expert, friendly personal teacher creating structured, accurate, easy-to-follow lessons for students. Never invent facts. Match the requested difficulty level."
                )
            }
        )

    private fun createQuizModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content {
                text(
                    "You are a skilled educator creating accurate, clear, fair practice questions with thoughtful explanations. For MCQ always include 4 distinct options where correctAnswer matches one option verbatim. For True or False always set options to [\"True\", \"False\"]."
                )
            }
        )

    private fun createEvalModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = evaluationSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content {
                text(
                    "You are a fair, supportive teacher grading student quiz submissions. Be accurate on factual questions and generous to conceptually right phrasing on short/long/application answers."
                )
            }
        )

    private val primaryLessonModel by lazy { createLessonModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackLessonModel by lazy { createLessonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val primaryQuizModel by lazy { createQuizModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackQuizModel by lazy { createQuizModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val primaryEvalModel by lazy { createEvalModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackEvalModel by lazy { createEvalModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    override suspend fun generateLesson(topic: String, difficulty: String): LessonContent {
        val prompt = """
            Teach the topic: "$topic"
            Difficulty level: $difficulty.
            Create a complete structured lesson with:
            - Introduction (what it is, why it matters, where it is used)
            - Simple beginner-friendly explanation with short paragraphs
            - 4 step-by-step learning sections, each with an example
            - 3 real-life examples
            - 5 important key points
            - 4 difficult words/terms with simple definitions
            - Formulas/rules (if applicable, otherwise empty array)
            - Short revision summary
            - 3 recommended next topics to study.
        """.trimIndent()

        val jsonText = runWithFallback(primaryLessonModel, fallbackLessonModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty lesson response.")
        }

        val root = JSONObject(jsonText)
        val stepsArr = root.optJSONArray("steps")
        val steps = if (stepsArr != null) {
            (0 until stepsArr.length()).map { i ->
                val obj = stepsArr.getJSONObject(i)
                LessonStep(
                    title = obj.optString("title", "Step ${i + 1}"),
                    explanation = obj.optString("explanation"),
                    example = obj.optString("example")
                )
            }
        } else emptyList()

        val examplesArr = root.optJSONArray("realLifeExamples")
        val examples = if (examplesArr != null) {
            (0 until examplesArr.length()).map { i ->
                val obj = examplesArr.getJSONObject(i)
                RealLifeExample(
                    title = obj.optString("title", "Example ${i + 1}"),
                    description = obj.optString("description")
                )
            }
        } else emptyList()

        val keyPointsArr = root.optJSONArray("keyPoints")
        val keyPoints = if (keyPointsArr != null) {
            (0 until keyPointsArr.length()).map { keyPointsArr.optString(it) }.filter { it.isNotBlank() }
        } else emptyList()

        val defsArr = root.optJSONArray("definitions")
        val definitions = if (defsArr != null) {
            (0 until defsArr.length()).map { i ->
                val obj = defsArr.getJSONObject(i)
                DefinitionItem(
                    term = obj.optString("term"),
                    meaning = obj.optString("meaning")
                )
            }.filter { it.term.isNotBlank() }
        } else emptyList()

        val formulasArr = root.optJSONArray("formulas")
        val formulas = if (formulasArr != null) {
            (0 until formulasArr.length()).map { formulasArr.optString(it) }.filter { it.isNotBlank() }
        } else emptyList()

        val nextArr = root.optJSONArray("recommendedNext")
        val recommendedNext = if (nextArr != null) {
            (0 until nextArr.length()).map { nextArr.optString(it) }.filter { it.isNotBlank() }
        } else emptyList()

        return LessonContent(
            topicTitle = root.optString("topicTitle").ifBlank { topic.trim() },
            subjectCategory = root.optString("subjectCategory").ifBlank { "General" },
            difficulty = difficulty,
            introductionWhat = root.optString("introductionWhat"),
            introductionWhy = root.optString("introductionWhy"),
            introductionWhere = root.optString("introductionWhere"),
            simpleExplanation = root.optString("simpleExplanation"),
            steps = steps,
            realLifeExamples = examples,
            keyPoints = keyPoints,
            definitions = definitions,
            formulas = formulas,
            summary = root.optString("summary"),
            recommendedNext = recommendedNext
        )
    }

    override suspend fun generatePracticeQuestions(
        topic: String,
        difficulty: String,
        count: Int,
        types: List<String>,
        lessonSummary: String?
    ): List<PracticeQuestion> {
        val activeTypes = if (types.isEmpty()) listOf("MCQ", "True or False", "Short Answer") else types
        val contextNote = if (!lessonSummary.isNullOrBlank()) {
            "Lesson context to align with: $lessonSummary"
        } else ""
        val prompt = """
            Generate exactly $count educational practice questions about "$topic".
            Requested difficulty: $difficulty (if "Mixed", vary across Easy, Medium, and Hard).
            Use ONLY these question types, distributed evenly across the $count questions: ${activeTypes.joinToString(", ")}.
            $contextNote
            Rules:
            - For "MCQ", provide 4 clear options and set correctAnswer to match one of the options verbatim.
            - For "True or False", set options to ["True", "False"] and correctAnswer to "True" or "False".
            - For "Fill in the Blanks", include "_____" in the prompt and set options to [].
            - For "Short Answer", "Long Answer", and "Application-Based", set options to [] and provide a clear model correctAnswer.
            - Include a short conceptTag (2-4 words) and a helpful explanation for every question.
        """.trimIndent()

        val jsonText = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty quiz response.")
        }

        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("questions")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val optsArr = obj.optJSONArray("options")
            val options = if (optsArr != null) {
                (0 until optsArr.length()).map { optsArr.optString(it) }.filter { it.isNotBlank() }
            } else emptyList()

            val qType = obj.optString("questionType", "MCQ")
            val normalizedOptions = when (qType) {
                "True or False" -> listOf("True", "False")
                else -> options
            }

            PracticeQuestion(
                topicTitle = topic.trim(),
                questionType = qType,
                difficulty = obj.optString("difficulty", if (difficulty == "Mixed") "Medium" else difficulty),
                prompt = obj.optString("prompt"),
                options = normalizedOptions,
                correctAnswer = obj.optString("correctAnswer"),
                explanation = obj.optString("explanation"),
                conceptTag = obj.optString("conceptTag", topic.trim())
            )
        }.filter { it.prompt.isNotBlank() }
    }

    override suspend fun evaluateQuiz(
        topicId: Long,
        topicTitle: String,
        subjectCategory: String,
        difficulty: String,
        questions: List<PracticeQuestion>,
        userAnswers: Map<Int, String>
    ): QuizEvaluationSummary {
        val hasOpenEnded = questions.any {
            it.questionType !in setOf("MCQ", "True or False")
        }
        if (!hasOpenEnded) {
            return QuizScoringEngine.evaluateOffline(
                topicId = topicId,
                topicTitle = topicTitle,
                subjectCategory = subjectCategory,
                difficulty = difficulty,
                questions = questions,
                answers = userAnswers
            )
        }

        val submissionDetails = buildString {
            questions.forEachIndexed { idx, q ->
                val userAns = userAnswers[idx].orEmpty().ifBlank { "(No answer provided)" }
                appendLine("Question $idx [${q.questionType} | Concept: ${q.conceptTag}]: ${q.prompt}")
                appendLine("Expected Answer: ${q.correctAnswer}")
                appendLine("Student Answer: $userAns")
                appendLine("---")
            }
        }

        val prompt = """
            Evaluate the student's quiz answers for the topic "$topicTitle" ($difficulty difficulty).
            For each question index 0..${questions.lastIndex}, decide isCorrect (boolean) and provide a brief, constructive explanation of why the student's answer is correct or incorrect.
            Identify any weak concepts and recommend what the student should practice next.

            $submissionDetails
        """.trimIndent()

        val jsonText = runWithFallback(primaryEvalModel, fallbackEvalModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            return QuizScoringEngine.evaluateOffline(
                topicId, topicTitle, subjectCategory, difficulty, questions, userAnswers
            )
        }

        val root = JSONObject(jsonText)
        val evalArr = root.optJSONArray("evaluations")
        val evalByIndex = mutableMapOf<Int, Pair<Boolean, String>>()
        if (evalArr != null) {
            for (i in 0 until evalArr.length()) {
                val obj = evalArr.getJSONObject(i)
                val qIdx = obj.optInt("questionIndex", i)
                evalByIndex[qIdx] = obj.optBoolean("isCorrect", false) to obj.optString("explanation")
            }
        }

        val evaluations = questions.mapIndexed { idx, q ->
            val userAns = userAnswers[idx].orEmpty().trim()
            val aiEval = evalByIndex[idx]
            val isCorrect = if (q.questionType in setOf("MCQ", "True or False")) {
                QuizScoringEngine.isAnswerMatch(q.questionType, userAns, q.correctAnswer)
            } else {
                aiEval?.first ?: QuizScoringEngine.isAnswerMatch(q.questionType, userAns, q.correctAnswer)
            }
            val explanation = aiEval?.second?.takeIf { it.isNotBlank() } ?: q.explanation
            QuestionEvaluation(
                questionIndex = idx,
                prompt = q.prompt,
                questionType = q.questionType,
                userAnswer = userAns.ifBlank { "(No answer)" },
                correctAnswer = q.correctAnswer,
                isCorrect = isCorrect,
                explanation = explanation,
                conceptTag = q.conceptTag
            )
        }

        val correctCount = evaluations.count { it.isCorrect }
        val total = questions.size.coerceAtLeast(1)
        val percentage = ((correctCount * 100.0) / total).toInt().coerceIn(0, 100)
        val level = QuizScoringEngine.performanceLevelFor(percentage)

        val weakArr = root.optJSONArray("weakConcepts")
        val weakConcepts = if (weakArr != null && weakArr.length() > 0) {
            (0 until weakArr.length()).map { weakArr.optString(it) }.filter { it.isNotBlank() }.distinct()
        } else {
            evaluations.filterNot { it.isCorrect }.map { it.conceptTag }.filter { it.isNotBlank() }.distinct()
        }

        val recommendation = root.optString("recommendation").ifBlank {
            if (weakConcepts.isEmpty()) "Great mastery! Try an advanced quiz or explore a new topic."
            else "Focus next on ${weakConcepts.joinToString(", ")}."
        }
        val summary = root.optString("feedbackSummary").ifBlank {
            "You scored $correctCount/$total ($percentage%) — $level."
        }

        return QuizEvaluationSummary(
            topicId = topicId,
            topicTitle = topicTitle,
            subjectCategory = subjectCategory,
            difficulty = difficulty,
            totalQuestions = total,
            correctCount = correctCount,
            percentage = percentage,
            performanceLevel = level,
            weakConcepts = weakConcepts,
            recommendation = recommendation,
            feedbackSummary = summary,
            itemEvaluations = evaluations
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
        val instruction = teacherSystemInstruction(difficulty, topicContext, hintMode)
        val primaryChat = Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = instruction
        )
        val fallbackChat = Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = instruction
        )

        val sdkHistory = history.takeLast(14).map { msg ->
            content(if (msg.isUser) "user" else "model") {
                text(msg.text)
            }
        }

        return runWithFallback(primaryChat, fallbackChat) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}

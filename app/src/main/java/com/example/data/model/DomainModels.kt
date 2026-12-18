package com.example.data.model

import com.example.data.local.LessonEntity
import com.example.data.local.QuizQuestionEntity
import com.example.data.local.QuizResultEntity
import org.json.JSONArray
import org.json.JSONObject

data class LessonStep(
    val title: String,
    val explanation: String,
    val example: String
)

data class RealLifeExample(
    val title: String,
    val description: String
)

data class DefinitionItem(
    val term: String,
    val meaning: String
)

data class LessonContent(
    val id: Long = 0,
    val topicId: Long = 0,
    val topicTitle: String,
    val subjectCategory: String,
    val difficulty: String,
    val introductionWhat: String,
    val introductionWhy: String,
    val introductionWhere: String,
    val simpleExplanation: String,
    val steps: List<LessonStep>,
    val realLifeExamples: List<RealLifeExample>,
    val keyPoints: List<String>,
    val definitions: List<DefinitionItem>,
    val formulas: List<String>,
    val summary: String,
    val recommendedNext: List<String>,
    val createdAt: Long = System.currentTimeMillis()
)

data class PracticeQuestion(
    val id: Long = 0,
    val topicId: Long = 0,
    val topicTitle: String,
    val questionType: String,
    val difficulty: String,
    val prompt: String,
    val options: List<String>,
    val correctAnswer: String,
    val explanation: String,
    val conceptTag: String
)

data class QuestionEvaluation(
    val questionIndex: Int,
    val prompt: String,
    val questionType: String,
    val userAnswer: String,
    val correctAnswer: String,
    val isCorrect: Boolean,
    val explanation: String,
    val conceptTag: String
)

data class QuizEvaluationSummary(
    val topicId: Long,
    val topicTitle: String,
    val subjectCategory: String,
    val difficulty: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val percentage: Int,
    val performanceLevel: String,
    val weakConcepts: List<String>,
    val recommendation: String,
    val feedbackSummary: String,
    val itemEvaluations: List<QuestionEvaluation>
)

data class TeacherChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class DailyActivityPoint(
    val dayLabel: String,
    val count: Int
)

data class SubjectPerformance(
    val subject: String,
    val averageScore: Int,
    val attempts: Int
)

object LessonJsonCodec {
    fun encodeSteps(steps: List<LessonStep>): String {
        val arr = JSONArray()
        steps.forEach { step ->
            arr.put(JSONObject().apply {
                put("title", step.title)
                put("explanation", step.explanation)
                put("example", step.example)
            })
        }
        return arr.toString()
    }

    fun decodeSteps(json: String): List<LessonStep> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            LessonStep(
                title = obj.optString("title"),
                explanation = obj.optString("explanation"),
                example = obj.optString("example")
            )
        }
    }.getOrDefault(emptyList())

    fun encodeExamples(examples: List<RealLifeExample>): String {
        val arr = JSONArray()
        examples.forEach { ex ->
            arr.put(JSONObject().apply {
                put("title", ex.title)
                put("description", ex.description)
            })
        }
        return arr.toString()
    }

    fun decodeExamples(json: String): List<RealLifeExample> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            RealLifeExample(
                title = obj.optString("title"),
                description = obj.optString("description")
            )
        }
    }.getOrDefault(emptyList())

    fun encodeDefinitions(items: List<DefinitionItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("term", item.term)
                put("meaning", item.meaning)
            })
        }
        return arr.toString()
    }

    fun decodeDefinitions(json: String): List<DefinitionItem> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            DefinitionItem(
                term = obj.optString("term"),
                meaning = obj.optString("meaning")
            )
        }
    }.getOrDefault(emptyList())

    fun encodeStringList(items: List<String>): String {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeStringList(json: String): List<String> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())
}

fun LessonEntity.toDomain(): LessonContent = LessonContent(
    id = id,
    topicId = topicId,
    topicTitle = topicTitle,
    subjectCategory = subjectCategory,
    difficulty = difficulty,
    introductionWhat = introductionWhat,
    introductionWhy = introductionWhy,
    introductionWhere = introductionWhere,
    simpleExplanation = simpleExplanation,
    steps = LessonJsonCodec.decodeSteps(stepsJson),
    realLifeExamples = LessonJsonCodec.decodeExamples(realLifeExamplesJson),
    keyPoints = LessonJsonCodec.decodeStringList(keyPointsJson),
    definitions = LessonJsonCodec.decodeDefinitions(definitionsJson),
    formulas = LessonJsonCodec.decodeStringList(formulasJson),
    summary = summary,
    recommendedNext = LessonJsonCodec.decodeStringList(recommendedNextJson),
    createdAt = createdAt
)

fun LessonContent.toEntity(): LessonEntity = LessonEntity(
    id = id,
    topicId = topicId,
    topicTitle = topicTitle,
    subjectCategory = subjectCategory,
    difficulty = difficulty,
    introductionWhat = introductionWhat,
    introductionWhy = introductionWhy,
    introductionWhere = introductionWhere,
    simpleExplanation = simpleExplanation,
    stepsJson = LessonJsonCodec.encodeSteps(steps),
    realLifeExamplesJson = LessonJsonCodec.encodeExamples(realLifeExamples),
    keyPointsJson = LessonJsonCodec.encodeStringList(keyPoints),
    definitionsJson = LessonJsonCodec.encodeDefinitions(definitions),
    formulasJson = LessonJsonCodec.encodeStringList(formulas),
    summary = summary,
    recommendedNextJson = LessonJsonCodec.encodeStringList(recommendedNext),
    createdAt = createdAt
)

fun QuizQuestionEntity.toDomain(): PracticeQuestion = PracticeQuestion(
    id = id,
    topicId = topicId,
    topicTitle = topicTitle,
    questionType = questionType,
    difficulty = difficulty,
    prompt = prompt,
    options = LessonJsonCodec.decodeStringList(optionsJson),
    correctAnswer = correctAnswer,
    explanation = explanation,
    conceptTag = conceptTag
)

fun PracticeQuestion.toEntity(): QuizQuestionEntity = QuizQuestionEntity(
    id = id,
    topicId = topicId,
    topicTitle = topicTitle,
    questionType = questionType,
    difficulty = difficulty,
    prompt = prompt,
    optionsJson = LessonJsonCodec.encodeStringList(options),
    correctAnswer = correctAnswer,
    explanation = explanation,
    conceptTag = conceptTag
)

fun QuizResultEntity.weakConcepts(): List<String> = LessonJsonCodec.decodeStringList(weakConceptsJson)

object QuizScoringEngine {
    fun performanceLevelFor(percentage: Int): String = when {
        percentage >= 90 -> "Mastery"
        percentage >= 75 -> "Strong"
        percentage >= 55 -> "Developing"
        else -> "Needs Review"
    }

    fun evaluateOffline(
        topicId: Long,
        topicTitle: String,
        subjectCategory: String,
        difficulty: String,
        questions: List<PracticeQuestion>,
        answers: Map<Int, String>
    ): QuizEvaluationSummary {
        val evaluations = questions.mapIndexed { index, q ->
            val userAns = answers[index].orEmpty().trim()
            val correctAns = q.correctAnswer.trim()
            val isCorrect = isAnswerMatch(q.questionType, userAns, correctAns)
            val explanation = if (isCorrect) {
                "Great job! ${q.explanation}"
            } else {
                "Correct answer: ${q.correctAnswer}. ${q.explanation}"
            }
            QuestionEvaluation(
                questionIndex = index,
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
        val weakConcepts = evaluations
            .filterNot { it.isCorrect }
            .map { it.conceptTag }
            .filter { it.isNotBlank() }
            .distinct()
        val level = performanceLevelFor(percentage)
        val recommendation = if (weakConcepts.isEmpty()) {
            "Excellent mastery of $topicTitle! Try advancing to a harder difficulty or exploring a related topic."
        } else {
            "Review ${weakConcepts.joinToString(", ")} in the lesson notes and try another short quiz."
        }
        val feedback = "You scored $correctCount out of $total ($percentage%) on $topicTitle ($level)."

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
            feedbackSummary = feedback,
            itemEvaluations = evaluations
        )
    }

    fun isAnswerMatch(questionType: String, userAnswer: String, correctAnswer: String): Boolean {
        val u = normalizeText(userAnswer)
        val c = normalizeText(correctAnswer)
        if (u.isBlank()) return false
        if (u == c) return true

        return when (questionType) {
            "MCQ", "True or False" -> {
                // Match exact or leading option text
                u == c || (c.length > 2 && u.startsWith(c)) || (u.length > 2 && c.startsWith(u))
            }
            "Fill in the Blanks" -> {
                u == c || c.contains(u) && u.length >= (c.length * 0.6)
            }
            else -> {
                // Keyword overlap check for offline evaluation of open-ended answers
                val stopWords = setOf("the", "and", "for", "with", "that", "this", "from", "are", "was", "have", "into", "when", "what", "which")
                val expectedKeywords = c.split(" ").filter { it.length >= 4 && it !in stopWords }.distinct()
                if (expectedKeywords.isEmpty()) {
                    u.contains(c) || c.contains(u)
                } else {
                    val matched = expectedKeywords.count { kw -> u.contains(kw) }
                    matched.toDouble() / expectedKeywords.size >= 0.45
                }
            }
        }
    }

    private fun normalizeText(value: String): String =
        value.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}

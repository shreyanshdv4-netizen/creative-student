package com.example

import com.example.data.model.PracticeQuestion
import com.example.data.model.QuizScoringEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizScoringUnitTest {

    @Test
    fun `evaluates MCQ, True False, Fill in the Blank, and Short Answer accurately`() {
        val questions = listOf(
            PracticeQuestion(
                topicId = 1,
                topicTitle = "Photosynthesis",
                questionType = "MCQ",
                difficulty = "Easy",
                prompt = "Which organelle performs photosynthesis?",
                options = listOf("Mitochondria", "Chloroplast", "Nucleus", "Ribosome"),
                correctAnswer = "Chloroplast",
                explanation = "Chloroplasts contain chlorophyll to capture sunlight.",
                conceptTag = "Plant Organelles"
            ),
            PracticeQuestion(
                topicId = 1,
                topicTitle = "Photosynthesis",
                questionType = "True or False",
                difficulty = "Easy",
                prompt = "Plants release oxygen during photosynthesis.",
                options = listOf("True", "False"),
                correctAnswer = "True",
                explanation = "Oxygen is released as a byproduct.",
                conceptTag = "Gas Exchange"
            ),
            PracticeQuestion(
                topicId = 1,
                topicTitle = "Photosynthesis",
                questionType = "Fill in the Blanks",
                difficulty = "Medium",
                prompt = "The green pigment inside leaves is called _____.",
                options = emptyList(),
                correctAnswer = "chlorophyll",
                explanation = "Chlorophyll absorbs light energy.",
                conceptTag = "Light Absorption"
            ),
            PracticeQuestion(
                topicId = 1,
                topicTitle = "Photosynthesis",
                questionType = "Short Answer",
                difficulty = "Hard",
                prompt = "What are the two main inputs besides sunlight?",
                options = emptyList(),
                correctAnswer = "Water and carbon dioxide",
                explanation = "Plants combine water and carbon dioxide to make glucose.",
                conceptTag = "Reactants"
            )
        )

        val summary = QuizScoringEngine.evaluateOffline(
            topicId = 1L,
            topicTitle = "Photosynthesis",
            subjectCategory = "Science",
            difficulty = "Mixed",
            questions = questions,
            answers = mapOf(
                0 to "Chloroplast",
                1 to "True",
                2 to "chlorophyll",
                3 to "oxygen only"
            )
        )

        assertEquals(4, summary.totalQuestions)
        assertEquals(3, summary.correctCount)
        assertEquals(75, summary.percentage)
        assertEquals("Strong", summary.performanceLevel)
        assertTrue(summary.weakConcepts.contains("Reactants"))
        assertFalse(summary.weakConcepts.contains("Plant Organelles"))
    }

    @Test
    fun `performance level bands map correctly`() {
        assertEquals("Mastery", QuizScoringEngine.performanceLevelFor(95))
        assertEquals("Strong", QuizScoringEngine.performanceLevelFor(80))
        assertEquals("Developing", QuizScoringEngine.performanceLevelFor(60))
        assertEquals("Needs Review", QuizScoringEngine.performanceLevelFor(40))
    }
}

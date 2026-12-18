package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "Alex Rivera",
    val gradeLevel: String = "High School & Beyond",
    val dailyGoalTopics: Int = 2,
    val streakDays: Int = 1,
    val lastStudyEpochDay: Long = 0L,
    val totalTopicsLearned: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "learning_topics",
    indices = [Index(value = ["title", "difficulty"], unique = true)]
)
data class LearningTopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subjectCategory: String,
    val difficulty: String,
    val isFavorite: Boolean = false,
    val isCompleted: Boolean = false,
    val masteryPercent: Int = 0,
    val lastStudiedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "lessons",
    indices = [Index(value = ["topicId"])]
)
data class LessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topicId: Long,
    val topicTitle: String,
    val subjectCategory: String,
    val difficulty: String,
    val introductionWhat: String,
    val introductionWhy: String,
    val introductionWhere: String,
    val simpleExplanation: String,
    val stepsJson: String,
    val realLifeExamplesJson: String,
    val keyPointsJson: String,
    val definitionsJson: String,
    val formulasJson: String,
    val summary: String,
    val recommendedNextJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "quiz_questions",
    indices = [Index(value = ["topicId"])]
)
data class QuizQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topicId: Long,
    val topicTitle: String,
    val questionType: String,
    val difficulty: String,
    val prompt: String,
    val optionsJson: String,
    val correctAnswer: String,
    val explanation: String,
    val conceptTag: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quiz_results")
data class QuizResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topicId: Long,
    val topicTitle: String,
    val subjectCategory: String,
    val difficulty: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val percentage: Int,
    val performanceLevel: String,
    val weakConceptsJson: String,
    val recommendation: String,
    val feedbackSummary: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_notes")
data class SavedNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topicId: Long = 0,
    val topicTitle: String,
    val title: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topicId: Long,
    val topicTitle: String,
    val sectionTitle: String,
    val snippet: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "learning_history")
data class LearningHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val query: String,
    val actionType: String,
    val topicTitle: String,
    val scorePercent: Int? = null,
    val timestamp: Long = System.currentTimeMillis()
)

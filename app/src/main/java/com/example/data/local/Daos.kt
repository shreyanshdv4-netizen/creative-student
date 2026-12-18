package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {
    @Query("SELECT * FROM students WHERE id = 1")
    fun observeStudent(): Flow<StudentEntity?>

    @Query("SELECT * FROM students WHERE id = 1")
    suspend fun getStudent(): StudentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(student: StudentEntity)

    @Query("DELETE FROM students")
    suspend fun clearAll()
}

@Dao
interface LearningTopicDao {
    @Query("SELECT * FROM learning_topics ORDER BY lastStudiedAt DESC")
    fun observeAllTopics(): Flow<List<LearningTopicEntity>>

    @Query("SELECT * FROM learning_topics WHERE isFavorite = 1 ORDER BY lastStudiedAt DESC")
    fun observeFavoriteTopics(): Flow<List<LearningTopicEntity>>

    @Query("SELECT * FROM learning_topics WHERE id = :topicId")
    suspend fun getTopicById(topicId: Long): LearningTopicEntity?

    @Query("SELECT * FROM learning_topics WHERE LOWER(title) = LOWER(:title) AND difficulty = :difficulty LIMIT 1")
    suspend fun findByTitleAndDifficulty(title: String, difficulty: String): LearningTopicEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopic(topic: LearningTopicEntity): Long

    @Update
    suspend fun updateTopic(topic: LearningTopicEntity)

    @Query("UPDATE learning_topics SET isFavorite = :isFavorite WHERE id = :topicId")
    suspend fun setFavorite(topicId: Long, isFavorite: Boolean)

    @Query("UPDATE learning_topics SET isCompleted = :isCompleted, masteryPercent = :masteryPercent, lastStudiedAt = :timestamp WHERE id = :topicId")
    suspend fun updateProgress(topicId: Long, isCompleted: Boolean, masteryPercent: Int, timestamp: Long)

    @Query("DELETE FROM learning_topics WHERE id = :topicId")
    suspend fun deleteTopic(topicId: Long)

    @Query("DELETE FROM learning_topics")
    suspend fun clearAll()
}

@Dao
interface LessonDao {
    @Query("SELECT * FROM lessons ORDER BY createdAt DESC")
    fun observeAllLessons(): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE topicId = :topicId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLessonForTopic(topicId: Long): LessonEntity?

    @Query("SELECT * FROM lessons WHERE LOWER(topicTitle) = LOWER(:topicTitle) AND difficulty = :difficulty ORDER BY createdAt DESC LIMIT 1")
    suspend fun findLesson(topicTitle: String, difficulty: String): LessonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLesson(lesson: LessonEntity): Long

    @Query("DELETE FROM lessons WHERE topicId = :topicId")
    suspend fun deleteByTopicId(topicId: Long)

    @Query("DELETE FROM lessons")
    suspend fun clearAll()
}

@Dao
interface QuizQuestionDao {
    @Query("SELECT * FROM quiz_questions ORDER BY createdAt DESC")
    fun observeAllQuestions(): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions WHERE topicId = :topicId ORDER BY id ASC")
    suspend fun getQuestionsByTopicId(topicId: Long): List<QuizQuestionEntity>

    @Query("SELECT * FROM quiz_questions WHERE LOWER(topicTitle) = LOWER(:topicTitle) ORDER BY createdAt DESC")
    suspend fun getQuestionsByTopicTitle(topicTitle: String): List<QuizQuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuizQuestionEntity>)

    @Query("DELETE FROM quiz_questions WHERE topicId = :topicId")
    suspend fun deleteByTopicId(topicId: Long)

    @Query("DELETE FROM quiz_questions")
    suspend fun clearAll()
}

@Dao
interface QuizResultDao {
    @Query("SELECT * FROM quiz_results ORDER BY createdAt DESC")
    fun observeAllResults(): Flow<List<QuizResultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: QuizResultEntity): Long

    @Query("DELETE FROM quiz_results")
    suspend fun clearAll()
}

@Dao
interface SavedNoteDao {
    @Query("SELECT * FROM saved_notes ORDER BY updatedAt DESC")
    fun observeAllNotes(): Flow<List<SavedNoteEntity>>

    @Query("SELECT * FROM saved_notes WHERE topicId = :topicId ORDER BY updatedAt DESC")
    fun observeNotesForTopic(topicId: Long): Flow<List<SavedNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: SavedNoteEntity): Long

    @Query("DELETE FROM saved_notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: Long)

    @Query("DELETE FROM saved_notes")
    suspend fun clearAll()
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :bookmarkId")
    suspend fun deleteBookmarkById(bookmarkId: Long)

    @Query("DELETE FROM bookmarks")
    suspend fun clearAll()
}

@Dao
interface LearningHistoryDao {
    @Query("SELECT * FROM learning_history ORDER BY timestamp DESC LIMIT 100")
    fun observeRecentHistory(): Flow<List<LearningHistoryEntity>>

    @Query("SELECT * FROM learning_history WHERE actionType = 'SEARCH' ORDER BY timestamp DESC LIMIT 12")
    fun observeSearchHistory(): Flow<List<LearningHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: LearningHistoryEntity): Long

    @Query("DELETE FROM learning_history WHERE actionType = 'SEARCH'")
    suspend fun clearSearchHistory()

    @Query("DELETE FROM learning_history")
    suspend fun clearAll()
}

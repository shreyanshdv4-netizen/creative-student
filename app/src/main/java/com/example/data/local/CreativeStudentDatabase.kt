package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StudentEntity::class,
        LearningTopicEntity::class,
        LessonEntity::class,
        QuizQuestionEntity::class,
        QuizResultEntity::class,
        SavedNoteEntity::class,
        BookmarkEntity::class,
        LearningHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CreativeStudentDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun learningTopicDao(): LearningTopicDao
    abstract fun lessonDao(): LessonDao
    abstract fun quizQuestionDao(): QuizQuestionDao
    abstract fun quizResultDao(): QuizResultDao
    abstract fun savedNoteDao(): SavedNoteDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun learningHistoryDao(): LearningHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: CreativeStudentDatabase? = null

        fun getInstance(context: Context): CreativeStudentDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CreativeStudentDatabase::class.java,
                    "creative_student.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

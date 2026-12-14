package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChatMessageEntity::class,
        CodeSnippetEntity::class,
        MessageDraftEntity::class,
        YouTubeBookmarkEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CorePilotDatabase : RoomDatabase() {
    abstract fun corePilotDao(): CorePilotDao

    companion object {
        @Volatile
        private var INSTANCE: CorePilotDatabase? = null

        fun getInstance(context: Context): CorePilotDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CorePilotDatabase::class.java,
                    "corepilot_workspace.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

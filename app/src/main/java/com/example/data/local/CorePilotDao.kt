package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CorePilotDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatMessages()

    @Query("SELECT * FROM code_snippets ORDER BY timestamp DESC")
    fun observeCodeSnippets(): Flow<List<CodeSnippetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCodeSnippet(snippet: CodeSnippetEntity): Long

    @Query("DELETE FROM code_snippets WHERE id = :id")
    suspend fun deleteCodeSnippet(id: Long)

    @Query("SELECT * FROM message_drafts ORDER BY timestamp DESC")
    fun observeMessageDrafts(): Flow<List<MessageDraftEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessageDraft(draft: MessageDraftEntity): Long

    @Query("DELETE FROM message_drafts WHERE id = :id")
    suspend fun deleteMessageDraft(id: Long)

    @Query("SELECT * FROM youtube_bookmarks ORDER BY timestamp DESC")
    fun observeYouTubeBookmarks(): Flow<List<YouTubeBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertYouTubeBookmark(bookmark: YouTubeBookmarkEntity): Long

    @Query("DELETE FROM youtube_bookmarks WHERE id = :id")
    suspend fun deleteYouTubeBookmark(id: Long)
}

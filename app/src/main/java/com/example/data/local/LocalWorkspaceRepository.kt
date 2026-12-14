package com.example.data.local

import kotlinx.coroutines.flow.Flow

class LocalWorkspaceRepository(private val dao: CorePilotDao) {
    val chatMessages: Flow<List<ChatMessageEntity>> = dao.observeChatMessages()
    val codeSnippets: Flow<List<CodeSnippetEntity>> = dao.observeCodeSnippets()
    val messageDrafts: Flow<List<MessageDraftEntity>> = dao.observeMessageDrafts()
    val youtubeBookmarks: Flow<List<YouTubeBookmarkEntity>> = dao.observeYouTubeBookmarks()

    suspend fun addChatMessage(message: ChatMessageEntity) {
        dao.insertChatMessage(message)
    }

    suspend fun clearChatHistory() {
        dao.clearChatMessages()
    }

    suspend fun saveCodeSnippet(snippet: CodeSnippetEntity) {
        dao.insertCodeSnippet(snippet)
    }

    suspend fun deleteCodeSnippet(id: Long) {
        dao.deleteCodeSnippet(id)
    }

    suspend fun saveMessageDraft(draft: MessageDraftEntity) {
        dao.insertMessageDraft(draft)
    }

    suspend fun deleteMessageDraft(id: Long) {
        dao.deleteMessageDraft(id)
    }

    suspend fun saveYouTubeBookmark(bookmark: YouTubeBookmarkEntity) {
        dao.insertYouTubeBookmark(bookmark)
    }

    suspend fun deleteYouTubeBookmark(id: Long) {
        dao.deleteYouTubeBookmark(id)
    }
}

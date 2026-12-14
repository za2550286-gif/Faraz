package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val role: String, // "user" or "model"
    val content: String,
    val domain: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "code_snippets")
data class CodeSnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val language: String,
    val code: String,
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "message_drafts")
data class MessageDraftEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val recipient: String,
    val tone: String,
    val body: String,
    val channel: String, // "SMS", "WhatsApp", "Share"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "youtube_bookmarks")
data class YouTubeBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val queryOrUrl: String,
    val isDirectVideo: Boolean,
    val category: String,
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

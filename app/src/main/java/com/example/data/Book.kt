package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val totalPages: Int,
    val currentPage: Int,
    val lastReadDate: Long,
    val estimateTimeRemainingMinutes: Int,
    val coverColorHex: String,
    val category: String, // e.g., "Reading", "Completed", "Want to Read", "Philosophy", "Science", "Fiction"
    val language: String,
    val shelf: String? = null,
    val isFavorite: Boolean = false,
    val summary: String? = null,
    val description: String? = null,
    val content: String, // Complete raw text of the book, organized into lines/paragraphs for parsing
    val series: String? = null,
    val volumeNumber: String? = null,
    val tags: String? = null,
    val publicationYear: String? = null,
    val customNotes: String? = null,
    val coverImageUri: String? = null,
    val fileSize: String? = "1.8 MB",
    val creationDate: Long? = System.currentTimeMillis(),
    val modificationDate: Long? = System.currentTimeMillis()
) {
    val progressPercentage: Float
        get() = if (totalPages > 0) (currentPage.toFloat() / totalPages).coerceIn(0f, 1f) else 0f
}

@Entity(tableName = "bookmarks")
data class Bookmark(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val page: Int,
    val chapter: String,
    val note: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "highlights")
data class Highlight(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val highlightedText: String,
    val chapterName: String,
    val pageIndex: Int,
    val colorHex: String, // Yellow, Blue, Green, Red for different categories
    val noteText: String? = null,
    val tags: String? = null, // Comma separated
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_sessions")
data class ReadingSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val durationSeconds: Long,
    val pagesRead: Int,
    val timestamp: Long = System.currentTimeMillis()
)

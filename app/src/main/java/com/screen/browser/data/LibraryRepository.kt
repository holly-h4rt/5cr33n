package com.screen.browser.data

import com.screen.browser.data.db.AppDatabase
import com.screen.browser.data.db.Bookmark
import com.screen.browser.data.db.HistoryEntry
import kotlinx.coroutines.flow.Flow

class LibraryRepository(private val database: AppDatabase) {
    val bookmarks: Flow<List<Bookmark>> = database.bookmarkDao().observeAll()
    val history: Flow<List<HistoryEntry>> = database.historyDao().observeAll()

    suspend fun addBookmark(title: String, url: String) {
        database.bookmarkDao().insert(Bookmark(title = title, url = url))
    }

    suspend fun removeBookmark(bookmark: Bookmark) {
        database.bookmarkDao().delete(bookmark)
    }

    suspend fun clearBookmarks() {
        database.bookmarkDao().clear()
    }

    suspend fun recordVisit(title: String, url: String) {
        database.historyDao().insert(HistoryEntry(title = title, url = url))
    }

    suspend fun removeHistory(entry: HistoryEntry) {
        database.historyDao().delete(entry)
    }

    suspend fun clearHistory() {
        database.historyDao().clear()
    }
}

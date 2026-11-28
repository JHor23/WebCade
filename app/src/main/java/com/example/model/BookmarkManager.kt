package com.example.model

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class SiteBookmark(
    val id: String,
    val title: String,
    val url: String,
    val preferredUa: UserAgentMode = UserAgentMode.DESKTOP_CHROME,
    val createdAt: Long = System.currentTimeMillis(),
    val category: String = BookmarkManager.DEFAULT_CATEGORY,
    val isPinned: Boolean = false
)

class BookmarkManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("webcade_bookmarks_pref", Context.MODE_PRIVATE)

    private val _bookmarks = MutableStateFlow(loadBookmarks())
    val bookmarks: StateFlow<List<SiteBookmark>> = _bookmarks.asStateFlow()

    companion object {
        private const val KEY_BOOKMARKS_JSON = "saved_bookmarks_v1"
        const val DEFAULT_CATEGORY = "General"
        val PRESET_CATEGORIES = listOf("Games", "Cloud", "Media", "Tools", "General")

        fun normalizeCategory(rawCategory: String?): String {
            val cleaned = rawCategory?.trim().orEmpty()
            return if (cleaned.isBlank()) DEFAULT_CATEGORY else cleaned.take(24)
        }

        fun normalizeUrlKey(url: String): String {
            val trimmed = url.trim()
            if (trimmed.isEmpty()) return ""
            return try {
                val withScheme = if (trimmed.contains("://")) trimmed else "https://$trimmed"
                val uri = Uri.parse(withScheme)
                val scheme = (uri.scheme ?: "https").lowercase(Locale.ROOT)
                val host = (uri.host ?: "").lowercase(Locale.ROOT).removePrefix("www.")
                val port = if (uri.port != -1 &&
                    !((scheme == "http" && uri.port == 80) || (scheme == "https" && uri.port == 443))
                ) ":${uri.port}" else ""
                val path = (uri.encodedPath ?: "").trimEnd('/')
                val query = uri.encodedQuery?.let { "?$it" } ?: ""
                if (host.isNotEmpty()) {
                    "$scheme://$host$port$path$query"
                } else {
                    trimmed.lowercase(Locale.ROOT).trimEnd('/')
                }
            } catch (_: Throwable) {
                trimmed.lowercase(Locale.ROOT).trimEnd('/')
            }
        }

        fun deriveTitleFromUrl(url: String): String {
            val trimmed = url.trim()
            if (trimmed.isEmpty()) return "Bookmark"
            return try {
                val withScheme = if (trimmed.contains("://")) trimmed else "https://$trimmed"
                val host = Uri.parse(withScheme).host?.removePrefix("www.")
                if (!host.isNullOrBlank()) host else trimmed
            } catch (_: Throwable) {
                trimmed
            }
        }

        fun formatBookmarkUrl(rawInput: String): String {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) return ""
            val resolved = UrlHistoryManager.resolveUrlOrGoogleSearch(trimmed)
            return if (resolved.isNotBlank()) resolved else trimmed
        }
    }

    private fun normalizeOrder(list: List<SiteBookmark>): List<SiteBookmark> {
        val pinned = list.filter { it.isPinned }
        val unpinned = list.filterNot { it.isPinned }
        return pinned + unpinned
    }

    private fun loadBookmarks(): List<SiteBookmark> {
        val rawJson = prefs.getString(KEY_BOOKMARKS_JSON, null) ?: return emptyList()
        return try {
            val array = JSONArray(rawJson)
            val loaded = buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                    val url = obj.optString("url")
                    if (url.isBlank()) continue
                    val title = obj.optString("title").ifBlank { deriveTitleFromUrl(url) }
                    val uaName = obj.optString("preferredUa")
                    val ua = UserAgentMode.entries.firstOrNull { it.name == uaName }
                        ?: UserAgentMode.DESKTOP_CHROME
                    val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    val category = normalizeCategory(obj.optString("category"))
                    val isPinned = obj.optBoolean("isPinned", false)
                    add(
                        SiteBookmark(
                            id = id,
                            title = title,
                            url = url,
                            preferredUa = ua,
                            createdAt = createdAt,
                            category = category,
                            isPinned = isPinned
                        )
                    )
                }
            }
            normalizeOrder(loaded)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun saveBookmarks(list: List<SiteBookmark>) {
        val ordered = normalizeOrder(list)
        val array = JSONArray()
        ordered.forEach { bookmark ->
            val obj = JSONObject().apply {
                put("id", bookmark.id)
                put("title", bookmark.title)
                put("url", bookmark.url)
                put("preferredUa", bookmark.preferredUa.name)
                put("createdAt", bookmark.createdAt)
                put("category", normalizeCategory(bookmark.category))
                put("isPinned", bookmark.isPinned)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_BOOKMARKS_JSON, array.toString()).apply()
        _bookmarks.value = ordered
    }

    fun isBookmarked(url: String): Boolean {
        val key = normalizeUrlKey(url)
        if (key.isEmpty()) return false
        return _bookmarks.value.any { normalizeUrlKey(it.url) == key }
    }

    fun findByUrl(url: String): SiteBookmark? {
        val key = normalizeUrlKey(url)
        if (key.isEmpty()) return null
        return _bookmarks.value.firstOrNull { normalizeUrlKey(it.url) == key }
    }

    fun addBookmark(
        url: String,
        title: String = "",
        preferredUa: UserAgentMode = UserAgentMode.DESKTOP_CHROME,
        category: String = DEFAULT_CATEGORY,
        isPinned: Boolean = false
    ): SiteBookmark? {
        val formattedUrl = formatBookmarkUrl(url)
        if (formattedUrl.isBlank()) return null

        val cleanTitle = title.trim().ifBlank { deriveTitleFromUrl(formattedUrl) }
        val cleanCategory = normalizeCategory(category)
        val key = normalizeUrlKey(formattedUrl)
        val current = _bookmarks.value.toMutableList()
        val existingIndex = current.indexOfFirst { normalizeUrlKey(it.url) == key }

        val saved = if (existingIndex >= 0) {
            val updated = current[existingIndex].copy(
                title = cleanTitle,
                url = formattedUrl,
                preferredUa = preferredUa,
                category = cleanCategory,
                isPinned = isPinned || current[existingIndex].isPinned
            )
            current[existingIndex] = updated
            updated
        } else {
            val created = SiteBookmark(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                url = formattedUrl,
                preferredUa = preferredUa,
                category = cleanCategory,
                isPinned = isPinned
            )
            current.add(0, created)
            created
        }

        saveBookmarks(current)
        return saved
    }

    fun updateBookmark(
        id: String,
        newTitle: String,
        newUrl: String,
        newUa: UserAgentMode,
        newCategory: String? = null,
        isPinned: Boolean? = null
    ): SiteBookmark? {
        val formattedUrl = formatBookmarkUrl(newUrl)
        if (formattedUrl.isBlank()) return null
        val cleanTitle = newTitle.trim().ifBlank { deriveTitleFromUrl(formattedUrl) }
        val current = _bookmarks.value.toMutableList()
        val idx = current.indexOfFirst { it.id == id }
        if (idx < 0) {
            return addBookmark(
                url = formattedUrl,
                title = cleanTitle,
                preferredUa = newUa,
                category = normalizeCategory(newCategory),
                isPinned = isPinned ?: false
            )
        }

        val existing = current[idx]
        val updated = existing.copy(
            title = cleanTitle,
            url = formattedUrl,
            preferredUa = newUa,
            category = newCategory?.let { normalizeCategory(it) } ?: existing.category,
            isPinned = isPinned ?: existing.isPinned
        )
        current[idx] = updated
        saveBookmarks(current)
        return updated
    }

    fun togglePinBookmark(id: String): Boolean {
        val current = _bookmarks.value.toMutableList()
        val idx = current.indexOfFirst { it.id == id }
        if (idx < 0) return false
        val target = current[idx]
        val nowPinned = !target.isPinned
        current.removeAt(idx)
        val updated = target.copy(isPinned = nowPinned)
        if (nowPinned) {
            current.add(0, updated)
        } else {
            val firstUnpinnedIndex = current.indexOfFirst { !it.isPinned }.let { if (it < 0) current.size else it }
            current.add(firstUnpinnedIndex, updated)
        }
        saveBookmarks(current)
        return nowPinned
    }

    fun setBookmarkCategory(id: String, category: String): Boolean {
        val current = _bookmarks.value.toMutableList()
        val idx = current.indexOfFirst { it.id == id }
        if (idx < 0) return false
        val cleanCategory = normalizeCategory(category)
        if (current[idx].category == cleanCategory) return true
        current[idx] = current[idx].copy(category = cleanCategory)
        saveBookmarks(current)
        return true
    }

    fun moveBookmark(id: String, moveUp: Boolean, categoryFilter: String? = null): Boolean {
        val current = _bookmarks.value.toMutableList()
        val idx = current.indexOfFirst { it.id == id }
        if (idx < 0) return false
        val target = current[idx]

        val candidateIndices = current.indices.filter { candidateIdx ->
            val item = current[candidateIdx]
            item.isPinned == target.isPinned &&
                (categoryFilter.isNullOrBlank() || item.category.equals(categoryFilter, ignoreCase = true))
        }
        val posInScope = candidateIndices.indexOf(idx)
        if (posInScope < 0) return false

        val swapScopePos = if (moveUp) posInScope - 1 else posInScope + 1
        if (swapScopePos !in candidateIndices.indices) return false

        val swapIdx = candidateIndices[swapScopePos]
        current[idx] = current[swapIdx]
        current[swapIdx] = target
        saveBookmarks(current)
        return true
    }

    fun sortBookmarksAlphabetically() {
        val sorted = _bookmarks.value.sortedWith(
            compareByDescending<SiteBookmark> { it.isPinned }
                .thenBy { it.title.lowercase(Locale.ROOT) }
        )
        saveBookmarks(sorted)
    }

    fun removeBookmark(urlOrId: String): Boolean {
        val trimmed = urlOrId.trim()
        if (trimmed.isEmpty()) return false
        val key = normalizeUrlKey(trimmed)
        val current = _bookmarks.value.toMutableList()
        val removed = current.removeAll { it.id == trimmed || normalizeUrlKey(it.url) == key }
        if (removed) {
            saveBookmarks(current)
        }
        return removed
    }

    fun toggleBookmark(
        url: String,
        title: String = "",
        preferredUa: UserAgentMode = UserAgentMode.DESKTOP_CHROME
    ): Boolean {
        return if (isBookmarked(url)) {
            removeBookmark(url)
            false
        } else {
            addBookmark(url, title, preferredUa) != null
        }
    }

    fun clearAllBookmarks() {
        saveBookmarks(emptyList())
    }
}

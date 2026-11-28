package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BookmarkManager
import com.example.model.GamingPresets
import com.example.model.SiteBookmark
import com.example.model.UserAgentMode
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.GamerAmber
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class HomeLibraryTab {
    BOOKMARKS,
    RECENT,
    PLATFORMS
}

@Composable
fun HomeLibraryHub(
    bookmarks: List<SiteBookmark>,
    recentUrls: List<String>,
    selectedUserAgent: UserAgentMode,
    onLaunchUrl: (url: String, ua: UserAgentMode) -> Unit,
    onOpenAddBookmark: (initialUrl: String, initialTitle: String, initialUa: UserAgentMode) -> Unit,
    onEditBookmark: (SiteBookmark) -> Unit,
    onTogglePinBookmark: (SiteBookmark) -> Unit,
    onMoveBookmark: (bookmark: SiteBookmark, moveUp: Boolean, categoryFilter: String?) -> Unit,
    onChangeBookmarkCategory: (SiteBookmark, String) -> Unit,
    onSortBookmarksAlphabetically: () -> Unit,
    onDeleteBookmark: (SiteBookmark) -> Unit,
    onRemoveRecentUrl: (String) -> Unit,
    onClearRecentUrls: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable {
        mutableStateOf(
            if (bookmarks.isNotEmpty()) HomeLibraryTab.BOOKMARKS else HomeLibraryTab.PLATFORMS
        )
    }
    var selectedBookmarkFilter by rememberSaveable { mutableStateOf("All") }
    var isOrganizeMode by rememberSaveable { mutableStateOf(false) }
    var selectedPlatformCategory by rememberSaveable { mutableStateOf("All") }

    val availableFolderFilters = remember(bookmarks) {
        val usedCategories = bookmarks
            .map { BookmarkManager.normalizeCategory(it.category) }
            .distinct()
        val orderedPresets = BookmarkManager.PRESET_CATEGORIES.filter { preset ->
            usedCategories.any { it.equals(preset, ignoreCase = true) }
        }
        val customFolders = usedCategories.filter { used ->
            BookmarkManager.PRESET_CATEGORIES.none { it.equals(used, ignoreCase = true) }
        }.sorted()

        buildList {
            add("All")
            if (bookmarks.any { it.isPinned }) {
                add("Pinned")
            }
            addAll(orderedPresets)
            addAll(customFolders)
        }
    }

    val effectiveBookmarkFilter = remember(selectedBookmarkFilter, availableFolderFilters) {
        if (availableFolderFilters.any { it.equals(selectedBookmarkFilter, ignoreCase = true) }) {
            selectedBookmarkFilter
        } else {
            "All"
        }
    }

    val displayedBookmarks = remember(bookmarks, effectiveBookmarkFilter) {
        when {
            effectiveBookmarkFilter == "All" -> bookmarks
            effectiveBookmarkFilter == "Pinned" -> bookmarks.filter { it.isPinned }
            else -> bookmarks.filter { it.category.equals(effectiveBookmarkFilter, ignoreCase = true) }
        }
    }

    val platformCategories = remember {
        listOf("All", "Cloud Streaming", "Browser Games", "Diagnostics")
    }
    val filteredPlatforms = remember(selectedPlatformCategory) {
        if (selectedPlatformCategory == "All") {
            GamingPresets.platforms
        } else {
            GamingPresets.platforms.filter { it.category == selectedPlatformCategory }
        }
    }

    val bookmarkedUrlKeys = remember(bookmarks) {
        bookmarks.map { BookmarkManager.normalizeUrlKey(it.url) }.toSet()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("portal_unified_library_hub"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, DarkBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Unified Segmented Hub Switcher (Bookmarks | Recent | Platforms)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurfaceElevated, RoundedCornerShape(12.dp))
                    .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LibraryHubTabButton(
                    label = "Bookmarks",
                    count = bookmarks.size,
                    icon = Icons.Default.Bookmark,
                    isSelected = activeTab == HomeLibraryTab.BOOKMARKS,
                    accentColor = CyberCyan,
                    onClick = { activeTab = HomeLibraryTab.BOOKMARKS },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("portal_tab_bookmarks")
                )
                LibraryHubTabButton(
                    label = "Recent",
                    count = recentUrls.size,
                    icon = Icons.Default.History,
                    isSelected = activeTab == HomeLibraryTab.RECENT,
                    accentColor = NeonPurple,
                    onClick = { activeTab = HomeLibraryTab.RECENT },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("portal_tab_recent")
                )
                LibraryHubTabButton(
                    label = "Platforms",
                    count = GamingPresets.platforms.size,
                    icon = Icons.Default.SportsEsports,
                    isSelected = activeTab == HomeLibraryTab.PLATFORMS,
                    accentColor = NeonGreen,
                    onClick = { activeTab = HomeLibraryTab.PLATFORMS },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("portal_tab_platforms")
                )
            }

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
                },
                label = "HomeLibraryTabTransition"
            ) { tab ->
                when (tab) {
                    HomeLibraryTab.BOOKMARKS -> {
                        BookmarksLibrarySection(
                            bookmarks = bookmarks,
                            displayedBookmarks = displayedBookmarks,
                            availableFilters = availableFolderFilters,
                            selectedFilter = effectiveBookmarkFilter,
                            isOrganizeMode = isOrganizeMode,
                            onSelectFilter = { selectedBookmarkFilter = it },
                            onToggleOrganizeMode = { isOrganizeMode = !isOrganizeMode },
                            onAddBookmark = { onOpenAddBookmark("", "", selectedUserAgent) },
                            onLaunchBookmark = { onLaunchUrl(it.url, it.preferredUa) },
                            onEditBookmark = onEditBookmark,
                            onTogglePinBookmark = onTogglePinBookmark,
                            onMoveBookmark = { bookmark, moveUp ->
                                val scopeFilter = effectiveBookmarkFilter.takeIf {
                                    it != "All" && it != "Pinned"
                                }
                                onMoveBookmark(bookmark, moveUp, scopeFilter)
                            },
                            onChangeBookmarkCategory = onChangeBookmarkCategory,
                            onSortAlphabetically = onSortBookmarksAlphabetically,
                            onDeleteBookmark = onDeleteBookmark
                        )
                    }

                    HomeLibraryTab.RECENT -> {
                        RecentHistoryLibrarySection(
                            recentUrls = recentUrls,
                            bookmarkedUrlKeys = bookmarkedUrlKeys,
                            onLaunchRecent = { url -> onLaunchUrl(url, selectedUserAgent) },
                            onBookmarkRecent = { url ->
                                onOpenAddBookmark(
                                    url,
                                    BookmarkManager.deriveTitleFromUrl(url),
                                    selectedUserAgent
                                )
                            },
                            onRemoveRecent = onRemoveRecentUrl,
                            onClearAll = onClearRecentUrls
                        )
                    }

                    HomeLibraryTab.PLATFORMS -> {
                        PlatformsLibrarySection(
                            categories = platformCategories,
                            selectedCategory = selectedPlatformCategory,
                            platforms = filteredPlatforms,
                            bookmarkedUrlKeys = bookmarkedUrlKeys,
                            onSelectCategory = { selectedPlatformCategory = it },
                            onLaunchPlatform = { platform ->
                                onLaunchUrl(platform.url, platform.recommendedUa)
                            },
                            onBookmarkPlatform = { platform ->
                                onOpenAddBookmark(
                                    platform.url,
                                    platform.name,
                                    platform.recommendedUa
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryHubTabButton(
    label: String,
    count: Int,
    icon: ImageVector,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(9.dp),
        color = if (isSelected) accentColor.copy(alpha = 0.16f) else Color.Transparent,
        border = if (isSelected) BorderStroke(1.dp, accentColor.copy(alpha = 0.8f)) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isSelected) accentColor else TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Box(
                    modifier = Modifier
                        .background(
                            color = if (isSelected) accentColor.copy(alpha = 0.24f) else DarkSurface,
                            shape = RoundedCornerShape(5.dp)
                        )
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = count.toString(),
                        color = if (isSelected) accentColor else TextMuted,
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        letterSpacing = 0.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = label,
                color = if (isSelected) TextPrimary else TextSecondary,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                letterSpacing = 0.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BookmarksLibrarySection(
    bookmarks: List<SiteBookmark>,
    displayedBookmarks: List<SiteBookmark>,
    availableFilters: List<String>,
    selectedFilter: String,
    isOrganizeMode: Boolean,
    onSelectFilter: (String) -> Unit,
    onToggleOrganizeMode: () -> Unit,
    onAddBookmark: () -> Unit,
    onLaunchBookmark: (SiteBookmark) -> Unit,
    onEditBookmark: (SiteBookmark) -> Unit,
    onTogglePinBookmark: (SiteBookmark) -> Unit,
    onMoveBookmark: (SiteBookmark, Boolean) -> Unit,
    onChangeBookmarkCategory: (SiteBookmark, String) -> Unit,
    onSortAlphabetically: () -> Unit,
    onDeleteBookmark: (SiteBookmark) -> Unit
) {
    val allCategories = remember(bookmarks) {
        (BookmarkManager.PRESET_CATEGORIES + bookmarks.map { BookmarkManager.normalizeCategory(it.category) })
            .distinct()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Section Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val pinnedCount = bookmarks.count { it.isPinned }
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "SAVED BOOKMARKS",
                    color = CyberCyan,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                if (pinnedCount > 0) {
                    Text(
                        text = "• $pinnedCount pinned",
                        color = GamerAmber,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        letterSpacing = 0.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (bookmarks.isNotEmpty()) {
                    Surface(
                        onClick = onToggleOrganizeMode,
                        shape = RoundedCornerShape(8.dp),
                        color = if (isOrganizeMode) GamerAmber.copy(alpha = 0.16f) else DarkSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isOrganizeMode) GamerAmber else DarkBorder
                        ),
                        modifier = Modifier.testTag("portal_bookmarks_organize_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isOrganizeMode) Icons.Default.Check else Icons.Default.Tune,
                                contentDescription = if (isOrganizeMode) "Finish Organizing" else "Organize Bookmarks",
                                tint = if (isOrganizeMode) GamerAmber else TextSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (isOrganizeMode) "Done" else "Organize",
                                color = if (isOrganizeMode) GamerAmber else TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                letterSpacing = 0.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Surface(
                    onClick = onAddBookmark,
                    color = CyberCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("portal_new_bookmark_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Bookmark",
                            tint = CyberCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Add",
                            color = CyberCyan,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            letterSpacing = 0.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Folder Filter Strip
        if (bookmarks.isNotEmpty() && availableFilters.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(availableFilters) { filter ->
                    val isSelected = selectedFilter.equals(filter, ignoreCase = true)
                    val count = when (filter) {
                        "All" -> bookmarks.size
                        "Pinned" -> bookmarks.count { it.isPinned }
                        else -> bookmarks.count { it.category.equals(filter, ignoreCase = true) }
                    }
                    Surface(
                        onClick = { onSelectFilter(filter) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) CyberCyan else DarkSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) CyberCyan else DarkBorder
                        ),
                        modifier = Modifier.testTag("portal_bookmark_filter_${filter.lowercase().replace(" ", "_")}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (filter == "Pinned") {
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = null,
                                    tint = if (isSelected) DarkBackground else GamerAmber,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Text(
                                text = "$filter ($count)",
                                color = if (isSelected) DarkBackground else TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                letterSpacing = 0.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Organize Mode Helper Bar
        if (isOrganizeMode && bookmarks.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = DarkSurfaceElevated,
                border = BorderStroke(1.dp, GamerAmber.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Pin, reorder, or reassign folders",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        letterSpacing = 0.sp,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    Surface(
                        onClick = onSortAlphabetically,
                        shape = RoundedCornerShape(7.dp),
                        color = CyberCyan.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("portal_bookmarks_sort_az_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SortByAlpha,
                                contentDescription = "Sort A to Z",
                                tint = CyberCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Sort A-Z",
                                color = CyberCyan,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                letterSpacing = 0.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Bookmarks Body
        if (displayedBookmarks.isEmpty()) {
            Surface(
                onClick = {
                    if (bookmarks.isEmpty()) onAddBookmark() else onSelectFilter("All")
                },
                color = DarkSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, DarkBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("portal_bookmarks_empty")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkAdd,
                        contentDescription = null,
                        tint = NeonPurple,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (bookmarks.isEmpty()) {
                            "No saved bookmarks yet. Tap + Add or save any active site from Quick Settings."
                        } else {
                            "No bookmarks in \"$selectedFilter\". Tap here to view all bookmarks."
                        },
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        letterSpacing = 0.sp
                    )
                }
            }
        } else if (isOrganizeMode) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                displayedBookmarks.forEach { bookmark ->
                    val samePinGroup = displayedBookmarks.filter { it.isPinned == bookmark.isPinned }
                    val indexInGroup = samePinGroup.indexOfFirst { it.id == bookmark.id }
                    val canMoveUp = indexInGroup > 0
                    val canMoveDown = indexInGroup >= 0 && indexInGroup < samePinGroup.lastIndex

                    OrganizeBookmarkRow(
                        bookmark = bookmark,
                        allCategories = allCategories,
                        canMoveUp = canMoveUp,
                        canMoveDown = canMoveDown,
                        onTogglePin = { onTogglePinBookmark(bookmark) },
                        onMoveUp = { onMoveBookmark(bookmark, true) },
                        onMoveDown = { onMoveBookmark(bookmark, false) },
                        onChangeCategory = { cat -> onChangeBookmarkCategory(bookmark, cat) },
                        onEdit = { onEditBookmark(bookmark) },
                        onDelete = { onDeleteBookmark(bookmark) }
                    )
                }
            }
        } else {
            // Compact 2-Column Bookmark Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                displayedBookmarks.chunked(2).forEach { rowBookmarks ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowBookmarks.forEach { bookmark ->
                            BookmarkGridCard(
                                bookmark = bookmark,
                                onLaunch = { onLaunchBookmark(bookmark) },
                                onEdit = { onEditBookmark(bookmark) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                        if (rowBookmarks.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkGridCard(
    bookmark: SiteBookmark,
    onLaunch: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uaShort = when (bookmark.preferredUa) {
        UserAgentMode.DESKTOP_CHROME -> "Desktop"
        UserAgentMode.CHROME_OS -> "ChromeOS"
        UserAgentMode.MOBILE -> "Mobile"
    }

    Card(
        modifier = modifier
            .clickable { onLaunch() }
            .testTag("portal_bookmark_card_${bookmark.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        border = BorderStroke(
            1.dp,
            if (bookmark.isPinned) GamerAmber.copy(alpha = 0.65f) else CyberCyan.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (bookmark.isPinned) Icons.Default.PushPin else Icons.Default.Bookmark,
                        contentDescription = if (bookmark.isPinned) "Pinned Bookmark" else "Bookmark",
                        tint = if (bookmark.isPinned) GamerAmber else CyberCyan,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = bookmark.title,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        letterSpacing = 0.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onEdit() }
                        .padding(4.dp)
                        .testTag("portal_edit_bookmark_${bookmark.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit ${bookmark.title}",
                        tint = TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Text(
                text = BookmarkManager.deriveTitleFromUrl(bookmark.url),
                color = TextSecondary,
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                letterSpacing = 0.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = DarkSurface,
                        shape = RoundedCornerShape(5.dp),
                        border = BorderStroke(1.dp, DarkBorder)
                    ) {
                        Text(
                            text = bookmark.category,
                            color = TextSecondary,
                            fontSize = 9.sp,
                            lineHeight = 11.sp,
                            letterSpacing = 0.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = NeonPurple.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            text = uaShort,
                            color = NeonPurple,
                            fontSize = 9.sp,
                            lineHeight = 11.sp,
                            letterSpacing = 0.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Open ${bookmark.title}",
                    tint = CyberCyan,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun OrganizeBookmarkRow(
    bookmark: SiteBookmark,
    allCategories: List<String>,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onTogglePin: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onChangeCategory: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var folderMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DarkSurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (bookmark.isPinned) GamerAmber.copy(alpha = 0.6f) else DarkBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("portal_organize_row_${bookmark.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Pin toggle button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (bookmark.isPinned) GamerAmber.copy(alpha = 0.16f) else DarkSurface)
                    .clickable { onTogglePin() }
                    .testTag("portal_pin_bookmark_${bookmark.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (bookmark.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (bookmark.isPinned) "Unpin ${bookmark.title}" else "Pin ${bookmark.title}",
                    tint = if (bookmark.isPinned) GamerAmber else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }

            // Title + Domain + Folder selector
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = bookmark.title,
                    color = TextPrimary,
                    fontSize = 12.5.sp,
                    lineHeight = 15.sp,
                    letterSpacing = 0.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box {
                        Surface(
                            onClick = { folderMenuExpanded = true },
                            shape = RoundedCornerShape(6.dp),
                            color = DarkSurface,
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("portal_folder_dropdown_${bookmark.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = bookmark.category,
                                    color = CyberCyan,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    letterSpacing = 0.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Change Folder",
                                    tint = CyberCyan,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = folderMenuExpanded,
                            onDismissRequest = { folderMenuExpanded = false },
                            containerColor = DarkSurfaceElevated
                        ) {
                            allCategories.forEach { category ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = category,
                                            color = if (bookmark.category.equals(category, ignoreCase = true)) CyberCyan else TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = if (bookmark.category.equals(category, ignoreCase = true)) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        folderMenuExpanded = false
                                        onChangeCategory(category)
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = BookmarkManager.deriveTitleFromUrl(bookmark.url),
                        color = TextMuted,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        letterSpacing = 0.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Reorder Up / Down + Edit + Delete
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canMoveUp) { onMoveUp() }
                        .testTag("portal_move_up_${bookmark.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Move Up",
                        tint = if (canMoveUp) CyberCyan else TextMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canMoveDown) { onMoveDown() }
                        .testTag("portal_move_down_${bookmark.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Move Down",
                        tint = if (canMoveDown) CyberCyan else TextMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { onEdit() }
                        .testTag("portal_organize_edit_${bookmark.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit ${bookmark.title}",
                        tint = TextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { onDelete() }
                        .testTag("portal_organize_delete_${bookmark.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete ${bookmark.title}",
                        tint = NeonPink,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentHistoryLibrarySection(
    recentUrls: List<String>,
    bookmarkedUrlKeys: Set<String>,
    onLaunchRecent: (String) -> Unit,
    onBookmarkRecent: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearAll: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "RECENT GAMING WEBSITES",
                color = NeonPurple,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )

            if (recentUrls.isNotEmpty()) {
                Surface(
                    onClick = onClearAll,
                    shape = RoundedCornerShape(8.dp),
                    color = DarkSurfaceElevated,
                    border = BorderStroke(1.dp, NeonPink.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("portal_clear_recent_history_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear Recent History",
                            tint = NeonPink,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Clear",
                            color = TextSecondary,
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp,
                            letterSpacing = 0.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (recentUrls.isEmpty()) {
            Surface(
                color = DarkSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, DarkBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("portal_recent_empty")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = NeonPurple,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "No recent websites yet. Launch a URL or platform above and your history will show up here.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        letterSpacing = 0.sp
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                recentUrls.forEachIndexed { index, recentUrl ->
                    val isAlreadyBookmarked = bookmarkedUrlKeys.contains(
                        BookmarkManager.normalizeUrlKey(recentUrl)
                    )
                    val cleanTitle = BookmarkManager.deriveTitleFromUrl(recentUrl)
                    val cleanDisplayUrl = recentUrl.removePrefix("https://").removePrefix("http://")

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunchRecent(recentUrl) }
                            .testTag("recent_url_chip_$index"),
                        color = DarkSurfaceElevated,
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.dp, DarkBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(CyberCyan.copy(alpha = 0.12f), CircleShape)
                                    .border(1.dp, CyberCyan.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = "Website",
                                    tint = CyberCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = cleanTitle,
                                    color = TextPrimary,
                                    fontSize = 12.5.sp,
                                    lineHeight = 15.sp,
                                    letterSpacing = 0.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = cleanDisplayUrl,
                                    color = TextSecondary,
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.sp,
                                    letterSpacing = 0.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isAlreadyBookmarked) CyberCyan.copy(alpha = 0.14f)
                                            else DarkSurface
                                        )
                                        .clickable { onBookmarkRecent(recentUrl) }
                                        .testTag("recent_bookmark_btn_$index"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isAlreadyBookmarked) {
                                            Icons.Default.BookmarkAdded
                                        } else {
                                            Icons.Default.BookmarkAdd
                                        },
                                        contentDescription = if (isAlreadyBookmarked) {
                                            "Edit Bookmark for $cleanTitle"
                                        } else {
                                            "Bookmark $cleanTitle"
                                        },
                                        tint = if (isAlreadyBookmarked) CyberCyan else NeonPurple,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .clickable { onRemoveRecent(recentUrl) }
                                        .testTag("recent_remove_btn_$index"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove $cleanTitle from recent",
                                        tint = TextMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformsLibrarySection(
    categories: List<String>,
    selectedCategory: String,
    platforms: List<com.example.model.GamingPlatform>,
    bookmarkedUrlKeys: Set<String>,
    onSelectCategory: (String) -> Unit,
    onLaunchPlatform: (com.example.model.GamingPlatform) -> Unit,
    onBookmarkPlatform: (com.example.model.GamingPlatform) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "ALL GAMING SERVICES & PLATFORMS",
            color = NeonGreen,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(categories) { category ->
                val isSelected = selectedCategory == category
                Surface(
                    onClick = { onSelectCategory(category) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) CyberCyan else DarkSurfaceElevated,
                    border = BorderStroke(1.dp, if (isSelected) CyberCyan else DarkBorder),
                    modifier = Modifier.testTag("portal_category_${category.lowercase().replace(" ", "_")}")
                ) {
                    Text(
                        text = category,
                        color = if (isSelected) DarkBackground else TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        letterSpacing = 0.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            platforms.chunked(2).forEach { rowPlatforms ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowPlatforms.forEach { platform ->
                        val isBookmarked = bookmarkedUrlKeys.contains(
                            BookmarkManager.normalizeUrlKey(platform.url)
                        )
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onLaunchPlatform(platform) }
                                .testTag("portal_platform_${platform.id}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
                            border = BorderStroke(1.dp, DarkBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(text = platform.iconEmoji, fontSize = 15.sp)
                                        Text(
                                            text = platform.name,
                                            color = TextPrimary,
                                            fontSize = 11.5.sp,
                                            lineHeight = 13.5.sp,
                                            letterSpacing = 0.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { onBookmarkPlatform(platform) }
                                                .padding(3.dp)
                                                .testTag("portal_bookmark_platform_${platform.id}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isBookmarked) Icons.Default.BookmarkAdded else Icons.Default.BookmarkAdd,
                                                contentDescription = if (isBookmarked) "Bookmarked ${platform.name}" else "Bookmark ${platform.name}",
                                                tint = if (isBookmarked) CyberCyan else TextMuted,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Launch ${platform.name}",
                                            tint = CyberCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = platform.tag,
                                    color = CyberCyan,
                                    fontSize = 9.5.sp,
                                    lineHeight = 12.sp,
                                    letterSpacing = 0.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = platform.description,
                                    color = TextSecondary,
                                    fontSize = 10.5.sp,
                                    maxLines = 2,
                                    lineHeight = 13.sp,
                                    letterSpacing = 0.sp,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (rowPlatforms.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

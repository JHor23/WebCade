package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gamepad.ControllerMode
import com.example.gamepad.GamepadStatus
import com.example.model.BookmarkManager
import com.example.model.SiteBookmark
import com.example.model.UserAgentMode
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GamingPortalHome(
    recentUrls: List<String>,
    bookmarks: List<SiteBookmark> = emptyList(),
    gamepadStatus: GamepadStatus,
    selectedUserAgent: UserAgentMode,
    onUserAgentChanged: (UserAgentMode) -> Unit,
    onLaunchUrl: (url: String, ua: UserAgentMode) -> Unit,
    onOpenAddBookmark: (initialUrl: String, initialTitle: String, initialUa: UserAgentMode) -> Unit = { _, _, _ -> },
    onEditBookmark: (SiteBookmark) -> Unit = {},
    onTogglePinBookmark: (SiteBookmark) -> Unit = {},
    onMoveBookmark: (bookmark: SiteBookmark, moveUp: Boolean, categoryFilter: String?) -> Unit = { _, _, _ -> },
    onChangeBookmarkCategory: (SiteBookmark, String) -> Unit = { _, _ -> },
    onSortBookmarksAlphabetically: () -> Unit = {},
    onDeleteBookmark: (SiteBookmark) -> Unit = {},
    onRemoveRecentUrl: (String) -> Unit = {},
    onClearRecentUrls: () -> Unit = {},
    controllerMode: ControllerMode = ControllerMode.DEDICATED_GAMEPAD,
    onOpenControllerMapping: () -> Unit = {},
    isAdBlockerEnabled: Boolean = true,
    blockedAdsCount: Int = 0,
    onToggleAdBlocker: () -> Unit = {},
    isTunnelEnabled: Boolean = false,
    onToggleTunnel: () -> Unit = {},
    onOpenTunnelConfig: () -> Unit = {},
    onClearBrowserData: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var urlInput by remember { mutableStateOf("") }
    val clipboardManager = LocalClipboardManager.current
    var isAboutMeOpen by remember { mutableStateOf(false) }

    fun submitUrl(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return
        onLaunchUrl(trimmed, selectedUserAgent)
    }

    val cutoutInsets = rememberMenuCutoutInsets()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 16.dp + cutoutInsets.start,
                    top = 14.dp + cutoutInsets.top,
                    end = 16.dp + cutoutInsets.end,
                    bottom = 14.dp + cutoutInsets.bottom
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: Title & Marquee Subtitle + Top-Right "i" About Me Button
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "WebCade Gaming Browser",
                            color = TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Full Screen • Low Latency • HW Acceleration • 60-120 FPS",
                            color = CyberCyan,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee()
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { isAboutMeOpen = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("portal_about_me_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(DarkSurfaceElevated)
                                .border(1.2.dp, CyberCyan.copy(alpha = 0.65f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "About Me",
                                tint = CyberCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // PRIMARY HIGHLIGHT: Dedicated URL Input Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gaming_url_input_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, CyberCyan)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 1. Section Header: Gaming URL Bar & Clear Data
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = "URL Bar Icon",
                                    tint = CyberCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "GAMING URL BAR",
                                    color = CyberCyan,
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                            }

                            // Clear Cache & Data Pill in top-right
                            Surface(
                                color = DarkSurfaceElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                                modifier = Modifier
                                    .clickable { onClearBrowserData() }
                                    .testTag("portal_clear_cache_cookies_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteSweep,
                                        contentDescription = "Clear Cache and Cookies",
                                        tint = NeonPink,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Clear Data",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // 2. Dedicated Utility Controls Row: Ad-Block, Anti-DPI Tunnel & Gamepad Config
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Ad-Blocker DNS Filtering Toggle Pill
                            Surface(
                                color = if (isAdBlockerEnabled) CyberCyan.copy(alpha = 0.15f) else DarkSurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isAdBlockerEnabled) CyberCyan else DarkBorder
                                ),
                                modifier = Modifier
                                    .weight(1.02f)
                                    .clickable { onToggleAdBlocker() }
                                    .testTag("portal_adblock_toggle_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = "Ad-Blocker DNS Filtering",
                                        tint = if (isAdBlockerEnabled) CyberCyan else TextMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (isAdBlockerEnabled) "AdBlock: ON" else "AdBlock",
                                        color = if (isAdBlockerEnabled) CyberCyan else TextMuted,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Anti-DPI Encrypted Tunnel Toggle Pill
                            Surface(
                                color = if (isTunnelEnabled) NeonGreen.copy(alpha = 0.15f) else DarkSurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isTunnelEnabled) NeonGreen else DarkBorder
                                ),
                                modifier = Modifier
                                    .weight(1.08f)
                                    .clickable { onToggleTunnel() }
                                    .testTag("portal_tunnel_toggle_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = "Anti-DPI Encrypted Tunnel",
                                        tint = if (isTunnelEnabled) NeonGreen else TextMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (isTunnelEnabled) "Tunnel: ON" else "Tunnel",
                                        color = if (isTunnelEnabled) NeonGreen else TextMuted,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .clickable { onOpenTunnelConfig() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = "Configure Tunnel",
                                            tint = if (isTunnelEnabled) NeonGreen else TextMuted,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }

                            // Gamepad & Key Mapping Configuration Pill
                            Surface(
                                color = if (gamepadStatus.isConnected) CyberCyan.copy(alpha = 0.15f) else DarkSurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (gamepadStatus.isConnected) CyberCyan else DarkBorder
                                ),
                                modifier = Modifier
                                    .weight(0.92f)
                                    .clickable { onOpenControllerMapping() }
                                    .testTag("portal_controller_config_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SportsEsports,
                                        contentDescription = "Gamepad Mapping",
                                        tint = if (gamepadStatus.isConnected) CyberCyan else TextMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (gamepadStatus.isConnected) {
                                            if (controllerMode == ControllerMode.DEDICATED_GAMEPAD) "Pad: OK" else "Pad: KBM"
                                        } else {
                                            "Gamepad"
                                        },
                                        color = if (gamepadStatus.isConnected) CyberCyan else TextMuted,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    if (gamepadStatus.isConnected) {
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(NeonGreen, CircleShape)
                                        )
                                    }
                                }
                            }
                        }

                        // Text Field with Go action
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("main_game_url_input"),
                            singleLine = true,
                            placeholder = {
                                Text(
                                    "Enter game URL (e.g. krunker.io, xbox.com/play)",
                                    color = TextMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            trailingIcon = {
                                if (urlInput.isNotEmpty()) {
                                    IconButton(onClick = { urlInput = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear Input",
                                            tint = TextSecondary
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = { submitUrl(urlInput) }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberCyan,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedContainerColor = DarkSurfaceElevated,
                                unfocusedContainerColor = DarkSurfaceElevated
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // Action Buttons: Paste from Clipboard, Save Bookmark & Launch
                        val isInputBookmarked = remember(urlInput, bookmarks) {
                            val trimmed = urlInput.trim()
                            if (trimmed.isEmpty()) false else {
                                val key = BookmarkManager.normalizeUrlKey(trimmed)
                                bookmarks.any { BookmarkManager.normalizeUrlKey(it.url) == key }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    val clip = clipboardManager.getText()?.text
                                    if (!clip.isNullOrBlank()) {
                                        urlInput = clip.trim()
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("paste_url_btn"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceElevated)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentPaste,
                                    contentDescription = "Paste",
                                    tint = CyberCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    "PASTE",
                                    color = TextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            Button(
                                onClick = {
                                    onOpenAddBookmark(urlInput.trim(), "", selectedUserAgent)
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("portal_add_bookmark_btn"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isInputBookmarked) CyberCyan else DarkBorder
                                ),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isInputBookmarked) CyberCyan.copy(alpha = 0.18f) else DarkSurfaceElevated
                                )
                            ) {
                                Icon(
                                    imageVector = if (isInputBookmarked) Icons.Default.BookmarkAdded else Icons.Default.BookmarkAdd,
                                    contentDescription = if (isInputBookmarked) "Edit Bookmark" else "Save Bookmark",
                                    tint = if (isInputBookmarked) CyberCyan else NeonPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Button(
                                onClick = { submitUrl(urlInput) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("launch_game_fullscreen_btn"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Launch Game",
                                    tint = DarkBackground,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "LAUNCH FULLSCREEN",
                                    color = DarkBackground,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // User-Agent Selector Bar: Segmented 3-Button Control (100% visible across full card width)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "USER AGENT MODE",
                                    color = TextMuted,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = when (selectedUserAgent) {
                                        UserAgentMode.DESKTOP_CHROME -> "Windows 11"
                                        UserAgentMode.CHROME_OS -> "ChromeOS"
                                        UserAgentMode.MOBILE -> "Mobile Android"
                                    },
                                    color = NeonPurple,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DarkSurfaceElevated, RoundedCornerShape(10.dp))
                                    .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                UserAgentMode.entries.forEach { mode ->
                                    val isSelected = selectedUserAgent == mode
                                    val shortLabel = when (mode) {
                                        UserAgentMode.DESKTOP_CHROME -> "Desktop"
                                        UserAgentMode.CHROME_OS -> "ChromeOS"
                                        UserAgentMode.MOBILE -> "Mobile"
                                    }

                                    Surface(
                                        onClick = { onUserAgentChanged(mode) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .testTag("portal_ua_${mode.name.lowercase()}"),
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) NeonPurple else Color.Transparent,
                                        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, NeonPurple.copy(alpha = 0.8f)) else null
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = mode.iconEmoji,
                                                fontSize = 13.sp
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = shortLabel,
                                                color = if (isSelected) Color.White else TextSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Unified Tabbed Game Library: Saved Bookmarks (with Folders/Organize), Recent Websites, and Gaming Platforms
            item {
                HomeLibraryHub(
                    bookmarks = bookmarks,
                    recentUrls = recentUrls,
                    selectedUserAgent = selectedUserAgent,
                    onLaunchUrl = onLaunchUrl,
                    onOpenAddBookmark = onOpenAddBookmark,
                    onEditBookmark = onEditBookmark,
                    onTogglePinBookmark = onTogglePinBookmark,
                    onMoveBookmark = onMoveBookmark,
                    onChangeBookmarkCategory = onChangeBookmarkCategory,
                    onSortBookmarksAlphabetically = onSortBookmarksAlphabetically,
                    onDeleteBookmark = onDeleteBookmark,
                    onRemoveRecentUrl = onRemoveRecentUrl,
                    onClearRecentUrls = onClearRecentUrls
                )
            }
        }

        if (isAboutMeOpen) {
            AboutMeDialog(
                onDismiss = { isAboutMeOpen = false },
                onOpenUrlInBrowser = { url -> onLaunchUrl(url, selectedUserAgent) }
            )
        }
    }
}

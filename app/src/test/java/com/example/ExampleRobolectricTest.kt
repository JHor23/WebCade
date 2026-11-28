package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.gamepad.ControllerMapping
import com.example.gamepad.ControllerMode
import com.example.gamepad.EmulatedKey
import com.example.gamepad.GamepadConfigManager
import com.example.gamepad.GamepadEmulationEngine
import com.example.gamepad.GamepadManager
import com.example.gamepad.StickEmulation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("WebCade", appName)
  }

  @Test
  fun `test GamepadConfigManager mode switching and persistence`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = GamepadConfigManager(context)

    // Default should be DEDICATED_GAMEPAD
    manager.setControllerMode(ControllerMode.DEDICATED_GAMEPAD)
    assertEquals(ControllerMode.DEDICATED_GAMEPAD, manager.getControllerMode())

    // Switch to KEYBOARD_MOUSE_EMULATION
    manager.setControllerMode(ControllerMode.KEYBOARD_MOUSE_EMULATION)
    assertEquals(ControllerMode.KEYBOARD_MOUSE_EMULATION, manager.getControllerMode())

    // Reset back
    manager.setControllerMode(ControllerMode.DEDICATED_GAMEPAD)
    assertEquals(ControllerMode.DEDICATED_GAMEPAD, manager.getControllerMode())
  }

  @Test
  fun `test GamepadConfigManager custom button mapping persistence`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = GamepadConfigManager(context)

    val customMapping = ControllerMapping(
      buttonA = EmulatedKey.KEY_ENTER,
      buttonB = EmulatedKey.KEY_ESCAPE,
      buttonX = EmulatedKey.KEY_E,
      buttonY = EmulatedKey.KEY_R,
      buttonLB = EmulatedKey.KEY_SHIFT,
      buttonRB = EmulatedKey.KEY_CTRL,
      buttonLT = EmulatedKey.MOUSE_RIGHT_CLICK,
      buttonRT = EmulatedKey.MOUSE_LEFT_CLICK,
      leftStick = StickEmulation.WASD,
      rightStick = StickEmulation.MOUSE_AIM,
      mouseSensitivity = 1.75f,
      deadzone = 0.20f,
      showVirtualCursor = false
    )

    manager.saveMapping(customMapping)
    val loaded = manager.getMapping()

    assertEquals(EmulatedKey.KEY_ENTER, loaded.buttonA)
    assertEquals(EmulatedKey.KEY_ESCAPE, loaded.buttonB)
    assertEquals(EmulatedKey.KEY_E, loaded.buttonX)
    assertEquals(EmulatedKey.KEY_R, loaded.buttonY)
    assertEquals(EmulatedKey.KEY_SHIFT, loaded.buttonLB)
    assertEquals(EmulatedKey.KEY_CTRL, loaded.buttonRB)
    assertEquals(EmulatedKey.MOUSE_RIGHT_CLICK, loaded.buttonLT)
    assertEquals(EmulatedKey.MOUSE_LEFT_CLICK, loaded.buttonRT)
    assertEquals(StickEmulation.WASD, loaded.leftStick)
    assertEquals(StickEmulation.MOUSE_AIM, loaded.rightStick)
    assertEquals(1.75f, loaded.mouseSensitivity, 0.01f)
    assertEquals(0.20f, loaded.deadzone, 0.01f)
    assertFalse(loaded.showVirtualCursor)
  }

  @Test
  fun `test GamepadEmulationEngine injection script is valid javascript`() {
    val script = GamepadEmulationEngine.KBM_INJECTION_SCRIPT
    assertNotNull(script)
    assertTrue(script.contains("window.__webCadeKbm"))
    assertTrue(script.contains("sendKey"))
    assertTrue(script.contains("sendMouseMove"))
    assertTrue(script.contains("sendMouseDown"))
    assertTrue(script.contains("sendMouseUp"))
  }

  @Test
  fun `test GamepadManager initialization and mode switching`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val gamepadManager = GamepadManager(context)

    gamepadManager.setControllerMode(ControllerMode.KEYBOARD_MOUSE_EMULATION)
    assertEquals(ControllerMode.KEYBOARD_MOUSE_EMULATION, gamepadManager.controllerMode.value)
    assertEquals(ControllerMode.KEYBOARD_MOUSE_EMULATION, gamepadManager.emulationEngine.controllerMode)

    gamepadManager.setControllerMode(ControllerMode.DEDICATED_GAMEPAD)
    assertEquals(ControllerMode.DEDICATED_GAMEPAD, gamepadManager.controllerMode.value)
    assertEquals(ControllerMode.DEDICATED_GAMEPAD, gamepadManager.emulationEngine.controllerMode)

    gamepadManager.cleanup()
  }

  @Test
  fun `test GamingPresets platforms list is populated with gaming services`() {
    val platforms = com.example.model.GamingPresets.platforms
    assertTrue(platforms.isNotEmpty())
    assertTrue(platforms.any { it.id == "xbox" })
    assertTrue(platforms.any { it.id == "gfn" })
    assertTrue(platforms.any { it.id == "luna" })
    assertTrue(platforms.any { it.id == "krunker" })
    assertTrue(platforms.any { it.id == "crazygames" })
  }

  @Test
  fun `test AdBlockManager blocks ad and tracker domains while allowing games`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val adBlockManager = com.example.browser.AdBlockManager(context)

    // Ensure ad-block is enabled
    adBlockManager.setAdBlockerEnabled(true)
    assertTrue(adBlockManager.isAdBlockerEnabled.value)

    // Should block known ad domains
    val adUri1 = android.net.Uri.parse("https://adservice.google.com/ads/pagead")
    val adUri2 = android.net.Uri.parse("https://securepubads.g.doubleclick.net/gampad/ads")
    val adUri3 = android.net.Uri.parse("https://c.amazon-adsystem.com/aax2/apstag.js")
    val adUri4 = android.net.Uri.parse("https://popads.net/serve")

    assertTrue(adBlockManager.shouldBlock(adUri1))
    assertTrue(adBlockManager.shouldBlock(adUri2))
    assertTrue(adBlockManager.shouldBlock(adUri3))
    assertTrue(adBlockManager.shouldBlock(adUri4))

    // Should allow essential gaming streaming platforms
    val gameUri1 = android.net.Uri.parse("https://www.xbox.com/play")
    val gameUri2 = android.net.Uri.parse("https://play.geforcenow.com/mall/")
    val gameUri3 = android.net.Uri.parse("https://krunker.io/")
    val gameUri4 = android.net.Uri.parse("https://www.crazygames.com/game/1v1-lol")

    assertFalse(adBlockManager.shouldBlock(gameUri1))
    assertFalse(adBlockManager.shouldBlock(gameUri2))
    assertFalse(adBlockManager.shouldBlock(gameUri3))
    assertFalse(adBlockManager.shouldBlock(gameUri4))

    // Toggling ad-block off should allow requests through
    adBlockManager.setAdBlockerEnabled(false)
    assertFalse(adBlockManager.shouldBlock(adUri1))

    // Re-enable and test dynamic first-party game whitelisting
    adBlockManager.setAdBlockerEnabled(true)
    adBlockManager.setCurrentGameHost("https://www.pokefableonline.com/game")
    val gameAssetUri = android.net.Uri.parse("https://cdn.pokefableonline.com/assets/sprites/charizard.png")
    val gameWsUri = android.net.Uri.parse("https://ws.pokefableonline.com/socket.io")
    assertFalse(adBlockManager.shouldBlock(gameAssetUri))
    assertFalse(adBlockManager.shouldBlock(gameWsUri))
  }

  @Test
  fun `test GameAssetCacheManager caches and clears cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val assetManager = com.example.browser.GameAssetCacheManager(context)
    assertNotNull(assetManager)
    assetManager.clearCache()
  }

  @Test
  fun `test GameAssetCacheManager recognizes cacheable static assets and excludes dynamic endpoints`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val assetManager = com.example.browser.GameAssetCacheManager(context)

    // Helper mock request
    fun createMockRequest(url: String, isMainFrame: Boolean = false, method: String = "GET"): android.webkit.WebResourceRequest {
      return object : android.webkit.WebResourceRequest {
        override fun getUrl(): android.net.Uri = android.net.Uri.parse(url)
        override fun isForMainFrame(): Boolean = isMainFrame
        override fun isRedirect(): Boolean = false
        override fun hasGesture(): Boolean = false
        override fun getMethod(): String = method
        override fun getRequestHeaders(): Map<String, String> = emptyMap()
      }
    }

    // Static assets should be cacheable
    assertTrue(assetManager.isCacheableGameAsset(createMockRequest("https://game.cdn.com/sprites/player.png")))
    assertTrue(assetManager.isCacheableGameAsset(createMockRequest("https://game.cdn.com/audio/bgm.ogg")))
    assertTrue(assetManager.isCacheableGameAsset(createMockRequest("https://game.cdn.com/engine/game.wasm")))
    assertTrue(assetManager.isCacheableGameAsset(createMockRequest("https://game.cdn.com/maps/level1.json")))

    // Main frame, non-GET, dynamic APIs, and WebSockets should NOT be cached
    assertFalse(assetManager.isCacheableGameAsset(createMockRequest("https://game.cdn.com/index.html", isMainFrame = true)))
    assertFalse(assetManager.isCacheableGameAsset(createMockRequest("https://game.cdn.com/api/user/save", method = "POST")))
    assertFalse(assetManager.isCacheableGameAsset(createMockRequest("https://game.cdn.com/auth/login")))
    assertFalse(assetManager.isCacheableGameAsset(createMockRequest("https://game.cdn.com/socket.io/?EIO=4")))
  }

  @Test
  fun `test EncryptedTunnelManager toggling, mode switching, and proxy rule generation`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val tunnelManager = com.example.browser.EncryptedTunnelManager(context)

    // Test default initial state
    assertNotNull(tunnelManager)
    val initialEnabled = tunnelManager.isTunnelEnabled.value

    // Test toggle
    val toggled = tunnelManager.toggleTunnel()
    assertEquals(!initialEnabled, toggled)
    assertEquals(toggled, tunnelManager.isTunnelEnabled.value)

    // Test mode switching to WARP_BRIDGE
    tunnelManager.setTunnelMode(com.example.browser.TunnelMode.WARP_BRIDGE)
    assertEquals(com.example.browser.TunnelMode.WARP_BRIDGE, tunnelManager.tunnelMode.value)
    assertEquals("socks5://127.0.0.1:40000", tunnelManager.getActiveProxyRule())

    // Test mode switching to SECURE_ENCRYPTED_DOH
    tunnelManager.setTunnelMode(com.example.browser.TunnelMode.SECURE_ENCRYPTED_DOH)
    assertEquals(com.example.browser.TunnelMode.SECURE_ENCRYPTED_DOH, tunnelManager.tunnelMode.value)
    assertEquals("https://1.1.1.1:443", tunnelManager.getActiveProxyRule())

    // Test custom endpoint configuration
    tunnelManager.updateCustomConfig("socks5", "192.168.1.100", 1080)
    tunnelManager.setTunnelMode(com.example.browser.TunnelMode.CUSTOM)
    assertEquals(com.example.browser.TunnelMode.CUSTOM, tunnelManager.tunnelMode.value)
    assertEquals("socks5://192.168.1.100:1080", tunnelManager.getActiveProxyRule())

    // Test custom HTTPS endpoint
    tunnelManager.updateCustomConfig("https", "myvpn.proxy.net", 8443)
    assertEquals("https://myvpn.proxy.net:8443", tunnelManager.getActiveProxyRule())

    // Reset back to disabled
    tunnelManager.setTunnelEnabled(false)
    assertFalse(tunnelManager.isTunnelEnabled.value)
  }

  @Test
  fun `test UrlHistoryManager resolves valid URLs directly and incorrect URLs to Google search`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val urlHistoryManager = com.example.model.UrlHistoryManager(context)

    // Valid URLs should resolve directly
    assertEquals("https://xbox.com/play", urlHistoryManager.formatUrl("xbox.com/play"))
    assertEquals("https://krunker.io", urlHistoryManager.formatUrl("  krunker.io  "))
    assertEquals("https://www.geforcenow.com", urlHistoryManager.formatUrl("HTTPS://www.geforcenow.com"))
    assertEquals("http://localhost:8080/game", urlHistoryManager.formatUrl("http://localhost:8080/game"))
    assertEquals("https://192.168.1.10:3000", urlHistoryManager.formatUrl("192.168.1.10:3000"))

    // Incorrect / malformed URLs and plain search terms should open Google search results
    assertEquals(
      "https://www.google.com/search?q=xbox+cloud+gaming",
      urlHistoryManager.formatUrl("xbox cloud gaming")
    )
    assertEquals(
      "https://www.google.com/search?q=krunker",
      urlHistoryManager.formatUrl("krunker")
    )
    assertEquals(
      "https://www.google.com/search?q=www.xbox%2Ccom",
      urlHistoryManager.formatUrl("www.xbox,com")
    )
    assertEquals(
      "https://www.google.com/search?q=htp%3A%2F%2Fxbox.com",
      urlHistoryManager.formatUrl("htp://xbox.com")
    )
    assertEquals(
      "https://www.google.com/search?q=https%3A%2F%2Fbad..url.com",
      urlHistoryManager.formatUrl("https://bad..url.com")
    )
    assertEquals(
      "https://www.google.com/search?q=xbox.c",
      urlHistoryManager.formatUrl("xbox.c")
    )
    assertEquals(
      "https://www.google.com/search?q=xbox.",
      urlHistoryManager.formatUrl("xbox.")
    )
    assertEquals(
      "https://www.google.com/search?q=123.456",
      urlHistoryManager.formatUrl("123.456")
    )
    assertEquals("", urlHistoryManager.formatUrl("   "))
  }

  @Test
  fun `test UrlHistoryManager addUrl and removeUrl manage recent history`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val urlHistoryManager = com.example.model.UrlHistoryManager(context)
    urlHistoryManager.clearHistory()

    urlHistoryManager.addUrl("https://nonexistent12345.com")
    assertTrue(urlHistoryManager.getRecentUrls().contains("https://nonexistent12345.com"))

    urlHistoryManager.removeUrl("https://nonexistent12345.com")
    assertFalse(urlHistoryManager.getRecentUrls().contains("https://nonexistent12345.com"))
  }

  @Test
  fun `test GamingWebClient identifies incorrect or unresolvable URL errors`() {
    assertTrue(
      com.example.browser.GamingWebClient.isIncorrectUrlError(
        android.webkit.WebViewClient.ERROR_HOST_LOOKUP,
        "net::ERR_NAME_NOT_RESOLVED"
      )
    )
    assertTrue(
      com.example.browser.GamingWebClient.isIncorrectUrlError(
        android.webkit.WebViewClient.ERROR_BAD_URL,
        "net::ERR_INVALID_URL"
      )
    )
    assertTrue(
      com.example.browser.GamingWebClient.isIncorrectUrlError(
        null,
        "net::ERR_NAME_RESOLUTION_FAILED"
      )
    )
    assertFalse(
      com.example.browser.GamingWebClient.isIncorrectUrlError(
        android.webkit.WebViewClient.ERROR_TIMEOUT,
        "net::ERR_CONNECTION_TIMED_OUT"
      )
    )
  }

  @Test
  fun `test extractChromeVersions parses Chromium version and provides fallback`() {
    val sampleDefaultUa =
      "Mozilla/5.0 (Linux; Android 15; Pixel 9 Build/AP3A.241005.015; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/136.0.7103.60 Mobile Safari/537.36"
    assertEquals("136" to "136.0.7103.60", com.example.browser.extractChromeVersions(sampleDefaultUa))
    assertEquals("131" to "131.0.0.0", com.example.browser.extractChromeVersions(""))
  }

  @Test
  fun `test sanitizeMobileUserAgent strips wv and Version markers for Google Sign-In compatibility`() {
    val rawWebViewUa =
      "Mozilla/5.0 (Linux; Android 15; Pixel 9 Build/AP3A; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/136.0.7103.60 Mobile Safari/537.36"
    val sanitized = com.example.browser.sanitizeMobileUserAgent(rawWebViewUa)

    assertFalse(sanitized.contains("; wv"))
    assertFalse(sanitized.contains("Version/4.0"))
    assertTrue(sanitized.contains("Chrome/136.0.7103.60 Mobile Safari/537.36"))
    assertEquals(
      "Mozilla/5.0 (Linux; Android 15; Pixel 9 Build/AP3A) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/136.0.7103.60 Mobile Safari/537.36",
      sanitized
    )
  }

  @Test
  fun `test resolveUserAgentString builds matching Chrome UAs across all modes`() {
    val rawWebViewUa =
      "Mozilla/5.0 (Linux; Android 15; Pixel 9; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/138.0.7204.12 Mobile Safari/537.36"

    val desktopUa = com.example.browser.resolveUserAgentString(
      rawWebViewUa,
      com.example.model.UserAgentMode.DESKTOP_CHROME
    )
    assertTrue(desktopUa.contains("Windows NT 10.0; Win64; x64"))
    assertTrue(desktopUa.contains("Chrome/138.0.0.0"))
    assertFalse(desktopUa.contains("; wv"))

    val crosUa = com.example.browser.resolveUserAgentString(
      rawWebViewUa,
      com.example.model.UserAgentMode.CHROME_OS
    )
    assertTrue(crosUa.contains("X11; CrOS x86_64"))
    assertTrue(crosUa.contains("Chrome/138.0.0.0"))
    assertFalse(crosUa.contains("; wv"))

    val mobileUa = com.example.browser.resolveUserAgentString(
      rawWebViewUa,
      com.example.model.UserAgentMode.MOBILE
    )
    assertFalse(mobileUa.contains("; wv"))
    assertFalse(mobileUa.contains("Version/4.0"))
    assertTrue(mobileUa.contains("Chrome/138.0.7204.12 Mobile Safari/537.36"))
  }

  @Test
  fun `test resolveEffectiveUserAgentForUrl switches Google Auth hosts to Mobile while preserving Desktop elsewhere`() {
    // Google Sign-In & Auth domains must automatically use Mobile Chrome identity even in Desktop/ChromeOS mode
    assertTrue(com.example.browser.isGoogleAuthUrl("https://accounts.google.com/v3/signin/identifier"))
    assertTrue(com.example.browser.isGoogleAuthUrl("https://accounts.google.co.uk/o/oauth2/v2/auth"))
    assertTrue(com.example.browser.isGoogleAuthUrl("https://accounts.youtube.com/accounts/SetSID"))
    assertTrue(com.example.browser.isGoogleAuthUrl("https://myaccount.google.com/"))

    assertEquals(
      com.example.model.UserAgentMode.MOBILE,
      com.example.browser.resolveEffectiveUserAgentForUrl(
        "https://accounts.google.com/o/oauth2/v2/auth",
        com.example.model.UserAgentMode.DESKTOP_CHROME
      )
    )
    assertEquals(
      com.example.model.UserAgentMode.MOBILE,
      com.example.browser.resolveEffectiveUserAgentForUrl(
        "https://accounts.google.com/ServiceLogin",
        com.example.model.UserAgentMode.CHROME_OS
      )
    )

    // Gaming portals and general Google workspace/search sites keep Desktop / ChromeOS as chosen
    assertFalse(com.example.browser.isGoogleAuthUrl("https://www.google.com/search?q=webcade"))
    assertFalse(com.example.browser.isGoogleAuthUrl("https://drive.google.com/"))
    assertFalse(com.example.browser.isGoogleAuthUrl("https://www.xbox.com/play"))

    assertEquals(
      com.example.model.UserAgentMode.DESKTOP_CHROME,
      com.example.browser.resolveEffectiveUserAgentForUrl(
        "https://www.xbox.com/play",
        com.example.model.UserAgentMode.DESKTOP_CHROME
      )
    )
    assertEquals(
      com.example.model.UserAgentMode.CHROME_OS,
      com.example.browser.resolveEffectiveUserAgentForUrl(
        "https://play.geforcenow.com",
        com.example.model.UserAgentMode.CHROME_OS
      )
    )
  }

  @Test
  fun `test BookmarkManager add, normalize, update, persist, and remove bookmarks`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = com.example.model.BookmarkManager(context)
    manager.clearAllBookmarks()
    assertTrue(manager.bookmarks.value.isEmpty())

    // Add bookmark with explicit name and preferred UA
    val saved = manager.addBookmark(
      url = "pokefableonline.com",
      title = "PokéFable",
      preferredUa = com.example.model.UserAgentMode.DESKTOP_CHROME
    )
    assertNotNull(saved)
    assertEquals("https://pokefableonline.com", saved!!.url)
    assertEquals("PokéFable", saved.title)
    assertTrue(manager.isBookmarked("https://www.pokefableonline.com/"))

    // Updating same URL with different trailing slash / www updates existing rather than duplicating
    val updatedDup = manager.addBookmark(
      url = "https://www.pokefableonline.com/",
      title = "PokéFable Online",
      preferredUa = com.example.model.UserAgentMode.MOBILE
    )
    assertNotNull(updatedDup)
    assertEquals(1, manager.bookmarks.value.size)
    assertEquals("PokéFable Online", manager.bookmarks.value.first().title)
    assertEquals(com.example.model.UserAgentMode.MOBILE, manager.bookmarks.value.first().preferredUa)

    // Add a second bookmark with empty title -> derives clean domain title
    val second = manager.addBookmark(
      url = "https://krunker.io/?game=123",
      title = "",
      preferredUa = com.example.model.UserAgentMode.DESKTOP_CHROME
    )
    assertNotNull(second)
    assertEquals("krunker.io", second!!.title)
    assertEquals(2, manager.bookmarks.value.size)

    // Verify persistence across a new BookmarkManager instance
    val reloadedManager = com.example.model.BookmarkManager(context)
    assertEquals(2, reloadedManager.bookmarks.value.size)
    assertTrue(reloadedManager.isBookmarked("https://krunker.io/?game=123"))

    // Edit bookmark
    reloadedManager.updateBookmark(
      id = second.id,
      newTitle = "Krunker Arena",
      newUrl = "https://krunker.io",
      newUa = com.example.model.UserAgentMode.CHROME_OS
    )
    val edited = reloadedManager.findByUrl("https://krunker.io")
    assertNotNull(edited)
    assertEquals("Krunker Arena", edited!!.title)
    assertEquals(com.example.model.UserAgentMode.CHROME_OS, edited.preferredUa)

    // Toggle removes existing bookmark
    assertFalse(reloadedManager.toggleBookmark("https://krunker.io"))
    assertFalse(reloadedManager.isBookmarked("https://krunker.io"))
    assertEquals(1, reloadedManager.bookmarks.value.size)

    reloadedManager.clearAllBookmarks()
    assertTrue(reloadedManager.bookmarks.value.isEmpty())
  }

  @Test
  fun `test GamingWebClient doUpdateVisitedHistory keeps live webState url updated across navigation`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val adBlockManager = com.example.browser.AdBlockManager(context)
    val cacheManager = com.example.browser.GameAssetCacheManager(context)
    val client = com.example.browser.GamingWebClient(
      adBlockManager = adBlockManager,
      gameAssetCacheManager = cacheManager,
      onCustomViewChanged = { _, _ -> }
    )

    // Initial search page load
    client.webViewClient.onPageStarted(null, "https://www.google.com/search?q=pokecatch", null)
    assertEquals("https://www.google.com/search?q=pokecatch", client.webState.value.url)

    // User clicks search result or SPA navigates -> doUpdateVisitedHistory updates webState.url
    client.webViewClient.doUpdateVisitedHistory(null, "https://pokecatch-online.netlify.app/#", false)
    assertEquals("https://pokecatch-online.netlify.app/#", client.webState.value.url)

    // Blank / about:blank should not overwrite valid current URL
    client.webViewClient.doUpdateVisitedHistory(null, "about:blank", false)
    assertEquals("https://pokecatch-online.netlify.app/#", client.webState.value.url)
  }

  @Test
  fun `test BookmarkManager pinning, folders, reordering, sorting, and legacy JSON compatibility`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // Write legacy bookmark JSON without category or isPinned fields
    val prefs = context.getSharedPreferences("webcade_bookmarks_pref", Context.MODE_PRIVATE)
    val legacyJson = """
      [
        {
          "id": "legacy-1",
          "title": "Legacy Site",
          "url": "https://pokebonk.com",
          "preferredUa": "MOBILE",
          "createdAt": 1700000000000
        }
      ]
    """.trimIndent()
    prefs.edit().putString("saved_bookmarks_v1", legacyJson).commit()

    val manager = com.example.model.BookmarkManager(context)
    assertEquals(1, manager.bookmarks.value.size)
    val migrated = manager.bookmarks.value.first()
    assertEquals(com.example.model.BookmarkManager.DEFAULT_CATEGORY, migrated.category)
    assertFalse(migrated.isPinned)

    // Add categorized bookmarks
    val xbox = manager.addBookmark(
      url = "https://www.xbox.com/play",
      title = "Xbox Cloud",
      preferredUa = com.example.model.UserAgentMode.DESKTOP_CHROME,
      category = "Cloud",
      isPinned = false
    )!!
    val krunker = manager.addBookmark(
      url = "https://krunker.io",
      title = "Alpha Krunker",
      preferredUa = com.example.model.UserAgentMode.DESKTOP_CHROME,
      category = "Games",
      isPinned = false
    )!!

    // Pin Xbox Cloud -> should jump ahead of unpinned bookmarks
    assertTrue(manager.togglePinBookmark(xbox.id))
    assertEquals(xbox.id, manager.bookmarks.value.first().id)
    assertTrue(manager.bookmarks.value.first().isPinned)

    // Pin Legacy Site -> pinned list has [Legacy Site, Xbox Cloud]
    assertTrue(manager.togglePinBookmark(migrated.id))
    assertEquals(listOf(migrated.id, xbox.id, krunker.id), manager.bookmarks.value.map { it.id })

    // Reorder within pinned group (move Xbox Cloud up)
    assertTrue(manager.moveBookmark(xbox.id, moveUp = true))
    assertEquals(listOf(xbox.id, migrated.id, krunker.id), manager.bookmarks.value.map { it.id })

    // Reassign folder
    assertTrue(manager.setBookmarkCategory(migrated.id, "MMO"))
    assertEquals("MMO", manager.findByUrl("https://pokebonk.com")?.category)

    // Sort alphabetically keeps pinned items ahead of unpinned items
    manager.sortBookmarksAlphabetically()
    val sortedIds = manager.bookmarks.value.map { it.title }
    assertEquals(listOf("Legacy Site", "Xbox Cloud", "Alpha Krunker"), sortedIds)

    // Reload from SharedPreferences to verify full persistence
    val reloaded = com.example.model.BookmarkManager(context)
    assertEquals(listOf("Legacy Site", "Xbox Cloud", "Alpha Krunker"), reloaded.bookmarks.value.map { it.title })
    assertEquals("MMO", reloaded.findByUrl("https://pokebonk.com")?.category)
    assertTrue(reloaded.findByUrl("https://pokebonk.com")?.isPinned == true)

    reloaded.clearAllBookmarks()
  }

  @Test
  fun `test BrowserSettingsManager pull to refresh defaults on and persists toggles`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = context.getSharedPreferences("webcade_browser_settings_pref", Context.MODE_PRIVATE)
    prefs.edit().clear().commit()

    val manager = com.example.browser.BrowserSettingsManager(context)
    assertTrue(manager.isPullToRefreshEnabled.value)

    assertFalse(manager.togglePullToRefresh())
    assertFalse(manager.isPullToRefreshEnabled.value)

    val reloaded = com.example.browser.BrowserSettingsManager(context)
    assertFalse(reloaded.isPullToRefreshEnabled.value)

    reloaded.setPullToRefreshEnabled(true)
    assertTrue(reloaded.isPullToRefreshEnabled.value)
  }

  @Test
  fun `test PullToRefreshWebContainer triggers refresh on downward pull and respects disabled state`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val childView = android.view.View(context).apply {
      layout(0, 0, 1080, 1920)
    }
    val container = com.example.browser.PullToRefreshWebContainer(context, childView).apply {
      layout(0, 0, 1080, 1920)
    }

    var refreshCount = 0
    var latestProgress = 0f
    container.onRefreshTriggered = { refreshCount++ }
    container.onPullStateChange = { progress, _ -> latestProgress = progress }

    fun dispatchGesture(downY: Float, moveY: Float, upY: Float) {
      val down = android.view.MotionEvent.obtain(0L, 0L, android.view.MotionEvent.ACTION_DOWN, 540f, downY, 0)
      val interceptedDown = container.onInterceptTouchEvent(down)
      val move = android.view.MotionEvent.obtain(0L, 16L, android.view.MotionEvent.ACTION_MOVE, 540f, moveY, 0)
      val interceptedMove = container.onInterceptTouchEvent(move)
      if (interceptedDown || interceptedMove) {
        val pullMove = android.view.MotionEvent.obtain(0L, 32L, android.view.MotionEvent.ACTION_MOVE, 540f, upY, 0)
        container.onTouchEvent(pullMove)
        pullMove.recycle()
        val up = android.view.MotionEvent.obtain(0L, 48L, android.view.MotionEvent.ACTION_UP, 540f, upY, 0)
        container.onTouchEvent(up)
        up.recycle()
      }
      down.recycle()
      move.recycle()
    }

    // 1. Enabled + large downward pull from top triggers refresh
    container.isPullToRefreshEnabled = true
    dispatchGesture(downY = 100f, moveY = 220f, upY = 480f)
    assertEquals(1, refreshCount)

    // 2. Small pull below threshold does NOT trigger refresh
    dispatchGesture(downY = 100f, moveY = 170f, upY = 190f)
    assertEquals(1, refreshCount)
    assertEquals(0f, latestProgress, 0.001f)

    // 3. Disabled in Quick Settings prevents interception and refresh
    container.isPullToRefreshEnabled = false
    dispatchGesture(downY = 100f, moveY = 220f, upY = 520f)
    assertEquals(1, refreshCount)
  }
}


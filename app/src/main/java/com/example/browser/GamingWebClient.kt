package com.example.browser

import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.util.Collections
import com.example.model.UserAgentMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WebState(
    val url: String = "",
    val title: String = "",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isFullscreenCustomView: Boolean = false,
    val error: String? = null
)

class GamingWebClient(
    val adBlockManager: AdBlockManager,
    val gameAssetCacheManager: GameAssetCacheManager,
    private val onCustomViewChanged: (View?, WebChromeClient.CustomViewCallback?) -> Unit,
    private val onUnresolvableUrl: (failingUrl: String) -> Boolean = { false }
) {
    private val _webState = MutableStateFlow(WebState())
    val webState: StateFlow<WebState> = _webState.asStateFlow()

    @Volatile
    var desiredUserAgentMode: UserAgentMode = UserAgentMode.DESKTOP_CHROME
        private set

    @Volatile
    private var activeEffectiveUserAgentMode: UserAgentMode? = null

    private val authFallbackReloadedUrls = Collections.synchronizedSet(mutableSetOf<String>())

    fun syncUserAgentState(desired: UserAgentMode, active: UserAgentMode) {
        desiredUserAgentMode = desired
        activeEffectiveUserAgentMode = active
    }

    val webViewClient = object : WebViewClient() {
        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            super.onPageStarted(view, url, favicon)
            if (view != null && !url.isNullOrBlank()) {
                val isAuth = isGoogleAuthUrl(url)
                val targetMode = resolveEffectiveUserAgentForUrl(url, desiredUserAgentMode)
                val currentEffective = activeEffectiveUserAgentMode ?: desiredUserAgentMode
                if (targetMode != currentEffective) {
                    activeEffectiveUserAgentMode = targetMode
                    applyBrowserIdentityAndAuthSettings(view.context, view.settings, targetMode)
                    if (isAuth && authFallbackReloadedUrls.add(url)) {
                        view.post {
                            try {
                                view.stopLoading()
                                view.loadUrl(url)
                            } catch (_: Throwable) {}
                        }
                        return
                    }
                }
                if (!isAuth) {
                    authFallbackReloadedUrls.clear()
                }
            }
            // Immediately whitelist game's root host so its assets & sockets load without delay
            adBlockManager.setCurrentGameHost(url)
            _webState.value = _webState.value.copy(
                url = url ?: "",
                isLoading = true,
                error = null,
                canGoBack = view?.canGoBack() ?: false,
                canGoForward = view?.canGoForward() ?: false
            )
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            adBlockManager.setCurrentGameHost(url)
            _webState.value = _webState.value.copy(
                url = url ?: "",
                title = view?.title ?: "",
                isLoading = false,
                canGoBack = view?.canGoBack() ?: false,
                canGoForward = view?.canGoForward() ?: false
            )
            // Flush session cookies to persistent storage
            try {
                CookieManager.getInstance().flush()
            } catch (_: Exception) {}

            // Leave Google Sign-In / Auth pages completely untouched by game JS instrumentation
            if (!isGoogleAuthUrl(url)) {
                // Inject connection resilience & audio unlock bridge
                view?.evaluateJavascript(ConnectionResilienceBridge.CONNECTION_RESILIENCE_SCRIPT, null)
                // Inject virtual gamepad bridge into DOM
                view?.evaluateJavascript(VirtualGamepadBridge.INJECTION_SCRIPT, null)
                // Inject keyboard & mouse emulation bridge into DOM
                view?.evaluateJavascript(com.example.gamepad.GamepadEmulationEngine.KBM_INJECTION_SCRIPT, null)
                // Inject ad-blocker cosmetic rule when ad-blocker is enabled
                if (adBlockManager.isAdBlockerEnabled.value) {
                    view?.evaluateJavascript(AdBlockManager.COSMETIC_AD_BLOCK_SCRIPT, null)
                }
            }
        }

        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
            super.doUpdateVisitedHistory(view, url, isReload)
            if (!url.isNullOrBlank() && url != "about:blank") {
                adBlockManager.setCurrentGameHost(url)
                _webState.value = _webState.value.copy(
                    url = url,
                    title = view?.title?.takeIf { it.isNotBlank() } ?: _webState.value.title,
                    canGoBack = view?.canGoBack() ?: _webState.value.canGoBack,
                    canGoForward = view?.canGoForward() ?: _webState.value.canGoForward
                )
            }
        }

        override fun shouldInterceptRequest(
            view: WebView?,
            request: WebResourceRequest?
        ): WebResourceResponse? {
            try {
                val uri = request?.url ?: return null
                if (adBlockManager.shouldBlock(uri)) {
                    return WebResourceResponse(
                        "text/plain",
                        "UTF-8",
                        ByteArrayInputStream(ByteArray(0))
                    )
                }
                if (request != null) {
                    val cached = gameAssetCacheManager.shouldInterceptRequest(request)
                    if (cached != null) {
                        return cached
                    }
                }
            } catch (_: Throwable) {
                return null
            }
            return super.shouldInterceptRequest(view, request)
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            super.onReceivedError(view, request, error)
            if (request?.isForMainFrame == true) {
                val errorCode = error?.errorCode
                val description = error?.description?.toString() ?: ""
                val failingUrl = request.url?.toString() ?: ""

                if (GamingWebClient.isIncorrectUrlError(errorCode, description) && onUnresolvableUrl(failingUrl)) {
                    return
                }
                _webState.value = _webState.value.copy(
                    isLoading = false,
                    error = error?.description?.toString() ?: "Network connection issue"
                )
            }
        }

        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            val uri = request?.url ?: return false
            val scheme = uri.scheme?.lowercase() ?: ""
            // Allow standard http and https gaming links
            if (scheme == "http" || scheme == "https") {
                val isMainFrame = request.isForMainFrame
                if (isMainFrame && view != null) {
                    val targetUrl = uri.toString()
                    val targetMode = resolveEffectiveUserAgentForUrl(targetUrl, desiredUserAgentMode)
                    val currentEffective = activeEffectiveUserAgentMode ?: desiredUserAgentMode
                    if (targetMode != currentEffective) {
                        activeEffectiveUserAgentMode = targetMode
                        applyBrowserIdentityAndAuthSettings(view.context, view.settings, targetMode)
                        if (request.method.equals("GET", ignoreCase = true)) {
                            view.post {
                                try {
                                    view.loadUrl(targetUrl)
                                } catch (_: Throwable) {}
                            }
                            return true
                        }
                    }
                }
                return false
            }
            // Block or ignore external non-web schemes to maintain locked-in gaming fullscreen
            return true
        }
    }

    val webChromeClient = object : WebChromeClient() {
        private var customViewCallback: CustomViewCallback? = null

        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            super.onProgressChanged(view, newProgress)
            _webState.value = _webState.value.copy(
                progress = newProgress,
                isLoading = newProgress < 100
            )
        }

        override fun onReceivedTitle(view: WebView?, title: String?) {
            super.onReceivedTitle(view, title)
            if (!title.isNullOrBlank()) {
                _webState.value = _webState.value.copy(title = title)
            }
        }

        override fun onPermissionRequest(request: PermissionRequest?) {
            if (request == null) return
            // Cloud gaming platforms require audio capture for microphone voice chat and video capture
            val requestedResources = request.resources
            request.grant(requestedResources)
        }

        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
            try {
                if (customViewCallback != null) {
                    callback?.onCustomViewHidden()
                    return
                }
                customViewCallback = callback
                (view?.parent as? android.view.ViewGroup)?.removeView(view)
                _webState.value = _webState.value.copy(isFullscreenCustomView = true)
                onCustomViewChanged(view, callback)
            } catch (_: Exception) {
                try { callback?.onCustomViewHidden() } catch (_: Exception) {}
            }
        }

        override fun onHideCustomView() {
            try {
                customViewCallback?.onCustomViewHidden()
                customViewCallback = null
                _webState.value = _webState.value.copy(isFullscreenCustomView = false)
                onCustomViewChanged(null, null)
            } catch (_: Exception) {}
        }
    }

    fun hideCustomView() {
        webChromeClient.onHideCustomView()
    }

    companion object {
        fun isIncorrectUrlError(errorCode: Int?, description: String?): Boolean {
            val desc = description ?: ""
            return errorCode == WebViewClient.ERROR_HOST_LOOKUP ||
                errorCode == WebViewClient.ERROR_BAD_URL ||
                errorCode == WebViewClient.ERROR_UNSUPPORTED_SCHEME ||
                desc.contains("ERR_NAME_NOT_RESOLVED", ignoreCase = true) ||
                desc.contains("ERR_INVALID_URL", ignoreCase = true) ||
                desc.contains("ERR_NAME_RESOLUTION_FAILED", ignoreCase = true)
        }
    }
}

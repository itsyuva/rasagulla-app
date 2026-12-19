package com.example

import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.repository.RasagullaRepository
import com.example.ui.app.RasagullaApp
import com.example.ui.components.SpriteSheetCache
import com.example.ui.theme.RasagullaTheme
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : ComponentActivity() {
    companion object {
        private val coilInitialized = AtomicBoolean(false)
        internal val RELEASE_NOTE_MARKDOWN_REGEX = Regex("""[#*_`>~]+""")
        internal val RELEASE_NOTE_NEWLINES_REGEX = Regex("""\n{3,}""")

        private fun ensureCoilInitialized(appContext: Context) {
            if (!coilInitialized.compareAndSet(false, true)) return
            val coilClient = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(18, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .addInterceptor { chain ->
                    val original = chain.request()
                    val host = original.url.host.lowercase()
                    val isTmdbHost = host.contains("tmdb.org") || host.contains("themoviedb.org")
                    val builder = original.newBuilder()
                        .header("User-Agent", RasagullaRepository.USER_AGENT)
                        .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
                    if (!isTmdbHost) {
                        val referer = when {
                            host.contains("tamildhool") -> "https://www.tamildhool.tech/"
                            host.contains("tamilsiragu") -> "https://tamilsiragu.com/"
                            host.contains("1tamilcrow") || host.contains("tamilcrow") -> "https://www.1tamilcrow.net/"
                            host.contains("movierulz") -> "https://www.5movierulz.mortgage/"
                            host.contains("arivumani") -> "https://arivumani.net/"
                            host.contains("tamilgun") -> "https://tamilgun.now/"
                            else -> "${original.url.scheme}://${original.url.host}/"
                        }
                        builder.header("Referer", referer)
                    }
                    chain.proceed(builder.build())
                }
                .build()

            val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memPercent = if (am?.isLowRamDevice == true || Runtime.getRuntime().maxMemory() <= 256L * 1024L * 1024L) {
                0.10
            } else {
                0.14
            }

            Coil.setImageLoader(
                ImageLoader.Builder(appContext)
                    .okHttpClient(coilClient)
                    .memoryCache { MemoryCache.Builder(appContext).maxSizePercent(memPercent).build() }
                    .diskCache { DiskCache.Builder().directory(File(appContext.cacheDir, "image_cache")).maxSizeBytes(48L * 1024L * 1024L).build() }
                    .respectCacheHeaders(false)
                    .crossfade(180)
                    .build()
            )
        }

        internal fun isPlayerBackKeyCode(keyCode: Int): Boolean =
            keyCode == KeyEvent.KEYCODE_BACK ||
                keyCode == KeyEvent.KEYCODE_ESCAPE ||
                keyCode == KeyEvent.KEYCODE_BUTTON_B

        /**
         * Pure state-machine for Android TV hardware Back interception before WebView/child dispatch.
         * Returns Pair(consumedEvent, nextConsumedDownState).
         */
        internal fun handlePlayerBackDispatch(
            keyCode: Int,
            action: Int,
            repeatCount: Int,
            consumedDown: Boolean,
            handler: (() -> Boolean)?
        ): Pair<Boolean, Boolean> {
            if (!isPlayerBackKeyCode(keyCode) || handler == null) return false to consumedDown
            return when (action) {
                KeyEvent.ACTION_DOWN -> when {
                    repeatCount == 0 && handler.invoke() -> true to true
                    consumedDown -> true to true
                    else -> false to false
                }
                KeyEvent.ACTION_UP -> if (consumedDown) true to false else false to false
                else -> false to consumedDown
            }
        }
    }

    internal var playerBackKeyHandler: (() -> Boolean)? = null
    private var consumedPlayerBackDown: Boolean = false

    @android.annotation.SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val (consumed, nextDown) = handlePlayerBackDispatch(
            keyCode = event.keyCode,
            action = event.action,
            repeatCount = event.repeatCount,
            consumedDown = consumedPlayerBackDown,
            handler = playerBackKeyHandler
        )
        consumedPlayerBackDown = nextDown
        if (consumed) return true
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        ensureCoilInitialized(applicationContext)
        setContent {
            RasagullaTheme {
                RasagullaApp()
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            runCatching { Coil.imageLoader(applicationContext).memoryCache?.clear() }
        }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL || level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE) {
            SpriteSheetCache.clearCache()
        }
    }
}

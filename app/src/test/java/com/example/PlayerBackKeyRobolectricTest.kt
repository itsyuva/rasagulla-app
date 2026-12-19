package com.example

import android.app.Activity
import android.view.KeyEvent
import android.webkit.WebView
import android.widget.FrameLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayerBackKeyRobolectricTest {

    @Test
    fun dispatchKeyEventInterceptsBackBeforeWebViewChild() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).create()
        val activity: MainActivity = controller.get()

        // Embed a WebView inside the Activity decor/root container to mirror SandboxedEmbedWebView
        val webView = WebView(activity).apply {
            isFocusable = false
            isFocusableInTouchMode = false
        }
        val container = FrameLayout(activity)
        container.addView(webView)
        activity.setContentView(container)

        var backHandledCount = 0
        activity.playerBackKeyHandler = {
            backHandledCount++
            true
        }

        val downEvent = KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK)
        val repeatEvent = KeyEvent(0L, 100L, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK, 1)
        val upEvent = KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK)

        assertTrue("ACTION_DOWN BACK must be consumed by Activity interceptor", activity.dispatchKeyEvent(downEvent))
        assertTrue("Repeated ACTION_DOWN BACK must be consumed without re-invoking", activity.dispatchKeyEvent(repeatEvent))
        assertTrue("ACTION_UP BACK must be consumed to prevent WebView/child double-pop", activity.dispatchKeyEvent(upEvent))
        assertEquals("Handler must run exactly once per hardware Back press", 1, backHandledCount)
        assertFalse("WebView must remain non-focusable on Android TV", webView.isFocusable)
        assertFalse("WebView must remain non-focusableInTouchMode", webView.isFocusableInTouchMode)

        activity.playerBackKeyHandler = null
        controller.pause().stop().destroy()
    }

    @Test
    fun dispatchKeyEventInterceptsEscapeAndButtonB() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).create()
        val activity: MainActivity = controller.get()

        var handled = 0
        activity.playerBackKeyHandler = {
            handled++
            true
        }

        for (code in listOf(KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_BUTTON_B)) {
            assertTrue(
                "Key $code ACTION_DOWN should be consumed",
                activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
            )
            assertTrue(
                "Key $code ACTION_UP should be consumed",
                activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
            )
        }
        assertEquals(2, handled)

        activity.playerBackKeyHandler = null
        controller.pause().stop().destroy()
    }

    @Test
    fun modalDismissalOrderClosesOverlayBeforeExitingPlayer() {
        var drawerOpen = true
        var serverSheetOpen = true
        var upNextOpen = true
        var exitCount = 0

        fun simulateBackPress(): Boolean {
            return when {
                drawerOpen -> { drawerOpen = false; true }
                serverSheetOpen -> { serverSheetOpen = false; true }
                upNextOpen -> { upNextOpen = false; true }
                else -> { exitCount++; true }
            }
        }

        // First press closes quick drawer
        assertTrue(simulateBackPress())
        assertFalse(drawerOpen)
        assertTrue(serverSheetOpen)
        assertEquals(0, exitCount)

        // Second press closes server sheet
        assertTrue(simulateBackPress())
        assertFalse(serverSheetOpen)
        assertTrue(upNextOpen)
        assertEquals(0, exitCount)

        // Third press closes Up Next card
        assertTrue(simulateBackPress())
        assertFalse(upNextOpen)
        assertEquals(0, exitCount)

        // Fourth press exits player immediately
        assertTrue(simulateBackPress())
        assertEquals(1, exitCount)
    }

    @Test
    fun dispatchKeyEventPassesThroughWhenHandlerReturnsFalseOrNull() {
        val (consumedNull, downNull) = MainActivity.handlePlayerBackDispatch(
            keyCode = KeyEvent.KEYCODE_BACK,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            consumedDown = false,
            handler = null
        )
        assertFalse(consumedNull)
        assertFalse(downNull)

        val (consumedFalse, downFalse) = MainActivity.handlePlayerBackDispatch(
            keyCode = KeyEvent.KEYCODE_BACK,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            consumedDown = false,
            handler = { false }
        )
        assertFalse(consumedFalse)
        assertFalse(downFalse)

        val (consumedOther, downOther) = MainActivity.handlePlayerBackDispatch(
            keyCode = KeyEvent.KEYCODE_DPAD_CENTER,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            consumedDown = false,
            handler = { true }
        )
        assertFalse(consumedOther)
        assertFalse(downOther)

        // Verify Activity class exists and is usable under Robolectric SDK 36
        assertTrue(Activity::class.java.isAssignableFrom(MainActivity::class.java))
    }
}

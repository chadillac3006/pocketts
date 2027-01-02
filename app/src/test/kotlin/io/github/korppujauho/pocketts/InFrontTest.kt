package io.github.korppujauho.pocketts

import android.app.NotificationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Private messages come as notifications as soon as the app is left, also for its small stream window. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29]) // Android 10: on 11 Robolectric can't give the activity's display to the test builds' frame log
class InFrontTest {
    @Test
    fun untilTheAppIsLeft() {
        val notifications = RuntimeEnvironment.getApplication().getSystemService(NotificationManager::class.java)
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertTrue(Session.inFront)
        // All that Android says when the app becomes the small window: it's still on screen
        activity.pause()
        assertFalse(Session.inFront)
        assertTrue(Session.foreground)
        ConnectionService.notifyMessage(activity.get(), "Robin", "Psst", "robin=")
        assertEquals(1, notifications.activeNotifications.size)
        activity.resume()
        assertTrue(Session.inFront)
        assertEquals(0, notifications.activeNotifications.size)
        activity.pause().stop().destroy()
    }
}

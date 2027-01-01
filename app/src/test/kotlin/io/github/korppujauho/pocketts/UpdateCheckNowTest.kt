package io.github.korppujauho.pocketts

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** GitHub's answer to "Check for updates now". */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateCheckNowTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)
    private fun release(version: String) = UpdateCheck.Release(version, "https://example.com/$version")

    @After
    fun nothingLeft() {
        UpdateCheck.dismiss(context)
        UpdateCheck.forgetAsked()
    }

    @Test
    fun theSameVersionIsTheNewest() {
        UpdateCheck.answered(prefs, release("0.1.0-test2"), own = "0.1.0-test2")
        assertEquals(UpdateCheck.Asked.NEWEST, UpdateCheck.asked.value)
        assertNull(UpdateCheck.available.value)
        UpdateCheck.forgetAsked()
        assertEquals(UpdateCheck.Asked.NOT, UpdateCheck.asked.value)
    }

    @Test
    fun noAnswerIsSaid() {
        UpdateCheck.answered(prefs, null)
        assertEquals(UpdateCheck.Asked.FAILED, UpdateCheck.asked.value)
        assertFalse("asked again at the next opening", prefs.contains("checked"))
    }

    @Test
    fun aNewerOneIsToldAlsoAfterNotNow() {
        UpdateCheck.answered(prefs, release("0.1.0-test3"), own = "0.1.0-test2")
        UpdateCheck.tell()
        UpdateCheck.dismiss(context)
        assertNull(UpdateCheck.available.value)
        UpdateCheck.answered(prefs, release("0.1.0-test3"), own = "0.1.0-test2")
        assertEquals("0.1.0-test3", UpdateCheck.available.value?.version)
        assertFalse("the window opens", UpdateCheck.told.value)
        assertEquals("the window says it, not the button", UpdateCheck.Asked.NOT, UpdateCheck.asked.value)
        assertTrue(prefs.contains("checked"))
    }
}

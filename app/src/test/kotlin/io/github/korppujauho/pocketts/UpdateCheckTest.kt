package io.github.korppujauho.pocketts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckTest {
    @Test
    fun versions() {
        assertTrue(UpdateCheck.newer("0.2.0", "0.1.0"))
        assertTrue(UpdateCheck.newer("0.10.0", "0.9.2"))
        assertTrue(UpdateCheck.newer("1.0", "0.9.9"))
        assertTrue(UpdateCheck.newer("0.1.1", "0.1.0-debug"))
        assertFalse(UpdateCheck.newer("0.1.0", "0.1.0"))
        assertFalse(UpdateCheck.newer("0.1.0", "0.1.0-debug"))
        assertFalse(UpdateCheck.newer("0.1.0", "0.2.0"))
        assertFalse(UpdateCheck.newer("nonsense", "0.1.0"))
    }

    @Test
    fun testVersions() {
        assertTrue(UpdateCheck.newer("0.1.0-test2", "0.1.0-test1"))
        assertTrue(UpdateCheck.newer("0.1.0-test10", "0.1.0-test9"))
        assertTrue("the version after its tests", UpdateCheck.newer("0.1.0", "0.1.0-test9"))
        assertTrue(UpdateCheck.newer("0.2.0-test1", "0.1.0"))
        assertFalse(UpdateCheck.newer("0.1.0-test1", "0.1.0-test1"))
        assertFalse(UpdateCheck.newer("0.1.0-test9", "0.1.0"))
        assertFalse("a debug build of the same test", UpdateCheck.newer("0.1.0-test1", "0.1.0-test1-debug"))
    }

    @Test
    fun toldOncePerStart() {
        assertFalse(UpdateCheck.told.value)
        UpdateCheck.tell()
        assertTrue(UpdateCheck.told.value)
    }

    @Test
    fun theNewestTeamsheepInGitHubsList() {
        val page = "https://github.com/chadillac3006/pocketts/releases"
        // PocketTS's own versions, which a fork can have too, are higher but not ours
        val found = UpdateCheck.read(
            """[{"tag_name":"v1.11.1","html_url":"$page/tag/v1.11.1"},
               {"tag_name":"teamsheep-v0.1.0-test9","html_url":"$page/tag/teamsheep-v0.1.0-test9"},
               {"tag_name":"teamsheep-v0.1.0-test10","html_url":"$page/tag/teamsheep-v0.1.0-test10"}]""",
        )
        assertEquals(UpdateCheck.Release("0.1.0-test10", "$page/tag/teamsheep-v0.1.0-test10"), found)
        assertNull(UpdateCheck.read("[]"))
        assertNull(UpdateCheck.read("""[{"tag_name":"v1.11.1"}]"""))
        assertEquals("a page elsewhere isn't opened", page, UpdateCheck.read("""[{"tag_name":"teamsheep-v0.1.0","html_url":"https://example.com/"}]""")?.url)
    }
}

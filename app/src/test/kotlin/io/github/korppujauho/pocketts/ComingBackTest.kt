package io.github.korppujauho.pocketts

import io.github.korppujauho.pocketts.proto.ServerModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What a reconnect brings back: our name, and the whisper list. */
class ComingBackTest {
    private fun person(id: Int, name: String, uid: String) = ServerModel.Client(id, channel = 1, nickname = name, uid = uid)

    private val me = person(12, "Jamie1", "jamie=")

    @Test
    fun theNameComesBackWhenTheOldConnectionLeaves() {
        assertEquals("Jamie", Session.nameToTakeBack(listOf(person(5, "Jamie", "jamie=")), me, "Jamie"))
    }

    @Test
    fun nothingToTakeBack() {
        val old = person(5, "Jamie", "jamie=")
        assertNull("someone else with that name", Session.nameToTakeBack(listOf(person(5, "Jamie", "other=")), me, "Jamie"))
        assertNull("we have it already", Session.nameToTakeBack(listOf(old), me.copy(nickname = "Jamie"), "Jamie"))
        assertNull("we are the one leaving", Session.nameToTakeBack(listOf(me), me, "Jamie1"))
        assertNull("not on the server yet", Session.nameToTakeBack(listOf(old), null, "Jamie"))
        assertNull("no one left", Session.nameToTakeBack(emptyList(), me, "Jamie"))
    }

    @Test
    fun theWhisperListFollowsPeople() {
        val list = Session.WhisperWho(people = listOf("robin=", "riley="), channels = listOf(3, 9))
        val before = listOf(me, person(5, "Robin", "robin="), person(6, "Riley", "riley="))
        assertEquals(Session.WhisperList(listOf(5, 6), listOf(3)), list.here(before, setOf(1, 3), ownId = 12))
        // Back after a lost connection: other numbers, and Robin's old one is someone else's now
        val after = listOf(me, person(5, "Sam", "sam="), person(8, "Robin", "robin="))
        assertEquals("Riley isn't back yet", Session.WhisperList(listOf(8), listOf(3, 9)), list.here(after, setOf(1, 3, 9), ownId = 12))
    }
}

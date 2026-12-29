package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.typing.Language
import io.github.dizag.trackpad.core.typing.LayoutId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CurrentComputerTest {
    private val pc = ComputerProfile(HostId("01"), "PC", HostOs.WINDOWS)
    private val store = FakeProfileStore(pc)
    private val told = mutableListOf<ComputerProfile>()
    private val computer = CurrentComputer(store) { told.add(it) }

    private val toPc = LinkState.Connected(pc.id, "PC")
    private val toOther = LinkState.Connected(HostId("02"), "Other")

    @Test
    fun withNoComputerAMacIsAssumed() {
        assertEquals(HostOs.MAC, computer.profile().os)
    }

    @Test
    fun aKnownComputerGivesItsStoredProfile() {
        computer.onState(toPc)
        assertEquals(pc, computer.profile())
        assertTrue(computer.isKnown(pc.id))
    }

    @Test
    fun anUnknownComputerIsTakenForAMac() {
        computer.onState(toOther)
        assertEquals(ComputerProfile(toOther.host, "Other", HostOs.MAC, europeanKeyboard = false), computer.profile())
        assertFalse(computer.isKnown(toOther.host))
    }

    @Test
    fun theStoreIsReadOncePerConnection() {
        computer.onState(toPc)
        repeat(5) { computer.profile() }
        computer.onState(toPc.copy(name = "Renamed"))
        assertEquals(1, store.loads)
        computer.onState(LinkState.Waiting)
        computer.onState(toPc)
        assertEquals(2, store.loads)
    }

    @Test
    fun aLostLinkDropsTheProfile() {
        computer.onState(toPc)
        computer.onState(LinkState.Waiting)
        assertEquals(HostOs.MAC, computer.profile().os)
        computer.onState(toOther)
        assertEquals(toOther.host, computer.profile().id)
        assertEquals(HostOs.MAC, computer.profile().os)
    }

    @Test
    fun anotherComputerWithoutALostLinkDoesNotKeepTheProfile() {
        computer.onState(toPc)
        computer.onState(toOther)
        assertEquals(HostOs.MAC, computer.profile().os)
    }

    @Test
    fun savingTheConnectedComputerTakesEffectAtOnce() {
        computer.onState(toOther)
        val linux = ComputerProfile(toOther.host, "Other", HostOs.LINUX_GNOME)
        computer.save(linux)
        assertEquals(linux, computer.profile())
        assertTrue(computer.isKnown(toOther.host))
        assertEquals(linux, store.profiles[toOther.host])
    }

    @Test
    fun theLanguageOfAStoredComputerIsSaved() {
        computer.onState(toPc)
        computer.saveLanguage(pc.id, Language.BULGARIAN)
        assertEquals(Language.BULGARIAN, computer.profile().current)
        assertEquals(pc.copy(current = Language.BULGARIAN), store.profiles[pc.id])
    }

    /** Typing cut short by a lost link says so only after the computer is gone. */
    @Test
    fun theLanguageOfAComputerThatIsGoneIsStillSaved() {
        computer.onState(toPc)
        computer.onState(LinkState.Waiting)
        computer.saveLanguage(pc.id, Language.BULGARIAN)
        computer.onState(toPc)
        assertEquals(Language.BULGARIAN, computer.profile().current)
    }

    @Test
    fun noProfileIsStoredJustForALanguage() {
        computer.saveLanguage(toOther.host, Language.BULGARIAN)
        computer.onState(toOther)
        computer.saveLanguage(toOther.host, Language.BULGARIAN)
        assertFalse(computer.isKnown(toOther.host))
        assertEquals(setOf(pc.id), store.profiles.keys.toSet())
    }

    @Test
    fun savingAnotherComputerLeavesTheCurrentOne() {
        computer.onState(toPc)
        computer.save(ComputerProfile(toOther.host, "Other", HostOs.LINUX_KDE))
        assertEquals(pc, computer.profile())
        assertEquals(HostOs.LINUX_KDE, store.profiles.getValue(toOther.host).os)
    }

    @Test
    fun theListenerHearsOfAComputerConnectingAndGoing() {
        computer.onState(toPc)
        computer.onState(LinkState.Waiting)
        assertEquals(listOf(HostOs.WINDOWS, HostOs.MAC), told.map { it.os })
    }

    @Test
    fun theListenerHearsOfTheAnswerForTheConnectedComputer() {
        computer.onState(toOther)
        told.clear()
        val linux = ComputerProfile(toOther.host, "Other", HostOs.LINUX_GNOME)
        computer.save(linux)
        assertEquals(listOf(linux), told)
    }

    @Test
    fun theListenerHearsNothingWhileTheProfileInForceStays() {
        computer.onState(toPc)
        told.clear()
        computer.onState(toPc)
        computer.save(pc)
        computer.save(ComputerProfile(toOther.host, "Other", HostOs.LINUX_KDE))
        assertEquals(emptyList<ComputerProfile>(), told)
    }

    @Test
    fun anEditChangesWhatIsStoredNow() {
        computer.onState(toPc)
        computer.saveLanguage(pc.id, Language.BULGARIAN)
        computer.edit(pc.id) { it.copy(os = HostOs.LINUX_KDE) }
        val expected = pc.copy(os = HostOs.LINUX_KDE, current = Language.BULGARIAN)
        assertEquals(expected, computer.profile())
        assertEquals(expected, store.profiles[pc.id])
        assertEquals(expected, told.last())
    }

    @Test
    fun anEditOfAnotherComputerLeavesTheCurrentOne() {
        computer.onState(toOther)
        computer.edit(pc.id) { it.copy(layout = LayoutId.BDS) }
        assertEquals(LayoutId.BDS, store.profiles.getValue(pc.id).layout)
        assertEquals(toOther.host, computer.profile().id)
    }

    @Test
    fun anEditOfAComputerWithoutAProfileStoresNothing() {
        computer.edit(toOther.host) { it.copy(layout = LayoutId.BDS) }
        assertEquals(setOf(pc.id), store.profiles.keys.toSet())
    }

    @Test
    fun anEditOfTheConnectedComputerWithoutAProfileStoresNothing() {
        computer.onState(toOther)
        told.clear()
        computer.edit(toOther.host) { it.copy(layout = LayoutId.BDS) }
        assertFalse(computer.isKnown(toOther.host))
        assertEquals(setOf(pc.id), store.profiles.keys.toSet())
        assertEquals(emptyList<ComputerProfile>(), told)
    }

    @Test
    fun forgettingAnotherComputerLeavesTheCurrentOne() {
        computer.onState(toPc)
        computer.save(ComputerProfile(toOther.host, "Other", HostOs.LINUX_KDE))
        computer.forget(toOther.host)
        assertEquals(setOf(pc.id), store.profiles.keys.toSet())
        assertEquals(pc, computer.profile())
    }

    @Test
    fun forgettingTheConnectedComputerDropsItsProfileAtOnce() {
        computer.onState(toPc)
        told.clear()
        computer.forget(pc.id)
        assertEquals(emptySet<HostId>(), store.profiles.keys.toSet())
        assertEquals(HostOs.MAC, computer.profile().os)
        assertFalse(computer.isKnown(pc.id))
        assertEquals(listOf(computer.profile()), told)
    }

    @Test
    fun aLanguageGuessDoesNotBringAForgottenComputerBack() {
        computer.onState(toPc)
        computer.forget(pc.id)
        computer.saveLanguage(pc.id, Language.BULGARIAN)
        assertEquals(emptySet<HostId>(), store.profiles.keys.toSet())
    }

    @Test
    fun theQuestionAboutAForgottenComputerWaitsForTheNextConnection() {
        val asked = mutableListOf<LinkState.Connected?>()
        val question = FirstConnectQuestion(computer) { asked.add(it) }
        fun state(s: LinkState) {
            computer.onState(s)
            question.onState(s)
        }
        state(toPc)
        computer.forget(pc.id)
        state(toPc)
        assertEquals(emptyList<LinkState.Connected?>(), asked)
        state(LinkState.Waiting)
        state(toPc)
        assertEquals(listOf<LinkState.Connected?>(toPc), asked)
    }

    @Test
    fun theConnectedComputerIsNamed() {
        assertNull(computer.connectedHost)
        computer.onState(toPc)
        assertEquals(pc.id, computer.connectedHost)
        computer.onState(LinkState.Waiting)
        assertNull(computer.connectedHost)
    }

    @Test
    fun noKeysAreExchangedForAComputerNobodyHasNamed() {
        assertEquals(false, CurrentComputer(store).profile().europeanKeyboard)
    }
}

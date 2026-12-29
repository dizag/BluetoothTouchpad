package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkListeners
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.typing.LayoutId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class FirstConnectQuestionTest {
    private val known = ComputerProfile(HostId("01"), "PC", HostOs.WINDOWS)
    private val computer = CurrentComputer(FakeProfileStore(known))
    private val asked = mutableListOf<LinkState.Connected?>()
    private val question = FirstConnectQuestion(computer) { asked.add(it) }

    // As the app does: the computer hears of a state before the question.
    private val link = LinkListeners { listOf(computer, question) }

    private val toKnown = LinkState.Connected(known.id, "PC")
    private val toNew = LinkState.Connected(HostId("02"), "New")
    private val toNewer = LinkState.Connected(HostId("03"), "Newer")

    @Test
    fun anUnknownComputerIsAskedAboutOnce() {
        link.onState(toNew)
        link.onState(toNew)
        assertEquals(listOf<LinkState.Connected?>(toNew), asked)
    }

    @Test
    fun aKnownComputerIsNotAskedAbout() {
        link.onState(toKnown)
        link.onState(LinkState.Waiting)
        assertEquals(emptyList(), asked)
    }

    @Test
    fun aLostLinkWithdrawsTheQuestion() {
        link.onState(toNew)
        link.onState(LinkState.BluetoothOff)
        assertEquals(listOf(toNew, null), asked)
    }

    @Test
    fun anotherComputerReplacesTheQuestion() {
        link.onState(toNew)
        link.onState(toNewer)
        link.onState(toKnown)
        assertEquals(listOf(toNew, toNewer, null), asked)
    }

    @Test
    fun afterDismissingItIsAskedAgainOnlyOnTheNextConnection() {
        link.onState(toNew)
        question.dismiss(toNew.host)
        link.onState(toNew)
        assertEquals(listOf(toNew, null), asked)
        link.onState(LinkState.Waiting)
        link.onState(toNew)
        assertEquals(listOf(toNew, null, toNew), asked)
    }

    @Test
    fun aLateDismissalOfAnEarlierComputerChangesNothing() {
        link.onState(toNew)
        link.onState(toNewer)
        question.dismiss(toNew.host)
        assertEquals(listOf<LinkState.Connected?>(toNew, toNewer), asked)
    }

    @Test
    fun savingAnswersTheQuestion() {
        link.onState(toNew)
        question.save(ComputerProfile(toNew.host, "New", HostOs.LINUX_KDE))
        assertEquals(listOf(toNew, null), asked)
        assertEquals(HostOs.LINUX_KDE, computer.profile().os)
        link.onState(LinkState.Waiting)
        link.onState(toNew)
        assertEquals(listOf(toNew, null), asked)
    }

    @Test
    fun savingAfterTheLinkWentKeepsTheChoiceAndAsksNothing() {
        link.onState(toNew)
        link.onState(LinkState.Waiting)
        question.save(ComputerProfile(toNew.host, "New", HostOs.WINDOWS))
        link.onState(toNew)
        assertNull(asked.last())
        assertEquals(HostOs.WINDOWS, computer.profile().os)
    }

    private fun pickBds() = computer.edit(toNew.host) { it.copy(layout = LayoutId.BDS) }

    @Test
    fun anEditDoesNotAnswerAPendingQuestion() {
        link.onState(toNew)
        pickBds()
        assertFalse(computer.isKnown(toNew.host))
        assertEquals(listOf<LinkState.Connected?>(toNew), asked)
    }

    @Test
    fun anEditAfterADismissalLeavesTheQuestionForTheNextConnection() {
        link.onState(toNew)
        question.dismiss(toNew.host)
        pickBds()
        link.onState(LinkState.Waiting)
        link.onState(toNew)
        assertEquals(listOf(toNew, null, toNew), asked)
    }

    @Test
    fun anEditAfterForgettingLeavesTheQuestionForTheNextConnection() {
        link.onState(toKnown)
        computer.forget(known.id)
        computer.edit(known.id) { it.copy(layout = LayoutId.BDS) }
        link.onState(LinkState.Waiting)
        link.onState(toKnown)
        assertEquals(listOf<LinkState.Connected?>(toKnown), asked)
    }

    @Test
    fun aLayoutPickedAfterTheAnswerKeepsTheAnsweredSystem() {
        link.onState(toNew)
        question.dismiss(toNew.host)
        question.save(ComputerProfile(toNew.host, "New", HostOs.WINDOWS))
        pickBds()
        assertEquals(HostOs.WINDOWS, computer.profile().os)
        assertEquals(LayoutId.BDS, computer.profile().layout)
    }
}

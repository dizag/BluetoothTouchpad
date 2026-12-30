package io.github.dizag.trackpad.storage

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JsonProfileStoreTest {
    private val root = Files.createTempDirectory("profiles").toFile()
    private val directory = File(root, "computers")
    private val reports = mutableListOf<String>()

    private val mac = ComputerProfile(HostId("AA:BB:CC:00:11:22"), "Mac", HostOs.MAC)
    private val pc = ComputerProfile(HostId("AA:BB:CC:00:11:33"), "PC", HostOs.WINDOWS)

    /** A new store over the same directory is what the next process sees. */
    private fun store() = JsonProfileStore(directory, reports::add)

    private fun files() = directory.listFiles().orEmpty().map { it.name }.sorted()

    @AfterTest
    fun cleanUp() {
        root.deleteRecursively()
    }

    @Test
    fun withNothingStoredThereIsNoProfile() {
        assertNull(store().load(mac.id))
        assertEquals(emptyList(), store().all())
    }

    @Test
    fun aSavedProfileIsReadByTheNextProcess() {
        store().save(mac)
        store().save(pc)
        assertEquals(mac, store().load(mac.id))
        assertEquals(setOf(mac, pc), store().all().toSet())
        assertEquals(emptyList(), reports)
    }

    @Test
    fun eachComputerHasOneSafelyNamedFile() {
        store().save(mac)
        store().save(mac.copy(os = HostOs.LINUX_KDE))
        store().save(pc)
        assertEquals(listOf("AA_BB_CC_00_11_22.json", "AA_BB_CC_00_11_33.json"), files())
        assertEquals(HostOs.LINUX_KDE, store().load(mac.id)?.os)
    }

    @Test
    fun anAddressCannotLeaveTheDirectory() {
        val odd = ComputerProfile(HostId("../../x"), "Odd", HostOs.MAC)
        store().save(odd)
        assertEquals(listOf("computers"), root.list().orEmpty().toList())
        assertEquals(odd, store().load(odd.id))
    }

    @Test
    fun aBrokenFileLosesOnlyItsOwnProfile() {
        store().save(mac)
        store().save(pc)
        File(directory, "AA_BB_CC_00_11_22.json").writeText("{\"id\":")
        assertNull(store().load(mac.id))
        assertEquals(listOf(pc), store().all())
    }

    @Test
    fun aHalfWrittenTemporaryFileIsNotAProfile() {
        store().save(mac)
        File(directory, "AA_BB_CC_00_11_33.json.tmp").writeText("{")
        assertEquals(listOf(mac), store().all())
    }

    @Test
    fun aFailedWriteIsReportedAndDoesNotCrash() {
        // A file where the directory should be: nothing can be written.
        directory.writeText("in the way")
        store().save(mac)
        assertNull(store().load(mac.id))
        assertEquals(emptyList(), store().all())
        assertEquals(listOf("Computer not saved: FileNotFoundException"), reports)
    }

    @Test
    fun aFailedReplacementIsReportedAndKeepsNoTemporaryFile() {
        // A directory where the file should be: the rename cannot happen.
        assertTrue(File(directory, "AA_BB_CC_00_11_22.json/inside").mkdirs())
        store().save(mac)
        assertEquals(listOf("AA_BB_CC_00_11_22.json"), files())
        assertEquals(listOf("Computer not saved: the old file was not replaced"), reports)
    }

    @Test
    fun aForgottenProfileIsGoneAndTheOthersStay() {
        store().save(mac)
        store().save(pc)
        store().forget(mac.id)
        assertNull(store().load(mac.id))
        assertEquals(listOf(pc), store().all())
    }

    @Test
    fun forgettingWhatIsNotStoredDoesNothing() {
        store().forget(mac.id)
        store().save(pc)
        store().forget(mac.id)
        assertEquals(listOf(pc), store().all())
    }
}

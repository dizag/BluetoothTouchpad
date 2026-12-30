package io.github.dizag.trackpad.storage

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.ProfileJson
import io.github.dizag.trackpad.core.profile.ProfileStore
import java.io.File
import java.io.IOException

/**
 * One file per computer in [directory], so that a broken one loses only itself. [report] gets
 * the writes that failed, never the name or the address of a computer.
 */
class JsonProfileStore(
    private val directory: File,
    private val report: (String) -> Unit,
) : ProfileStore {
    override fun load(id: HostId): ComputerProfile? = read(file(id))?.takeIf { it.id == id }

    /** A write that fails leaves what was stored before. */
    override fun save(p: ComputerProfile) {
        val target = file(p.id)
        val temporary = File(directory, target.name + TEMPORARY)
        try {
            directory.mkdirs()
            temporary.writeText(ProfileJson.encode(p))
            // Replaces the old file in one step: there is never half a profile under its name.
            if (!temporary.renameTo(target)) report("$NOT_SAVED: the old file was not replaced")
        } catch (e: IOException) {
            // Nothing more to do: the computer is asked about again next time.
            report("$NOT_SAVED: ${e.javaClass.simpleName}")
        } finally {
            temporary.delete()
        }
    }

    override fun all(): List<ComputerProfile> = directory.listFiles().orEmpty()
        .filter { it.name.endsWith(SUFFIX) }
        .mapNotNull(::read)

    override fun forget(id: HostId) {
        file(id).delete()
    }

    private fun file(id: HostId) = File(directory, id.address.replace(UNSAFE, "_") + SUFFIX)

    private fun read(file: File): ComputerProfile? = try {
        ProfileJson.decode(file.readText())
    } catch (_: IOException) {
        null
    }

    private companion object {
        const val NOT_SAVED = "Computer not saved"
        const val SUFFIX = ".json"
        const val TEMPORARY = ".tmp"
        val UNSAFE = Regex("[^A-Za-z0-9]")
    }
}

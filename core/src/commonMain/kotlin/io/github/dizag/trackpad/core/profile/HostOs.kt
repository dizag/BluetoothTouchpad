package io.github.dizag.trackpad.core.profile

/** The system of a computer, as far as its shortcuts differ. */
enum class HostOs {
    MAC, WINDOWS, LINUX_GNOME, LINUX_KDE, ANDROID_TV;

    companion object {
        /** What a computer that nothing is known about is taken for, and what is shown before there is any. */
        val ASSUMED = MAC
    }
}

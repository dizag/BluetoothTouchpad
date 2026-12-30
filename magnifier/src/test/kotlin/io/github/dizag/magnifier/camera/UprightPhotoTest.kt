package io.github.dizag.magnifier.camera

import androidx.camera.core.ImageProxy
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UprightPhotoTest {
    private val asked = mutableListOf<String>()
    private val reports = mutableListOf<String>()

    /** A photo that cannot be unpacked because of [failure]. */
    private fun photo(failure: Throwable) = Proxy.newProxyInstance(
        javaClass.classLoader,
        arrayOf(ImageProxy::class.java),
    ) { _, method, _ ->
        asked += method.name
        if (method.name == "toBitmap") throw failure
        null
    } as ImageProxy

    @Test
    fun tooLittleMemoryGivesNoPhotoAndLetsTheImageGo() {
        assertNull(photo(OutOfMemoryError("private")).unpacked { reports += it })
        assertEquals(listOf("toBitmap", "close"), asked)
        assertEquals(listOf("The photo was not unpacked: OutOfMemoryError"), reports)
    }

    @Test
    fun aBrokenImageGivesNoPhotoAndIsLetGo() {
        assertNull(photo(IllegalArgumentException("private")).unpacked { reports += it })
        assertEquals(listOf("toBitmap", "close"), asked)
        assertEquals(listOf("The photo was not unpacked: IllegalArgumentException"), reports)
    }
}

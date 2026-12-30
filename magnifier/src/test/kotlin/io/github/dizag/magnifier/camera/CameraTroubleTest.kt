package io.github.dizag.magnifier.camera

import androidx.camera.core.CameraState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CameraTroubleTest {
    @Test
    fun aCameraHeldByAnotherAppIsInUse() {
        assertEquals(CameraTrouble.IN_USE, troubleOf(CameraState.ERROR_CAMERA_IN_USE))
        assertEquals(CameraTrouble.IN_USE, troubleOf(CameraState.ERROR_MAX_CAMERAS_IN_USE))
    }

    @Test
    fun aCameraTakenOutIsNoCamera() {
        assertEquals(CameraTrouble.NO_CAMERA, troubleOf(CameraState.ERROR_CAMERA_REMOVED))
    }

    @Test
    fun whatTheCameraRepairsByItselfIsNoTrouble() {
        assertNull(troubleOf(CameraState.ERROR_OTHER_RECOVERABLE_ERROR))
    }

    @Test
    fun allElseHasFailed() {
        val rest = listOf(
            CameraState.ERROR_STREAM_CONFIG,
            CameraState.ERROR_CAMERA_DISABLED,
            CameraState.ERROR_CAMERA_FATAL_ERROR,
            CameraState.ERROR_DO_NOT_DISTURB_MODE_ENABLED,
            999,
        )
        rest.forEach { assertEquals(CameraTrouble.FAILED, troubleOf(it), "$it") }
    }
}

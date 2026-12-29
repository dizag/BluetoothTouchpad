package io.github.dizag.trackpad.core.session

import io.github.dizag.trackpad.core.gesture.TouchFrame

/** Takes the touches, on the core thread. */
interface TouchReceiver {
    fun onTouch(f: TouchFrame)

    fun onTouchCancelled()
}

package io.github.dizag.magnifier

import android.app.Application

/** Holds the parts that outlive every screen. */
class MagnifierApp : Application() {
    val parts by lazy { MagnifierParts(this) }
}

package io.github.dizag.trackpad.ui.panel

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout

/** The place beside the strip: shows exactly one of its children. */
class PanelHost(context: Context, attrs: AttributeSet?) : FrameLayout(context, attrs) {
    fun show(panel: View) {
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            child.visibility = if (child === panel) VISIBLE else GONE
        }
    }
}

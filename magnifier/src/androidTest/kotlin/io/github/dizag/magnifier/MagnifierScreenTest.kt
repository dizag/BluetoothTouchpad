package io.github.dizag.magnifier

import android.graphics.Rect
import android.os.Build
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.ScrollView
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.dizag.magnifier.core.text.ReadingLanguage
import io.github.dizag.magnifier.ui.Key
import io.github.dizag.magnifier.ui.Line
import io.github.dizag.magnifier.ui.MagnifierActivity
import io.github.dizag.magnifier.ui.MagnifierView
import io.github.dizag.magnifier.ui.Notice
import io.github.dizag.magnifier.ui.Offer
import io.github.dizag.magnifier.ui.ScreenContent
import io.github.dizag.magnifier.ui.ScreenWishes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** What only a phone knows of the screen: sizes, places and what happens when it is turned. */
@RunWith(AndroidJUnit4::class)
class MagnifierScreenTest {
    private val recipe = (1..60).joinToString("\n") { "Step $it: add two spoons of flour and stir." }
    private val page = ScreenContent(
        showsPage = true,
        text = recipe,
        notice = null,
        torch = Key.HIDDEN,
        capture = Key.HIDDEN,
        newPhoto = Key.ENABLED,
        read = Key.ENABLED,
        readStops = true,
        chosen = null,
        staysAwake = true,
    )

    private object NoWishes : ScreenWishes {
        override fun torch(on: Boolean) = Unit
        override fun capture() = Unit
        override fun readAgain() = Unit
        override fun stop() = Unit
        override fun newPhoto() = Unit
        override fun choose(language: ReadingLanguage?) = Unit
        override fun accept(offer: Offer) = Unit
    }

    /** The layout without an activity, so that no camera and no question about it come in between. */
    private class Drawn {
        private val context = ContextThemeWrapper(ApplicationProvider.getApplicationContext(), R.style.MagnifierTheme)
        val root: View = LayoutInflater.from(context).inflate(R.layout.activity_magnifier, null)
        val view = MagnifierView(root, NoWishes)

        fun show(content: ScreenContent) {
            view.show(content, null)
            val size = context.resources.displayMetrics
            root.measure(exactly(size.widthPixels), exactly(size.heightPixels))
            root.layout(0, 0, size.widthPixels, size.heightPixels)
        }

        fun <V : View> find(id: Int): V = root.findViewById(id)

        private fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
    }

    private fun onMain(block: () -> Unit) = InstrumentationRegistry.getInstrumentation().runOnMainSync(block)

    private fun View.pixels(size: Float, unit: Int) =
        TypedValue.applyDimension(unit, size, resources.displayMetrics)

    @Test
    fun theButtonsAreLargeAndTheTextIsToo() = onMain {
        val drawn = Drawn()
        drawn.show(page.copy(newPhoto = Key.HIDDEN, torch = Key.ENABLED, capture = Key.ENABLED))
        for (id in listOf(R.id.torch, R.id.capture, R.id.read, R.id.language_auto, R.id.language_french)) {
            val button = drawn.find<Button>(id)
            val least = button.pixels(64f, TypedValue.COMPLEX_UNIT_DIP).toInt()
            assertTrue(button.text.toString(), button.width >= least && button.height >= least)
        }
        val text = drawn.find<TextView>(R.id.page_text)
        assertTrue(text.textSize >= text.pixels(22f, TypedValue.COMPLEX_UNIT_SP))
    }

    @Test
    fun textAndNoticesThatArriveDoNotMoveThePlaceOfReading() = onMain {
        val drawn = Drawn()
        drawn.show(page)
        val scroll = drawn.find<ScrollView>(R.id.reading)
        scroll.scrollTo(0, 500)
        val place = drawn.view.reading.place

        drawn.show(page.copy(text = "$recipe\nServe warm.", notice = Notice(listOf(Line(R.string.rest_failed)))))

        assertEquals(500, scroll.scrollY)
        assertEquals(place, drawn.view.reading.place)
    }

    @Test
    fun aNewPageBeginsAtItsTop() = onMain {
        val drawn = Drawn()
        drawn.show(page)
        val scroll = drawn.find<ScrollView>(R.id.reading)
        scroll.scrollTo(0, 500)
        drawn.show(page.copy(text = ""))
        drawn.show(page)
        assertEquals(0, scroll.scrollY)
    }

    @Test
    fun thePictureOfTheCameraKeepsItsSizeWhateverIsShown() = onMain {
        val drawn = Drawn()
        val camera = drawn.find<View>(R.id.camera)
        drawn.show(page)
        val before = camera.width to camera.height
        drawn.show(page.copy(showsPage = false, notice = Notice(listOf(Line(R.string.camera_refused)), Offer.OPEN_SETTINGS)))
        assertEquals(before, camera.width to camera.height)
    }

    @Test
    fun theLanguageInUseIsMarked() = onMain {
        val drawn = Drawn()
        drawn.show(page.copy(chosen = ReadingLanguage.FRENCH))
        assertTrue(drawn.find<View>(R.id.language_french).isSelected)
        assertFalse(drawn.find<View>(R.id.language_auto).isSelected)
    }

    @Test
    fun theScreenOpensAndLivesThroughATurn() {
        ActivityScenario.launch(MagnifierActivity::class.java).use { scenario ->
            scenario.recreate()
            scenario.onActivity { assertNothingUnderTheBars(it.findViewById(R.id.read)) }
        }
    }

    private fun assertNothingUnderTheBars(button: View) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val window = button.rootView
        val taken = button.rootWindowInsets
            .getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        val place = Rect(0, 0, button.width, button.height)
        val corner = IntArray(2).also(button::getLocationInWindow)
        place.offset(corner[0], corner[1])
        assertTrue(place.right <= window.width - taken.right && place.bottom <= window.height - taken.bottom)
    }
}

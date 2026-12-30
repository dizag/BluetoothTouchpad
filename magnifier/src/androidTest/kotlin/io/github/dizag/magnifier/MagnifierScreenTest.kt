package io.github.dizag.magnifier

import android.Manifest
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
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
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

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
    private class Drawn(private val width: Int, private val height: Int, settings: Configuration) {
        private val context = ContextThemeWrapper(app.createConfigurationContext(settings), R.style.MagnifierTheme)
        val root: View = LayoutInflater.from(context).inflate(R.layout.activity_magnifier, null)
        val view = MagnifierView(root, NoWishes)

        fun show(content: ScreenContent) {
            view.show(content, null)
            root.measure(exactly(width), exactly(height))
            root.layout(0, 0, width, height)
        }

        fun <V : View> find(id: Int): V = root.findViewById(id)

        private fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
    }

    /** As the phone is held and set now, with its own size of letters: zero leaves it as it is. */
    private fun drawn() = app.resources.displayMetrics.let {
        Drawn(it.widthPixels, it.heightPixels, Configuration().apply { fontScale = 0f })
    }

    /** A small phone with the largest letters. */
    private fun smallWithLargeLetters(orientation: Int, language: String): Drawn {
        val density = app.resources.displayMetrics.density
        val short = (SMALL_SHORT * density).toInt()
        val long = (SMALL_LONG * density).toInt()
        val settings = Configuration().also {
            it.fontScale = 2f
            it.orientation = orientation
            it.setLocale(Locale.forLanguageTag(language))
        }
        val isUpright = orientation == Configuration.ORIENTATION_PORTRAIT
        return if (isUpright) Drawn(short, long, settings) else Drawn(long, short, settings)
    }

    private fun onMain(block: () -> Unit) = InstrumentationRegistry.getInstrumentation().runOnMainSync(block)

    private fun View.pixels(size: Float, unit: Int) =
        TypedValue.applyDimension(unit, size, resources.displayMetrics)

    @Test
    fun theButtonsAreLargeAndTheTextIsToo() = onMain {
        val drawn = drawn()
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
        val drawn = drawn()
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
        val drawn = drawn()
        drawn.show(page)
        val scroll = drawn.find<ScrollView>(R.id.reading)
        scroll.scrollTo(0, 500)
        drawn.show(page.copy(text = ""))
        drawn.show(page)
        assertEquals(0, scroll.scrollY)
    }

    @Test
    fun thePictureOfTheCameraKeepsItsSizeWhateverIsShown() = onMain {
        val drawn = drawn()
        val camera = drawn.find<View>(R.id.camera)
        drawn.show(page)
        val before = camera.width to camera.height
        drawn.show(page.copy(showsPage = false, notice = Notice(listOf(Line(R.string.camera_refused)), Offer.OPEN_SETTINGS)))
        assertEquals(before, camera.width to camera.height)
    }

    @Test
    fun aNewPhotoIsNeverWhereCaptureWas() = onMain {
        for (torch in listOf(Key.ENABLED, Key.EMPTY)) {
            val drawn = drawn()
            drawn.show(page.copy(showsPage = false, torch = torch, capture = Key.ENABLED, newPhoto = Key.HIDDEN))
            val capture = drawn.find<View>(R.id.capture).place()
            drawn.show(page)
            val newPhoto = drawn.find<View>(R.id.new_photo).place()
            assertFalse("$torch: $newPhoto is over $capture", Rect.intersects(capture, newPhoto))
        }
    }

    private fun View.place() = Rect(left, top, right, bottom)

    @Test
    fun theWordsOnTorchAndCaptureAreWholeWithTheLargestLetters() = onMain {
        for (orientation in listOf(Configuration.ORIENTATION_PORTRAIT, Configuration.ORIENTATION_LANDSCAPE)) {
            for (language in listOf("en", "bg", "fr")) {
                val drawn = smallWithLargeLetters(orientation, language)
                drawn.show(page.copy(showsPage = false, torch = Key.ENABLED, capture = Key.ENABLED, newPhoto = Key.HIDDEN))
                for (id in listOf(R.id.torch, R.id.capture)) {
                    val button = drawn.find<Button>(id)
                    val message = "$language $orientation ${button.text}"
                    assertEquals(message, button.text.length, button.layout.getLineEnd(0))
                }
            }
        }
    }

    @Test
    fun theLanguageInUseIsMarked() = onMain {
        val drawn = drawn()
        drawn.show(page.copy(chosen = ReadingLanguage.FRENCH))
        assertTrue(drawn.find<View>(R.id.language_french).isSelected)
        assertFalse(drawn.find<View>(R.id.language_auto).isSelected)
    }

    @Test
    fun theButtonOfANoticeIsInSightWithTheLargestLetters() = onMain {
        val refused = Notice(listOf(Line(R.string.camera_refused)), Offer.OPEN_SETTINGS)
        val noVoice = Notice(
            listOf(Line(R.string.rest_failed), Line(R.string.no_voice, ReadingLanguage.BULGARIAN)),
            Offer.GET_VOICE,
        )
        for (orientation in listOf(Configuration.ORIENTATION_PORTRAIT, Configuration.ORIENTATION_LANDSCAPE)) {
            for (language in listOf("en", "bg", "fr")) {
                val drawn = smallWithLargeLetters(orientation, language)
                drawn.show(page.copy(showsPage = false, notice = refused))
                assertOfferInSight(drawn.find(R.id.camera_notice), "$language $orientation camera")
                drawn.show(page.copy(notice = noVoice))
                assertOfferInSight(drawn.find(R.id.page_notice), "$language $orientation page")
            }
        }
    }

    private fun assertOfferInSight(notice: View, message: String) {
        val button = notice.findViewById<View>(R.id.notice_offer)
        val seen = Rect()
        assertTrue(message, button.getGlobalVisibleRect(seen))
        assertEquals(message, button.width to button.height, seen.width() to seen.height())
        assertTrue(message, button.height >= button.pixels(64f, TypedValue.COMPLEX_UNIT_DIP).toInt())
    }

    /** Only this screen is turned, and only while it is open: the settings of the phone are left alone. */
    @Test
    fun theScreenLivesThroughATurnWithNothingUnderTheBars() {
        assumeTrue("A large screen is not turned by an app", app.resources.configuration.smallestScreenWidthDp < 600)
        // Without it the question about the camera would lie over the screen.
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .grantRuntimePermission(app.packageName, Manifest.permission.CAMERA)
        ActivityScenario.launch(MagnifierActivity::class.java).use { scenario ->
            scenario.turn(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, Configuration.ORIENTATION_PORTRAIT)
            scenario.onActivity(::assertNothingUnderTheBars)
            scenario.turn(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, Configuration.ORIENTATION_LANDSCAPE)
            scenario.onActivity(::assertNothingUnderTheBars)
        }
    }

    /** Asks for the turn and waits until the new screen is laid out. */
    private fun ActivityScenario<MagnifierActivity>.turn(asked: Int, expected: Int) {
        onActivity { it.requestedOrientation = asked }
        val deadline = SystemClock.uptimeMillis() + TURN_WITHIN_MS
        var isTurned = false
        while (!isTurned && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(100)
            onActivity {
                val isLaidOut = it.findViewById<View>(R.id.magnifier).run { isLaidOut && !isLayoutRequested }
                isTurned = isLaidOut && it.resources.configuration.orientation == expected
            }
        }
        assertTrue("The screen was not turned", isTurned)
    }

    private fun assertNothingUnderTheBars(activity: MagnifierActivity) {
        // Before Android 11 the phone itself keeps the screen away from them.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val window = activity.window.decorView
        val taken = window.rootWindowInsets
            .getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        val free = Rect(taken.left, taken.top, window.width - taken.right, window.height - taken.bottom)
        for (id in listOf(R.id.camera, R.id.capture, R.id.read)) {
            val view = activity.findViewById<View>(id)
            val corner = IntArray(2).also(view::getLocationInWindow)
            val place = Rect(0, 0, view.width, view.height).apply { offset(corner[0], corner[1]) }
            assertTrue("$place is not inside $free", !place.isEmpty && free.contains(place))
        }
    }

    private companion object {
        val app: Context = ApplicationProvider.getApplicationContext()

        /** In dp. */
        const val SMALL_SHORT = 360
        const val SMALL_LONG = 640
        const val TURN_WITHIN_MS = 10_000L
    }
}

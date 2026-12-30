package io.github.dizag.magnifier

import android.Manifest
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.InputDevice
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import androidx.lifecycle.Lifecycle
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
import io.github.dizag.magnifier.ui.SendKey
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
        send = SendKey.SEND,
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
        override fun send(text: String) = Unit
        override fun stopSending() = Unit
        override fun close() = Unit
    }

    /** The layout without an activity, so that no camera and no question about it come in between. */
    private class Drawn(
        private val width: Int,
        private val height: Int,
        settings: Configuration,
        wishes: ScreenWishes = NoWishes,
    ) {
        private val context = ContextThemeWrapper(app.createConfigurationContext(settings), R.style.MagnifierTheme)
        val root: View = LayoutInflater.from(context).inflate(R.layout.activity_magnifier, null)
        val view = MagnifierView(root, wishes)

        fun show(content: ScreenContent, photo: Bitmap? = null) {
            view.show(content, photo)
            root.measure(exactly(width), exactly(height))
            root.layout(0, 0, width, height)
        }

        fun <V : View> find(id: Int): V = root.findViewById(id)

        /** On the whole screen, to compare parts that lie in different groups. */
        fun placeOnScreen(id: Int) = find<View>(id).let { view ->
            Rect(0, 0, view.width, view.height).also { (root as ViewGroup).offsetDescendantRectToMyCoords(view, it) }
        }

        private fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
    }

    /** As the phone is held and set now, with its own size of letters: zero leaves it as it is. */
    private fun drawn(wishes: ScreenWishes = NoWishes) = app.resources.displayMetrics.let {
        Drawn(it.widthPixels, it.heightPixels, Configuration().apply { fontScale = 0f }, wishes)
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
    fun theWayBackIsLargeAndInOnePlaceOverTheCameraAndOverThePage() = onMain {
        var closed = 0
        val drawn = drawn(object : ScreenWishes by NoWishes {
            override fun close() {
                closed++
            }
        })
        val back = drawn.find<View>(R.id.back)
        val places = listOf(true, false).map { showsPage ->
            drawn.show(page.copy(showsPage = showsPage))
            back.performClick()
            back.place()
        }
        val least = back.pixels(64f, TypedValue.COMPLEX_UNIT_DIP).toInt()
        assertTrue("${places[0]}", places[0].width() >= least && places[0].height() >= least)
        assertEquals(places[0], places[1])
        assertEquals(2, closed)
    }

    @Test
    fun theWayBackCoversNoWordsAndNoOtherButton() = onMain {
        val refused = Notice(listOf(Line(R.string.camera_refused)), Offer.OPEN_SETTINGS)
        for (orientation in listOf(Configuration.ORIENTATION_PORTRAIT, Configuration.ORIENTATION_LANDSCAPE)) {
            val drawn = smallWithLargeLetters(orientation, "bg")
            drawn.show(page.copy(showsPage = false, notice = refused, send = SendKey.STOP))
            val overCamera = listOf(R.id.camera_send, R.id.camera_notice).map(drawn::placeOnScreen)
            drawn.show(page)
            val onPage = listOf(R.id.reading, R.id.languages, R.id.send).map(drawn::placeOnScreen)
            val back = drawn.placeOnScreen(R.id.back)
            for (other in overCamera + onPage) {
                assertFalse("$orientation: $back is over $other", Rect.intersects(back, other))
            }
        }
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
        val photo = drawn.find<View>(R.id.photo)
        drawn.show(page.copy(send = SendKey.HIDDEN))
        val before = camera.place() to photo.place()
        val refused = Notice(listOf(Line(R.string.camera_refused)), Offer.OPEN_SETTINGS)
        drawn.show(page.copy(showsPage = false, notice = refused, send = SendKey.HIDDEN))
        assertEquals(before, camera.place() to photo.place())
        for (send in SendKey.entries) {
            for (showsPage in listOf(true, false)) {
                drawn.show(page.copy(showsPage = showsPage, send = send))
                assertEquals("$send $showsPage", before, camera.place() to photo.place())
            }
        }
    }

    @Test
    fun theSendButtonIsWholeAndTheTextStaysReadableWithTheLargestLetters() = onMain {
        for (orientation in listOf(Configuration.ORIENTATION_PORTRAIT, Configuration.ORIENTATION_LANDSCAPE)) {
            for (language in listOf("en", "bg", "fr")) {
                val drawn = smallWithLargeLetters(orientation, language)
                for (key in SendKey.entries - SendKey.HIDDEN) {
                    drawn.show(page.copy(send = key))
                    val message = "$language $orientation $key"
                    val send = drawn.find<Button>(R.id.send)
                    assertTrue(message, send.height >= send.pixels(64f, TypedValue.COMPLEX_UNIT_DIP).toInt())
                    assertEquals(message, send.text.length, send.layout.getLineEnd(send.lineCount - 1))
                    assertTrue(message, send.layout.height <= send.height - send.paddingTop - send.paddingBottom)
                    val line = drawn.find<TextView>(R.id.page_text).lineHeight
                    assertTrue(message, drawn.find<View>(R.id.reading).height >= 2 * line)
                }
            }
        }
    }

    @Test
    fun aScreenReaderTellsTheTwoStopsApart() = onMain {
        val drawn = drawn()
        drawn.show(page.copy(readStops = true, send = SendKey.STOP))
        val reading = drawn.find<Button>(R.id.read).contentDescription
        val sending = drawn.find<Button>(R.id.send).contentDescription
        assertTrue("$reading, $sending", reading != null && sending != null && reading != sending)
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

    private fun emptyPhoto() = Bitmap.createBitmap(300, 400, Bitmap.Config.ARGB_8888)

    private fun ImageView.scale() = FloatArray(9).also(imageMatrix::getValues)[Matrix.MSCALE_X]

    /** Fingers on the whole screen, at parts of the width and in the middle of the height of [view]. */
    private class Fingers(private val root: View, private val view: View) {
        private val corner = Rect().also { (root as ViewGroup).offsetDescendantRectToMyCoords(view, it) }
        private var now = SystemClock.uptimeMillis()

        fun spread() {
            val start = now
            touch(start, MotionEvent.ACTION_DOWN, 0.45f)
            touch(start, SECOND_DOWN, 0.45f, 0.55f)
            for (step in 1..8) touch(start, MotionEvent.ACTION_MOVE, 0.45f - step * 0.05f, 0.55f + step * 0.05f)
            touch(start, SECOND_UP, 0.05f, 0.95f)
            touch(start, MotionEvent.ACTION_UP, 0.05f)
        }

        fun tapTwice() = repeat(2) {
            val start = now
            touch(start, MotionEvent.ACTION_DOWN, 0.5f)
            touch(start, MotionEvent.ACTION_UP, 0.5f)
            now += 60
        }

        private fun touch(start: Long, action: Int, vararg across: Float) {
            val fingers = Array(across.size) { index -> MotionEvent.PointerProperties().apply { id = index } }
            val places = Array(across.size) { index ->
                MotionEvent.PointerCoords().apply {
                    x = corner.left + view.width * across[index]
                    y = corner.top + view.height / 2f
                    pressure = 1f
                }
            }
            val event = MotionEvent.obtain(
                start, now, action, across.size, fingers, places, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0,
            )
            root.dispatchTouchEvent(event)
            event.recycle()
            now += 20
        }

        private companion object {
            const val SECOND = 1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT
            const val SECOND_DOWN = MotionEvent.ACTION_POINTER_DOWN or SECOND
            const val SECOND_UP = MotionEvent.ACTION_POINTER_UP or SECOND
        }
    }

    @Test
    fun aPinchEnlargesThePhotoAndLeavesTheTextWhereItIs() = onMain {
        val drawn = drawn()
        drawn.show(page, emptyPhoto())
        val photo = drawn.find<ImageView>(R.id.photo)
        val scroll = drawn.find<ScrollView>(R.id.reading)
        scroll.scrollTo(0, 500)
        val whole = photo.scale()
        val places = photo.place() to scroll.place()

        Fingers(drawn.root, photo).spread()

        assertTrue("$whole became ${photo.scale()}", photo.scale() > whole * 1.2f)
        assertEquals(places, photo.place() to scroll.place())
        assertEquals(500, scroll.scrollY)
    }

    @Test
    fun aDoubleTapEnlargesThePhotoAndASecondOneShowsItWhole() = onMain {
        val drawn = drawn()
        drawn.show(page, emptyPhoto())
        val photo = drawn.find<ImageView>(R.id.photo)
        val whole = Matrix(photo.imageMatrix)
        val scale = photo.scale()
        val fingers = Fingers(drawn.root, photo)

        fingers.tapTwice()
        assertEquals(scale * 3, photo.scale(), scale * 0.01f)
        fingers.tapTwice()
        assertEquals(whole, photo.imageMatrix)
    }

    @Test
    fun onlyANewPhotoIsShownWholeAgain() = onMain {
        val drawn = drawn()
        val same = emptyPhoto()
        drawn.show(page, same)
        val photo = drawn.find<ImageView>(R.id.photo)
        val whole = Matrix(photo.imageMatrix)
        Fingers(drawn.root, photo).tapTwice()
        val enlarged = Matrix(photo.imageMatrix)

        drawn.show(page.copy(text = "$recipe\nServe warm."), same)
        assertEquals(enlarged, photo.imageMatrix)
        drawn.show(page, emptyPhoto())
        assertEquals(whole, photo.imageMatrix)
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

    /** With the longest notice there is, on the smallest screen. */
    @Test
    fun theSkippedCharactersAndStopOverTheCameraAreInSightWithTheLargestLetters() = onMain {
        val skipped = Line(R.string.send_skipped, characters = "☕♥")
        val told = listOf(Line(R.string.rest_failed), Line(R.string.lines_left_out, count = 12))
        val longest = Notice(told, pinned = skipped)
        val refused = Notice(listOf(Line(R.string.camera_refused)), Offer.OPEN_SETTINGS)
        for (orientation in listOf(Configuration.ORIENTATION_PORTRAIT, Configuration.ORIENTATION_LANDSCAPE)) {
            for (language in listOf("en", "bg", "fr")) {
                val drawn = smallWithLargeLetters(orientation, language)
                drawn.show(page.copy(notice = longest))
                val pinned = drawn.find<View>(R.id.page_notice).findViewById<TextView>(R.id.notice_pinned)
                assertWholeInSight(pinned, "$language $orientation skipped")
                assertEquals(pinned.text.length, pinned.layout.getLineEnd(pinned.lineCount - 1))
                drawn.show(page.copy(showsPage = false, notice = refused, send = SendKey.STOP))
                assertWholeInSight(drawn.find(R.id.camera_send), "$language $orientation stop")
                assertOfferInSight(drawn.find(R.id.camera_notice), "$language $orientation camera")
            }
        }
    }

    private fun assertOfferInSight(notice: View, message: String) {
        val button = notice.findViewById<View>(R.id.notice_offer)
        assertWholeInSight(button, message)
        assertTrue(message, button.height >= button.pixels(64f, TypedValue.COMPLEX_UNIT_DIP).toInt())
    }

    private fun assertWholeInSight(view: View, message: String) {
        val seen = Rect()
        assertTrue(message, view.getGlobalVisibleRect(seen))
        assertEquals(message, view.width to view.height, seen.width() to seen.height())
    }

    /** Only this screen is turned, and only while it is open: the settings of the phone are left alone. */
    @Test
    fun theScreenLivesThroughATurnWithNothingUnderTheBars() {
        assumeTrue("A large screen is not turned by an app", app.resources.configuration.smallestScreenWidthDp < 600)
        allowCamera()
        ActivityScenario.launch(MagnifierActivity::class.java).use { scenario ->
            scenario.turn(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, Configuration.ORIENTATION_PORTRAIT)
            scenario.onActivity(::assertNothingUnderTheBars)
            scenario.turn(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, Configuration.ORIENTATION_LANDSCAPE)
            scenario.onActivity(::assertNothingUnderTheBars)
        }
    }

    @Test
    fun theScreenIsInTheLanguageThatItsApplicationGives() {
        allowCamera()
        val host = app as TestHost
        host.chosen = Locale.FRENCH
        try {
            ActivityScenario.launch(MagnifierActivity::class.java).use { scenario ->
                scenario.onActivity {
                    assertEquals("Loupe", it.title)
                    assertEquals("Photographier", it.findViewById<Button>(R.id.capture).text)
                }
            }
        } finally {
            host.chosen = null
        }
    }

    @Test
    fun theScreenFollowsAChangeOfTheLanguageWhenItIsStartedAgain() {
        allowCamera()
        val host = app as TestHost
        try {
            for ((language, capture) in listOf(Locale.FRENCH to "Photographier", Locale.ENGLISH to "Capture")) {
                host.chosen = language
                ActivityScenario.launch(MagnifierActivity::class.java).use { scenario ->
                    scenario.onActivity { assertEquals(capture, it.findViewById<Button>(R.id.capture).text) }
                }
            }
        } finally {
            host.chosen = null
        }
    }

    @Test
    fun aTurnLeavesTheSendingAloneAndClosingStopsIt() {
        allowCamera()
        val outlet = (app as TestHost).outlet
        ActivityScenario.launch(MagnifierActivity::class.java).use { scenario ->
            scenario.onActivity { outlet.stops = 0 }
            scenario.recreate()
            scenario.onActivity {
                assertEquals(0, outlet.stops)
                assertEquals(1, outlet.observers)
            }
        }
        onMain {
            assertEquals(1, outlet.stops)
            assertEquals(0, outlet.observers)
        }
    }

    /** Paused, as under a question of the phone: it is not paused again when it is closed. */
    @Test
    fun closingAPausedScreenStopsTheSendingToo() {
        allowCamera()
        val outlet = (app as TestHost).outlet
        ActivityScenario.launch(MagnifierActivity::class.java).use { scenario ->
            scenario.moveToState(Lifecycle.State.STARTED)
            scenario.onActivity {
                outlet.stops = 0
                it.finish()
            }
        }
        onMain { assertEquals(1, outlet.stops) }
    }

    @Test
    fun theWayBackClosesTheScreen() {
        allowCamera()
        ActivityScenario.launch(MagnifierActivity::class.java).use { scenario ->
            scenario.onActivity {
                it.findViewById<View>(R.id.back).performClick()
                assertTrue(it.isFinishing)
            }
        }
    }

    /** Without it the question about the camera would lie over the screen. */
    private fun allowCamera() = InstrumentationRegistry.getInstrumentation().uiAutomation
        .grantRuntimePermission(app.packageName, Manifest.permission.CAMERA)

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
        for (id in listOf(R.id.camera, R.id.back, R.id.capture, R.id.read)) {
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

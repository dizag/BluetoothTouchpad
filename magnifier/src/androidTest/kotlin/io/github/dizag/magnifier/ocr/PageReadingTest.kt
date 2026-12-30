package io.github.dizag.magnifier.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.dizag.magnifier.core.ocr.PageRecogniser
import io.github.dizag.magnifier.core.ocr.Picture
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The real networks read print drawn for the test. */
@RunWith(AndroidJUnit4::class)
class PageReadingTest {
    @Test
    fun readsBulgarian() = assertIsRead(
        "Всяка сутрин баба отваря прозореца",
        "и слуша как птиците пеят в градината.",
        "После вари чай от липа и мащерка,",
        "сяда до масата и чете вестника.",
        "Буквите са дребни, но с лупата",
        "тя вижда ясно всяка дума.",
    )

    @Test
    fun readsEnglish() = assertIsRead(
        "Every morning my neighbour opens the window",
        "and listens to the birds in the garden.",
        "Then she makes a cup of tea with honey,",
        "sits at the table and reads the newspaper.",
        "The letters are small, but with the glass",
        "she can see each word clearly.",
    )

    @Test
    fun readsFrench() = assertIsRead(
        "Chaque matin ma voisine ouvre la fenêtre",
        "et écoute les oiseaux dans le jardin.",
        "Ensuite elle prépare un thé très léger,",
        "puis elle lit le journal à la cuisine.",
        "Les lettres sont petites, mais grâce à la loupe",
        "elle voit bien chaque mot du texte.",
    )

    private fun assertIsRead(vararg lines: String) {
        val expected = wordsOf(lines.asList())
        val page = pageWith(lines.asList())
        for (quarters in 0..1) {
            val found = wordsOf(read(page.turned(quarters)))
            val right = inOrder(expected, found)
            assertTrue(
                "$right of ${expected.size} words, turned $quarters times: $found",
                right >= expected.size * RIGHT_SHARE,
            )
        }
    }

    private fun read(page: Picture): List<String> = buildList {
        recogniser.read(listOf(page), wanted = { true }) { lines, _ -> addAll(lines.map { it.text }) }
    }

    private fun wordsOf(lines: List<String>): List<String> =
        lines.flatMap { it.split(' ') }.filter { it.isNotEmpty() }

    /** The most words of [expected] that are in [found] in the same order. */
    private fun inOrder(expected: List<String>, found: List<String>): Int {
        var above = IntArray(found.size + 1)
        for (word in expected) {
            val row = IntArray(found.size + 1)
            for ((index, other) in found.withIndex()) {
                row[index + 1] = if (word == other) above[index] + 1 else maxOf(above[index + 1], row[index])
            }
            above = row
        }
        return above.last()
    }

    private fun pageWith(lines: List<String>): Picture {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 48f
        }
        val bitmap = Bitmap.createBitmap(1500, 900, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            for ((index, line) in lines.withIndex()) canvas.drawText(line, 120f, 160f + index * 110f, paint)
            bitmap.toPicture()
        } finally {
            bitmap.recycle()
        }
    }

    private companion object {
        const val RIGHT_SHARE = 0.95

        /** Opened once for all the tests, for the networks stay open. */
        val recogniser: PageRecogniser by lazy {
            PaddleModels(ApplicationProvider.getApplicationContext<Context>().assets, WorkerPool()).open()
        }
    }
}

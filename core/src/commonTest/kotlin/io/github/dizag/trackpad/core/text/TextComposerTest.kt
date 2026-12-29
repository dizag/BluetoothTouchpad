package io.github.dizag.trackpad.core.text

import kotlin.test.Test
import kotlin.test.assertEquals

class TextComposerTest {
    private var on = true
    private val c = TextComposer { on }

    @Test fun spokenMarks() = assertEquals("Здравей, как си? Добре.", c.compose("здравей запетая как си въпросителен знак добре точка"))

    @Test fun newLineCapitalises() = assertEquals("Едно\nДве!", c.compose("едно нов ред две удивителен знак"))

    @Test fun spaceGoesBeforeTheNext() {
        assertEquals("Едно", c.compose("едно"))
        assertEquals(" две", c.compose("две"))
    }

    @Test fun noSpaceBeforePunctuation() {
        c.compose("едно")
        assertEquals(". Две", c.compose("точка две"))
    }

    @Test fun afterClickStartsFresh() {
        c.compose("едно")
        c.caretMoved()
        assertEquals("Две", c.compose("две"))
    }

    @Test fun undoRestoresStart() {
        c.compose("едно точка")
        c.compose("две")
        c.undoLast()
        assertEquals(" Три", c.compose("три"))
    }

    @Test fun offLeavesWords() {
        on = false
        assertEquals("Точка", c.compose("точка"))
    }

    @Test fun wordsContainingMarksStay() = assertEquals("Точката е тук", c.compose("точката е тук"))

    @Test fun extraSpacesDoNoHarm() = assertEquals("Едно, две", c.compose("  едно   запетая  две "))

    @Test fun halfAMarkStaysAsWords() = assertEquals("Нов въпросителен ред знак", c.compose("нов въпросителен ред знак"))

    @Test fun noSpaceAfterANewLine() {
        assertEquals("Едно\n", c.compose("едно нов ред"))
        assertEquals("Две", c.compose("две"))
    }

    @Test fun emptyInputChangesNothing() {
        c.compose("едно")
        assertEquals("", c.compose("   "))
        c.undoLast()
        assertEquals("Две", c.compose("две"))
    }

    @Test fun undoWorksOncePerCompose() {
        c.compose("едно")
        c.compose("две")
        c.undoLast()
        c.undoLast()
        assertEquals(" три", c.compose("три"))
    }

    @Test fun undoDoesNotUndoALaterCaretMove() {
        c.compose("едно")
        c.compose("две")
        c.caretMoved()
        c.undoLast()
        assertEquals("Три", c.compose("три"))
    }

    @Test fun offStillCapitalisesAndSpaces() {
        on = false
        assertEquals("Едно нов ред", c.compose("едно нов ред"))
        assertEquals(" две", c.compose("две"))
    }

    @Test fun digitThenDictation() {
        c.compose("едно точка")
        c.typedOutside()
        assertEquals(" лева", c.compose("лева"))
    }

    @Test fun arrowThenDictation() {
        c.typedOutside()
        c.caretMoved()
        assertEquals("Лева", c.compose("лева"))
    }

    @Test fun typedOutsideBeforeAnyDictation() {
        c.typedOutside()
        assertEquals(" лева", c.compose("лева"))
    }

    @Test fun undoDoesNotUndoLaterTyping() {
        c.compose("едно точка")
        c.typedOutside()
        c.undoLast()
        assertEquals(" три", c.compose("три"))
    }
}

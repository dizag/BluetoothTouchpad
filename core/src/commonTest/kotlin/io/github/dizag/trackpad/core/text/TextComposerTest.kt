package io.github.dizag.trackpad.core.text

import io.github.dizag.trackpad.core.typing.SpokenLanguage.BULGARIAN
import io.github.dizag.trackpad.core.typing.SpokenLanguage.ENGLISH
import io.github.dizag.trackpad.core.typing.SpokenLanguage.FRENCH
import kotlin.test.Test
import kotlin.test.assertEquals

class TextComposerTest {
    private var on = true
    private val c = TextComposer { on }

    @Test fun spokenMarks() = assertEquals("Здравей, как си? Добре.", c.compose("здравей запетая как си въпросителен знак добре точка", BULGARIAN))

    @Test fun newLineCapitalises() = assertEquals("Едно\nДве!", c.compose("едно нов ред две удивителен знак", BULGARIAN))

    @Test fun englishNumbersAreWrittenInDigits() {
        assertEquals("Channel 25.", c.compose("Channel twenty-five.", ENGLISH))
        assertEquals(" Dix ten", c.compose("Dix ten", FRENCH))
    }

    @Test fun aComputerWithoutFullStopsGetsNoneAtTheEnd() {
        val tv = TextComposer(spokenPunctuation = { true }, endsWithFullStop = { false })
        assertEquals("Hello. New films", tv.compose("Hello. New films.", ENGLISH))
        assertEquals(" Bonjour", tv.compose("Bonjour.", FRENCH))
        assertEquals(" Really?", tv.compose("Really?", ENGLISH))
        assertEquals(" Wait...", tv.compose("Wait...", ENGLISH))
        assertEquals("", tv.compose(".", ENGLISH))
    }

    @Test fun aFullStopThatWasSpokenStays() {
        val tv = TextComposer(spokenPunctuation = { true }, endsWithFullStop = { false })
        assertEquals("Едно.", tv.compose("едно точка", BULGARIAN))
    }

    @Test fun spaceGoesBeforeTheNext() {
        assertEquals("Едно", c.compose("едно", BULGARIAN))
        assertEquals(" две", c.compose("две", BULGARIAN))
    }

    @Test fun noSpaceBeforePunctuation() {
        c.compose("едно", BULGARIAN)
        assertEquals(". Две", c.compose("точка две", BULGARIAN))
    }

    @Test fun afterClickStartsFresh() {
        c.compose("едно", BULGARIAN)
        c.caretMoved()
        assertEquals("Две", c.compose("две", BULGARIAN))
    }

    @Test fun undoRestoresStart() {
        c.compose("едно точка", BULGARIAN)
        c.compose("две", BULGARIAN)
        c.undoLast()
        assertEquals(" Три", c.compose("три", BULGARIAN))
    }

    @Test fun offLeavesWords() {
        on = false
        assertEquals("Точка", c.compose("точка", BULGARIAN))
    }

    @Test fun wordsContainingMarksStay() = assertEquals("Точката е тук", c.compose("точката е тук", BULGARIAN))

    @Test fun extraSpacesDoNoHarm() = assertEquals("Едно, две", c.compose("  едно   запетая  две ", BULGARIAN))

    @Test fun halfAMarkStaysAsWords() = assertEquals("Нов въпросителен ред знак", c.compose("нов въпросителен ред знак", BULGARIAN))

    @Test fun noSpaceAfterANewLine() {
        assertEquals("Едно\n", c.compose("едно нов ред", BULGARIAN))
        assertEquals("Две", c.compose("две", BULGARIAN))
    }

    @Test fun emptyInputChangesNothing() {
        c.compose("едно", BULGARIAN)
        assertEquals("", c.compose("   ", BULGARIAN))
        c.undoLast()
        assertEquals("Две", c.compose("две", BULGARIAN))
    }

    @Test fun undoWorksOncePerCompose() {
        c.compose("едно", BULGARIAN)
        c.compose("две", BULGARIAN)
        c.undoLast()
        c.undoLast()
        assertEquals(" три", c.compose("три", BULGARIAN))
    }

    @Test fun undoDoesNotUndoALaterCaretMove() {
        c.compose("едно", BULGARIAN)
        c.compose("две", BULGARIAN)
        c.caretMoved()
        c.undoLast()
        assertEquals("Три", c.compose("три", BULGARIAN))
    }

    @Test fun offStillCapitalisesAndSpaces() {
        on = false
        assertEquals("Едно нов ред", c.compose("едно нов ред", BULGARIAN))
        assertEquals(" две", c.compose("две", BULGARIAN))
    }

    @Test fun digitThenDictation() {
        c.compose("едно точка", BULGARIAN)
        c.typedOutside()
        assertEquals(" лева", c.compose("лева", BULGARIAN))
    }

    @Test fun arrowThenDictation() {
        c.typedOutside()
        c.caretMoved()
        assertEquals("Лева", c.compose("лева", BULGARIAN))
    }

    @Test fun typedOutsideBeforeAnyDictation() {
        c.typedOutside()
        assertEquals(" лева", c.compose("лева", BULGARIAN))
    }

    @Test fun aSpaceTypedByHandIsNotDoubled() {
        c.typedOutside()
        c.spacedOutside()
        assertEquals("лева", c.compose("лева", BULGARIAN))
        c.caretMoved()
        c.compose("едно точка", BULGARIAN)
        c.spacedOutside()
        assertEquals("Две", c.compose("две", BULGARIAN))
    }

    @Test fun undoDoesNotUndoASpaceTypedLater() {
        c.compose("едно", BULGARIAN)
        c.spacedOutside()
        c.undoLast()
        assertEquals("две", c.compose("две", BULGARIAN))
    }

    @Test fun undoDoesNotUndoLaterTyping() {
        c.compose("едно точка", BULGARIAN)
        c.typedOutside()
        c.undoLast()
        assertEquals(" три", c.compose("три", BULGARIAN))
    }

    @Test fun writtenTextIsLeftAsItIs() {
        assertEquals("Hello, point.", c.compose(" Hello, point. ", ENGLISH))
        assertEquals(" Ça va ?", c.compose("Ça va ?", FRENCH))
    }

    @Test fun bulgarianGoesOnAfterWrittenText() {
        c.compose("Hello.", ENGLISH)
        assertEquals(" Да", c.compose("да", BULGARIAN))
        c.compose("and then", ENGLISH)
        assertEquals(" не", c.compose("не", BULGARIAN))
    }

    @Test fun writtenTextIsTakenBack() {
        c.compose("Hello.", ENGLISH)
        c.undoLast()
        assertEquals("Bye.", c.compose("Bye.", ENGLISH))
    }
}

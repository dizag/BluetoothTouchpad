package io.github.dizag.trackpad.core.typing

/**
 * Types [pieces] once, each only when the one before it is typed, so that a stop is soon obeyed.
 * [onDone] is called once, unless the run is abandoned; it names each skipped character once.
 */
internal class PieceRun(
    private val typing: TextTyping,
    pieces: List<TextPiece>,
    private val onDone: (TypeResult) -> Unit,
) {
    private val left = ArrayDeque(pieces)
    private val skipped = linkedSetOf<String>()
    private var isOver = false
    private var isAwaiting = false

    /** While set, an answer that comes at once leaves the next piece to the loop, not to the stack. */
    private var isGiving = false

    fun start() = giveNext()

    /** The piece being typed is the last one. */
    fun stop() = left.clear()

    /** Gives no more pieces and hears no more answers. */
    fun abandon() {
        isOver = true
    }

    private fun giveNext() {
        if (isGiving) return
        isGiving = true
        while (!isOver && !isAwaiting) {
            val piece = left.removeFirstOrNull()
            if (piece == null) {
                end(completed = true)
            } else {
                isAwaiting = true
                typing.type(piece.text, piece.language, ::answered)
            }
        }
        isGiving = false
    }

    private fun answered(result: TypeResult) {
        if (isOver) return
        isAwaiting = false
        skipped += result.skipped.wholeCharacters()
        if (result.completed) giveNext() else end(completed = false)
    }

    private fun end(completed: Boolean) {
        isOver = true
        onDone(TypeResult(completed, skipped.joinToString("")))
    }
}

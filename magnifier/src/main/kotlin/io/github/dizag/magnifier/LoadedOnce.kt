package io.github.dizag.magnifier

/** What a question to something loaded once comes back with. */
sealed interface Answer<out R> {
    data class Ready<R>(val value: R) : Answer<R>
    data object NotLoaded : Answer<Nothing>
    data object Failed : Answer<Nothing>
}

/**
 * Loads once on [worker], on the first need, and puts the questions to what it loaded there one by
 * one. Every question gets exactly one answer, on [main], in the order asked. A failed load is not
 * tried again. [report] gets [name] and the kind of error, never what the error says.
 */
class LoadedOnce<E : Any>(
    private val load: () -> E,
    private val worker: TaskQueue,
    private val main: TaskQueue,
    private val name: String,
    private val report: (String) -> Unit,
) {
    /** Only the worker touches it. */
    private val loaded by lazy(LazyThreadSafetyMode.NONE) { attempt("not loaded", load) }

    /** Loads before the first question. */
    fun prepare() = worker.post { loaded }

    fun <R : Any> ask(use: (E) -> R, onResult: (Answer<R>) -> Unit) = worker.post {
        val answer = answerTo(use)
        main.post { onResult(answer) }
    }

    private fun <R : Any> answerTo(use: (E) -> R): Answer<R> {
        val engine = loaded ?: return Answer.NotLoaded
        return attempt("failed") { Answer.Ready(use(engine)) } ?: Answer.Failed
    }

    /** Errors too: a missing native library or too little memory must not leave a question open. */
    private fun <T> attempt(failure: String, block: () -> T): T? = try {
        block()
    } catch (e: Throwable) {
        report("$name $failure: ${e.javaClass.simpleName}")
        null
    }
}

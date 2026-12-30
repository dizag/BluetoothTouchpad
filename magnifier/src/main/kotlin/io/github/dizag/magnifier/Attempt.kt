package io.github.dizag.magnifier

/**
 * What [block] gives, or null when it fails. Errors too: a missing native library or too little memory must not leave a
 * question open. [report] gets [failure] and the kind of error, never what the error says.
 */
internal fun <T> attempt(failure: String, report: (String) -> Unit, block: () -> T): T? = try {
    block()
} catch (e: Throwable) {
    report("$failure: ${e.javaClass.simpleName}")
    null
}

/**
 * Carries a return value from a `return` statement up to the code that
 * executed the function call.
 *
 * This is control flow, not an error: the statement throws the signal and
 * every frame between it and the call unwinds without knowing returns exist.
 * Only UserFunction.call catches it. The superclass constructor disables
 * stack trace capture, since a trace would be built on every single return
 * and thrown away immediately.
 */
class ReturnSignal(val value: Any?) : RuntimeException(null, null, false, false)

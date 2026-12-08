/**
 * The shared contract for every value that can be called.
 *
 * A function is a runtime value like any other — it lives in environments,
 * can be passed as an argument, and can be returned from a call — so the
 * interpreter handles every call the same way, whether the implementation
 * walks an AST body (UserFunction) or runs host code (native functions).
 */
interface Callable {
    /** How many arguments this callable expects. */
    fun arity(): Int

    /** Runs the callable with already-evaluated [arguments], returning its value. */
    fun call(interpreter: Interpreter, arguments: List<Any?>): Any?
}

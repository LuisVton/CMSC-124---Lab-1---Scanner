/**
 * Native functions: callables implemented in the host language.
 *
 * Both are defined in the global environment before any user program runs,
 * so Dan code sees them as ordinary global bindings and the interpreter
 * never branches on which kind of callable it is holding.
 */

/** Returns the current wall-clock time in seconds (including a fraction). */
class NativeClock : Callable {
    override fun arity(): Int = 0

    override fun call(interpreter: Interpreter, arguments: List<Any?>): Any? =
        System.currentTimeMillis() / 1000.0
}

/** Returns the name of a value's runtime type as a Dan string. */
class NativeType : Callable {
    override fun arity(): Int = 1

    override fun call(interpreter: Interpreter, arguments: List<Any?>): Any? {
        return when (val value = arguments[0]) {
            null -> "nil"
            is Double -> "number"
            is String -> "string"
            is Boolean -> "boolean"
            is Callable -> "function"
            else -> throw IllegalStateException("Unknown Dan value type.")
        }
    }
}

/**
 * Rounds a number down to the nearest whole number.
 *
 * Dan's only arithmetic is Double, so without this native there is no way to
 * ask "is n even" or extract the integer part of a value — both of which the
 * Collatz example needs.
 */
class NativeFloor : Callable {
    override fun arity(): Int = 1

    override fun call(interpreter: Interpreter, arguments: List<Any?>): Any? {
        val value = arguments[0]
        if (value !is Double) {
            throw interpreter.runtimeError("Operand must be a number.")
        }
        return Math.floor(value)
    }
}

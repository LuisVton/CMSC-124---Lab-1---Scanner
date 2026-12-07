/**
 * The chain of variable bindings in scope at one point of a program.
 *
 * Each environment holds the bindings created directly inside one scope and a
 * reference to the environment that encloses it. Lookup and assignment walk
 * that chain outward, which gives Dan lexical scope: a name resolves to the
 * innermost environment that holds it.
 *
 * The global environment has no enclosing reference.
 */
class Environment(private val enclosing: Environment? = null) {
    private val values = mutableMapOf<String, Any?>()

    /**
     * Creates a binding in this environment only, never in an enclosing one.
     *
     * Defining a name that already exists here overwrites it, so redeclaring
     * a variable in the same scope is legal and simply rebinds the name.
     */
    fun define(name: String, value: Any?) {
        values[name] = value
    }

    /**
     * Returns the value bound to [name], checking this environment first and
     * then each enclosing one. Reports a runtime error when the chain runs
     * out, carrying the identifier token so the CLI can report its line.
     */
    fun get(name: Token): Any? {
        if (values.containsKey(name.lexeme)) {
            return values[name.lexeme]
        }
        if (enclosing != null) {
            return enclosing.get(name)
        }
        throw RuntimeError(name, "Undefined variable '${name.lexeme}'.")
    }

    /**
     * Updates the binding selected by the lookup rule. Assignment never
     * creates a binding; a name that exists nowhere in the chain is a
     * runtime error, the same one [get] raises.
     */
    fun assign(name: Token, value: Any?) {
        if (values.containsKey(name.lexeme)) {
            values[name.lexeme] = value
            return
        }
        if (enclosing != null) {
            enclosing.assign(name, value)
            return
        }
        throw RuntimeError(name, "Undefined variable '${name.lexeme}'.")
    }
}

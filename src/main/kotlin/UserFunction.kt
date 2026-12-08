/**
 * A function declared in Dan source: its parameters, its body, and the
 * environment where the declaration appeared.
 *
 * That retained environment is the closure. It gives Dan lexical scope:
 * a name in the body means what it meant at the place the function was
 * written, no matter who calls it. The environment survives after the
 * declaring scope exits because this object holds a reference to it.
 */
class UserFunction(
    private val declaration: FunctionDeclaration,
    private val closure: Environment
) : Callable {

    override fun arity(): Int = declaration.parameters.size

    override fun call(interpreter: Interpreter, arguments: List<Any?>): Any? {
        // Fresh per call, parented to the captured environment — never to the
        // call site. One environment per call is what makes recursion work.
        val environment = Environment(closure)
        declaration.parameters.forEachIndexed { index, param ->
            environment.define(param.lexeme, arguments[index])
        }

        try {
            interpreter.executeBlock(declaration.body, environment)
        } catch (signal: ReturnSignal) {
            return signal.value
        }
        // Fell off the end of the body: a function without an explicit
        // return produces nil.
        return null
        // executeBlock restores the caller's environment in its finally
        // block, on both normal completion and the ReturnSignal unwind.
    }
}

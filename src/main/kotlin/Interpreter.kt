/**
 * Evaluates Dan expressions and executes Dan programs.
 *
 * Expressions are evaluated by recursively evaluating child expressions
 * before applying the current node's operation (post-order traversal).
 * Statements perform their effect through the environment, which tracks the
 * variable bindings in scope: entering a block installs a fresh environment
 * chained to the current one, and leaving it restores the previous one even
 * when a runtime error unwinds the call stack.
 *
 * Runtime values use Kotlin's Any?: Double, String, Boolean, null (Dan nil),
 * or a Callable (functions are first-class values). Binary operands are
 * evaluated left-to-right. The and/or operators short-circuit and return one
 * of their operands, as in Lox. A function call evaluates its callee and
 * arguments in the call-site environment, then hands them to the callable;
 * user functions execute their body in a fresh environment parented to the
 * environment where they were declared, so Dan is lexically scoped.
 */
class Interpreter {
    private val globals = Environment()
    private var environment = globals

    // How many call frames are currently open. A return statement is only
    // meaningful inside one, so the top level rejects it.
    private var callDepth = 0

    // The parenthesis token of the call currently executing, so native
    // functions can report runtime errors against the call's source line.
    // The sentinel is never observable: natives only run inside a call.
    private var activeCallParen: Token = Token(TokenType.EOF, "", null, 0)

    init {
        globals.define("clock", NativeClock())
        globals.define("type", NativeType())
        globals.define("floor", NativeFloor())
    }

    /** A RuntimeError reported at the line of the call in progress. */
    fun runtimeError(message: String): RuntimeError =
        RuntimeError(activeCallParen, message)

    /** Evaluate one AST expression and return its Dan runtime value. */
    fun evaluate(expression: Expr): Any? = when (expression) {
        is Literal -> expression.value
        is Grouping -> evaluate(expression.expression)
        is Unary -> evaluateUnary(expression)
        is Binary -> evaluateBinary(expression)
        is Variable -> environment.get(expression.name)
        is Assign -> evaluateAssign(expression)
        is Call -> evaluateCall(expression)
    }

    private fun evaluateAssign(expression: Assign): Any? {
        val value = evaluate(expression.value)
        environment.assign(expression.name, value)
        return value
    }

    private fun evaluateCall(expression: Call): Any? {
        val callee = evaluate(expression.callee)

        // Arguments evaluate left to right, before any callability or arity
        // check, so their side effects happen in source order even when the
        // call is about to be rejected.
        val arguments = expression.arguments.map { evaluate(it) }

        if (callee !is Callable) {
            throw RuntimeError(expression.paren, "Can only call functions.")
        }
        if (arguments.size != callee.arity()) {
            throw RuntimeError(
                expression.paren,
                "Expected ${callee.arity()} arguments but got ${arguments.size}."
            )
        }

        callDepth++
        val previousParen = activeCallParen
        activeCallParen = expression.paren
        return try {
            callee.call(this, arguments)
        } finally {
            activeCallParen = previousParen
            callDepth--
        }
    }

    /** Execute one AST statement for its effect. */
    fun execute(statement: Stmt) {
        when (statement) {
            is Expression -> evaluate(statement.expression)
            is Print -> println(stringify(evaluate(statement.expression)))
            is Var -> environment.define(
                statement.name.lexeme,
                statement.initializer?.let { evaluate(it) }
            )
            is Block -> executeBlock(statement.statements, Environment(environment))
            is If -> executeIf(statement)
            is While -> executeWhile(statement)
            is FunctionDeclaration -> environment.define(
                statement.name.lexeme,
                UserFunction(statement, environment)
            )
            is Return -> executeReturn(statement)
        }
    }

    /**
     * Executes [statements] with [blockEnvironment] as the current
     * environment, restoring the previous one afterwards.
     *
     * UserFunction.call also uses this entry point, so the function body and
     * every nested block share the same restoration guarantee: the finally
     * block runs on normal completion, on a ReturnSignal unwind, and on a
     * runtime error, leaving the caller's environment active in all cases.
     */
    fun executeBlock(statements: List<Stmt>, blockEnvironment: Environment) {
        val previous = environment
        try {
            environment = blockEnvironment
            statements.forEach { execute(it) }
        } finally {
            // Always restore, so a runtime error inside the block leaves the
            // REPL evaluating in the scope it started from.
            environment = previous
        }
    }

    private fun executeIf(statement: If) {
        if (isTruthy(evaluate(statement.condition))) {
            execute(statement.thenBranch)
        } else {
            statement.elseBranch?.let { execute(it) }
        }
    }

    private fun executeWhile(statement: While) {
        while (isTruthy(evaluate(statement.condition))) {
            execute(statement.body)
        }
    }

    private fun executeReturn(statement: Return) {
        if (callDepth == 0) {
            throw RuntimeError(statement.keyword, "Cannot return from top-level code.")
        }
        val value = statement.value?.let { evaluate(it) }
        throw ReturnSignal(value)
    }

    private fun evaluateUnary(expression: Unary): Any? {
        val right = evaluate(expression.right)

        return when (expression.operator.type) {
            TokenType.MINUS -> {
                checkNumberOperand(expression.operator, right)
                -(right as Double)
            }
            TokenType.BANG -> !isTruthy(right)
            else -> throw IllegalStateException(
                "Unsupported unary operator: ${expression.operator.lexeme}"
            )
        }
    }

    private fun evaluateBinary(expression: Binary): Any? {
        val operator = expression.operator

        // and/or are special: the right side is evaluated only when needed.
        if (operator.type == TokenType.AND) {
            val left = evaluate(expression.left)
            return if (!isTruthy(left)) left else evaluate(expression.right)
        }
        if (operator.type == TokenType.OR) {
            val left = evaluate(expression.left)
            return if (isTruthy(left)) left else evaluate(expression.right)
        }

        // All ordinary binary operators evaluate left first, then right.
        val left = evaluate(expression.left)
        val right = evaluate(expression.right)

        return when (operator.type) {
            TokenType.PLUS -> when {
                left is Double && right is Double -> left + right
                left is String && right is String -> left + right
                else -> throw RuntimeError(
                    operator,
                    "Operands must be two numbers or two strings."
                )
            }

            TokenType.MINUS -> {
                checkNumberOperands(operator, left, right)
                (left as Double) - (right as Double)
            }
            TokenType.STAR -> {
                checkNumberOperands(operator, left, right)
                (left as Double) * (right as Double)
            }
            TokenType.SLASH -> {
                checkNumberOperands(operator, left, right)
                val divisor = right as Double
                if (divisor == 0.0) {
                    throw RuntimeError(operator, "Division by zero.")
                }
                (left as Double) / divisor
            }

            TokenType.GREATER -> {
                checkNumberOperands(operator, left, right)
                (left as Double) > (right as Double)
            }
            TokenType.GREATER_EQUAL -> {
                checkNumberOperands(operator, left, right)
                (left as Double) >= (right as Double)
            }
            TokenType.LESS -> {
                checkNumberOperands(operator, left, right)
                (left as Double) < (right as Double)
            }
            TokenType.LESS_EQUAL -> {
                checkNumberOperands(operator, left, right)
                (left as Double) <= (right as Double)
            }

            TokenType.EQUAL_EQUAL -> isEqual(left, right)
            TokenType.BANG_EQUAL -> !isEqual(left, right)

            else -> throw IllegalStateException(
                "Unsupported binary operator: ${operator.lexeme}"
            )
        }
    }

    /** Dan's truthiness rule: only false and nil are falsey. */
    fun isTruthy(value: Any?): Boolean = when (value) {
        null -> false
        is Boolean -> value
        else -> true
    }

    /** Equality works across all types; unlike types are never equal. */
    fun isEqual(left: Any?, right: Any?): Boolean {
        if (left == null && right == null) return true
        if (left == null || right == null) return false
        if (left::class != right::class) return false
        return left == right
    }

    private fun checkNumberOperand(operator: Token, operand: Any?) {
        if (operand !is Double) {
            throw RuntimeError(operator, "Operand must be a number.")
        }
    }

    private fun checkNumberOperands(operator: Token, left: Any?, right: Any?) {
        if (left !is Double || right !is Double) {
            throw RuntimeError(operator, "Operands must be numbers.")
        }
    }
}

// Shared value formatting for print statements, --eval, and the REPL, so the
// paths cannot drift apart: whole Doubles keep a trailing .0, strings print
// raw, and Dan nil prints as nil.
fun stringify(value: Any?): String = when (value) {
    null -> "nil"
    else -> value.toString()
}

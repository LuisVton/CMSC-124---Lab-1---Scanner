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
 * Runtime values use Kotlin's Any?: Double, String, Boolean, or null (Dan nil).
 * Binary operands are evaluated left-to-right. The and/or operators
 * short-circuit and return one of their operands, as in Lox.
 */
class Interpreter {
    private var environment = Environment()

    /** Evaluate one AST expression and return its Dan runtime value. */
    fun evaluate(expression: Expr): Any? = when (expression) {
        is Literal -> expression.value
        is Grouping -> evaluate(expression.expression)
        is Unary -> evaluateUnary(expression)
        is Binary -> evaluateBinary(expression)
        is Variable -> environment.get(expression.name)
        is Assign -> evaluateAssign(expression)
        is Call -> throw UnsupportedOperationException("Call evaluation is implemented by Member 2.")
    }

    private fun evaluateAssign(expression: Assign): Any? {
        val value = evaluate(expression.value)
        environment.assign(expression.name, value)
        return value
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
            is If, is While, is FunctionDeclaration, is Return ->
                throw UnsupportedOperationException("Lab 5 statement execution is implemented by Member 2.")
        }
    }

    private fun executeBlock(statements: List<Stmt>, blockEnvironment: Environment) {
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

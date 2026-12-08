/**
 * Converts an expression AST into the parenthesized prefix notation used
 * by the Lab 2 parse output.
 *
 * Examples:
 *   2 + 3 * 4       -> (+ 2.0 (* 3.0 4.0))
 *   (2 + 3)         -> (group (+ 2.0 3.0))
 *   -5              -> (- 5.0)
 *
 * This class only formats an AST. It does not scan source text or parse tokens.
 */
class AstPrinter {

    /**
     * Returns the complete printed representation of [expression].
     *
     * The method is public so Main.kt and tests can use the same printer.
     */
    fun print(expression: Expr): String {
        return when (expression) {
            is Literal -> printLiteral(expression.value)
            is Unary -> parenthesize(
                expression.operator.lexeme,
                expression.right
            )
            is Binary -> parenthesize(
                expression.operator.lexeme,
                expression.left,
                expression.right
            )
            is Grouping -> parenthesize(
                "group",
                expression.expression
            )
            is Variable -> expression.name.lexeme
            is Assign -> parenthesize("= ${expression.name.lexeme}", expression.value)
            is Call -> parenthesize("call", expression.callee, *expression.arguments.toTypedArray())
        }
    }

    /** Formats a literal consistently with the language's token output. */
    private fun printLiteral(value: Any?): String {
        return when (value) {
            null -> "nil"
            is String -> value
            is Double -> {
                // Keep whole-number Double values visibly floating-point.
                if (value.isFinite() && value % 1.0 == 0.0) {
                    "${value.toLong()}.0"
                } else {
                    value.toString()
                }
            }
            else -> value.toString()
        }
    }

    /**
     * Prints an expression in prefix form:
     *   (operator operand)
     *   (operator left right)
     *
     * Recursion naturally prints nested ASTs from the leaves upward.
     */
    private fun parenthesize(name: String, vararg expressions: Expr): String {
        val result = StringBuilder()
        result.append('(')
        result.append(name)

        for (expression in expressions) {
            result.append(' ')
            result.append(print(expression))
        }

        result.append(')')
        return result.toString()
    }
}

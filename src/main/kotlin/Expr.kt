/**
 * Base type for every expression node in the Lab 2 abstract syntax tree.
 *
 * The AST stores the structure of an expression, not the original source text.
 * Each concrete expression is represented by one of the data classes below.
 */
sealed interface Expr

/**
 * A literal value written directly in the source program.
 *
 * Examples:
 *   123.0  -> Literal(123.0)
 *   "hello" -> Literal("hello")
 *   true   -> Literal(true)
 *   nil    -> Literal(null)
 */
data class Literal(val value: Any?) : Expr

/**
 * An expression with one operand, such as !ready or -3.0.
 *
 * The Token is retained so the operator's type, spelling, and source line
 * remain available to later interpreter stages.
 */
data class Unary(
    val operator: Token,
    val right: Expr
) : Expr

/**
 * An expression with a left operand, an operator, and a right operand.
 *
 * Examples: 2 + 3, 5 * (8 - 1), and a == b.
 */
data class Binary(
    val left: Expr,
    val operator: Token,
    val right: Expr
) : Expr

/**
 * An expression explicitly surrounded by parentheses.
 *
 * This node preserves the grouping written by the programmer even when
 * the parentheses are not needed to determine precedence.
 */
data class Grouping(val expression: Expr) : Expr


/** Reads the value currently bound to an identifier. */
data class Variable(val name: Token) : Expr

/** Assigns a value to an existing identifier and evaluates to that value. */
data class Assign(val name: Token, val value: Expr) : Expr


/** A function invocation. The callee is any expression, enabling f()(),
 * (condition ? f : g)(), and calls of returned or stored functions. */
data class Call(
    val callee: Expr,
    val paren: Token,
    val arguments: List<Expr>
) : Expr

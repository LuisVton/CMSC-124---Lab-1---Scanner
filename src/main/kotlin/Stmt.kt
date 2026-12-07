/**
 * Statement AST for Dan's imperative program syntax.
 * Statements perform effects; unlike expressions, they do not produce a value.
 */
sealed interface Stmt

/** Evaluates an expression and discards its result. */
data class Expression(val expression: Expr) : Stmt

/** Evaluates an expression and writes its value to standard output. */
data class Print(val expression: Expr) : Stmt

/** Introduces a binding in the current environment. */
data class Var(val name: Token, val initializer: Expr?) : Stmt

/** Executes declarations in a nested lexical scope. */
data class Block(val statements: List<Stmt>) : Stmt

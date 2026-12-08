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


/** Executes exactly one branch according to Dan truthiness. */
data class If(
    val condition: Expr,
    val thenBranch: Stmt,
    val elseBranch: Stmt?
) : Stmt

/** Repeats the body while condition evaluates truthy. */
data class While(val condition: Expr, val body: Stmt) : Stmt

/** Named function declaration. Parameters are retained in source order. */
data class FunctionDeclaration(
    val name: Token,
    val parameters: List<Token>,
    val body: List<Stmt>
) : Stmt

/** Returns from the nearest enclosing function; null expression means nil. */
data class Return(val keyword: Token, val value: Expr?) : Stmt

/**
 * Recursive descent parser: one function per grammar rule, in the same order
 * as the CFG in README.md.
 *
 * The parser carries two pieces of state, the token list and an index into
 * it. Everything else — nesting depth, partially built nodes — lives on the
 * call stack.
 *
 * A file is a sequence of expressions. Dan has no statement terminator yet,
 * so an expression starts at the first token on a line, and any token left
 * on that line after the expression ends is an error. Expressions may still
 * span lines when the syntax demands it (a parenthesized group or a
 * multiline string), because the newline is not itself a token.
 *
 * On a syntax error the parser reports and synchronizes: it discards tokens
 * until the next line, then resumes, so one bad expression does not hide the
 * rest of the file. Diagnostics go to stderr; the CLI decides what reaches
 * stdout and which exit code to use.
 */
class Parser(private val tokens: List<Token>) {
    private var current = 0

    /** True if at least one syntax error was found. */
    var hadError: Boolean = false
        private set

    /**
     * Parses a complete Lab 4 program. Unlike the legacy parse() entry point,
     * this method uses semicolons and braces as grammar boundaries rather
     * than treating physical lines as expression separators.
     */
    fun parseProgram(): List<Stmt> {
        val statements = mutableListOf<Stmt>()
        while (!isAtEnd()) {
            val before = current
            try {
                statements.add(declaration())
            } catch (_: ParseError) {
                synchronizeStatement()
            }
            // A malformed recovery rule must never leave the parser spinning.
            if (current == before && !isAtEnd()) advance()
        }
        return statements
    }

    private fun declaration(): Stmt = try {
        if (match(TokenType.VAR)) varDeclaration() else statement()
    } catch (error: ParseError) {
        throw error
    }

    private fun varDeclaration(): Stmt {
        val name = consume(TokenType.IDENTIFIER, "Expect variable name.")
        val initializer = if (match(TokenType.EQUAL)) expression() else null
        consume(TokenType.SEMICOLON, "Expect ';' after variable declaration.")
        return Var(name, initializer)
    }

    private fun statement(): Stmt = when {
        match(TokenType.PRINT) -> printStatement()
        match(TokenType.LEFT_BRACE) -> blockStatement()
        else -> expressionStatement()
    }

    private fun printStatement(): Stmt {
        val value = expression()
        consume(TokenType.SEMICOLON, "Expect ';' after value.")
        return Print(value)
    }

    private fun expressionStatement(): Stmt {
        val value = expression()
        consume(TokenType.SEMICOLON, "Expect ';' after expression.")
        return Expression(value)
    }

    private fun blockStatement(): Stmt {
        val statements = mutableListOf<Stmt>()
        while (!check(TokenType.RIGHT_BRACE) && !isAtEnd()) {
            val before = current
            try {
                statements.add(declaration())
            } catch (_: ParseError) {
                synchronizeStatement()
            }
            if (current == before && !isAtEnd()) advance()
        }
        consume(TokenType.RIGHT_BRACE, "Expect '}' after block.")
        return Block(statements)
    }

    /**
     * Synchronizes at statement boundaries. It consumes a semicolon, but
     * leaves a closing brace or a new declaration/statement starter for the
     * enclosing parser. This permits multiple diagnostics in one source file.
     */
    private fun synchronizeStatement() {
        if (isAtEnd()) return
        if (previousOrNull()?.type == TokenType.SEMICOLON) return
        while (!isAtEnd()) {
            if (peek().type == TokenType.RIGHT_BRACE) return
            if (peek().type == TokenType.VAR || peek().type == TokenType.PRINT ||
                peek().type == TokenType.LEFT_BRACE) return
            if (advance().type == TokenType.SEMICOLON) return
        }
    }

    private fun previousOrNull(): Token? = if (current > 0) tokens[current - 1] else null

    /** Parses every expression in the file, in source order. */
    fun parse(): List<Expr> {
        val expressions = mutableListOf<Expr>()
        while (!isAtEnd()) {
            val expression = try {
                expression()
            } catch (e: ParseError) {
                synchronize()
                null
            }

            if (expression != null) {
                expressions.add(expression)
            }

            // One expression per line: anything still on this line after the
            // expression ends cannot belong to it.
            if (!isAtEnd() && peek().line == previous().line) {
                reportError(peek().line, "Expect end of line after expression.", peek())
                synchronize()
            }
        }
        return expressions
    }

    // The grammar rules, loosest binding first. Each binary level loops to
    // fold left-associatively; the loop form of `( op operand )*` is what
    // makes the tree grow down the left side.

    private fun expression(): Expr = assignment()

    /** Assignment is right-associative and only identifiers are valid targets. */
    private fun assignment(): Expr {
        val expr = or()
        if (match(TokenType.EQUAL)) {
            val equals = previous()
            val value = assignment()
            if (expr is Variable) return Assign(expr.name, value)
            throw error(equals, "Invalid assignment target.")
        }
        return expr
    }

    private fun or(): Expr {
        var expr = and()
        while (matchBinary(TokenType.OR)) {
            val operator = previous()
            val right = and()
            expr = Binary(expr, operator, right)
        }
        return expr
    }

    private fun and(): Expr {
        var expr = equality()
        while (matchBinary(TokenType.AND)) {
            val operator = previous()
            val right = equality()
            expr = Binary(expr, operator, right)
        }
        return expr
    }

    private fun equality(): Expr {
        var expr = comparison()
        while (matchBinary(TokenType.BANG_EQUAL, TokenType.EQUAL_EQUAL)) {
            val operator = previous()
            val right = comparison()
            expr = Binary(expr, operator, right)
        }
        return expr
    }

    private fun comparison(): Expr {
        var expr = term()
        while (matchBinary(TokenType.GREATER, TokenType.GREATER_EQUAL, TokenType.LESS, TokenType.LESS_EQUAL)) {
            val operator = previous()
            val right = term()
            expr = Binary(expr, operator, right)
        }
        return expr
    }

    private fun term(): Expr {
        var expr = factor()
        while (matchBinary(TokenType.MINUS, TokenType.PLUS)) {
            val operator = previous()
            val right = factor()
            expr = Binary(expr, operator, right)
        }
        return expr
    }

    private fun factor(): Expr {
        var expr = unary()
        while (matchBinary(TokenType.SLASH, TokenType.STAR)) {
            val operator = previous()
            val right = unary()
            expr = Binary(expr, operator, right)
        }
        return expr
    }

    private fun unary(): Expr {
        if (match(TokenType.BANG, TokenType.MINUS)) {
            val operator = previous()
            val right = unary()
            return Unary(operator, right)
        }
        return primary()
    }

    private fun primary(): Expr {
        if (match(TokenType.IDENTIFIER)) {
            return Variable(previous())
        }

        if (match(TokenType.NUMBER, TokenType.STRING)) {
            return Literal(previous().literal)
        }

        // The scanner leaves boolean and nil keywords without a literal
        // value, so the parser supplies them.
        if (match(TokenType.TRUE)) {
            return Literal(true)
        }
        if (match(TokenType.FALSE)) {
            return Literal(false)
        }
        if (match(TokenType.NIL)) {
            return Literal(null)
        }

        if (match(TokenType.LEFT_PAREN)) {
            val expr = expression()
            consume(TokenType.RIGHT_PAREN, "Expect ')' after expression.")
            return Grouping(expr)
        }

        throw error(peek(), "Expect expression.")
    }

    // Token-level helpers. Nearly every line of the grammar rules above is a
    // call to one of these.

    /** Current token, not consumed. */
    private fun peek(): Token = tokens[current]

    /** Most recently consumed token. */
    private fun previous(): Token = tokens[current - 1]

    private fun isAtEnd(): Boolean = peek().type == TokenType.EOF

    /** Consumes and returns the current token. */
    private fun advance(): Token {
        if (!isAtEnd()) {
            current++
        }
        return previous()
    }

    private fun check(type: TokenType): Boolean =
        !isAtEnd() && peek().type == type

    /** Consumes the current token only if it is one of the given types. */
    private fun match(vararg types: TokenType): Boolean {
        for (type in types) {
            if (check(type)) {
                advance()
                return true
            }
        }
        return false
    }

    /**
     * Like match(), but for binary operators: only when the operator starts
     * on the same line as the left operand. That is what makes one physical
     * line one expression, even when the next line begins with a token that
     * would otherwise continue the chain (such as unary minus).
     */
    private fun matchBinary(vararg types: TokenType): Boolean =
        peek().line == previous().line && match(*types)

    /** Demands a token of the given type, or reports an error. */
    private fun consume(type: TokenType, message: String): Token {
        if (check(type)) {
            return advance()
        }
        throw error(peek(), message)
    }

    /** Discards tokens until the next line, so parsing can resume there. */
    private fun synchronize() {
        val line = peek().line
        while (!isAtEnd() && peek().line == line) {
            advance()
        }
    }

    private fun error(token: Token, message: String): ParseError {
        reportError(token.line, message, token)
        return ParseError()
    }

    private fun reportError(line: Int, message: String, token: Token) {
        hadError = true
        val where = if (token.type == TokenType.EOF) " at end" else " at '${token.lexeme}'"
        System.err.println("[line $line] Error$where: $message")
    }

    private class ParseError : RuntimeException()
}

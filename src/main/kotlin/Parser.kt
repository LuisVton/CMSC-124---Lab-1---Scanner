/**
 * Recursive-descent parser for Dan's expression and imperative grammar.
 * Lab 5 adds if/else, while, named functions, calls, and return while keeping
 * the Lab 2 parse() entry point and Lab 4 parseProgram() contract intact.
 */
class Parser(private val tokens: List<Token>) {
    private var current = 0
    // In program mode newlines are whitespace; in the frozen Lab 2/3
    // expression mode they separate expressions, so a call's opening paren
    // must share its callee's line.
    private var programMode = false
    var hadError: Boolean = false
        private set

    /** Parses a complete program as declarations until EOF. */
    fun parseProgram(): List<Stmt> {
        programMode = true
        val statements = mutableListOf<Stmt>()
        while (!isAtEnd()) {
            val before = current
            try {
                statements.add(declaration())
            } catch (_: ParseError) {
                synchronizeStatement()
            }
            if (current == before && !isAtEnd()) advance()
        }
        return statements
    }

    private fun declaration(): Stmt = try {
        when {
            match(TokenType.FUN) -> functionDeclaration()
            match(TokenType.VAR) -> varDeclaration()
            else -> statement()
        }
    } catch (error: ParseError) {
        throw error
    }

    private fun functionDeclaration(): Stmt {
        val name = consume(TokenType.IDENTIFIER, "Expect function name.")
        consume(TokenType.LEFT_PAREN, "Expect '(' after function name.")
        val parameters = mutableListOf<Token>()
        if (!check(TokenType.RIGHT_PAREN)) {
            do {
                if (parameters.size >= 255) {
                    throw error(peek(), "Can't have more than 255 parameters.")
                }
                parameters.add(consume(TokenType.IDENTIFIER, "Expect parameter name."))
            } while (match(TokenType.COMMA))
        }
        consume(TokenType.RIGHT_PAREN, "Expect ')' after parameters.")
        consume(TokenType.LEFT_BRACE, "Expect '{' before function body.")
        return FunctionDeclaration(name, parameters, blockContents())
    }

    private fun varDeclaration(): Stmt {
        val name = consume(TokenType.IDENTIFIER, "Expect variable name.")
        val initializer = if (match(TokenType.EQUAL)) expression() else null
        consume(TokenType.SEMICOLON, "Expect ';' after variable declaration.")
        return Var(name, initializer)
    }

    private fun statement(): Stmt = when {
        match(TokenType.PRINT) -> printStatement()
        match(TokenType.IF) -> ifStatement()
        match(TokenType.WHILE) -> whileStatement()
        match(TokenType.RETURN) -> returnStatement()
        match(TokenType.LEFT_BRACE) -> Block(blockContents())
        else -> expressionStatement()
    }

    private fun ifStatement(): Stmt {
        consume(TokenType.LEFT_PAREN, "Expect '(' after 'if'.")
        val condition = expression()
        consume(TokenType.RIGHT_PAREN, "Expect ')' after if condition.")
        val thenBranch = statement()
        // Recursive descent naturally binds else to the nearest unmatched if.
        val elseBranch = if (match(TokenType.ELSE)) statement() else null
        return If(condition, thenBranch, elseBranch)
    }

    private fun whileStatement(): Stmt {
        consume(TokenType.LEFT_PAREN, "Expect '(' after 'while'.")
        val condition = expression()
        consume(TokenType.RIGHT_PAREN, "Expect ')' after while condition.")
        return While(condition, statement())
    }

    private fun returnStatement(): Stmt {
        val keyword = previous()
        val value = if (!check(TokenType.SEMICOLON)) expression() else null
        consume(TokenType.SEMICOLON, "Expect ';' after return value.")
        return Return(keyword, value)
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

    /** Parses declarations until the matching right brace (not consumed here). */
    private fun blockContents(): List<Stmt> {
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
        return statements
    }

    private fun synchronizeStatement() {
        if (isAtEnd()) return
        if (previousOrNull()?.type == TokenType.SEMICOLON) return
        while (!isAtEnd()) {
            if (peek().type == TokenType.RIGHT_BRACE) return
            if (peek().type in setOf(TokenType.FUN, TokenType.VAR, TokenType.PRINT,
                    TokenType.IF, TokenType.WHILE, TokenType.RETURN, TokenType.LEFT_BRACE)) return
            if (advance().type == TokenType.SEMICOLON) return
        }
    }

    private fun previousOrNull(): Token? = if (current > 0) tokens[current - 1] else null

    /** Legacy Lab 2/3 parser entry point: one expression per physical line. */
    fun parse(): List<Expr> {
        programMode = false
        val expressions = mutableListOf<Expr>()
        while (!isAtEnd()) {
            val expr = try { expression() } catch (_: ParseError) { synchronize(); null }
            if (expr != null) expressions.add(expr)
            if (!isAtEnd() && peek().line == previous().line) {
                reportError(peek().line, "Expect end of line after expression.", peek())
                synchronize()
            }
        }
        return expressions
    }

    private fun expression(): Expr = assignment()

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
        while (matchBinary(TokenType.OR)) expr = Binary(expr, previous(), and())
        return expr
    }

    private fun and(): Expr {
        var expr = equality()
        while (matchBinary(TokenType.AND)) expr = Binary(expr, previous(), equality())
        return expr
    }

    private fun equality(): Expr {
        var expr = comparison()
        while (matchBinary(TokenType.BANG_EQUAL, TokenType.EQUAL_EQUAL)) expr = Binary(expr, previous(), comparison())
        return expr
    }

    private fun comparison(): Expr {
        var expr = term()
        while (matchBinary(TokenType.GREATER, TokenType.GREATER_EQUAL, TokenType.LESS, TokenType.LESS_EQUAL)) expr = Binary(expr, previous(), term())
        return expr
    }

    private fun term(): Expr {
        var expr = factor()
        while (matchBinary(TokenType.MINUS, TokenType.PLUS)) expr = Binary(expr, previous(), factor())
        return expr
    }

    private fun factor(): Expr {
        var expr = unary()
        while (matchBinary(TokenType.SLASH, TokenType.STAR)) expr = Binary(expr, previous(), unary())
        return expr
    }

    private fun unary(): Expr {
        if (match(TokenType.BANG, TokenType.MINUS)) return Unary(previous(), unary())
        return call()
    }

    /** Postfix call loop: the callee may be any expression, and calls chain. */
    private fun call(): Expr {
        var expr = primary()
        while ((programMode || peek().line == previous().line) &&
            match(TokenType.LEFT_PAREN)
        ) expr = finishCall(expr)
        return expr
    }

    private fun finishCall(callee: Expr): Expr {
        val arguments = mutableListOf<Expr>()
        if (!check(TokenType.RIGHT_PAREN)) {
            do {
                if (arguments.size >= 255) throw error(peek(), "Can't have more than 255 arguments.")
                arguments.add(expression())
            } while (match(TokenType.COMMA))
        }
        val paren = consume(TokenType.RIGHT_PAREN, "Expect ')' after arguments.")
        return Call(callee, paren, arguments)
    }

    private fun primary(): Expr {
        if (match(TokenType.IDENTIFIER)) return Variable(previous())
        if (match(TokenType.NUMBER, TokenType.STRING)) return Literal(previous().literal)
        if (match(TokenType.TRUE)) return Literal(true)
        if (match(TokenType.FALSE)) return Literal(false)
        if (match(TokenType.NIL)) return Literal(null)
        if (match(TokenType.LEFT_PAREN)) {
            val expr = expression()
            consume(TokenType.RIGHT_PAREN, "Expect ')' after expression.")
            return Grouping(expr)
        }
        throw error(peek(), "Expect expression.")
    }

    private fun peek(): Token = tokens[current]
    private fun previous(): Token = tokens[current - 1]
    private fun isAtEnd(): Boolean = peek().type == TokenType.EOF
    private fun advance(): Token { if (!isAtEnd()) current++; return previous() }
    private fun check(type: TokenType): Boolean = !isAtEnd() && peek().type == type
    private fun match(vararg types: TokenType): Boolean {
        for (type in types) if (check(type)) { advance(); return true }
        return false
    }
    private fun matchBinary(vararg types: TokenType): Boolean =
        peek().line == previous().line && match(*types)
    private fun consume(type: TokenType, message: String): Token =
        if (check(type)) advance() else throw error(peek(), message)
    private fun synchronize() {
        val line = peek().line
        while (!isAtEnd() && peek().line == line) advance()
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

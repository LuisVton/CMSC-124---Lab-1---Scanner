/**
 * Hand-written, single-pass scanner for the Lab 1 language.
 *
 * This class only converts source text into tokens. It does not read files,
 * print tokens, implement the command-line interface, or choose the process
 * exit code. Those responsibilities belong in Main.kt.
 *
 * The scanner intentionally uses character-by-character logic rather than
 * regular expressions.
 */
class Scanner(private val source: String) {
    private val tokens = mutableListOf<Token>()

    // start: first character of the token currently being scanned.
    // current: next character position to read.
    private var start = 0
    private var current = 0

    // line tracks the current source line; startLine tracks the token's line.
    private var line = 1
    private var startLine = 1

    /** True if at least one lexical error was found. */
    var hadError: Boolean = false
        private set

    private val keywords = mapOf(
        "and" to TokenType.AND,
        "else" to TokenType.ELSE,
        "false" to TokenType.FALSE,
        "fun" to TokenType.FUN,
        "if" to TokenType.IF,
        "nil" to TokenType.NIL,
        "or" to TokenType.OR,
        "print" to TokenType.PRINT,
        "return" to TokenType.RETURN,
        "true" to TokenType.TRUE,
        "var" to TokenType.VAR,
        "while" to TokenType.WHILE
    )

    /**
     * Scans the complete source and returns all tokens, including EOF.
     *
     * Create a new Scanner for each source file or REPL input line. Calling
     * this method more than once on the same instance is not supported.
     */
    fun scanTokens(): List<Token> {
        while (!isAtEnd()) {
            start = current
            startLine = line
            scanToken()
        }

        tokens.add(Token(TokenType.EOF, "", null, line))
        return tokens.toList()
    }

    /** Scans one token beginning at the current character. */
    private fun scanToken() {
        when (val c = advance()) {
            '(' -> addToken(TokenType.LEFT_PAREN)
            ')' -> addToken(TokenType.RIGHT_PAREN)
            '{' -> addToken(TokenType.LEFT_BRACE)
            '}' -> addToken(TokenType.RIGHT_BRACE)
            ',' -> addToken(TokenType.COMMA)
            '.' -> addToken(TokenType.DOT)
            '-' -> addToken(TokenType.MINUS)
            '+' -> addToken(TokenType.PLUS)
            ';' -> addToken(TokenType.SEMICOLON)
            '*' -> addToken(TokenType.STAR)

            '!' -> addToken(if (match('=')) TokenType.BANG_EQUAL else TokenType.BANG)
            '=' -> addToken(if (match('=')) TokenType.EQUAL_EQUAL else TokenType.EQUAL)
            '<' -> addToken(if (match('=')) TokenType.LESS_EQUAL else TokenType.LESS)
            '>' -> addToken(if (match('=')) TokenType.GREATER_EQUAL else TokenType.GREATER)

            '/' -> {
                if (match('/')) {
                    // A line comment continues until a newline or end of file.
                    while (peek() != '\n' && !isAtEnd()) {
                        advance()
                    }
                } else {
                    addToken(TokenType.SLASH)
                }
            }

            // Whitespace separates tokens but does not itself produce tokens.
            ' ', '\r', '\t' -> Unit
            '\n' -> line++

            '"' -> scanString()

            else -> when {
                isDigit(c) -> scanNumber()
                isAlpha(c) -> scanIdentifier()
                else -> reportError(startLine, "Unexpected character '$c'.")
            }
        }
    }

    /** Reads a double-quoted string. Newlines inside strings are permitted. */
    private fun scanString() {
        val value = StringBuilder()

        while (!isAtEnd() && peek() != '"') {
            if (peek() == '\n') {
                line++
                value.append(advance())
            } else if (peek() == '\\') {
                advance() // consume the backslash
                if (isAtEnd()) {
                    reportError(startLine, "Unterminated string.")
                    return
                }

                val escaped = advance()
                when (escaped) {
                    'n' -> value.append('\n')
                    'r' -> value.append('\r')
                    't' -> value.append('\t')
                    '"' -> value.append('"')
                    '\\' -> value.append('\\')
                    else -> {
                        reportError(line, "Invalid escape sequence '\\$escaped'.")
                        // Preserve the escaped character so scanning can continue.
                        value.append(escaped)
                    }
                }
            } else {
                value.append(advance())
            }
        }

        if (isAtEnd()) {
            reportError(startLine, "Unterminated string.")
            return
        }

        advance() // closing quote
        addToken(TokenType.STRING, value.toString())
    }

    /** Reads an integer or decimal number. */
    private fun scanNumber() {
        while (isDigit(peek())) {
            advance()
        }

        // A decimal point belongs to the number only when a digit follows it.
        if (peek() == '.' && isDigit(peekNext())) {
            advance()
            while (isDigit(peek())) {
                advance()
            }
        }

        val numberText = source.substring(start, current)
        val numberValue = numberText.toDoubleOrNull()

        if (numberValue == null) {
            reportError(startLine, "Invalid number '$numberText'.")
        } else {
            addToken(TokenType.NUMBER, numberValue)
        }
    }

    /** Reads an identifier, then checks whether it is a reserved word. */
    private fun scanIdentifier() {
        while (isAlphaNumeric(peek())) {
            advance()
        }

        val text = source.substring(start, current)
        val type = keywords[text] ?: TokenType.IDENTIFIER
        addToken(type)
    }

    /** Adds a token with no interpreted literal value. */
    private fun addToken(type: TokenType) {
        addToken(type, null)
    }

    /** Adds a token with an optional interpreted literal value. */
    private fun addToken(type: TokenType, literal: Any?) {
        val lexeme = source.substring(start, current)
        tokens.add(Token(type, lexeme, literal, startLine))
    }

    /** Consumes and returns the current character. */
    private fun advance(): Char = source[current++]

    /** Returns true if the next character is the expected character. */
    private fun match(expected: Char): Boolean {
        if (isAtEnd() || source[current] != expected) {
            return false
        }

        current++
        return true
    }

    /** Looks at the current character without consuming it. */
    private fun peek(): Char =
        if (isAtEnd()) '\u0000' else source[current]

    /** Looks one character ahead without consuming it. */
    private fun peekNext(): Char =
        if (current + 1 >= source.length) '\u0000' else source[current + 1]

    private fun isAtEnd(): Boolean = current >= source.length

    private fun isDigit(c: Char): Boolean = c in '0'..'9'

    // This language's identifiers use ASCII letters and underscore.
    private fun isAlpha(c: Char): Boolean =
        c in 'a'..'z' || c in 'A'..'Z' || c == '_'

    private fun isAlphaNumeric(c: Char): Boolean =
        isAlpha(c) || isDigit(c)

    /** Reports errors to stderr; token output remains the CLI's responsibility. */
    private fun reportError(errorLine: Int, message: String) {
        hadError = true
        System.err.println("[line $errorLine] Error: $message")
    }
}

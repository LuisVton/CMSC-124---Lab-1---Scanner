/**
 * Every token category recognized by the Lab 1 scanner.
 *
 * Keep these names synchronized with the language specification and the
 * output format agreed on by the group.
 */
enum class TokenType {
    // Single-character tokens.
    LEFT_PAREN, RIGHT_PAREN,
    LEFT_BRACE, RIGHT_BRACE,
    COMMA, DOT, MINUS, PLUS,
    SEMICOLON, SLASH, STAR,

    // One- or two-character operators.
    BANG, BANG_EQUAL,
    EQUAL, EQUAL_EQUAL,
    GREATER, GREATER_EQUAL,
    LESS, LESS_EQUAL,

    // Literals and identifiers.
    IDENTIFIER, STRING, NUMBER,

    // Reserved words.
    AND, ELSE, FALSE, FUN, IF, NIL, OR,
    PRINT, RETURN, TRUE, VAR, WHILE,

    // Marks the end of the source.
    EOF
}

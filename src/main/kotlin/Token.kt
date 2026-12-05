/**
 * A token is one meaningful unit read from the source program.
 *
 * type    - the token category (for example, NUMBER or PLUS)
 * lexeme  - the exact characters that appeared in the source
 * literal - the interpreted value, when the token has one
 * line    - the source line where the token begins
 */
data class Token(
    val type: TokenType,
    val lexeme: String,
    val literal: Any?,
    val line: Int
) {
    override fun toString(): String {
        val literalText = when (literal) {
            null -> "null"
            is String -> literal
            is Double -> {
                // Keep whole-number doubles visibly numeric: 4.0, not 4.
                if (literal.isFinite() && literal % 1.0 == 0.0) {
                    "${literal.toLong()}.0"
                } else {
                    literal.toString()
                }
            }
            else -> literal.toString()
        }

        return "Token(type=$type, lexeme=$lexeme, literal=$literalText, line=$line)"
    }
}

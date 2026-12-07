/**
 * A language-level runtime error.
 *
 * Keeping the operator token lets the CLI report the source line where the
 * invalid operation occurred instead of exposing a host-language exception.
 */
class RuntimeError(
    val operator: Token,
    override val message: String
) : RuntimeException(message)

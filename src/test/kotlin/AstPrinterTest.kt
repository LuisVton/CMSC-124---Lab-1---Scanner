import kotlin.test.Test
import kotlin.test.assertEquals

class AstPrinterTest {
    private val printer = AstPrinter()

    private fun operator(type: TokenType, lexeme: String) =
        Token(type, lexeme, null, 1)

    @Test
    fun printsNumericAndOtherLiterals() {
        assertEquals("42.0", printer.print(Literal(42.0)))
        assertEquals("3.25", printer.print(Literal(3.25)))
        assertEquals("hello", printer.print(Literal("hello")))
        assertEquals("true", printer.print(Literal(true)))
        assertEquals("false", printer.print(Literal(false)))
        assertEquals("nil", printer.print(Literal(null)))
    }

    @Test
    fun printsUnaryExpression() {
        val expression = Unary(
            operator(TokenType.MINUS, "-"),
            Literal(5.0)
        )

        assertEquals("(- 5.0)", printer.print(expression))
    }

    @Test
    fun printsBinaryExpressionAndNestedPrecedence() {
        val expression = Binary(
            Literal(2.0),
            operator(TokenType.PLUS, "+"),
            Binary(
                Literal(3.0),
                operator(TokenType.STAR, "*"),
                Literal(4.0)
            )
        )

        assertEquals("(+ 2.0 (* 3.0 4.0))", printer.print(expression))
    }

    @Test
    fun printsGroupingNode() {
        val expression = Grouping(
            Binary(
                Literal(2.0),
                operator(TokenType.PLUS, "+"),
                Literal(3.0)
            )
        )

        assertEquals("(group (+ 2.0 3.0))", printer.print(expression))
    }

    @Test
    fun printsNestedUnaryAndGrouping() {
        val expression = Unary(
            operator(TokenType.BANG, "!"),
            Grouping(
                Unary(
                    operator(TokenType.MINUS, "-"),
                    Literal(8.0)
                )
            )
        )

        assertEquals("(! (group (- 8.0)))", printer.print(expression))
    }
}

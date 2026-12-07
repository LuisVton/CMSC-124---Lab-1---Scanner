import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ParserProgramTest {
    private fun parseProgram(source: String): Pair<Parser, List<Stmt>> {
        val scanner = Scanner(source)
        val tokens = scanner.scanTokens()
        assertFalse(scanner.hadError)
        val parser = Parser(tokens)
        return parser to parser.parseProgram()
    }

    @Test fun parsesVariableDeclarationAndPrintStatement() {
        val (parser, statements) = parseProgram("var answer = 40 + 2; print answer;")
        assertFalse(parser.hadError)
        assertEquals(2, statements.size)
        val declaration = assertIs<Var>(statements[0])
        assertEquals("answer", declaration.name.lexeme)
        assertIs<Binary>(declaration.initializer)
        assertIs<Print>(statements[1])
    }

    @Test fun parsesNestedBlocksToArbitraryDepth() {
        val (parser, statements) = parseProgram("{ { { var x = 1; } } }")
        assertFalse(parser.hadError)
        val first = assertIs<Block>(statements.single())
        val second = assertIs<Block>(first.statements.single())
        val third = assertIs<Block>(second.statements.single())
        assertIs<Var>(third.statements.single())
    }

    @Test fun parsesRightAssociativeAssignment() {
        val (parser, statements) = parseProgram("var a; var b; a = b = 3;")
        assertFalse(parser.hadError)
        val expression = assertIs<Expression>(statements[2]).expression
        val outer = assertIs<Assign>(expression)
        assertEquals("a", outer.name.lexeme)
        val inner = assertIs<Assign>(outer.value)
        assertEquals("b", inner.name.lexeme)
    }

    @Test fun rejectsNonVariableAssignmentTarget() {
        val (parser, statements) = parseProgram("(1 + 2) = 3;")
        assertTrue(parser.hadError)
        assertTrue(statements.isEmpty())
    }

    @Test fun recoversAtNextStatementAfterMissingSemicolon() {
        val (parser, statements) = parseProgram("var x = 1\nprint 2;")
        assertTrue(parser.hadError)
        assertEquals(1, statements.size)
        assertIs<Print>(statements.single())
    }

    @Test fun reportsMissingClosingBrace() {
        val (parser, statements) = parseProgram("{ var x = 1;")
        assertTrue(parser.hadError)
        assertTrue(statements.isEmpty())
    }
}

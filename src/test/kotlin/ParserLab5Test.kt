import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Parser/scanner tests owned by Member 1; these do not depend on runtime work. */
class ParserLab5Test {
    private fun parse(source: String): Pair<Parser, List<Stmt>> {
        val scanner = Scanner(source)
        val tokens = scanner.scanTokens()
        assertFalse(scanner.hadError)
        val parser = Parser(tokens)
        return parser to parser.parseProgram()
    }

    @Test fun scannerRecognizesFunctionAndReturnKeywords() {
        val tokens = Scanner("fun f() { return; }").scanTokens()
        assertEquals(
            listOf(TokenType.FUN, TokenType.IDENTIFIER, TokenType.LEFT_PAREN,
                TokenType.RIGHT_PAREN, TokenType.LEFT_BRACE, TokenType.RETURN,
                TokenType.SEMICOLON, TokenType.RIGHT_BRACE, TokenType.EOF),
            tokens.map { it.type }
        )
    }

    @Test fun parsesIfWithBothBranches() {
        val (parser, statements) = parse("if (true) print 1; else print 2;")
        assertFalse(parser.hadError)
        val conditional = assertIs<If>(statements.single())
        assertIs<Print>(conditional.thenBranch)
        assertIs<Print>(conditional.elseBranch)
    }

    @Test fun parsesIfWithoutAlternative() {
        val (parser, statements) = parse("if (false) print 1;")
        assertFalse(parser.hadError)
        assertNull(assertIs<If>(statements.single()).elseBranch)
    }

    @Test fun danglingElseBelongsToNearestUnmatchedIf() {
        val (parser, statements) = parse(
            "if (true) if (false) print 1; else print 2;"
        )
        assertFalse(parser.hadError)
        val outer = assertIs<If>(statements.single())
        assertNull(outer.elseBranch)
        val inner = assertIs<If>(outer.thenBranch)
        assertIs<Print>(inner.elseBranch)
    }

    @Test fun parsesWhileWithBlockBody() {
        val (parser, statements) = parse("while (false) { print 1; }")
        assertFalse(parser.hadError)
        val loop = assertIs<While>(statements.single())
        assertIs<Block>(loop.body)
    }

    @Test fun parsesFunctionDeclarationAndReturn() {
        val (parser, statements) = parse("fun add(a, b) { return a + b; }")
        assertFalse(parser.hadError)
        val function = assertIs<FunctionDeclaration>(statements.single())
        assertEquals("add", function.name.lexeme)
        assertEquals(listOf("a", "b"), function.parameters.map { it.lexeme })
        val result = assertIs<Return>(function.body.single())
        assertIs<Binary>(result.value)
    }

    @Test fun parsesBareReturn() {
        val (parser, statements) = parse("fun stop() { return; }")
        assertFalse(parser.hadError)
        assertNull(assertIs<Return>(assertIs<FunctionDeclaration>(statements.single()).body.single()).value)
    }

    @Test fun parsesPostfixChainedCallsOnExpressions() {
        val (parser, statements) = parse("print factory()(3);")
        assertFalse(parser.hadError)
        val outerCall = assertIs<Call>(assertIs<Print>(statements.single()).expression)
        assertIs<Call>(outerCall.callee)
        assertEquals(1, outerCall.arguments.size)
    }

    @Test fun parsesZeroAndMultipleArguments() {
        val (parser, statements) = parse("fun zero() { return 0; } print zero(); print sum(1, 2, 3);")
        assertFalse(parser.hadError)
        val zeroCall = assertIs<Call>(assertIs<Print>(statements[1]).expression)
        val sumCall = assertIs<Call>(assertIs<Print>(statements[2]).expression)
        assertTrue(zeroCall.arguments.isEmpty())
        assertEquals(3, sumCall.arguments.size)
    }
}

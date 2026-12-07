import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InterpreterStatementTest {

    /** Executes [source] against one long-lived interpreter, capturing stdout. */
    private fun run(source: String): String {
        val scanner = Scanner(source)
        val tokens = scanner.scanTokens()
        assertFalse(scanner.hadError, "Scanner rejected test source: $source")

        val parser = Parser(tokens)
        val statements = parser.parseProgram()
        assertFalse(parser.hadError, "Parser rejected test source: $source")

        val output = ByteArrayOutputStream()
        val previousOut = System.out
        try {
            System.setOut(PrintStream(output, true, Charsets.UTF_8))
            statements.forEach { interpreter.execute(it) }
        } finally {
            System.setOut(previousOut)
        }
        return output.toString(Charsets.UTF_8).trim()
    }

    private val interpreter = Interpreter()

    @Test fun printStatementWritesTheValue() {
        assertEquals(listOf("5.0"), run("print 2 + 3;").lines())
    }

    @Test fun printStatementWritesStringsRaw() {
        assertEquals(listOf("hello"), run("print \"hello\";").lines())
        assertEquals(listOf("nil"), run("print nil;").lines())
    }

    @Test fun expressionStatementDiscardsItsValue() {
        assertTrue(run("1 + 2;").isEmpty())
    }

    @Test fun varDeclarationBindsItsInitializer() {
        assertEquals(listOf("42.0"), run("var x = 40 + 2; print x;").lines())
    }

    @Test fun varDeclarationWithoutInitializerIsNil() {
        assertEquals(listOf("nil"), run("var x; print x;").lines())
    }

    @Test fun blockScopeShadowsAndRestoresOuterBinding() {
        val output = run("var x = \"outer\"; { var x = \"inner\"; print x; } print x;")
        assertEquals(listOf("inner", "outer"), output.lines())
    }

    @Test fun assignmentUpdatesExistingBinding() {
        assertEquals(listOf("2.0"), run("var x = 1; x = x + 1; print x;").lines())
    }

    @Test fun assignmentInsideExpressionProducesItsValue() {
        assertEquals(listOf("5.0"), run("var a = 1; print (a = 2) + 3;").lines())
    }

    @Test fun redeclarationRebindsTheSameScope() {
        assertEquals(listOf("2.0"), run("var x = 1; var x = 2; print x;").lines())
    }

    @Test fun readingUndeclaredVariableIsARuntimeError() {
        val error = assertFailsWith<RuntimeError> { run("print a;") }
        assertEquals("Undefined variable 'a'.", error.message)
        assertEquals(1, error.operator.line)
    }

    @Test fun assigningUndeclaredVariableIsARuntimeError() {
        val error = assertFailsWith<RuntimeError> { run("a = 1;") }
        assertEquals("Undefined variable 'a'.", error.message)
    }

    @Test fun environmentIsRestoredAfterRuntimeErrorInsideBlock() {
        // The division error unwinds two blocks; the finally must leave the
        // interpreter in the global environment, as a REPL session needs.
        val error = assertFailsWith<RuntimeError> {
            run("var x = 1; { var y = 2; print y / 0; }")
        }
        assertEquals("Division by zero.", error.message)

        // The block's binding is gone: y resolves nowhere.
        val undefined = assertFailsWith<RuntimeError> { run("print y;") }
        assertEquals("Undefined variable 'y'.", undefined.message)

        // Bindings from before the error survive, and new ones still stick.
        assertEquals(listOf("1.0"), run("print x;").lines())
        assertEquals(listOf("3.0"), run("var z = 3; print z;").lines())
    }
}

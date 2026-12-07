import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertNull
import kotlin.test.assertFailsWith

class InterpreterTest {
    private val interpreter = Interpreter()

    private fun evaluate(source: String): Any? {
        val scanner = Scanner(source)
        val tokens = scanner.scanTokens()
        assertFalse(scanner.hadError, "Scanner rejected test source: $source")

        val parser = Parser(tokens)
        val expressions = parser.parse()
        assertFalse(parser.hadError, "Parser rejected test source: $source")
        assertEquals(1, expressions.size)
        return interpreter.evaluate(expressions.single())
    }

    @Test fun evaluatesLiteralValues() {
        assertEquals(12.0, evaluate("12"))
        assertEquals("dan", evaluate("\"dan\""))
        assertEquals(true, evaluate("true"))
        assertEquals(false, evaluate("false"))
        assertNull(evaluate("nil"))
    }

    @Test fun respectsPrecedenceAndGrouping() {
        assertEquals(14.0, evaluate("2 + 3 * 4"))
        assertEquals(20.0, evaluate("(2 + 3) * 4"))
        assertEquals(11.0, evaluate("3 + 4 * 2"))
    }

    @Test fun evaluatesArithmeticAndStrings() {
        assertEquals(6.0, evaluate("10 - 4"))
        assertEquals(12.0, evaluate("3 * 4"))
        assertEquals(4.0, evaluate("20 / 5"))
        assertEquals("hello world", evaluate("\"hello \" + \"world\""))
    }

    @Test fun evaluatesComparisons() {
        assertEquals(true, evaluate("5 > 4"))
        assertEquals(true, evaluate("5 >= 5"))
        assertEquals(false, evaluate("5 < 5"))
        assertEquals(true, evaluate("5 <= 5"))
    }

    @Test fun evaluatesEqualityAcrossTypes() {
        assertEquals(true, evaluate("1 == 1"))
        assertEquals(false, evaluate("1 == \"1\""))
        assertEquals(true, evaluate("nil == nil"))
        assertEquals(true, evaluate("\"same\" == \"same\""))
        assertEquals(true, evaluate("true != false"))
    }

    @Test fun appliesDanTruthinessToNot() {
        assertEquals(true, evaluate("!false"))
        assertEquals(true, evaluate("!nil"))
        assertEquals(false, evaluate("!0"))
        assertEquals(false, evaluate("!\"\""))
        assertEquals(false, evaluate("!true"))
    }

    @Test fun logicalOperatorsShortCircuitAndReturnOperands() {
        assertEquals(false, evaluate("false and true"))
        assertEquals(true, evaluate("true or false"))
        assertEquals("fallback", evaluate("nil or \"fallback\""))
        assertEquals(7.0, evaluate("7 and 7"))
    }

    @Test fun rejectsInvalidOperandTypes() {
        assertEquals("Operands must be two numbers or two strings.",
            assertFailsWith<RuntimeError> { evaluate("\"x\" + 1") }.message)
        assertEquals("Operands must be numbers.",
            assertFailsWith<RuntimeError> { evaluate("\"x\" - 1") }.message)
        assertEquals("Operand must be a number.",
            assertFailsWith<RuntimeError> { evaluate("-\"x\"") }.message)
        assertEquals("Operands must be numbers.",
            assertFailsWith<RuntimeError> { evaluate("\"x\" < 1") }.message)
    }

    @Test fun rejectsDivisionByZero() {
        val error = assertFailsWith<RuntimeError> { evaluate("1 / 0") }
        assertEquals("Division by zero.", error.message)
        assertEquals(1, error.operator.line)
    }
}

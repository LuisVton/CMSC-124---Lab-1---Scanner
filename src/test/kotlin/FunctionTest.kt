import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FunctionTest {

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

    /** Runs [source] and expects it to die with a [RuntimeError]. */
    private fun expectRuntimeError(source: String, message: String) {
        val error = assertFailsWith<RuntimeError> { run(source) }
        assertEquals(message, error.message)
    }

    private val interpreter = Interpreter()

    @Test fun callBindsArgumentsPositionally() {
        val output = run("fun add(a, b) { return a + b; } print add(1, 2); print add(10, 20);")
        assertEquals(listOf("3.0", "30.0"), output.lines())
    }

    @Test fun zeroArgumentFunctionRunsOnEveryCall() {
        val output = run("fun touch() { print \"hi\"; } touch(); touch();")
        assertEquals(listOf("hi", "hi"), output.lines())
    }

    @Test fun fallingOffTheEndOfTheBodyReturnsNil() {
        assertEquals(listOf("nil"), run("fun f() { var x = 1; } print f();").lines())
        assertEquals(listOf("nil"), run("fun g() { return; } print g();").lines())
    }

    @Test fun argumentsEvaluateLeftToRight() {
        val output = run(
            "fun tag(x) { print \"arg \" + x; return x; }" +
                "fun add(a, b) { return a + b; }" +
                "print add(tag(\"first\"), tag(\"second\"));"
        )
        assertEquals(listOf("arg first", "arg second", "firstsecond"), output.lines())
    }

    @Test fun returnPropagatesThroughNestedControlFlow() {
        val output = run(
            "fun find(target) { while (true) { if (target <= 0) { return \"done\"; }" +
                "target = target - 1; if (target == 2) { return target; } } return \"never\"; }" +
                "print find(0); print find(5); print find(1);"
        )
        assertEquals(listOf("done", "2.0", "done"), output.lines())
    }

    @Test fun recursionSeesItsOwnBinding() {
        val output = run(
            "fun fib(n) { if (n <= 1) { return n; } return fib(n - 1) + fib(n - 2); }" +
                "print fib(0); print fib(10);"
        )
        assertEquals(listOf("0.0", "55.0"), output.lines())
    }

    @Test fun mutualRecursionResolvesAtCallTime() {
        val output = run(
            "fun isEven(n) { if (n == 0) { return true; } return isOdd(n - 1); }" +
                "fun isOdd(n) { if (n == 0) { return false; } return isEven(n - 1); }" +
                "print isEven(10); print isOdd(10);"
        )
        assertEquals(listOf("true", "false"), output.lines())
    }

    @Test fun functionsAreFirstClassValues() {
        val output = run(
            "fun apply(f, x) { return f(x); }" +
                "fun addTen(x) { return x + 10; }" +
                "print apply(addTen, 5);" +
                "fun makeAdder(base) { fun add(x) { return base + x; } return add; }" +
                "var addTwo = makeAdder(2); print addTwo(3); print makeAdder(10)(1);"
        )
        assertEquals(listOf("15.0", "5.0", "11.0"), output.lines())
    }

    @Test fun closuresFromOneFactoryKeepIndependentState() {
        val output = run(
            "fun makeCounter() { var count = 0; fun inc() { count = count + 1; return count; } return inc; }" +
                "var a = makeCounter(); var b = makeCounter();" +
                "print a(); print a(); print b(); print a();"
        )
        assertEquals(listOf("1.0", "2.0", "1.0", "3.0"), output.lines())
    }

    @Test fun capturedBindingsSurviveTheDefiningCall() {
        val output = run(
            "fun makeGreeter(prefix) { fun greet(name) { print prefix + \" \" + name; } return greet; }" +
                "var hi = makeGreeter(\"Hi\"); hi(\"Dan\"); hi(\"Ren\");"
        )
        assertEquals(listOf("Hi Dan", "Hi Ren"), output.lines())
    }

    @Test fun scopeIsLexicalNotDynamic() {
        val output = run(
            "var greeting = \"Hello\";" +
                "fun greet() { print greeting; }" +
                "fun rude() { var greeting = \"Go away\"; greet(); }" +
                "rude();"
        )
        assertEquals(listOf("Hello"), output.lines())
    }

    @Test fun arityIsCheckedForUserFunctions() {
        expectRuntimeError(
            "fun add(a, b) { return a + b; } print add(1);",
            "Expected 2 arguments but got 1."
        )
        expectRuntimeError(
            "fun add(a, b) { return a + b; } print add(1, 2, 3);",
            "Expected 2 arguments but got 3."
        )
    }

    @Test fun arityIsCheckedForNativeFunctions() {
        expectRuntimeError("print clock(1);", "Expected 0 arguments but got 1.")
        expectRuntimeError("print type();", "Expected 1 arguments but got 0.")
    }

    @Test fun callingANonCallableIsARuntimeError() {
        expectRuntimeError("var x = 5; x();", "Can only call functions.")
        expectRuntimeError("nil();", "Can only call functions.")
    }

    @Test fun returnOutsideAFunctionIsARuntimeError() {
        expectRuntimeError("return 1;", "Cannot return from top-level code.")
        expectRuntimeError("{ return 1; }", "Cannot return from top-level code.")
    }

    @Test fun nativeFunctionsAreDefinedBeforeUserCode() {
        val output = run(
            "print type(123); print type(\"hi\"); print type(true); print type(nil);" +
                "fun f() {} print type(f); print type(clock);"
        )
        assertEquals(
            listOf("number", "string", "boolean", "nil", "function", "function"),
            output.lines()
        )
        assertTrue(run("print clock() > 0;").startsWith("true"))
        assertEquals(
            listOf("2.0", "2.0", "0.0", "-3.0"),
            run("print floor(2.9); print floor(2); print floor(0.1); print floor(-2.1);").lines()
        )
    }

    @Test fun nativeTypeErrorsAreDanRuntimeErrors() {
        expectRuntimeError("print floor(\"x\");", "Operand must be a number.")
    }

    @Test fun environmentIsRestoredAfterRuntimeErrorInsideFunction() {
        // The division error unwinds the call frame and the function body;
        // the interpreter must land back in the global environment.
        val error = assertFailsWith<RuntimeError> {
            run("var x = 1; fun fail() { var y = 2; print y / 0; } fail();")
        }
        assertEquals("Division by zero.", error.message)

        // The function's local binding is gone: y resolves nowhere.
        val undefined = assertFailsWith<RuntimeError> { run("print y;") }
        assertEquals("Undefined variable 'y'.", undefined.message)

        // Bindings from before the error survive, and new ones still stick.
        assertEquals(listOf("1.0"), run("print x;").lines())
        assertEquals(listOf("3.0"), run("var z = 3; print z;").lines())
    }
}

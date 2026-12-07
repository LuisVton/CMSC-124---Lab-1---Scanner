import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class EnvironmentTest {

    private fun identifier(name: String, line: Int = 1) =
        Token(TokenType.IDENTIFIER, name, null, line)

    @Test fun getReturnsValueDefinedLocally() {
        val environment = Environment()
        environment.define("x", 42.0)
        assertEquals(42.0, environment.get(identifier("x")))
    }

    @Test fun getWalksEnclosingChain() {
        val global = Environment()
        global.define("x", 1.0)
        val inner = Environment(global)
        assertEquals(1.0, inner.get(identifier("x")))
    }

    @Test fun getPrefersInnermostBinding() {
        val global = Environment()
        global.define("x", "outer")
        val inner = Environment(global)
        inner.define("x", "inner")
        assertEquals("inner", inner.get(identifier("x")))
        assertEquals("outer", global.get(identifier("x")))
    }

    @Test fun assignUpdatesInnermostBindingAndLeavesOuterIntact() {
        val global = Environment()
        global.define("x", "outer")
        val inner = Environment(global)
        inner.define("x", "inner")
        inner.assign(identifier("x"), "changed")
        assertEquals("changed", inner.get(identifier("x")))
        assertEquals("outer", global.get(identifier("x")))
    }

    @Test fun assignWalksOutwardThroughSeveralLinks() {
        val global = Environment()
        global.define("x", 1.0)
        val middle = Environment(global)
        val inner = Environment(middle)
        inner.assign(identifier("x"), 2.0)
        assertEquals(2.0, global.get(identifier("x")))
    }

    @Test fun defineOverwritesSameScopeBinding() {
        val environment = Environment()
        environment.define("x", 1.0)
        environment.define("x", 2.0)
        assertEquals(2.0, environment.get(identifier("x")))
    }

    @Test fun getUndefinedNameReportsRuntimeErrorWithTokenLine() {
        val environment = Environment()
        val error = assertFailsWith<RuntimeError> {
            environment.get(identifier("a", line = 3))
        }
        assertEquals("Undefined variable 'a'.", error.message)
        assertEquals(3, error.operator.line)
    }

    @Test fun assignUndefinedNameReportsRuntimeError() {
        val environment = Environment()
        val error = assertFailsWith<RuntimeError> {
            environment.assign(identifier("a"), 1.0)
        }
        assertEquals("Undefined variable 'a'.", error.message)
    }

    @Test fun nilIsAStorableValue() {
        val environment = Environment()
        environment.define("x", null)
        assertNull(environment.get(identifier("x")))
    }
}

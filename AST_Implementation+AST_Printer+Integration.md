# Lab 2 — Member 1 contribution: AST and AST printer

This contribution adds the expression data model and its textual printer. It
does **not** implement the recursive-descent parser, CLI flag, REPL behavior,
or Lab 2 end-to-end harness tests; those are partner/shared integration work.

## Files added

- `src/main/kotlin/Expr.kt`
  - `sealed interface Expr`
  - `Literal(value: Any?)`
  - `Unary(operator: Token, right: Expr)`
  - `Binary(left: Expr, operator: Token, right: Expr)`
  - `Grouping(expression: Expr)`
- `src/main/kotlin/AstPrinter.kt`
  - `AstPrinter().print(expression)` returns a prefix-form string.
- `src/test/kotlin/AstPrinterTest.kt`
  - Tests literal formatting, unary/binary expressions, nested expressions,
    and explicit grouping.

## AST constructors for the parser

The parser should create these nodes:

```kotlin
// 2 + 3
Binary(
    Literal(2.0),
    plusToken,
    Literal(3.0)
)

// -3
Unary(minusToken, Literal(3.0))

// (2 + 3)
Grouping(
    Binary(Literal(2.0), plusToken, Literal(3.0))
)

// true, false, nil, "text", and numeric literals
Literal(true)
Literal(false)
Literal(null)
Literal("text")
Literal(12.0)
```

Keep the operator as the original `Token`, not just its lexeme. This preserves
its `TokenType`, spelling, and source line for later stages.

## Printer output examples

| Source expression | AST printer output |
|---|---|
| `2 + 3 * 4` | `(+ 2.0 (* 3.0 4.0))` |
| `(2 + 3)` | `(group (+ 2.0 3.0))` |
| `-5` | `(- 5.0)` |
| `!true` | `(! true)` |
| `nil` | `nil` |
| `"hello"` | `hello` |

The printer deliberately prints string literal values without adding quotation
marks, matching the usual Crafting Interpreters-style AST printer.

## Integration point

Once the parser returns `List<Expr>` (or another agreed collection shape),
the CLI can print each parsed expression with:

```kotlin
val printer = AstPrinter()
for (expression in expressions) {
    println(printer.print(expression))
}
```

Coordinate the parser return type and exact constructor names with your partner
before merging. Do not replace `Main.kt` with this contribution.

## Build and test

From the project root:

```bash
./build.sh
./gradlew test
```

The existing Lab 0 and Lab 1 files are preserved in this package. The parser
and Lab 2 command-line integration still need to be added by the group.

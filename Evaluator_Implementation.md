# Lab 3 — Member 1 implementation

This package contains Member 1's evaluator/runtime implementation, evaluator unit tests, and inline test cases for the expression semantics implemented here.

## Added production files

- `src/main/kotlin/Interpreter.kt`: recursive AST evaluator, runtime type checks, arithmetic, comparisons, equality, truthiness, and short-circuit logical operators.
- `src/main/kotlin/RuntimeError.kt`: language-level runtime exception carrying the operator token (including its source line).

## Public integration interface

```kotlin
val interpreter = Interpreter()
val value: Any? = interpreter.evaluate(expression)
```

Catch `RuntimeError` at the CLI boundary. Its `operator.line` identifies the source line and its `message` contains the language-level diagnostic. File mode should print the diagnostic to stderr and exit 70; REPL mode should print it and continue. Do not catch it inside each recursive evaluator call.

## Runtime value representation and semantics implemented

- `Any?` stores values; numbers are `Double`, strings are `String`, booleans are `Boolean`, and Dan nil is `null`.
- Only `false` and `nil` are falsey; every other value (including `0` and `""`) is truthy.
- `+` adds two numbers or concatenates two strings. Mixed types are a runtime error.
- `-`, `*`, `/`, and numeric comparisons require two numbers. Unary `-` requires one number.
- Equality accepts all types; different runtime types compare unequal.
- Division by positive or negative zero is a runtime error.
- Ordinary binary operands evaluate left-to-right.
- `and` and `or` short-circuit and return one of their operands, rather than coercing the result to Boolean.

## Printing contract for CLI integration

The evaluator returns values, not display strings. The CLI should format them consistently: `Double` whole values as e.g. `5.0`, strings without quotes, booleans as `true`/`false`, and null as `nil`. Keep this formatting in one shared helper when integrating file mode and REPL.

## Verification

`src/test/kotlin/InterpreterTest.kt` tests the evaluator directly through the existing scanner and parser. `tests/lab3/` includes inline tests for the Member 1 semantics. The Lab 3 command-line harness tests cannot pass until Member 2 integrates `--eval` in `Main.kt`.

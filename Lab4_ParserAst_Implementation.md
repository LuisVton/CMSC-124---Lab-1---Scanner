# Lab 4 — Member 1 implementation handoff

## Scope delivered

- `Expr.kt`: `Variable` and `Assign` expression nodes.
- `Stmt.kt`: `Expression`, `Print`, `Var`, and `Block` statement nodes.
- `Parser.kt`: `parseProgram()` plus declaration, statement, block, and right-associative assignment parsing.
- Parser synchronization at semicolons, closing braces, and statement starters, with a progress guard against infinite loops.
- `AstPrinter.kt`: formatting support for the two new expression nodes.
- `ParserProgramTest.kt`: parser-focused unit tests.
- `tests/lab4/`: inline-mode program fixtures covering successful grammar and syntax failures.
- `README.md`: Lab 4 grammar and parser interface documentation.

## Interface for Member 2

The interpreter should call `Parser(tokens).parseProgram()` to obtain `List<Stmt>`.

Statement node fields:

- `Expression.expression: Expr`
- `Print.expression: Expr`
- `Var.name: Token`, `Var.initializer: Expr?`
- `Block.statements: List<Stmt>`

Expression node fields:

- `Variable.name: Token`
- `Assign.name: Token`, `Assign.value: Expr`

`parse()` remains the Lab 2/3 expression-only entry point. Do not replace it when adding the plain-file execution path.

## Integration note

`Interpreter.kt` currently has a temporary exhaustive-match branch for `Variable` and `Assign`, so this parser-focused branch remains compilable before the environment implementation is merged. Member 2 must replace that placeholder with environment-backed evaluation. The existing `Main.kt` still has the Lab 3 command behavior; Member 2 owns the new plain `./run <file>` program execution path and REPL statement execution.

## Validation

The Kotlin main sources compile with the locally available Kotlin compiler (`kotlinc src/main/kotlin/*.kt`). The Gradle build and JUnit suite could not be run in this environment because the Gradle 8.10.2 wrapper distribution was not cached and network access to `services.gradle.org` was unavailable. The parser entry point was additionally smoke-tested for nested declarations and recovery after a missing semicolon.

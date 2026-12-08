# Lab 5 — Member 2 implementation handoff: Interpreter, Environment, and Functions

## Scope delivered

- `Interpreter.kt`: evaluation of `If`, `While`, `Function`, and `Return`
  statements and of `Call` expressions, plus the global environment with the
  native functions installed before any user code runs.
- `Callable.kt`: the single callable interface (`arity()` + `call()`).
- `UserFunction.kt`: user functions — closure capture, fresh call
  environment, parameter binding, body execution, return handling.
- `NativeFunction.kt`: `clock()`, `type(value)`, and `floor(value)`.
- `ReturnSignal.kt`: the stack-trace-free return courier.
- `Main.kt` runtime path verified against the new error kinds: every call
  failure is a `RuntimeError`, so the existing stderr + exit 70 handling
  needed no changes.
- `FunctionTest.kt`: unit tests for calls, closures, arity, return
  propagation, natives, and environment restoration after errors.
- `tests/lab5/`: 21 inline-mode fixtures (manifest + annotated `.dan` files).
- `examples/collatz.dan`: the non-trivial showcase program.
- `README.md`: Lab 5 grammar, native function table, function and capture
  decisions, changelog entry.
- Parser-side support (Member 1's usual scope) was implemented here as well
  — AST nodes `If`/`While`/`Function`/`Return`/`Call`, the `fun`/`return`
  keywords, and the grammar rules — so the full suite runs green; coordinate
  attribution with Luis before the defense.

## Interface for the parser

`Parser(tokens).parseProgram()` returns `List<Stmt>` including:

- `If.condition: Expr`, `If.thenBranch: Stmt`, `If.elseBranch: Stmt?`
- `While.condition: Expr`, `While.body: Stmt`
- `Function.name: Token`, `Function.params: List<Token>`, `Function.body: List<Stmt>`
- `Return.keyword: Token`, `Return.value: Expr?`
- `Call.callee: Expr`, `Call.paren: Token`, `Call.arguments: List<Expr>`

## How a call executes

1. Evaluate the callee, then the arguments left to right, in the call-site
   environment.
2. Reject non-callables: `Can only call functions.`
3. Check arity against `Callable.arity()`: `Expected N arguments but got M.`
   (One check site serves user functions and natives alike.)
4. `UserFunction.call` creates a fresh `Environment` whose enclosing
   environment is the function's captured closure, binds parameters with
   `define`, and runs the body through `Interpreter.executeBlock`, whose
   `finally` restores the caller's environment on every exit path.

## Scope chain (lexical)

```text
Global Environment          <- natives (clock, type, floor) defined here
    |                              before user code runs
    v
Function Declaration Environment
    |                              <- captured by the UserFunction object;
    v                                 survives the declaring call's return
Function Call Environment     <- fresh per call; parameters bound here
    |
    v
Local Variables (blocks, loop bodies)
```

The call environment's parent is the *declared-in* environment, never the
caller's, so Dan is lexically scoped (`tests/lab5/lexical-scope.dan` proves
it with the greet/rude program). Each factory call captures a distinct
environment, so independent closures keep independent state
(`tests/lab5/closures.dan`).

## Return propagation

`return` throws `ReturnSignal(value)`, constructed with stack-trace capture
disabled since it is thrown on every call. It unwinds blocks, loops, and
conditionals without any of them knowing returns exist; only
`UserFunction.call` catches it. A function whose body completes without a
`return` produces `nil`. `return` outside any function is detected with a
call-depth counter and reported as `Cannot return from top-level code.`
(exit 70).

## Native functions

| Name | Arity | Returns | Notes |
|---|---|---|---|
| `clock()` | 0 | Double seconds | `System.currentTimeMillis() / 1000.0` |
| `type(v)` | 1 | String | `number`, `string`, `boolean`, `nil`, `function` |
| `floor(v)` | 1 | Double | `Math.floor`; non-number operand is a runtime error. Double-only arithmetic gives Dan no parity test without it — the Collatz example depends on it. |

Natives report type errors through `Interpreter.runtimeError(message)`,
which attaches the parenthesis token of the call in progress, so the
diagnostic keeps the standard `[line N] Runtime error:` format.

## Runtime error path

All new failure modes — non-callable callee, wrong arity, undefined variable
or division by zero inside a function, top-level return — are `RuntimeError`s
thrown through the same stack that `Main.kt` already catches, so file mode
prints to stderr and exits 70 and the REPL returns to the prompt, with the
Lab 3 diagnostic format unchanged. `executeBlock`'s `finally` guarantees the
environment is restored after an error unwinds a call; `FunctionTest`
asserts this directly.

## Tests

- `tests/lab5/`: 21 files, inline mode. The 15 instructor-specified files
  plus `conditionals`, `while`, `function-runtime-error`, `return_top_level`,
  `native-floor`, and `floor-type-error`. The "also test" items are covered:
  independent closures (`closures.dan`), function as argument and as result
  (`higher-order.dan`), recursive Fibonacci (`function-recursion.dan`), and
  environment restoration after a runtime error (`FunctionTest`).
- `src/test/kotlin/FunctionTest.kt`: 18 unit tests.
- All six harness folders pass locally (79 tests) and `./gradlew test` is
  green.

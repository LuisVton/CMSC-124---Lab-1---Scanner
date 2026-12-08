# Dan

## Creators

- Luis Victor Borbolla ([LuisVton](https://github.com/LuisVton))
- Dan Gabriel Guevara ([d4landan](https://github.com/d4landan))

## Overview

Dan is a small, dynamically typed, imperative language built for the CMSC 124
laboratory. It is the group's vehicle for learning how a programming language
works from source text to execution: the scanner described here, a parser in
Lab 2, and an interpreter in the labs after that. Dan is deliberately boring —
a C-flavored language with `var` declarations, `print`, `if`/`else` and
`while` control flow, and first-class functions — so that every stage of its
implementation stays small enough to finish, test, and defend in one semester.
Writing Dan feels like writing a trimmed-down, beginner-friendly C: statements
end in semicolons, blocks wear braces, and nothing is implicit.

## Host language and build

- Host language: Kotlin 2.0.20 on the JVM, JDK 21
- Version metadata: `build.gradle.kts` (Kotlin plugin and `jvmToolchain(21)`),
  `gradle/wrapper/gradle-wrapper.properties` (Gradle 8.10.2)
- Build: `./build.sh` (runs `./gradlew installDist`)
- A fresh clone needs JDK 21 and a shell that runs the committed Gradle
  wrapper. On Windows, run everything from Git Bash.

## Running it

| Command | What it does |
|---|---|
| `./run <file>` | Executes a Dan program. |
| `./run --tokenize <file>` | Prints the token stream for one source file. |
| `./run --parse <file>` | Prints the parsed tree. |
| `./run --eval <file>` | Evaluates each expression and prints its value. |
| `./run` | Starts the REPL, which executes statements line by line, keeps state across lines, and prints the value of a bare expression. |

Exit codes: 0 when a run finishes cleanly, 65 when the scanner or parser
rejects the input before anything runs, 70 when evaluation starts and then
hits a runtime error.

## File extension

`.dan` — must match the `ext` field in every `tests/lab*/manifest.json`.

## Lexical structure

### Keywords

| Keyword | Purpose |
|---|---|
| `var` | Declares a variable. |
| `print` | Prints a value to standard output. |
| `if` | Begins a conditional. |
| `else` | The alternative branch of an `if`. |
| `while` | Begins a loop. |
| `fun` | Declares a named function. |
| `return` | Exits a function, carrying a value to the caller. |
| `true` | The boolean true literal. |
| `false` | The boolean false literal. |
| `fun` | Declares a named function. |
| `return` | Returns a value from the current function. |
| `nil` | The absence of a value. |
| `and` | Logical conjunction. |
| `or` | Logical disjunction. |

Every word in this list is reserved: none of them may be used as a variable
name. 

### Operators

| Operator | Category | Operands | Associativity | Precedence |
|---|---|---|---|---|
| `(` `)` | grouping | — | none | 9 (highest) |
| `f(…)` | call | postfix | left | 8 |
| `!` `-` | unary | unary | right | 7 |
| `*` `/` | arithmetic | binary | left | 6 |
| `+` `-` | arithmetic | binary | left | 5 |
| `>` `>=` `<` `<=` | comparison | binary | left | 4 |
| `==` `!=` | equality | binary | left | 3 |
| `and` | logical | binary | left | 2 |
| `or` | logical | binary | left | 1 (loosest) |
| `=` | assignment | binary | right | — |

Precedence and associativity are binding as of Lab 2, encoded in the grammar
below; this table is a summary of it. 1 is the loosest binding. Calls arrived
in Lab 5: a pair of parentheses applied to whatever expression precedes them,
so `-f(x)` means `-(f(x))` and `get()(1)` calls the result of `get()`.

### Literals

| Kind | Syntax | Produces |
|---|---|---|
| number | `42`, `3.14`, `0.5` | a Double value |
| string | `"hello"`, escapes `\n` `\r` `\t` `\"` `\\` supported; may span lines | the decoded String value |
| boolean | `true`, `false` | the Boolean value |
| nil | `nil` | the absence of a value |

Numbers are Doubles only — there is no separate integer type. A `.` joins a
number only when a digit follows it, so `3.14` is one number, `3.toString`
is `3` `.` `toString`, and `123.` and `.5` scan as a number plus a `.` token.

### Identifiers

- Start characters: ASCII letters (`a`–`z`, `A`–`Z`) or `_`
- Continue characters: ASCII letters, digits, or `_`
- Case-sensitive: yes
- An identifier is scanned in full before it is checked against the keyword
  table, so `variable` and `iffy` are identifiers, not `var`/`if` fragments.

### Comments

- Line comments: `//` through the end of the line
- Block comments: not supported
- Nesting: not applicable (line comments only)
- Harness note: `tests/lab3/manifest.json` sets `comment_prefix` to `//` so
  the inline-mode harness can find annotations inside comments.

## Whitespace and termination

- Whitespace significant: no — spaces, tabs, and carriage returns are
  discarded; newlines are discarded but counted for line numbers, and the
  parser uses those numbers to split a file into expressions.
- Statement terminator: `;` (the scanner carries the token; the parser
  enforces it when statements arrive in Lab 4). Lab 2 has no statements — a
  file is a sequence of expressions, one per line, as described under
  Grammar.
- Block delimiters: `{` `}`
- Grouping delimiters: `(` `)`

## Token output format

```
Token(type=VAR, lexeme=var, literal=null, line=1)
```

One token per line, in source order, ending with an EOF token. Fields: `type`
(the token category), `lexeme` (the exact source text), `literal` (the decoded
value, or `null` when there is none), `line` (the line where the token
starts). Whole-number Doubles print with a trailing `.0`. The output is
deterministic: the same input always prints the same bytes. Frozen as of Lab
1; changes are recorded in the changelog.

## Grammar

This context-free grammar describes the expression syntax introduced in Lab 2.
Terminals are the tokens the Lab 1 scanner emits, written in quotes; `*`
means zero or more repetitions and `|` means choice. Precedence is encoded
by stratification: each level delegates to the level below it, so a
looser-binding rule only ever receives finished tighter-binding subtrees.
There is no precedence check anywhere in the code — correctness falls out of
the call order.

```
expression  → or
or          → and ( "or" and )*
and         → equality ( "and" equality )*
equality    → comparison ( ( "!=" | "==" ) comparison )*
comparison  → term ( ( ">" | ">=" | "<" | "<=" ) term )*
term        → factor ( ( "-" | "+" ) factor )*
factor      → unary ( ( "/" | "*" ) unary )*
unary       → ( "!" | "-" ) unary | primary
primary     → NUMBER | STRING | "true" | "false" | "nil" | "(" expression ")"
```

From loosest to tightest: `or`, `and`, equality, comparison, term, factor,
unary, primary. Every binary operator is left-associative — the `*` loops
fold the tree down the left side, so `1 - 2 - 3` means `(1 - 2) - 3`. Unary
operators are right-associative through recursion, so `--10` and `!!true`
parse.

A file is a sequence of expressions, one per line. The newline is not a
token; an expression starts at the first token on a line, and any token left
on that line after the expression ends is a syntax error. An expression may
span physical lines when the syntax demands it — inside a parenthesized
group or a multiline string. A binary operator must begin on the same line
as its left operand, so a new line always starts a new expression.

Since Lab 5, a primary may be followed by call parentheses (`f(1)`,
`get()(2)`); in this frozen expression mode the opening parenthesis must
start on the same line as the callee, like a binary operator.

Not in this Lab 2 expression grammar: `=` assignment, identifiers, and the
statement keywords (`var`, `print`, `if`, `else`, `while`, `fun`, `return`).
In the frozen `--parse`/`--eval` mode, a line beginning with one is a syntax
error. They are part of the Lab 4 program grammar above.

## Lab 5 program grammar

Lab 4 added imperative statements and lexical block scopes; Lab 5 completes
the statement set with control flow and functions. A complete source file is
a sequence of declarations. Declarations and statements are separated by
semicolons; physical newlines are whitespace and no longer delimit programs.

```text
program       → declaration* EOF ;
declaration   → funDecl | varDecl | statement ;
funDecl       → "fun" IDENTIFIER "(" parameters? ")" block ;
parameters    → IDENTIFIER ( "," IDENTIFIER )* ;
varDecl       → "var" IDENTIFIER ( "=" expression )? ";" ;
statement     → ifStmt | whileStmt | returnStmt | printStmt | exprStmt | block ;
ifStmt        → "if" "(" expression ")" statement ( "else" statement )? ;
whileStmt     → "while" "(" expression ")" statement ;
returnStmt    → "return" expression? ";" ;
printStmt     → "print" expression ";" ;
exprStmt      → expression ";" ;
block         → "{" declaration* "}" ;
expression    → assignment ;
assignment    → IDENTIFIER "=" assignment | or ;
call          → primary ( "(" arguments? ")" )* ;
arguments     → expression ( "," expression )* ;
```

The existing `or`, `and`, equality, comparison, term, factor, unary, and
primary precedence rules remain unchanged. Assignment is right-associative
and its left side must be an identifier. Identifiers are valid primary
expressions and read the binding selected by the runtime environment.

The branches of `if`/`while` are single statements, which is what makes
single-statement branches, `else if` chains, and nested loops work with no
extra grammar. A dangling `else` binds to the nearest unmatched `if`, which
recursive descent produces naturally. Calling is a postfix operator — a pair
of parentheses applied to whatever expression precedes them — so
`getCallback()()` parses as a call whose callee is itself a call.

A declaration is legal at top level and inside a block. `print`, expression,
`if`, `while`, and `return` statements are legal at either location. Blocks
may nest to arbitrary depth. A `var` declaration creates a binding in the
current scope; assignment updates an already-existing binding and never
implicitly declares one. The runtime uses lexical scope: lookup checks the
innermost environment first, then its enclosing environment. Nested
declarations may shadow outer declarations.

The Lab 4 parser entry point is `parseProgram()`, which returns `List<Stmt>`.
The legacy `parse()` expression entry point remains for the Lab 2 and Lab 3
flags. The statement AST consists of `Var`, `Print`, `Expression`, `Block`,
`If`, `While`, `Function`, and `Return`; expression nodes add `Variable`,
`Assign`, and `Call`.

## Parse output format

The parser prints one expression tree per line, in prefix parenthesized
form: every operator sits inside a parenthesis with exactly its own
operands, so the grouping can be read without knowing Dan's precedence
rules. That is also why the tests compare against it.

- number: whole Doubles keep a decimal point — `2.0`, `3.14`
- string: the raw decoded value, without quotes — `"hello"` prints as
  `hello`; escapes are decoded by the scanner, so an embedded newline
  appears literally in the output
- booleans and nil: `true`, `false`, `nil`
- unary: `(op operand)` — e.g. `(- 1.0)`
- binary: `(op left right)` — e.g. `(+ 1.0 (* 2.0 3.0))`
- grouping: `(group inner)` — the parentheses themselves are not kept in
  the tree
- call: `(call callee arg1 arg2)` — e.g. `(call f 1.0)`, with the callee
  first and the arguments in source order

Example:

```
(+ 2.0 (* 3.0 4.0))
(* (group (+ 2.0 3.0)) 4.0)
(- (- 1.0 2.0) 3.0)
(- (group (+ 4.0 5.0)))
```

A file with any syntax error prints nothing to stdout: diagnostics go to
stderr only, and the process exits 65. This format is frozen; changes are
recorded in the changelog.

## Semantics

The evaluator walks each expression tree post-order — children first, then
the node's own operation — so the Lab 2 tree shape alone decides precedence.
Values are stored uniformly in Kotlin's `Any?`: numbers are `Double`, strings
are `String`, booleans are `Boolean`, and Dan `nil` is `null`. The host is
statically typed, so `Any?` is the one slot that can hold any of Dan's
values, and each operator interrogates the runtime type it receives.

### Printing values

`print` statements, `--eval`, and the REPL share one formatter, so a value
prints the same way everywhere:

| Value | Prints as |
|---|---|
| number | the Double's text; whole numbers keep a trailing `.0` — `5.0` |
| string | the raw value, no quotes |
| boolean | `true` / `false` |
| nil | `nil` |

### Truthiness

Only `false` and `nil` are falsey; every other value — including `0` and the
empty string — is truthy. `!` negates through this rule, and `and`/`or` use
it to decide whether their right operand needs evaluating.

### Operators

| Operator | Rules |
|---|---|
| `+` | two numbers: their sum; two strings: their concatenation; anything mixed: runtime error `Operands must be two numbers or two strings.` |
| `-` `*` `/` | two numbers; anything else: runtime error `Operands must be numbers.` |
| `>` `>=` `<` `<=` | two numbers, returning a boolean; anything else: the same runtime error |
| unary `-` | one number; anything else: runtime error `Operand must be a number.` |
| `==` `!=` | any pair of values; values of different runtime types are never equal, so `1 == "1"` is `false`, not an error; `nil` equals only `nil` |
| `and` `or` | short-circuit: the right operand is evaluated only when the left is truthy (`and`) or falsey (`or`); they return one of their operands instead of coercing to boolean |

Operands evaluate left to right in every binary expression. The order is
fixed so that once operands can perform side effects (Lab 5), the observable
order matches the source order.

### Division by zero

Dividing by zero — including negative zero — is a runtime error
(`Division by zero.`). Dan deliberately does not inherit IEEE 754's
`Infinity` result, so a bad division surfaces at the line that caused it
instead of silently producing a value.

### Control flow

`if` evaluates its condition, applies the truthiness rule above, and executes
exactly one branch: the then branch when the condition is truthy, the else
branch (when present) otherwise. An `if` without an `else` does nothing when
the condition is falsey. `while` re-evaluates its condition before every
iteration and stops when it becomes falsey; a falsey first condition means
zero iterations. Both conditions and bodies are ordinary Dan expressions and
statements, so nested `if`s, `else if` chains, and loops inside loops need no
special machinery.

`return` stops the innermost enclosing function and hands its value to the
caller; a bare `return` produces `nil`. The value travels by throwing a
`ReturnSignal` that unwinds every block, loop, and conditional between the
statement and the call frame — the interpreter never has to check for a
return after each statement. A `return` outside any function is detected at
run time: `Cannot return from top-level code.` on stderr, exit 70.

### Functions

A `fun` declaration binds the function's name in the current environment,
exactly like a `var` initializer, so a function's name is just a variable.
Functions are first-class values: the callee of a call is an arbitrary
expression, so functions can be stored in variables, passed as arguments,
returned from calls, and chained (`get()()`).

A call evaluates its callee, then its arguments left to right, in the
environment at the call site. The callee must be a function (otherwise
`Can only call functions.`), and the argument count must equal the function's
arity (otherwise `Expected N arguments but got M.`); both are runtime errors
on stderr with exit 70. A user function then executes its body in a fresh
environment whose enclosing environment is the one where the function was
declared — never the call site — binds each parameter in that environment,
and produces the returned value, or `nil` when the body falls off the end.
Native functions run host code instead of a body; both kinds share one
callable interface, so the not-callable check and arity checking happen in a
single place.

| Decision | Dan's rule |
|---|---|
| Function syntax | Named declarations only: `fun name(params) { body }`. No anonymous functions, no default parameters, no variadics. |
| Arity | Fixed at declaration; checked at call time for user and native functions alike. |
| Function result | The value of an explicit `return`, or `nil` when the body completes without one. |
| Return mechanism | A stack-trace-free `ReturnSignal` exception carries the value from the `return` statement to the call frame; nothing in between knows returns exist. |
| Capture (closures) | Lexical: a function retains the environment where it was declared. Captured bindings stay usable after the defining call returns, and every call to a factory function captures fresh state — two closures from one factory never share it. |
| Recursion | A function resolves its own name through the environment chain at call time, so recursion and mutual recursion work without special binding forms. |

### Runtime errors

A runtime error stops evaluation of the current expression and reports
`[line N] Runtime error: Message.` on stderr. In file mode the process then
exits 70, and values printed before the failure are kept. In the REPL the
message prints and the prompt returns. A host-language exception never
escapes to the top level: every failure a Dan program can cause is caught at
the CLI boundary and reported in Dan's own format.

## Statements and state

Lab 4 turns Dan from an expression evaluator into a language that executes
programs. A program is a sequence of declarations, executed in order. A `var`
declaration evaluates its initializer (or binds `nil` when there is none) and
creates the binding. A `print` statement evaluates its expression and writes
the value. An expression statement evaluates its expression and discards the
value. A block executes its declarations in a fresh scope.

### Environment and scope

The runtime keeps the bindings in scope in a chain of environments, one per
currently open block, each holding the bindings created directly inside it
plus a link to the environment that encloses it. That link follows source
nesting, so Dan's scope rule is **lexical (static)**: where a name is
resolved depends only on where it appears in the program, never on how
execution arrived there.

Lookup starts in the innermost environment and walks outward, so a name that
exists in several environments resolves to the innermost binding — an inner
declaration *shadows* an outer one without touching it. Assignment walks the
same chain and updates the binding it finds. Declaration and assignment are
deliberately asymmetric:

- `var x = …` always creates a binding in the current environment, never
  anywhere else. Redeclaring a name in the same scope is legal and rebinds
  it.
- `x = …` never creates a binding. It updates the innermost existing one,
  and a name that exists nowhere is a runtime error.

A `var` declaration without an initializer binds `nil`.

### Storage, lifetime, and binding time

| Decision | Dan's rule |
|---|---|
| Paradigm | Imperative: programs are sequences of statements that change stored values. |
| Mutability | Bindings are mutable. `=` updates an existing binding; its value — and its type, since Dan is dynamically typed — can change over the binding's lifetime. |
| Scope (visibility) | Lexical. A binding becomes visible when its `var` declaration executes and stays visible to the end of the block that contains it. |
| Storage lifetime | Stack-dynamic. Storage for a block's bindings is allocated when the block is entered and its environment is created, and released when the block exits, so the inner binding disappears even if the outer one is unaffected. Bindings at the top level of a program — or of a REPL session — use static storage and live for the whole run. Since Lab 5, a closure retains the environment where a function was declared, so captured block storage outlives the block and is reclaimed only when the function becomes unreachable. |
| Binding time | The name-to-storage binding is established at run time, when the declaration executes; the binding then holds any Dan value. |

The host implements the chain with JVM objects, so "released" means the
environment becomes unreachable and is garbage-collected. That is an
implementation detail; the language promises the visibility and lifetime
rules above, not the collection mechanism.

### Undefined variables

Reading or assigning a name that was never declared is a runtime error:
`[line N] Runtime error: Undefined variable 'x'.` on stderr, exit 70 in file
mode, and the prompt returns in the REPL. Dan deliberately checks at run time
(the Lox route) rather than rejecting such programs before execution starts:
the check is simpler, and it is what lets recursive and mutually recursive
functions resolve their own names at call time without a separate resolution
pass.

### File mode and the REPL

`./run <file>` parses the whole file as a program and executes it. Only
`print` statements write to stdout — the file convention for an imperative
language, unlike `--eval`, which still prints every expression's value and
is why that flag exists as a separate entry point. The first runtime error
prints its diagnostic and stops the file with exit 70; output printed before
the failure is kept. An error raised inside a function body — a bad operand,
division by zero, an undefined variable, a bad call — unwinds the call and
every enclosing block the same way, leaving the environment as it was before
the call. A file with any syntax error runs nothing and exits 65.

`./run` starts the REPL, which reads one line at a time and executes it with
one interpreter shared across the whole session, so bindings persist from
line to line. A line consisting of a single expression statement also prints
its value — a REPL where `2 + 3;` prints nothing is a bad REPL — while
`var` and block lines execute silently. A runtime error prints on stderr and
the session continues; leaving a block always restores the environment that
was active before it, even when an error unwound it, so bindings declared
after the failure still land in the right scope.

## Native functions

Dan ships three native functions, defined in the global environment before
any user code runs, so programs see them as ordinary global names:

| Function | Arity | Return type | Purpose |
|---|---|---|---|
| `clock()` | 0 | number (Double) | The current wall-clock time in seconds, with a fractional part. |
| `type(value)` | 1 | string | The name of a value's runtime type: `number`, `string`, `boolean`, `nil`, or `function`. |
| `floor(value)` | 1 | number (Double) | `value` rounded down to the nearest whole number; a non-number operand is a runtime error. Dan's only arithmetic is Double, so `floor` is how Dan code tests parity or extracts an integer part. |

Natives implement the same callable interface as user functions, so the
not-callable check and arity checking live in one place in the interpreter
and apply to both kinds. Output remains a `print` statement, as in Lab 4.

## Errors and diagnostics

Message format:

```
[line 1] Error: Unterminated string.
[line 1] Error: Unexpected character '@'.
[line 2] Error at end: Expect ')' after expression.
[line 1] Error at '+': Expect expression.
[line 3] Runtime error: Operands must be numbers.
[line 8] Runtime error: Can only call functions.
[line 8] Runtime error: Expected 2 arguments but got 1.
[line 3] Runtime error: Cannot return from top-level code.
```

The first two shapes come from the scanner, the next two from the parser
(`at end` means end of file; otherwise the offending token's lexeme is
quoted), and the last from the evaluator, which reports the line of the
operator whose operands turned out wrong.

| Failure | Exit code |
|---|---|
| lexical error (unterminated string, unexpected character, invalid escape) | 65 |
| syntax error (unbalanced parentheses, missing operand, unexpected token) | 65 |
| runtime error (wrong operand types, negating a non-number, division by zero, undefined variable, calling a non-function, wrong argument count, return outside a function) | 70 |

A file with lexical errors prints no token stream: diagnostics go to stderr
only, and the process exits 65 after reporting every error it can find in one
pass. A file with any syntax error behaves the same way — nothing on stdout,
diagnostics on stderr, exit 65 — but the parser recovers by synchronizing to
the next line after each error, so one run can report several problems, one
per bad line. In the REPL, a bad line reports its errors and the session
continues. A runtime error prints `[line N] Runtime error: Message.` on
stderr; in file mode output printed before the failing line is kept and the
process exits 70, and in the REPL the message prints and the session
continues.

## Testing conventions

| Folder | Activity | Mode | Flag |
|---|---|---|---|
| tests/lab0 | Toolchain check | sidecar | none |
| tests/lab1 | Scanner | sidecar | `--tokenize` |
| tests/lab2 | Parser | sidecar | `--parse` |
| tests/lab3 | Evaluator | inline | `--eval` |
| tests/lab4 | Statements and state | inline | none (plain program execution) |
| tests/lab5 | Control flow and functions | inline | none (plain program execution) |

The lab1 suite proves, one file at a time: keyword and identifier scanning
(including `variable` and `iffy`), every single- and multi-character operator
with maximal munch (`<=` before `<`), integer and decimal numbers including
dot edge cases, strings (empty, multiline, all four escapes), comments
(including one at EOF without a trailing newline), line numbers across
multiple lines, an empty file (EOF token only), and the three rejections:
unterminated string, unexpected character, and invalid escape — each with an
empty `.expected` and a `.exit` containing 65.

The lab2 suite covers literals, precedence, grouping, comparison, and logic
trees against the frozen parse format, plus one syntax error with a `.exit`
of 65. The lab3 suite switches to inline mode, so every `.dan` file carries
its own `// expect:` annotations: literals, arithmetic, strings,
comparisons, equality across types, truthiness, short-circuiting `and`/`or`,
a long mixed expression, one static error (exit 65), and one runtime error
per file (exit 70). The lab4 suite also runs inline, this time with no flag
at all — plain execution is the thing under test. It covers print output,
binding creation and lookup, shadowing, nesting two deep with assignment
through the chain, assignment as an expression, redeclaration, uninitialized
declarations, undefined variables (runtime error, exit 70), assignment to an
undeclared name, and a runtime error inside nested blocks.

The lab5 suite runs the same way. It covers conditionals (each branch,
nesting, `else if`, dangling else), `while` loops including zero iterations,
short-circuiting `and`/`or` with right operands that would fail at runtime if
evaluated, calls with zero and several arguments, left-to-right argument
evaluation, returns that propagate through nested loops and conditionals,
recursion and mutual recursion, higher-order functions (passed, returned, and
chained), two independent closures from one factory, lexical scope where
caller and definition disagree, each native with stable expectations, output
kept before a runtime error inside a function, and one file per call error:
too few arguments, too many arguments, a non-callable value, a top-level
return, and a non-number `floor` operand. Unit tests additionally prove that
the environment is restored after a runtime error unwinds a call.

Run locally with:

```bash
curl -sSL https://raw.githubusercontent.com/WhiteLicorice/cmsc-124-harness/v1.1/run_tests.py -o run_tests.py
./build.sh
python3 run_tests.py tests/lab0
python3 run_tests.py tests/lab1
python3 run_tests.py tests/lab2
python3 run_tests.py tests/lab3
python3 run_tests.py tests/lab4
python3 run_tests.py tests/lab5
```

(`run_tests.py` is git-ignored; CI fetches it the same way.)

## Sample code

```
var greeting = "hello"
print greeting
if true and not false
while true
fun greet(name) { return "Hello, " + name; }
greet("Alice")
```

Output of `./run --tokenize` on that file:

```
Token(type=VAR, lexeme=var, literal=null, line=1)
Token(type=IDENTIFIER, lexeme=greeting, literal=null, line=1)
Token(type=EQUAL, lexeme==, literal=null, line=1)
Token(type=STRING, lexeme="hello", literal=hello, line=1)
Token(type=PRINT, lexeme=print, literal=null, line=2)
Token(type=IDENTIFIER, lexeme=greeting, literal=null, line=2)
Token(type=IF, lexeme=if, literal=null, line=3)
Token(type=TRUE, lexeme=true, literal=null, line=3)
Token(type=AND, lexeme=and, literal=null, line=3)
Token(type=IDENTIFIER, lexeme=not, literal=null, line=3)
Token(type=FALSE, lexeme=false, literal=null, line=3)
Token(type=WHILE, lexeme=while, literal=null, line=4)
Token(type=TRUE, lexeme=true, literal=null, line=4)
Token(type=FUN, lexeme=fun, literal=null, line=5)
Token(type=IDENTIFIER, lexeme=greet, literal=null, line=5)
Token(type=LEFT_PAREN, lexeme=(, literal=null, line=5)
Token(type=IDENTIFIER, lexeme=name, literal=null, line=5)
Token(type=RIGHT_PAREN, lexeme=), literal=null, line=5)
Token(type=LEFT_BRACE, lexeme={, literal=null, line=5)
Token(type=RETURN, lexeme=return, literal=null, line=5)
Token(type=STRING, lexeme="Hello, ", literal=Hello, , line=5)
Token(type=PLUS, lexeme=+, literal=null, line=5)
Token(type=IDENTIFIER, lexeme=name, literal=null, line=5)
Token(type=SEMICOLON, lexeme=;, literal=null, line=5)
Token(type=RIGHT_BRACE, lexeme=}, literal=null, line=5)
Token(type=IDENTIFIER, lexeme=greet, literal=null, line=6)
Token(type=LEFT_PAREN, lexeme=(, literal=null, line=6)
Token(type=STRING, lexeme="Alice", literal=Alice, line=6)
Token(type=RIGHT_PAREN, lexeme=), literal=null, line=6)
Token(type=EOF, lexeme=, literal=null, line=7)
```

## Example programs

- `examples/collatz.dan` — searches for the longest Collatz orbit below
  10 000 and times the search with `clock()`. Run with
  `./run examples/collatz.dan`.
- `examples/temperature.dan` — the Lab 4 variables-and-scope demo. Run with
  `./run examples/temperature.dan`.

## Design rationale

- **Twelve keywords, no more.** Every reserved word costs a variable name a user
  can never take, so the list is the smallest set that supports declarations
  (`var`), output (`print`), conditionals and loops (`if`, `else`, `while`),
  functions (`fun`, `return`), and the language's literal values (`true`,
  `false`, `nil`, `and`, `or`). `!` is deliberately not a keyword: it is an
  operator, and writing `if !done` works without reserving another word.
- **C-family punctuation.** Braces, semicolons, and the usual operator
  spellings keep Dan comparable to the Crafting Interpreters reference, so the
  scanner and the Lab 2 parser can be checked against a book instead of
  against the group's imagination.
- **Line comments only.** One rule, discard-and-continue, with no nesting or
  unterminated-block edge cases. Block comments can be added later if a real
  need appears; a feature no test justifies yet is a feature the scanner
  doesn't carry.
- **Multiline strings with escapes.** Newlines inside strings keep the
  scanner honest about line counting, and escapes make the literal genuinely
  different from the lexeme — the distinction this activity exists to teach.
  Invalid escapes are rejected instead of passed through, because a typo
  should surface at scan time, not become a mystery value downstream.
- **Double as the only number type.** The language is dynamically typed and
  the prototype is small; one numeric representation keeps the scanner and
  every later stage simple, at the cost of integer precision beyond 2^53 —
  see Known limitations.
- **Dot rules.** The dot joins a number only when a digit follows, which
  makes `3.14` one token while keeping `3.toString` readable as it will be
  written in later labs. Leading and trailing dots are separate DOT tokens;
  nothing in Dan currently needs them to mean anything else.
- **Functions are values, with one callable interface.** A function is just
  a binding to a value that can be called, so user functions and natives
  share arity checking and the not-callable check in a single place, and
  adding a native later is a few lines that touch nothing else.
- **`while` only.** `for` is syntactic sugar over `while` plus a block, and
  `break`/`continue` add interpreter state for little power; recursion covers
  the rest, so Dan ships one loop form.
- **`floor` as a native.** Double-only arithmetic leaves no way to test
  parity or extract an integer part; one host function is cheaper than an
  integer type or a new operator, and it is what makes the Collatz example
  expressible.

## Known limitations

- Numbers are Doubles only; integers beyond 2^53 lose precision. A separate
  integer type may arrive in a later lab if the evaluator needs it.
- Block comments do not exist, and there is no way to comment out a block of
  code except line by line.
- Error messages report the line but not the column.
- Multiline strings are permitted, so an unclosed quote consumes the rest of
  the file — the error appears at the opening quote's line only.
- In the frozen `--parse`/`--eval` expression mode, expressions are
  separated by lines, and a binary operator — and, since Lab 5, the opening
  parenthesis of a call — must begin on the same line as its left operand:
  `(1 +\n2)` parses, but `(1\n+ 2)` is a syntax error,
  and a trailing operator at the end of a line takes its operand from the
  next line. In that mode the parser synchronizes by discarding the rest of
  the bad line, so one bad expression cannot hide later lines — but a
  multi-line expression broken on a later line loses that line's tokens too.
- The REPL reads one line at a time, so a block or function must open and
  close on the same line; there is no multi-line input yet.
- The scanner accepts escape sequences only inside strings; there is no
  character-literal syntax.
- Dan has no `for` loop and no `break`/`continue`; `while` plus functions is
  the only repetition.
- Functions are named declarations only — no anonymous functions or
  lambdas — and parameters are fixed, with no default or variadic forms.
- Deep recursion eventually overflows the JVM call stack. Catching that
  portably in Kotlin is awkward, so the overflow surfaces as a host
  `StackOverflowError` rather than a clean Dan runtime error; keep recursive
  tests to small inputs, as the harness kills any test after 15 seconds
  anyway.

## Changelog

| Activity | What changed in the language |
|---|---|
| Lab 1 | First draft: ten keywords, C-family operators and punctuation, `//` line comments, Double-only numbers with dot rules, multiline strings with four escapes, frozen token output format, and the `--tokenize`/REPL interface. |
| Lab 2 | Expression grammar frozen — `or`/`and`/equality/comparison/term/factor/unary/primary, left-associative binary operators, right-associative unary — with one expression per line; prefix parenthesized parse output with `(group ...)`, `2.0`-style numbers, and raw string values; syntax errors exit 65. |
| Lab 3 | Evaluator frozen — `Any?` values (Double/String/Boolean/nil), `5.0`-style numbers, raw strings, `nil` printing; truthiness: only `false` and `nil` are falsey; left-to-right operands with short-circuiting `and`/`or` returning operands; equality false across types; division by zero and wrong-typed operands are runtime errors (`[line N] Runtime error: …`, exit 70); `--eval` flag and an evaluating REPL; inline test mode. |
| Lab 4 | Statements and state: `var` declarations with optional initializers, `print` statements, expression statements, and `{ }` blocks; semicolons terminate declarations and statements; lexical scope through a chain of environments — inner bindings shadow outer ones, lookup and assignment walk outward, and a name that exists nowhere is a runtime error (`Undefined variable 'x'.`, exit 70); `=` assignment is a right-associative expression that updates an existing binding and never declares one; uninitialized declarations bind `nil`; redeclaring a name in the same scope rebinds it; plain `./run <file>` executes programs (only `print` produces output, first runtime error stops the run), and the REPL keeps state across lines and prints bare expression values; storage is stack-dynamic per block, static at the top level. |
| Lab 5 | Control flow and functions: `if`/`else` (dangling `else` binds to the nearest `if`), `while`, and `return` statements; `fun` declarations with fixed-arity parameters; calls as postfix expressions with chaining (`get()()`); functions are first-class values; lexical closures capture the declaring environment, every call runs in a fresh environment, and each factory call captures independent state; `return` unwinds nested blocks, loops, and conditionals via a stack-trace-free `ReturnSignal`, and `return` outside a function is a runtime error; natives `clock()`, `type(value)`, and `floor(value)` are defined in the global environment before user code runs; call errors (`Can only call functions.`, `Expected N arguments but got M.`) keep the Lab 3 diagnostic format, stderr, and exit 70; `fun` and `return` join the frozen keyword list; `examples/collatz.dan` showcases the finished language. |


## Lab 5 grammar additions (Member 1 parser work)

Lab 5 extends the Lab 4 statement grammar with named functions, conditional
statements, loops, returns, and postfix calls. The scanner reserves `fun` and
`return`; the existing `if`, `else`, `while`, `and`, and `or` tokens are reused.

```text
program       → declaration* EOF ;
declaration   → funDecl | varDecl | statement ;
funDecl       → "fun" IDENTIFIER "(" parameters? ")" "{" declaration* "}" ;
parameters    → IDENTIFIER ( "," IDENTIFIER )* ;
statement     → printStmt | ifStmt | whileStmt | returnStmt | block | exprStmt ;
ifStmt        → "if" "(" expression ")" statement ( "else" statement )? ;
whileStmt     → "while" "(" expression ")" statement ;
returnStmt    → "return" expression? ";" ;
block         → "{" declaration* "}" ;
expression    → assignment ;
assignment    → IDENTIFIER "=" assignment | or ;
call          → primary ( "(" arguments? ")" )* ;
arguments     → expression ( "," expression )* ;
```

The existing precedence levels (`or`, `and`, equality, comparison, term,
factor, unary, primary) remain. The parser's call rule is implemented as a
postfix loop after parsing a primary, so a call may target any expression and
multiple calls may chain (for example, `factory()(argument)`). Function
parameter and call argument lists are limited to 255 entries.

The recursive-descent conditional parser binds `else` to the nearest
unmatched `if`: the then-branch is parsed recursively before the parser checks
for an optional `else`. Runtime behavior for these AST nodes, function
execution, closures, and native functions is supplied by Member 2's runtime
implementation. See `Lab5_SyntaxASTParser_Implementation.md` for the
integration boundary.

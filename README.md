# Dan

## Creators

- Luis Victor Borbolla ([LuisVton](https://github.com/LuisVton))
- Dan Gabriel Guevara ([d4landan](https://github.com/d4landan))

## Overview

Dan is a small, dynamically typed, imperative language built for the CMSC 124
laboratory. It is the group's vehicle for learning how a programming language
works from source text to execution: the scanner described here, a parser in
Lab 2, and an interpreter in the labs after that. Dan is deliberately boring —
a C-flavored language with `var` declarations, `print`, and `while` loops — so
that every stage of its implementation stays small enough to finish, test, and
defend in one semester. Writing Dan feels like writing a trimmed-down,
beginner-friendly C: statements end in semicolons, blocks wear braces, and
nothing is implicit.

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
| `./run <file>` | Lab 0 placeholder: prints the greeting. |
| `./run --tokenize <file>` | Prints the token stream for one source file. |
| `./run --parse <file>` | Prints the parsed tree. |
| `./run --eval <file>` | Evaluates each expression and prints its value. |
| `./run` | Starts the REPL, which evaluates expressions and prints values one line at a time. |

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
| `true` | The boolean true literal. |
| `false` | The boolean false literal. |
| `nil` | The absence of a value. |
| `and` | Logical conjunction. |
| `or` | Logical disjunction. |

Every word in this list is reserved: none of them may be used as a variable
name. 

### Operators

| Operator | Category | Operands | Associativity | Precedence |
|---|---|---|---|---|
| `(` `)` | grouping | — | none | highest |
| `!` `-` | unary | unary | right | 7 |
| `*` `/` | arithmetic | binary | left | 6 |
| `+` `-` | arithmetic | binary | left | 5 |
| `>` `>=` `<` `<=` | comparison | binary | left | 4 |
| `==` `!=` | equality | binary | left | 3 |
| `and` | logical | binary | left | 2 |
| `or` | logical | binary | left | 1 (loosest) |
| `=` | assignment | binary | right | — |

Precedence and associativity are binding as of Lab 2, encoded in the grammar
below; this table is a summary of it. 1 is the loosest binding. `=` needs
statements and arrives in Lab 4, so no grammar rule mentions it yet.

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

Not yet in the grammar: `=` assignment, identifiers, and the statement
keywords (`var`, `print`, `if`, `else`, `while`). They arrive with
statements in Lab 4; until then, a line beginning with one is a syntax
error.

## Lab 4 program grammar

Lab 4 adds imperative statements and lexical block scopes. A complete source
file is a sequence of declarations. Declarations and statements are separated
by semicolons; physical newlines are whitespace and no longer delimit programs.

```text
program       → declaration* EOF ;
declaration   → varDecl | statement ;
varDecl       → "var" IDENTIFIER ( "=" expression )? ";" ;
statement     → printStmt | exprStmt | block ;
printStmt     → "print" expression ";" ;
exprStmt      → expression ";" ;
block         → "{" declaration* "}" ;
expression    → assignment ;
assignment    → IDENTIFIER "=" assignment | or ;
```

The existing `or`, `and`, equality, comparison, term, factor, unary, and
primary precedence rules remain unchanged. Assignment is right-associative
and its left side must be an identifier. Identifiers are now valid primary
expressions and read the binding selected by the runtime environment.

A declaration is legal at top level and inside a block. `print` and expression
statements are legal at either location. Blocks may nest to arbitrary depth.
A `var` declaration creates a binding in the current scope; assignment updates
an already-existing binding and never implicitly declares one. The runtime
uses lexical scope: lookup checks the innermost environment first, then its
enclosing environment. Nested declarations may shadow outer declarations.

The Lab 4 parser entry point is `parseProgram()`, which returns `List<Stmt>`.
The legacy `parse()` expression entry point remains for the Lab 2 and Lab 3
flags. The statement AST consists of `Var`, `Print`, `Expression`, and `Block`;
expression nodes add `Variable` and `Assign`.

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

`--eval` and the REPL share one formatter, so a value prints the same way in
both:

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

### Runtime errors

A runtime error stops evaluation of the current expression and reports
`[line N] Runtime error: Message.` on stderr. In file mode the process then
exits 70, and values printed before the failure are kept. In the REPL the
message prints and the prompt returns. A host-language exception never
escapes to the top level: every failure a Dan program can cause is caught at
the CLI boundary and reported in Dan's own format.

## Native functions

Due in Lab 5.

## Errors and diagnostics

Message format:

```
[line 1] Error: Unterminated string.
[line 1] Error: Unexpected character '@'.
[line 2] Error at end: Expect ')' after expression.
[line 1] Error at '+': Expect expression.
[line 3] Runtime error: Operands must be numbers.
```

The first two shapes come from the scanner, the next two from the parser
(`at end` means end of file; otherwise the offending token's lexeme is
quoted), and the last from the evaluator, which reports the line of the
operator whose operands turned out wrong.

| Failure | Exit code |
|---|---|
| lexical error (unterminated string, unexpected character, invalid escape) | 65 |
| syntax error (unbalanced parentheses, missing operand, unexpected token) | 65 |
| runtime error (wrong operand types, negating a non-number, division by zero) | 70 |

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
per file (exit 70).

Run locally with:

```bash
curl -sSL https://raw.githubusercontent.com/WhiteLicorice/cmsc-124-harness/v1.1/run_tests.py -o run_tests.py
./build.sh
python3 run_tests.py tests/lab1
python3 run_tests.py tests/lab2
python3 run_tests.py tests/lab3
```

(`run_tests.py` is git-ignored; CI fetches it the same way.)

## Sample code

```
var greeting = "hello"
print greeting
if true and not false
while true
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
Token(type=EOF, lexeme=, literal=null, line=5)
```

## Design rationale

- **Ten keywords, no more.** Every reserved word costs a variable name a user
  can never take, so the list is the smallest set that supports declarations
  (`var`), output (`print`), conditionals and loops (`if`, `else`, `while`),
  and the language's literal values (`true`, `false`, `nil`, `and`, `or`).
  `!` is deliberately not a keyword: it is an operator, and writing `if !done`
  works without reserving another word.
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

## Known limitations

- Numbers are Doubles only; integers beyond 2^53 lose precision. A separate
  integer type may arrive in a later lab if the evaluator needs it.
- Block comments do not exist, and there is no way to comment out a block of
  code except line by line.
- Error messages report the line but not the column.
- Multiline strings are permitted, so an unclosed quote consumes the rest of
  the file — the error appears at the opening quote's line only.
- Expressions are separated by lines, and a binary operator must begin on
  the same line as its left operand: `(1 +\n2)` parses, but `(1\n+ 2)` is a
  syntax error, and a trailing operator at the end of a line takes its
  operand from the next line.
- When the parser hits a syntax error it synchronizes by discarding the
  rest of that line, so one bad expression cannot hide later lines — but a
  multi-line expression broken on a later line loses that line's tokens too.
- `./run <file>` without a flag still runs the Lab 0 placeholder greeting,
  not an interpreter.
- The scanner accepts escape sequences only inside strings; there is no
  character-literal syntax.

## Changelog

| Activity | What changed in the language |
|---|---|
| Lab 1 | First draft: ten keywords, C-family operators and punctuation, `//` line comments, Double-only numbers with dot rules, multiline strings with four escapes, frozen token output format, and the `--tokenize`/REPL interface. |
| Lab 2 | Expression grammar frozen — `or`/`and`/equality/comparison/term/factor/unary/primary, left-associative binary operators, right-associative unary — with one expression per line; prefix parenthesized parse output with `(group ...)`, `2.0`-style numbers, and raw string values; syntax errors exit 65. |
| Lab 3 | Evaluator frozen — `Any?` values (Double/String/Boolean/nil), `5.0`-style numbers, raw strings, `nil` printing; truthiness: only `false` and `nil` are falsey; left-to-right operands with short-circuiting `and`/`or` returning operands; equality false across types; division by zero and wrong-typed operands are runtime errors (`[line N] Runtime error: …`, exit 70); `--eval` flag and an evaluating REPL; inline test mode. |

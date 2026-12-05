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
| `./run` | Starts the REPL, which scans and prints tokens one line at a time. |

Exit codes: 0 when a scan finishes cleanly, 65 when the scanner rejects the
input before anything runs, 70 when execution starts and then dies at runtime
(due in Lab 3).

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
| `-` | arithmetic | unary | right | 3 |
| `*` `/` | arithmetic | binary | left | 3 |
| `+` `-` | arithmetic | binary | left | 2 |
| `>` `>=` `<` `<=` | comparison | binary | left | 2 |
| `==` `!=` | comparison | binary | left | 1 |
| `and` | logical | binary | left | 1 |
| `or` | logical | binary | left | 0 (loosest) |
| `=` | assignment | binary | right | 0 |

The first three columns are binding as of Lab 1. Precedence and associativity
become binding in Lab 2, when the grammar has to encode them.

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
- Harness note: `comment_prefix` in `tests/lab*/manifest.json` will be set to
  `//` once inline mode arrives in Lab 3.

## Whitespace and termination

- Whitespace significant: no — spaces, tabs, and carriage returns are
  discarded; newlines are discarded but counted for line numbers.
- Statement terminator: `;` (the scanner carries the token; the parser
  enforces it in Lab 2)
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

Due in Lab 2.

## Parse output format

Due in Lab 2.

## Semantics

Due in Lab 3 (values and types, printing, truthiness, operator semantics),
Lab 4 (scope and bindings), and Lab 5 (control flow and functions).

## Native functions

Due in Lab 5.

## Errors and diagnostics

Message format:

```
[line 1] Error: Unterminated string.
[line 1] Error: Unexpected character '@'.
```

| Failure | Exit code |
|---|---|
| lexical error (unterminated string, unexpected character, invalid escape) | 65 |
| syntax error | 
| runtime error | 

A file with lexical errors prints no token stream: diagnostics go to stderr
only, and the process exits 65 after reporting every error it can find in one
pass. In the REPL, a bad line reports its errors and the session continues.

## Testing conventions

| Folder | Activity | Mode | Flag |
|---|---|---|---|
| tests/lab0 | Toolchain check | sidecar | none |
| tests/lab1 | Scanner | sidecar | `--tokenize` |

The lab1 suite proves, one file at a time: keyword and identifier scanning
(including `variable` and `iffy`), every single- and multi-character operator
with maximal munch (`<=` before `<`), integer and decimal numbers including
dot edge cases, strings (empty, multiline, all four escapes), comments
(including one at EOF without a trailing newline), line numbers across
multiple lines, an empty file (EOF token only), and the three rejections:
unterminated string, unexpected character, and invalid escape — each with an
empty `.expected` and a `.exit` containing 65.

Run locally with:

```bash
curl -sSL https://raw.githubusercontent.com/WhiteLicorice/cmsc-124-harness/v1.1/run_tests.py -o run_tests.py
./build.sh
python3 run_tests.py tests/lab1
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
- `./run <file>` without a flag still runs the Lab 0 placeholder greeting,
  not an interpreter.
- The scanner accepts escape sequences only inside strings; there is no
  character-literal syntax.

## Changelog

| Activity | What changed in the language |
|---|---|
| Lab 1 | First draft: ten keywords, C-family operators and punctuation, `//` line comments, Double-only numbers with dot rules, multiline strings with four escapes, frozen token output format, and the `--tokenize`/REPL interface. |

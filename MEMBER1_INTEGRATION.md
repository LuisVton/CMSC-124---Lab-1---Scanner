# Member 1 — Scanner implementation and integration

This package adds the scanner layer to the supplied Lab 0 Kotlin/Gradle project.
It deliberately leaves `Main.kt`, the CLI, the REPL, README, tests, and CI
workflow unchanged because those are shared or Member 2 responsibilities.

## Files added

- `src/main/kotlin/TokenType.kt` — token categories.
- `src/main/kotlin/Token.kt` — token data structure and display format.
- `src/main/kotlin/Scanner.kt` — hand-written character-by-character scanner.

## Scanner API

```kotlin
val scanner = Scanner(sourceText)
val tokens: List<Token> = scanner.scanTokens()

if (scanner.hadError) {
    // The CLI should suppress token stdout and exit with status 65.
} else {
    tokens.forEach { println(it) }
}
```

Create a fresh Scanner for every file or REPL input line. Do not call
`scanTokens()` twice on the same Scanner instance.

## Current tokenization decisions

The Lab 1 prompt and group language specification must be treated as final.
This initial implementation assumes the following until the group agrees
otherwise:

- Punctuation: `(){} , . - + ; / *`
- Operators: `! != = == > >= < <=`
- Keywords: `and else false if nil or print true var while`
- Identifiers: ASCII letters or `_` first, followed by letters, digits, or `_`
- Numbers: integer or decimal; a decimal point is part of a number only if
  followed by at least one digit. Numeric literals are stored as `Double`.
- Strings: double-quoted, multiline strings allowed; recognized escapes are
  `\\n`, `\\r`, `\\t`, `\\"`, and `\\\\`.
- Comments: `//` through the end of the line; no block-comment syntax.
- An EOF token is always appended.
- Token display: `Token(type=NUMBER, lexeme=4, literal=4.0, line=1)`.

If the group's agreed language differs, update this scanner and the README/tests
together before submission. In particular, confirm the keyword set, escapes,
number format, and exact token output format with your partner.

## Main.kt integration requirements

The scanner does not print tokens or set an exit status. The CLI should:

1. Read the source file.
2. Construct one Scanner and call `scanTokens()`.
3. If `hadError` is true, print no tokens to stdout and exit with code 65.
4. Otherwise print each token, including EOF, one per line, and exit 0.
5. For REPL mode, scan each submitted line with a new Scanner and continue
   accepting input after a lexical error on that line.

The existing Lab 0 `Main.kt` prints a greeting; Member 2 should replace or
extend it for the Lab 1 CLI and REPL behavior.

## Build

The original Lab 0 `build.sh`, Gradle configuration, JDK 21 toolchain,
GitHub Actions workflow, and Lab 0 test fixture are preserved.
Run:

```bash
chmod +x build.sh run gradlew
./build.sh
```

The Lab 1 tests and CLI integration are not included in this Member 1 package.

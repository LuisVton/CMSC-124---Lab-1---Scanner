# Scanner design notes (Member 1)

## Scanning strategy

The scanner uses two indexes:

- `start` marks the first character of the token currently being read.
- `current` marks the next character to read.

At the beginning of each scan iteration, `start` is moved to `current`.
The scanner consumes one character and decides which token-reading routine
should handle the rest.

## Important routines

- `advance()` consumes one character.
- `peek()` looks at the current character without consuming it.
- `peekNext()` looks one character ahead.
- `match()` conditionally consumes a character. It supports longest-match
  operators such as `=` versus `==`.
- `scanNumber()` consumes digits and an optional fractional part.
- `scanIdentifier()` consumes an identifier and checks the keyword map.
- `scanString()` reads a quoted string and interprets supported escapes.
- `addToken()` stores the token's type, source lexeme, literal, and start line.

## Error handling

Lexical errors are written to standard error and set `hadError` to true.
The scanner continues when it can safely do so. An unterminated string does
not produce a STRING token. The command-line layer must decide the final
process exit code and whether token output is allowed.

## Complexity

Each source character is consumed a constant number of times. For source
length n, scanning takes O(n) time. The returned token list uses O(t) space,
where t is the number of tokens (plus the EOF token).

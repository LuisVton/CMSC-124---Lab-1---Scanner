# Lab 5 — Member 1 implementation handoff

## Ownership
This branch contains Member 1's scanner/token, AST, parser, AST-printer, grammar documentation, and parser-oriented fixtures. Member 2 owns runtime execution in `Interpreter.kt`, callable objects, closures, and native functions.

## Implemented in this package
- Scanner recognizes the `fun` and `return` keywords.
- AST includes `Call`, `If`, `While`, `FunctionDeclaration`, and `Return`.
- Parser supports named function declarations, up to 255 parameters/arguments, if/else, while, return, and postfix/chained calls.
- `else` binds to the nearest unmatched `if` because the recursive-descent `ifStatement()` parses its then-branch before checking for `else`.
- The legacy `parse()` expression entry point remains available for Lab 2/3. `parseProgram()` remains the statement entry point for Lab 4/5.
- AST printer handles call expressions.

## Integration note
`Interpreter.kt` currently contains explicit temporary `UnsupportedOperationException` fallbacks for the new AST nodes. These keep the Member 1 parser branch compilable while making the runtime ownership boundary visible. Member 2 must replace those fallbacks with actual evaluation/execution before Lab 5 program tests can pass. Do not treat this package alone as a completed Lab 5 interpreter.

## Grammar additions
```text
declaration  → funDecl | varDecl | statement ;
funDecl      → "fun" IDENTIFIER "(" parameters? ")" "{" declaration* "}" ;
parameters   → IDENTIFIER ( "," IDENTIFIER )* ;
statement    → printStmt | ifStmt | whileStmt | returnStmt | block | exprStmt ;
ifStmt       → "if" "(" expression ")" statement ( "else" statement )? ;
whileStmt    → "while" "(" expression ")" statement ;
returnStmt   → "return" expression? ";" ;
call         → primary ( "(" arguments? ")" )* ;
arguments    → expression ( "," expression )* ;
```

Assignment remains right-associative. Calls bind tighter than unary/binary operators because `unary()` delegates to `call()`, which repeatedly wraps the preceding expression.

## Tests
The `.dan` fixtures in `tests/lab5/` are integration-ready program tests. They require Member 2's runtime implementation. Run the existing lab0–lab4 suites after merging both members' changes.

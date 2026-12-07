import java.io.File
import kotlin.system.exitProcess

// sysexits.h convention: 65 means the input was rejected before anything ran.
private const val EXIT_REJECTED = 65
// sysexits.h convention: 70 means the program started and then died at runtime.
private const val EXIT_RUNTIME_ERROR = 70

fun main(args: Array<String>) {
    when {
        args.isEmpty() -> runRepl()
        args.size == 2 && args[0] == "--tokenize" -> tokenizeFile(args[1])
        args.size == 2 && args[0] == "--parse" -> parseFile(args[1])
        args.size == 2 && args[0] == "--eval" -> evalFile(args[1])
        // Lab 0's regression test runs ./run <file> with no flag and expects
        // the greeting, so that invocation must keep working.
        args.size == 1 && !args[0].startsWith("--") -> print("Hello from our interpreter!\n")
        else -> usageError()
    }
}

private fun usageError() {
    System.err.println("Usage:")
    System.err.println("  ./run --tokenize <source-file>   scan a file and print its tokens")
    System.err.println("  ./run --parse <source-file>      parse a file and print its expression trees")
    System.err.println("  ./run --eval <source-file>       evaluate a file and print each expression's value")
    System.err.println("  ./run                            start the interactive REPL")
    exitProcess(EXIT_REJECTED)
}

private fun readSource(path: String): String {
    return try {
        File(path).readText()
    } catch (e: Exception) {
        System.err.println("Error: cannot read '$path': ${e.message}")
        exitProcess(EXIT_REJECTED)
    }
}

private fun tokenizeFile(path: String) {
    val scanner = Scanner(readSource(path))
    val tokens = scanner.scanTokens()

    // Diagnostics already went to stderr; a rejected file prints nothing to stdout.
    if (scanner.hadError) {
        exitProcess(EXIT_REJECTED)
    }

    // Explicit '\n' keeps output byte-identical on Windows and the CI runner.
    tokens.forEach { print("$it\n") }
}

private fun parseFile(path: String) {
    val scanner = Scanner(readSource(path))
    val tokens = scanner.scanTokens()
    if (scanner.hadError) {
        exitProcess(EXIT_REJECTED)
    }

    val parser = Parser(tokens)
    val expressions = parser.parse()

    // A file with any syntax error prints nothing, even for the expressions
    // that did parse; the whole file is rejected.
    if (parser.hadError) {
        exitProcess(EXIT_REJECTED)
    }

    val printer = AstPrinter()
    expressions.forEach { print("${printer.print(it)}\n") }
}

private fun evalFile(path: String) {
    val scanner = Scanner(readSource(path))
    val tokens = scanner.scanTokens()
    if (scanner.hadError) {
        exitProcess(EXIT_REJECTED)
    }

    val parser = Parser(tokens)
    val expressions = parser.parse()

    // A file with any syntax error prints nothing, even for the expressions
    // that did parse; the whole file is rejected.
    if (parser.hadError) {
        exitProcess(EXIT_REJECTED)
    }

    val interpreter = Interpreter()
    expressions.forEach { expression ->
        try {
            print("${stringify(interpreter.evaluate(expression))}\n")
        } catch (error: RuntimeError) {
            System.err.println("[line ${error.operator.line}] Runtime error: ${error.message}")
            exitProcess(EXIT_RUNTIME_ERROR)
        }
    }
}

// Shared value formatting for --eval and the REPL, so the two paths cannot
// drift apart: whole Doubles keep a trailing .0, strings print raw, and Dan
// nil prints as nil.
private fun stringify(value: Any?): String = when (value) {
    null -> "nil"
    else -> value.toString()
}

private fun runRepl() {
    while (true) {
        print("> ")
        System.out.flush()
        val line = readLine() ?: break

        val scanner = Scanner(line)
        val tokens = scanner.scanTokens()

        // A bad line reports on stderr and the session continues.
        if (scanner.hadError) {
            continue
        }

        val parser = Parser(tokens)
        val expressions = parser.parse()
        if (parser.hadError) {
            continue
        }

        val interpreter = Interpreter()
        expressions.forEach { expression ->
            try {
                print("${stringify(interpreter.evaluate(expression))}\n")
            } catch (error: RuntimeError) {
                // A bad value reports on stderr and the session continues.
                System.err.println("[line ${error.operator.line}] Runtime error: ${error.message}")
            }
        }
    }
}

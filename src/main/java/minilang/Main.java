package minilang;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class Main {

    public static void main(final String[] args) {
        final String source = readSource();
        final Map<String, Object> globals = execute(source);
        printGlobals(globals);
    }

    private static String readSource() {
        try (final BufferedReader reader = new BufferedReader(new InputStreamReader(System.in))) {
            return reader.lines().collect(Collectors.joining("\n"));
        } catch (final Exception e) {
            System.err.println("Error reading input: " + e.getMessage());
            System.exit(1);
            return null;
        }
    }

    private static Map<String, Object> execute(final String source) {
        try {
            final List<Token> tokens = new Lexer(source).tokenize();
            final Node.Program program = new Parser(tokens).parse();
            return new Interpreter().run(program);
        } catch (final LangException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
            return null;
        }
    }

    private static void printGlobals(final Map<String, Object> globals) {
        for (final Map.Entry<String, Object> entry : globals.entrySet()) {
            System.out.println(entry.getKey() + ": " + Interpreter.format(entry.getValue()));
        }
    }
}

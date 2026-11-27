package jlox;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import jlox.common.Token;
import jlox.exceptions.*;
import jlox.common.TokenType;
import jlox.tools.AstPrinter;

public class Lox {

    private static Exception recentError = null;
    private static final Interpreter interpreter = new Interpreter();

    public static void panicAtRuntime(RuntimeError err) {
        System.err.print("(!) Panic !!");
        report(err.operation.line, err.getMessage(), err.operation.lexeme);
        recentError = err;
        System.err.flush();
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 1) {
            System.out.println("Usage: jlox [script]");
            System.exit(64);
        }
        if (args.length == 1) {
            runScript(args[0]);
            return;
        }

        runPrompt();
    }

    public static void runScript(String filename) throws IOException {
        interpreter.setREPLMode(false);
        final byte[] bytes = Files.readAllBytes(Paths.get(filename));
        run(new String(bytes, Charset.defaultCharset()));
    }

    public static void runPrompt() throws IOException {
        final BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        interpreter.setREPLMode(true);
        while (true) {
            System.out.print("> ");
            goAheadAndRun(reader);
            recentError = null;
        }
    }

    public static <T extends Number & Comparable<T>> T maximum(T[] numbers) {
        T max = numbers[0];
        for(int i = 1; i < numbers.length; i++) {
            if( max.compareTo(numbers[i]) < 0) {
                max = numbers[i];
            }
        }
        return max;
    }

    public static void goAheadAndRun(BufferedReader reader) throws IOException {
        final char[] openers = {'{', '[', '('}, closers = {'}', ']', ')'};
        final Integer[] repeats = {0, 0, 0};
        final StringBuilder code = new StringBuilder();
        boolean allClosed = true;
        do {
            allClosed = true;

            String line = reader.readLine().trim();
            if (line.isEmpty()) {
                final Integer mx = maximum(repeats);
                if(mx == 0) 
                    return;
                for(int i = 0; i < mx - 1; i++) {
                    System.out.print("\t");
                }
                allClosed = false;
                continue;
            }
            code.append(line);
            final char lastChar = line.charAt(line.length() - 1);
            for(int i = 0; i < openers.length; i++) {
                if(lastChar == openers[i] || line.charAt(0) == openers[i]) {
                    repeats[i]++;
                } 
                if(lastChar == closers[i] || line.charAt(0) == closers[i]) {
                    repeats[i] = Math.max(0, repeats[i] - 1);
                }
                allClosed = allClosed && repeats[i] <= 0;
            }
            for(int i = 0; i < maximum(repeats); i++) {
                System.out.print("\t");
            }
        } while(!allClosed);
        run(code.toString());
    }

    public static void showSyntaxTree(Expression expr) {
        System.out.println(new AstPrinter().print(expr));
    }

    public static void run(String code) {
        Scanner scanner = new Scanner(code);

        List<Token> tokens = scanner.scanTokens();

        Parser parser = new Parser(tokens);
        List<Statement> statements = parser.parse();
        if (recentError != null || statements.isEmpty()) {
            return;
        }
        interpreter.interpret(statements);
    }

    private static void report(int line, String message, String where) {
        System.err.printf(" [Line#%d] @ %s:\n\t%s\n", line, where, message);
    }

    private static void report(int line, String message) {
        report(line, message, "");
    }

    public static void error(int line, String message) {
        report(line, message);
    }

    public static void error(Token token, Exception err) {
        report(
                token.line,
                err.getMessage(),
                token.type != TokenType.EOF ? String.format("'%s'", token.lexeme) : " @ END");
        recentError = err;
    }

    public static void error(Token token, String message) {
        error(token, new Exception(message));
    }
}

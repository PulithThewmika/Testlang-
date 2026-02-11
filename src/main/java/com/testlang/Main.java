package com.testlang;

import java.nio.file.*;
import java.util.*;

public class Main {
    public static void main(String[] args) {
        try {
            if (args.length < 1) {
            System.err.println("Usage: java -jar testlang-parser.jar <input.test>");
            System.err.println("   or: mvn exec:java -Dexec.args=\"examples/example.test\"");
            System.exit(1);
        }

        String inputFile = args[0];
        String input = Files.readString(Paths.get(inputFile));

        System.out.println("=== TestLang++ Parser ===");
        System.out.println("Input file: " + inputFile);
        System.out.println();

        System.out.println("=== Lexical Analysis ===");
        Lexer lexer = new Lexer(input);
        List<Token> tokens = lexer.tokenize();
        System.out.println("Generated " + (tokens.size() - 1) + " tokens");

        System.out.println("\n=== Parsing ===");
        Parser parser = new Parser(tokens);
        TestFile ast = parser.parse();
        System.out.println("Parsed " + ast.tests.size() + " test(s)");

        // Print test names
        for (TestBlock test : ast.tests) {
            System.out.println("  - " + test.name);
        }

        System.out.println("\n=== Code Generation ===");
        CodeGenerator generator = new CodeGenerator();
        String code = generator.generate(ast);

        String outputFile = "output/GeneratedTests.java";
        Files.createDirectories(Paths.get("output"));
        Files.writeString(Paths.get(outputFile), code);
        System.out.println("Generated: " + outputFile);
        System.out.println("Lines of code: " + code.split("\n").length);

        System.out.println("\n=== Success ===");
        System.out.println("Next steps:");
        System.out.println("  1. Start backend: cd backend && mvn spring-boot:run");
        System.out.println("  2. Compile tests: mvn test-compile");
        System.out.println("  3. Run tests: mvn test");

    } catch (Exception e) {
        System.err.println("\n=== ERROR ===");
        System.err.println(e.getMessage());
        if (args.length > 0 && args[0].contains("debug")) {
            e.printStackTrace();
        }
        System.exit(1);
    }
}
}
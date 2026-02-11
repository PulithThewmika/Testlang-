package com.testlang;

import java.util.*;

public class Lexer {
    private final String input;
    private int pos = 0;
    private int line = 1;
    private int column = 1;

    private static final Map<String, Token.Type> KEYWORDS = new HashMap<>();
    static {
        KEYWORDS.put("config", Token.Type.CONFIG);
        KEYWORDS.put("base_url", Token.Type.BASE_URL);
        KEYWORDS.put("header", Token.Type.HEADER);
        KEYWORDS.put("let", Token.Type.LET);
        KEYWORDS.put("test", Token.Type.TEST);
        KEYWORDS.put("GET", Token.Type.GET);
        KEYWORDS.put("POST", Token.Type.POST);
        KEYWORDS.put("PUT", Token.Type.PUT);
        KEYWORDS.put("DELETE", Token.Type.DELETE);
        KEYWORDS.put("expect", Token.Type.EXPECT);
        KEYWORDS.put("status", Token.Type.STATUS);
        KEYWORDS.put("body", Token.Type.BODY);
        KEYWORDS.put("contains", Token.Type.CONTAINS);
    }

    public Lexer(String input) {
        this.input = input;
    }

    public Token nextToken() {
        skipWhitespaceAndComments();

        if (pos >= input.length()) {
            return new Token(Token.Type.EOF, "", null, line, column);
        }

        int startLine = line;
        int startCol = column;
        char ch = input.charAt(pos);

        // Single-char tokens
        if (ch == '{') {
            advance();
            return new Token(Token.Type.LBRACE, "{", null, startLine, startCol);
        }
        if (ch == '}') {
            advance();
            return new Token(Token.Type.RBRACE, "}", null, startLine, startCol);
        }
        if (ch == '=') {
            advance();
            return new Token(Token.Type.EQUALS, "=", null, startLine, startCol);
        }
        if (ch == ';') {
            advance();
            return new Token(Token.Type.SEMICOLON, ";", null, startLine, startCol);
        }

        // String literals
        if (ch == '"') {
            return scanString(startLine, startCol);
        }

        // Numbers
        if (Character.isDigit(ch)) {
            return scanNumber(startLine, startCol);
        }

        // Identifiers and keywords
        if (Character.isLetter(ch) || ch == '_') {
            return scanIdentifier(startLine, startCol);
        }

        throw error("Unexpected character: " + ch);
    }

    private Token scanString(int startLine, int startCol) {
        StringBuilder sb = new StringBuilder();
        advance(); // skip opening "

        while (pos < input.length() && input.charAt(pos) != '"') {
            char ch = input.charAt(pos);
            if (ch == '\\' && pos + 1 < input.length()) {
                advance();
                char next = input.charAt(pos);
                if (next == '"') sb.append('"');
                else if (next == '\\') sb.append('\\');
                else if (next == 'n') sb.append('\n');
                else if (next == 't') sb.append('\t');
                else sb.append(next);
                advance();
            } else if (ch == '\n') {
                throw error("Unterminated string");
            } else {
                sb.append(ch);
                advance();
            }
        }

        if (pos >= input.length()) {
            throw error("Unterminated string");
        }

        advance(); // skip closing "
        return new Token(Token.Type.STRING, sb.toString(), sb.toString(), startLine, startCol);
    }

    private Token scanNumber(int startLine, int startCol) {
        StringBuilder sb = new StringBuilder();
        while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
            sb.append(input.charAt(pos));
            advance();
        }
        int value = Integer.parseInt(sb.toString());
        return new Token(Token.Type.NUMBER, sb.toString(), value, startLine, startCol);
    }

    private Token scanIdentifier(int startLine, int startCol) {
        StringBuilder sb = new StringBuilder();
        while (pos < input.length()) {
            char ch = input.charAt(pos);
            if (Character.isLetterOrDigit(ch) || ch == '_') {
                sb.append(ch);
                advance();
            } else {
                break;
            }
        }

        String lexeme = sb.toString();
        Token.Type type = KEYWORDS.getOrDefault(lexeme, Token.Type.IDENT);
        return new Token(type, lexeme, lexeme, startLine, startCol);
    }

    private void skipWhitespaceAndComments() {
        while (pos < input.length()) {
            char ch = input.charAt(pos);

            if (ch == ' ' || ch == '\t' || ch == '\r') {
                advance();
            } else if (ch == '\n') {
                advance();
                line++;
                column = 1;
            } else if (ch == '/' && pos + 1 < input.length() && input.charAt(pos + 1) == '/') {
                // Skip line comment
                while (pos < input.length() && input.charAt(pos) != '\n') {
                    advance();
                }
            } else {
                break;
            }
        }
    }

    private void advance() {
        if (pos < input.length()) {
            pos++;
            column++;
        }
    }

    private RuntimeException error(String message) {
        return new RuntimeException("Lexer error at line " + line + ", column " + column + ": " + message);
    }

    public List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();
        Token token;
        do {
            token = nextToken();
            tokens.add(token);
        } while (token.type != Token.Type.EOF);
        return tokens;
    }
}
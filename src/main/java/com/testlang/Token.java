package com.testlang;

public class Token {
    public enum Type {
        // Keywords
        CONFIG, BASE_URL, HEADER, LET, TEST,
        GET, POST, PUT, DELETE,
        EXPECT, STATUS, BODY, CONTAINS,

        // Literals
        IDENT, STRING, NUMBER,

        // Symbols
        LBRACE, RBRACE, EQUALS, SEMICOLON,

        // Special
        EOF, UNKNOWN
    }

    public final Type type;
    public final String lexeme;
    public final Object value;
    public final int line;
    public final int column;

    public Token(Type type, String lexeme, Object value, int line, int column) {
        this.type = type;
        this.lexeme = lexeme;
        this.value = value;
        this.line = line;
        this.column = column;
    }

    @Override
    public String toString() {
        return String.format("Token(%s, '%s', %s) at %d:%d",
                type, lexeme, value, line, column);
    }
}
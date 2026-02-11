package com.testlang;

import java.util.*;

public class Parser {
    private List<Token> tokens;
    private int pos = 0;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    private Token current() {
        return tokens.get(pos);
    }

    private Token peek(int offset) {
        int index = pos + offset;
        if (index < tokens.size()) return tokens.get(index);
        return tokens.get(tokens.size() - 1);
    }

    private boolean check(Token.Type type) {
        return current().type == type;
    }

    private Token consume(Token.Type type, String errorMsg) {
        if (!check(type)) {
            throw error(errorMsg + ", got " + current().type);
        }
        Token token = current();
        pos++;
        return token;
    }

    private boolean match(Token.Type... types) {
        for (Token.Type type : types) {
            if (check(type)) {
                pos++;
                return true;
            }
        }
        return false;
    }

    private RuntimeException error(String message) {
        Token t = current();
        return new RuntimeException("Parse error at line " + t.line + ": " + message);
    }

    public TestFile parse() {
        TestFile file = new TestFile();

        // Optional config block
        if (check(Token.Type.CONFIG)) {
            file.config = parseConfig();
        }

        // Variable declarations
        while (check(Token.Type.LET)) {
            parseVariableDecl(file);
        }

        // Test blocks
        while (check(Token.Type.TEST)) {
            file.tests.add(parseTest());
        }

        if (file.tests.isEmpty()) {
            throw error("At least one test block is required");
        }

        consume(Token.Type.EOF, "Expected end of file");
        return file;
    }

    private ConfigBlock parseConfig() {
        ConfigBlock config = new ConfigBlock();
        consume(Token.Type.CONFIG, "Expected 'config'");
        consume(Token.Type.LBRACE, "Expected '{'");

        while (!check(Token.Type.RBRACE)) {
            if (check(Token.Type.BASE_URL)) {
                pos++;
                consume(Token.Type.EQUALS, "Expected '='");
                Token value = consume(Token.Type.STRING, "Expected string for base_url");
                config.baseUrl = (String) value.value;
                consume(Token.Type.SEMICOLON, "Expected ';'");
            } else if (check(Token.Type.HEADER)) {
                pos++;
                Token key = consume(Token.Type.STRING, "Expected header name");
                consume(Token.Type.EQUALS, "Expected '='");
                Token value = consume(Token.Type.STRING, "Expected header value");
                config.defaultHeaders.put((String) key.value, (String) value.value);
                consume(Token.Type.SEMICOLON, "Expected ';'");
            } else {
                throw error("Expected 'base_url' or 'header' in config block");
            }
        }

        consume(Token.Type.RBRACE, "Expected '}'");
        return config;
    }

    private void parseVariableDecl(TestFile file) {
        consume(Token.Type.LET, "Expected 'let'");
        Token name = consume(Token.Type.IDENT, "Expected variable name");
        consume(Token.Type.EQUALS, "Expected '='");

        Object value;
        if (check(Token.Type.STRING)) {
            value = current().value;
            pos++;
        } else if (check(Token.Type.NUMBER)) {
            value = current().value;
            pos++;
        } else {
            throw error("Expected string or number for variable value");
        }

        consume(Token.Type.SEMICOLON, "Expected ';'");

        if (file.variables.containsKey((String) name.value)) {
            throw error("Variable '" + name.value + "' already declared");
        }
        file.variables.put((String) name.value, value);
    }

    private TestBlock parseTest() {
        consume(Token.Type.TEST, "Expected 'test'");
        Token name = consume(Token.Type.IDENT, "Expected test name");
        TestBlock test = new TestBlock((String) name.value);

        consume(Token.Type.LBRACE, "Expected '{'");

        while (!check(Token.Type.RBRACE)) {
            if (check(Token.Type.GET) || check(Token.Type.POST) ||
                    check(Token.Type.PUT) || check(Token.Type.DELETE)) {
                test.statements.add(parseRequest());
            } else if (check(Token.Type.EXPECT)) {
                test.statements.add(parseAssertion());
            } else {
                throw error("Expected request or assertion");
            }
        }

        consume(Token.Type.RBRACE, "Expected '}'");

        // Validate: at least 1 request and 2 assertions
        long requestCount = test.statements.stream().filter(s -> s instanceof RequestStatement).count();
        long assertCount = test.statements.stream().filter(s -> s instanceof AssertionStatement).count();

        if (requestCount < 1) {
            throw error("Test '" + test.name + "' must have at least one request");
        }
        if (assertCount < 2) {
            throw error("Test '" + test.name + "' must have at least two assertions");
        }

        return test;
    }

    private RequestStatement parseRequest() {
        String method = current().lexeme;
        pos++;

        Token path = consume(Token.Type.STRING, "Expected request path");
        RequestStatement req = new RequestStatement(method, (String) path.value);

        if (check(Token.Type.LBRACE)) {
            pos++;

            while (!check(Token.Type.RBRACE)) {
                if (check(Token.Type.HEADER)) {
                    pos++;
                    Token key = consume(Token.Type.STRING, "Expected header name");
                    consume(Token.Type.EQUALS, "Expected '='");
                    Token value = consume(Token.Type.STRING, "Expected header value");
                    req.headers.put((String) key.value, (String) value.value);
                    consume(Token.Type.SEMICOLON, "Expected ';'");
                } else if (check(Token.Type.BODY)) {
                    pos++;
                    consume(Token.Type.EQUALS, "Expected '='");
                    Token body = consume(Token.Type.STRING, "Expected body string");
                    req.body = (String) body.value;
                    consume(Token.Type.SEMICOLON, "Expected ';'");
                } else {
                    throw error("Expected 'header' or 'body' in request block");
                }
            }

            consume(Token.Type.RBRACE, "Expected '}'");
        }

        consume(Token.Type.SEMICOLON, "Expected ';' after request");
        return req;
    }

    private AssertionStatement parseAssertion() {
        consume(Token.Type.EXPECT, "Expected 'expect'");

        if (check(Token.Type.STATUS)) {
            pos++;
            consume(Token.Type.EQUALS, "Expected '='");
            Token value = consume(Token.Type.NUMBER, "Expected status code");
            consume(Token.Type.SEMICOLON, "Expected ';'");
            return new AssertionStatement("status", null, "=", value.value);
        } else if (check(Token.Type.HEADER)) {
            pos++;
            Token headerName = consume(Token.Type.STRING, "Expected header name");

            if (check(Token.Type.EQUALS)) {
                pos++;
                Token value = consume(Token.Type.STRING, "Expected header value");
                consume(Token.Type.SEMICOLON, "Expected ';'");
                return new AssertionStatement("header", (String) headerName.value, "=", value.value);
            } else if (check(Token.Type.CONTAINS)) {
                pos++;
                Token value = consume(Token.Type.STRING, "Expected header value");
                consume(Token.Type.SEMICOLON, "Expected ';'");
                return new AssertionStatement("header", (String) headerName.value, "contains", value.value);
            } else {
                throw error("Expected '=' or 'contains' after header name");
            }
        } else if (check(Token.Type.BODY)) {
            pos++;
            consume(Token.Type.CONTAINS, "Expected 'contains' for body assertion");
            Token value = consume(Token.Type.STRING, "Expected body substring");
            consume(Token.Type.SEMICOLON, "Expected ';'");
            return new AssertionStatement("body", null, "contains", value.value);
        } else {
            throw error("Expected 'status', 'header', or 'body' after 'expect'");
        }
    }
}
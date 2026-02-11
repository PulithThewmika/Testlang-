package com.testlang;

import java.util.*;

// Main AST node
class TestFile {
    ConfigBlock config;
    Map<String, Object> variables;
    List<TestBlock> tests;

    TestFile() {
        this.variables = new LinkedHashMap<>();
        this.tests = new ArrayList<>();
    }
}

class ConfigBlock {
    String baseUrl;
    Map<String, String> defaultHeaders;

    ConfigBlock() {
        this.defaultHeaders = new LinkedHashMap<>();
    }
}

class TestBlock {
    String name;
    List<Statement> statements;

    TestBlock(String name) {
        this.name = name;
        this.statements = new ArrayList<>();
    }
}

interface Statement {}

class RequestStatement implements Statement {
    String method; // GET, POST, PUT, DELETE
    String path;
    Map<String, String> headers;
    String body;

    RequestStatement(String method, String path) {
        this.method = method;
        this.path = path;
        this.headers = new LinkedHashMap<>();
    }
}

class AssertionStatement implements Statement {
    String assertType; // "status", "header", "body"
    String headerName; // for header assertions
    String operator; // "=", "contains"
    Object expected;

    AssertionStatement(String assertType, String headerName, String operator, Object expected) {
        this.assertType = assertType;
        this.headerName = headerName;
        this.operator = operator;
        this.expected = expected;
    }
}
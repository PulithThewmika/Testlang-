package com.testlang;

import java.util.*;

public class CodeGenerator {
    private TestFile ast;
    private StringBuilder code;

    public String generate(TestFile ast) {
        this.ast = ast;
        this.code = new StringBuilder();

        generateImports();
        generateClassHeader();
        generateStaticFields();
        generateSetupMethod();
        generateTestMethods();
        code.append("}\n");

        return code.toString();
    }

    private void generateImports() {
        code.append("import org.junit.jupiter.api.*;\n");
        code.append("import static org.junit.jupiter.api.Assertions.*;\n");
        code.append("import java.net.http.*;\n");
        code.append("import java.net.*;\n");
        code.append("import java.time.Duration;\n");
        code.append("import java.nio.charset.StandardCharsets;\n");
        code.append("import java.util.*;\n\n");
    }

    private void generateClassHeader() {
        code.append("public class GeneratedTests {\n");
    }

    private void generateStaticFields() {
        code.append("  static String BASE = ");
        if (ast.config != null && ast.config.baseUrl != null) {
            code.append("\"").append(escapeJava(ast.config.baseUrl)).append("\"");
        } else {
            code.append("\"\"");
        }
        code.append(";\n");

        code.append("  static Map<String,String> DEFAULT_HEADERS = new HashMap<>();\n");
        code.append("  static HttpClient client;\n\n");
    }

    private void generateSetupMethod() {
        code.append("  @BeforeAll\n");
        code.append("  static void setup() {\n");
        code.append("    client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();\n");

        if (ast.config != null) {
            for (Map.Entry<String, String> header : ast.config.defaultHeaders.entrySet()) {
                code.append("    DEFAULT_HEADERS.put(\"")
                        .append(escapeJava(header.getKey()))
                        .append("\", \"")
                        .append(escapeJava(header.getValue()))
                        .append("\");\n");
            }
        }

        code.append("  }\n\n");
    }

    private void generateTestMethods() {
        for (TestBlock test : ast.tests) {
            code.append("  @Test\n");
            code.append("  void test_").append(test.name).append("() throws Exception {\n");

            for (Statement stmt : test.statements) {
                if (stmt instanceof RequestStatement) {
                    generateRequest((RequestStatement) stmt);
                } else if (stmt instanceof AssertionStatement) {
                    generateAssertion((AssertionStatement) stmt);
                }
            }

            code.append("  }\n\n");
        }
    }

    private void generateRequest(RequestStatement req) {
        String path = substituteVariables(req.path);

        // Determine full URL
        String urlExpression;
        if (path.startsWith("http://") || path.startsWith("https://")) {
            urlExpression = "\"" + escapeJava(path) + "\"";
        } else if (path.startsWith("/") && ast.config != null && ast.config.baseUrl != null) {
            urlExpression = "BASE + \"" + escapeJava(path) + "\"";
        } else if (path.startsWith("/")) {
            throw new RuntimeException("Path '" + path + "' requires base_url in config block");
        } else {
            urlExpression = "\"" + escapeJava(path) + "\"";
        }

        code.append("    HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(")
                .append(urlExpression)
                .append("))\n");
        code.append("      .timeout(Duration.ofSeconds(10))\n");

        // Request method and body
        switch (req.method) {
            case "GET":
                code.append("      .GET();\n");
                break;
            case "DELETE":
                code.append("      .DELETE();\n");
                break;
            case "POST":
                if (req.body != null) {
                    String body = substituteVariables(req.body);
                    code.append("      .POST(HttpRequest.BodyPublishers.ofString(\"")
                            .append(escapeJava(body))
                            .append("\"));\n");
                } else {
                    code.append("      .POST(HttpRequest.BodyPublishers.noBody());\n");
                }
                break;
            case "PUT":
                if (req.body != null) {
                    String body = substituteVariables(req.body);
                    code.append("      .PUT(HttpRequest.BodyPublishers.ofString(\"")
                            .append(escapeJava(body))
                            .append("\"));\n");
                } else {
                    code.append("      .PUT(HttpRequest.BodyPublishers.noBody());\n");
                }
                break;
        }

        // Add default headers
        code.append("    for (var e: DEFAULT_HEADERS.entrySet()) b.header(e.getKey(), e.getValue());\n");

        // Add request-specific headers
        for (Map.Entry<String, String> header : req.headers.entrySet()) {
            String value = substituteVariables(header.getValue());
            code.append("    b.header(\"")
                    .append(escapeJava(header.getKey()))
                    .append("\", \"")
                    .append(escapeJava(value))
                    .append("\");\n");
        }

        // Send request
        code.append("    HttpResponse<String> resp = client.send(b.build(), ");
        code.append("HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));\n\n");
    }

    private void generateAssertion(AssertionStatement assertion) {
        switch (assertion.assertType) {
            case "status":
                code.append("    assertEquals(")
                        .append(assertion.expected)
                        .append(", resp.statusCode());\n");
                break;

            case "header":
                String headerName = assertion.headerName;
                String expected = (String) assertion.expected;

                if ("=".equals(assertion.operator)) {
                    code.append("    assertEquals(\"")
                            .append(escapeJava(expected))
                            .append("\", resp.headers().firstValue(\"")
                            .append(escapeJava(headerName))
                            .append("\").orElse(\"\"));\n");
                } else if ("contains".equals(assertion.operator)) {
                    code.append("    assertTrue(resp.headers().firstValue(\"")
                            .append(escapeJava(headerName))
                            .append("\").orElse(\"\").contains(\"")
                            .append(escapeJava(expected))
                            .append("\"));\n");
                }
                break;

            case "body":
                if ("contains".equals(assertion.operator)) {
                    String substr = (String) assertion.expected;
                    code.append("    assertTrue(resp.body().contains(\"")
                            .append(escapeJava(substr))
                            .append("\"));\n");
                }
                break;
        }
    }

    private String substituteVariables(String text) {
        String result = text;
        for (Map.Entry<String, Object> var : ast.variables.entrySet()) {
            String placeholder = "$" + var.getKey();
            String value = var.getValue().toString();
            result = result.replace(placeholder, value);
        }
        return result;
    }

    private String escapeJava(String str) {
        return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
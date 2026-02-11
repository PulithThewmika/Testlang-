# TestLang++ Parser

A **Domain-Specific Language (DSL)** for HTTP API testing that compiles to **JUnit 5** test code. Write simple, readable test scripts and generate executable Java tests automatically.

---

## Table of Contents

- [Features](#features)
- [Prerequisites](#prerequisites)
- [Project Structure](#project-structure)
- [Quick Start](#quick-start)
- [Writing Test Scripts](#writing-test-scripts)
- [Running the Parser](#running-the-parser)
- [Running Generated Tests](#running-generated-tests)
- [Backend API Reference](#backend-api-reference)
- [Troubleshooting](#troubleshooting)

---

## Features

- **Simple syntax** — Declarative test scripts; no Java required to write tests
- **HTTP methods** — GET, POST, PUT, DELETE
- **Assertions** — Status codes, headers, and response body (exact or contains)
- **Variables** — `let` bindings and `$variableName` substitution in paths and bodies
- **Configuration** — Global `base_url` and default headers
- **JUnit 5 output** — Generated code uses Java 11 `HttpClient` and JUnit Jupiter
- **Mock backend** — Included server for running tests locally

---

## Prerequisites

- **Java 11** or later
- **Maven 3.6+** (for building and running the parser)
- **Windows** (for `.bat` scripts; equivalent shell commands work on Linux/macOS)

---

## Project Structure

```
testlang-parser/
├── src/main/java/com/testlang/   # Parser & code generator
│   ├── Main.java                 # Entry point
│   ├── Lexer.java                # Tokenizer
│   ├── Parser.java               # Parser → AST
│   ├── AST.java                  # AST node definitions
│   ├── CodeGenerator.java        # AST → JUnit 5 Java
│   └── Token.java                # Token types
├── backend/                      # Mock HTTP server (port 8080)
│   ├── BackendServer.java
│   ├── start-backend.bat
│   └── README.md                 # API reference
├── examples/                     # Sample .test scripts
│   ├── 01-login.test
│   ├── 02-register-and-get.test
│   ├── 03-crud-operations.test
│   └── 04-comprehensive-api-tests.test
├── output/                       # Generated tests (GeneratedTests.java)
├── pom.xml
├── generate-code.bat             # Generate + copy + compile tests
└── README.md
```

---

## Quick Start

1. **Build the project**
   ```bash
   mvn compile
   ```

2. **Start the mock backend** (in a separate terminal)
   ```bash
   cd backend
   start-backend.bat
   ```
   Server runs at `http://localhost:8080`.

3. **Generate tests** from a script (e.g. `examples/01-login.test`)
   ```bash
   mvn exec:java -Dexec.args="examples/01-login.test"
   ```
   Generated file: `output/GeneratedTests.java`.

4. **Compile and run the generated tests**
   ```bash
   mvn test-compile
   mvn test
   ```
   Or use your IDE: run the `GeneratedTests` class as JUnit tests (ensure the backend is running).

---

## Writing Test Scripts

Test scripts use the `.test` extension and follow the grammar below.

### Configuration (optional)

```testlang
config {
  base_url = "http://localhost:8080";
  header "Content-Type" = "application/json";
}
```

- **`base_url`** — Prepended to paths that start with `/`.
- **`header "Name" = "Value";`** — Default headers applied to every request.

### Variables

```testlang
let userId = 42;
let username = "admin";
```

Use in paths and bodies with `$name`:

```testlang
GET "/api/users/$userId";
body = "{ \"username\": \"$username\" }";
```

### Test blocks

Each test must have **at least one request** and **at least two assertions**.

```testlang
test Login {
  POST "/api/login" {
    body = "{ \"username\": \"admin\", \"password\": \"1234\" }";
  };
  expect status = 200;
  expect header "Content-Type" contains "json";
  expect body contains "\"token\":";
}
```

### Requests

- **GET** — Path only (optional headers/body block).
- **POST / PUT** — Path and optional `{ header ...; body = "..."; }`.
- **DELETE** — Path only.

```testlang
GET "/api/users/42";

POST "/api/register" {
  header "X-Custom" = "value";
  body = "{ \"username\": \"u\", \"password\": \"p\", \"email\": \"e@e.com\" }";
};

PUT "/api/users/42" {
  body = "{ \"role\": \"ADMIN\" }";
};

DELETE "/api/users/1";
```

Paths can be full URLs (`http://...`) or relative to `base_url` (e.g. `"/api/login"`).

### Assertions

- **Status:** `expect status = 200;`
- **Header (exact):** `expect header "Header-Name" = "value";`
- **Header (contains):** `expect header "Header-Name" contains "substring";`
- **Body (contains):** `expect body contains "substring";`

### Comments

Line comments with `//`:

```testlang
// This is a comment
test MyTest { ... }
```

### Example script

See `examples/01-login.test`:

```testlang
config {
  base_url = "http://localhost:8080";
  header "Content-Type" = "application/json";
}

test Login {
  POST "/api/login" {
    body = "{ \"username\": \"admin\", \"password\": \"1234\" }";
  };
  expect status = 200;
  expect header "Content-Type" contains "json";
  expect body contains "\"token\":";
}
```

---

## Running the Parser

### Option 1: Maven (recommended, portable)

```bash
mvn compile
mvn exec:java -Dexec.args="examples/01-login.test"
```

Output is written to `output/GeneratedTests.java`.

### Option 2: Batch script (Windows)

1. Edit `generate-code.bat` and set the script path (e.g. `examples/04-comprehensive-api-tests.test`).
2. Run:
   ```bash
   generate-code.bat
   ```
   This generates, copies to `src/test/java/`, and compiles the generated tests. Classpath uses your local Maven repo (paths may need adjusting for your machine).

### Option 3: Manual Java command

After `mvn compile`, run (adjust classpath to your Maven repo if needed):

```bash
java -cp "target/classes;<path-to-junit-jars>" com.testlang.Main examples/01-login.test
```

Replace `<path-to-junit-jars>` with the JUnit 5 and JUnit Platform JARs from your Maven repository (see `pom.xml` dependencies).

---

## Running Generated Tests

1. **Start the backend** (if testing against the included mock server):
   ```bash
   cd backend
   start-backend.bat
   ```

2. **Run tests**
   - **Maven:** Copy `output/GeneratedTests.java` to `src/test/java/` (if not using the batch), then:
     ```bash
     mvn test-compile
     mvn test
     ```
   - **IDE:** Open `GeneratedTests.java` and run as JUnit 5 tests.

Generated tests use `BASE` and `DEFAULT_HEADERS` from the config block and send real HTTP requests to the configured base URL.

---

## Backend API Reference

The mock backend in `backend/` runs on **http://localhost:8080**. Full API details: [backend/README.md](backend/README.md).

| Method | Endpoint              | Description        |
|--------|------------------------|--------------------|
| POST   | `/api/register`        | Register user      |
| POST   | `/api/login`           | Login              |
| GET    | `/api/users/{id}`      | Get user by ID     |
| PUT    | `/api/users/{id}`      | Update user (role) |
| DELETE | `/api/users/{id}`      | Delete user        |

Pre-seeded users: `id=42` (admin), `id=1` (user1).

---

## Troubleshooting

| Issue | What to do |
|-------|------------|
| "Usage: java ... &lt;input.test&gt;" | Pass a `.test` file path as the first argument. |
| "Path '...' requires base_url in config block" | Add a `config { base_url = "http://..."; }` block. |
| "At least one test block is required" | Add at least one `test Name { ... }` block. |
| "must have at least one request" | Each test block must contain at least one GET/POST/PUT/DELETE. |
| "must have at least two assertions" | Each test block must contain at least two `expect` statements. |
| Tests fail with connection errors | Start the backend (`backend/start-backend.bat`) and ensure nothing else uses port 8080. |
| `generate-code.bat` fails | Run `mvn compile` first. If classpath errors persist, adjust JAR paths in the batch file to match your Maven repository. |

---

## License & Credits

TestLang++ Parser — DSL for HTTP API Testing, compiles to JUnit 5.  
Built with Java 11 and Maven.

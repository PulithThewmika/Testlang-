import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Simple HTTP Backend for TestLang++ Testing
 * 
 * Run this class directly from IntelliJ IDEA or command line:
 * java -cp backend BackendServer
 * 
 * The server will start on http://localhost:8080
 */
public class BackendServer {
    private static final Map<Integer, User> users = new HashMap<>();
    
    static {
        // Initialize with some test users
        users.put(42, new User(42, "admin", "ADMIN"));
        users.put(1, new User(1, "user1", "USER"));
    }
    
    public static void main(String[] args) throws IOException {
        System.out.println("=== TestLang++ Backend Server ===");
        System.out.println("Starting server on http://localhost:8080");
        System.out.println("Available endpoints:");
        System.out.println("  POST /api/register - Register new user");
        System.out.println("  POST /api/login   - User login");
        System.out.println("  GET  /api/users/{id} - Get user");
        System.out.println("  PUT  /api/users/{id} - Update user");
        System.out.println("  DELETE /api/users/{id} - Delete user");
        System.out.println("Press Ctrl+C to stop");
        System.out.println();
        
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        
        // Register endpoints
        server.createContext("/api/register", new RegisterHandler());
        server.createContext("/api/login", new LoginHandler());
        server.createContext("/api/users/", new UserHandler());
        
        server.setExecutor(null);
        server.start();
        System.out.println("✅ Backend server started successfully!");
    }
    
    static class RegisterHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equals(exchange.getRequestMethod())) {
                String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                
                String username = extractValue(requestBody, "username");
                String password = extractValue(requestBody, "password");
                String email = extractValue(requestBody, "email");
                
                if (username != null && password != null) {
                    // Check if username already exists
                    boolean usernameExists = users.values().stream()
                        .anyMatch(user -> user.username.equals(username));
                    
                    if (usernameExists) {
                        String response = "{\"error\":\"Username already exists\",\"code\":\"USERNAME_EXISTS\"}";
                        exchange.getResponseHeaders().set("Content-Type", "application/json");
                        exchange.getResponseHeaders().set("X-App", "TestLangDemo");
                        exchange.sendResponseHeaders(409, response.length());
                        exchange.getResponseBody().write(response.getBytes());
                    } else {
                        // Generate new user ID
                        int newId = users.keySet().stream().mapToInt(Integer::intValue).max().orElse(0) + 1;
                        
                        // Create new user
                        User newUser = new User(newId, username, "USER");
                        users.put(newId, newUser);
                        
                        String response = "{\"user\": {\"id\": " + newId + ", \"username\": \"" + username + "\", \"role\": \"USER\"}, \"message\": \"User registered successfully\"}";
                        exchange.getResponseHeaders().set("Content-Type", "application/json");
                        exchange.getResponseHeaders().set("X-App", "TestLangDemo");
                        exchange.sendResponseHeaders(201, response.length());
                        exchange.getResponseBody().write(response.getBytes());
                    }
                } else {
                    String response = "{\"error\":\"Missing required fields\",\"code\":\"MISSING_FIELDS\"}";
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.getResponseHeaders().set("X-App", "TestLangDemo");
                    exchange.sendResponseHeaders(400, response.length());
                    exchange.getResponseBody().write(response.getBytes());
                }
            } else {
                exchange.getResponseHeaders().set("X-App", "TestLangDemo");
                exchange.sendResponseHeaders(405, 0);
            }
            exchange.close();
        }
        
        private String extractValue(String json, String key) {
            String pattern = "\"" + key + "\": \"";
            int start = json.indexOf(pattern);
            if (start == -1) return null;
            start += pattern.length();
            int end = json.indexOf("\"", start);
            if (end == -1) return null;
            return json.substring(start, end);
        }
    }
    
    static class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equals(exchange.getRequestMethod())) {
                String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                
                // Simple authentication check
                if (requestBody.contains("\"username\": \"admin\"") && requestBody.contains("\"password\": \"1234\"")) {
                    String response = "{\"token\":\"jwt-token-12345\",\"expires\":\"2024-12-31T23:59:59Z\",\"user\":{\"id\":42,\"username\":\"admin\",\"role\":\"ADMIN\"}}";
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.getResponseHeaders().set("X-App", "TestLangDemo");
                    exchange.sendResponseHeaders(200, response.length());
                    exchange.getResponseBody().write(response.getBytes());
                } else {
                    exchange.getResponseHeaders().set("X-App", "TestLangDemo");
                    exchange.sendResponseHeaders(401, 0);
                }
            } else {
                exchange.getResponseHeaders().set("X-App", "TestLangDemo");
                exchange.sendResponseHeaders(405, 0);
            }
            exchange.close();
        }
    }
    
    static class UserHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            
            // Extract user ID from path
            String[] pathParts = path.split("/");
            int userId = Integer.parseInt(pathParts[pathParts.length - 1]);
            
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("X-App", "TestLangDemo");
            
            if ("GET".equals(method)) {
                User user = users.get(userId);
                if (user != null) {
                    String response = "{\"id\": " + user.id + ", \"username\": \"" + user.username + "\", \"role\": \"" + user.role + "\"}";
                    exchange.sendResponseHeaders(200, response.length());
                    exchange.getResponseBody().write(response.getBytes());
                } else {
                    exchange.getResponseHeaders().set("X-App", "TestLangDemo");
                    exchange.sendResponseHeaders(404, 0);
                }
            } else if ("PUT".equals(method)) {
                User user = users.get(userId);
                if (user != null) {
                    String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                    
                    // Extract role from request
                    String role = "ADMIN";
                    if (requestBody.contains("\"role\"")) {
                        int roleStart = requestBody.indexOf("\"role\": \"") + 9;
                        int roleEnd = requestBody.indexOf("\"", roleStart);
                        role = requestBody.substring(roleStart, roleEnd);
                    }
                    
                    user.role = role;
                    String response = "{\"updated\": true, \"role\": \"" + role + "\", \"id\": " + userId + "}";
                    exchange.sendResponseHeaders(200, response.length());
                    exchange.getResponseBody().write(response.getBytes());
                } else {
                    exchange.getResponseHeaders().set("X-App", "TestLangDemo");
                    exchange.sendResponseHeaders(404, 0);
                }
            } else if ("DELETE".equals(method)) {
                if (users.containsKey(userId)) {
                    users.remove(userId);
                    String response = "{\"deleted\": \"true\", \"id\": " + userId + "}";
                    exchange.sendResponseHeaders(200, response.length());
                    exchange.getResponseBody().write(response.getBytes());
                } else {
                    exchange.getResponseHeaders().set("X-App", "TestLangDemo");
                    exchange.sendResponseHeaders(404, 0);
                }
            } else {
                exchange.getResponseHeaders().set("X-App", "TestLangDemo");
                exchange.sendResponseHeaders(405, 0);
            }
            exchange.close();
        }
    }
    
    static class User {
        int id;
        String username;
        String role;
        
        User(int id, String username, String role) {
            this.id = id;
            this.username = username;
            this.role = role;
        }
    }
}

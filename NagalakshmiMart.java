import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

public class NagalakshmiMart {

    // =========================================================
    // PORT
    // =========================================================

    static final int PORT = 8081;

    // =========================================================
    // USER CLASS
    // =========================================================

    static class User {
        String name;
        String email;
        String password;
        String role;

        User(String name, String email, String password, String role) {
            this.name = name;
            this.email = email;
            this.password = password;
            this.role = role;
        }
    }

    // =========================================================
    // USER DATABASE
    // =========================================================

    static final List<User> users =
            Collections.synchronizedList(new ArrayList<>());

    // =========================================================
    // MAIN METHOD
    // =========================================================

    public static void main(String[] args) {

        try {

            // Create default admin account
            users.add(
                    new User(
                            "Admin",
                            "admin@nagalakshmimart.com",
                            hashPassword("Admin@123"),
                            "ADMIN"
                    )
            );

            // Create web server
            HttpServer server =
                    HttpServer.create(
                            new InetSocketAddress(PORT),
                            0
                    );

            // Create routes
            server.createContext("/", new HomeHandler());
            server.createContext("/login", new LoginHandler());
            server.createContext("/register", new RegisterHandler());

            // Use multiple threads
            server.setExecutor(
                    Executors.newFixedThreadPool(10)
            );

            // Start server
            server.start();

            System.out.println("-----------------------------------------");
            System.out.println("       NAGALAKSHMI MART STARTED");
            System.out.println("-----------------------------------------");
            System.out.println("Website:");
            System.out.println("http://localhost:" + PORT);
            System.out.println();
            System.out.println("ADMIN LOGIN");
            System.out.println("Email    : admin@nagalakshmimart.com");
            System.out.println("Password : Admin@123");
            System.out.println("-----------------------------------------");

            // Open browser automatically
            try {

                URI uri =
                        new URI(
                                "http://localhost:" + PORT
                        );

                if (java.awt.Desktop.isDesktopSupported()) {

                    java.awt.Desktop.getDesktop().browse(uri);

                } else {

                    System.out.println(
                            "Open http://localhost:"
                                    + PORT
                                    + " manually in your browser."
                    );
                }

            } catch (Exception e) {

                System.out.println(
                        "Open http://localhost:"
                                + PORT
                                + " manually in your browser."
                );
            }

        } catch (BindException e) {

            System.out.println(
                    "[ERROR] Port " + PORT + " is already in use!"
            );

            System.out.println(
                    "Change the PORT number in the program and try again."
            );

        } catch (Exception e) {

            System.out.println(
                    "[ERROR] Failed to start server: "
                            + e.getMessage()
            );

            e.printStackTrace();
        }
    }

    // =========================================================
    // PARSE FORM DATA
    // =========================================================

    static Map<String, String> parseFormData(String requestBody) {

        Map<String, String> map = new HashMap<>();

        if (requestBody == null || requestBody.isEmpty()) {
            return map;
        }

        try {

            String[] pairs = requestBody.split("&");

            for (String pair : pairs) {

                String[] keyValue = pair.split("=", 2);

                String key =
                        URLDecoder.decode(
                                keyValue[0],
                                StandardCharsets.UTF_8
                        );

                String value = "";

                if (keyValue.length > 1) {

                    value =
                            URLDecoder.decode(
                                    keyValue[1],
                                    StandardCharsets.UTF_8
                            );
                }

                map.put(key, value);
            }

        } catch (Exception e) {

            System.out.println(
                    "[ERROR] Unable to parse form data."
            );
        }

        return map;
    }

    // =========================================================
    // READ REQUEST BODY
    // =========================================================

    static String readRequestBody(HttpExchange exchange)
            throws IOException {

        BufferedReader reader =
                new BufferedReader(
                        new InputStreamReader(
                                exchange.getRequestBody(),
                                StandardCharsets.UTF_8
                        )
                );

        StringBuilder body =
                new StringBuilder();

        String line;

        while ((line = reader.readLine()) != null) {
            body.append(line);
        }

        return body.toString();
    }

    // =========================================================
    // SEND RESPONSE
    // =========================================================

    static void sendResponse(
            HttpExchange exchange,
            String response
    ) throws IOException {

        byte[] responseBytes =
                response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                "text/html; charset=UTF-8"
        );

        exchange.sendResponseHeaders(
                200,
                responseBytes.length
        );

        try (OutputStream output =
                     exchange.getResponseBody()) {

            output.write(responseBytes);
        }
    }

    // =========================================================
    // HOME HANDLER
    // =========================================================

    static class HomeHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange)
                throws IOException {

            if ("GET".equalsIgnoreCase(
                    exchange.getRequestMethod()
            )) {

                sendResponse(
                        exchange,
                        loginPage("")
                );

            } else {

                exchange.getResponseHeaders()
                        .set("Location", "/");

                exchange.sendResponseHeaders(303, -1);
            }
        }
    }

    // =========================================================
    // LOGIN HANDLER
    // =========================================================

    static class LoginHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange)
                throws IOException {

            if (!"POST".equalsIgnoreCase(
                    exchange.getRequestMethod()
            )) {

                exchange.getResponseHeaders()
                        .set("Location", "/");

                exchange.sendResponseHeaders(303, -1);

                return;
            }

            String requestBody =
                    readRequestBody(exchange);

            Map<String, String> params =
                    parseFormData(requestBody);

            String email = params.get("email");
            String password = params.get("password");

            boolean found = false;
            String name = "";
            String role = "";

            if (email != null && password != null) {

                String hashedPassword =
                        hashPassword(password);

                synchronized (users) {

                    for (User user : users) {

                        if (user.email != null
                                && user.email.equalsIgnoreCase(
                                        email.trim()
                                )
                                && user.password.equals(
                                        hashedPassword
                                )) {

                            found = true;
                            name = user.name;
                            role = user.role;

                            break;
                        }
                    }
                }
            }

            if (found) {

                sendResponse(
                        exchange,
                        dashboardPage(name, role)
                );

            } else {

                sendResponse(
                        exchange,
                        loginPage(
                                "Invalid email or password!"
                        )
                );
            }
        }
    }

    // =========================================================
    // REGISTER HANDLER
    // =========================================================

    static class RegisterHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange)
                throws IOException {

            // GET - Show registration page
            if ("GET".equalsIgnoreCase(
                    exchange.getRequestMethod()
            )) {

                sendResponse(
                        exchange,
                        registerPage("")
                );

                return;
            }

            // Reject methods other than POST
            if (!"POST".equalsIgnoreCase(
                    exchange.getRequestMethod()
            )) {

                exchange.sendResponseHeaders(405, -1);

                return;
            }

            String requestBody =
                    readRequestBody(exchange);

            Map<String, String> params =
                    parseFormData(requestBody);

            String name = params.get("name");
            String email = params.get("email");
            String password = params.get("password");
            String role = params.get("role");

            // Validate empty fields
            if (name == null
                    || email == null
                    || password == null
                    || role == null
                    || name.trim().isEmpty()
                    || email.trim().isEmpty()
                    || password.isEmpty()) {

                sendResponse(
                        exchange,
                        registerPage(
                                "Please fill all fields."
                        )
                );

                return;
            }

            name = name.trim();
            email = email.trim();

            // Password validation
            if (password.length() < 6) {

                sendResponse(
                        exchange,
                        registerPage(
                                "Password must contain at least 6 characters."
                        )
                );

                return;
            }

            // Basic email validation
            if (!email.contains("@")
                    || !email.contains(".")) {

                sendResponse(
                        exchange,
                        registerPage(
                                "Please enter a valid email address."
                        )
                );

                return;
            }

            // Allow only BUYER or SELLER
            if (!"BUYER".equals(role)
                    && !"SELLER".equals(role)) {

                role = "BUYER";
            }

            // Check whether email exists
            boolean exists = false;

            synchronized (users) {

                for (User user : users) {

                    if (user.email != null
                            && user.email.equalsIgnoreCase(
                                    email
                            )) {

                        exists = true;
                        break;
                    }
                }
            }

            if (exists) {

                sendResponse(
                        exchange,
                        registerPage(
                                "Email already registered!"
                        )
                );

                return;
            }

            // Add new user
            synchronized (users) {

                users.add(
                        new User(
                                name,
                                email,
                                hashPassword(password),
                                role
                        )
                );
            }

            // Registration success
            sendResponse(
                    exchange,
                    loginPage(
                            "Registration successful! Please login."
                    )
            );
        }
    }

    // =========================================================
    // PASSWORD HASHING
    // =========================================================

    static String hashPassword(String password) {

        try {

            MessageDigest messageDigest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash =
                    messageDigest.digest(
                            password.getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

            StringBuilder result =
                    new StringBuilder();

            for (byte b : hash) {

                result.append(
                        String.format("%02x", b)
                );
            }

            return result.toString();

        } catch (Exception e) {

            throw new RuntimeException(
                    "Password hashing failed.",
                    e
            );
        }
    }

    // =========================================================
    // HTML ESCAPE
    // =========================================================

    static String escapeHtml(String text) {

        if (text == null) {
            return "";
        }

        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    // =========================================================
    // LOGIN PAGE
    // =========================================================

    static String loginPage(String message) {

        String html = """
                <!DOCTYPE html>
                <html>
                <head>
                    <title>NagalakshmiMart - Login</title>
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1.0">

                    <style>

                        * {
                            box-sizing: border-box;
                        }

                        body {
                            margin: 0;
                            font-family: Arial, sans-serif;
                            background: linear-gradient(
                                135deg,
                                #2874f0,
                                #6c5ce7
                            );
                            min-height: 100vh;
                            display: flex;
                            justify-content: center;
                            align-items: center;
                        }

                        .container {
                            width: 380px;
                            max-width: 90%;
                            background: white;
                            padding: 35px;
                            border-radius: 15px;
                            box-shadow: 0 10px 30px
                                rgba(0,0,0,0.25);
                        }

                        .logo {
                            text-align: center;
                            color: #2874f0;
                            font-size: 30px;
                            font-weight: bold;
                            margin-bottom: 8px;
                        }

                        .subtitle {
                            text-align: center;
                            color: #777;
                            margin-bottom: 25px;
                        }

                        label {
                            display: block;
                            margin-top: 15px;
                            margin-bottom: 6px;
                            font-weight: bold;
                        }

                        input {
                            width: 100%;
                            padding: 12px;
                            border: 1px solid #ccc;
                            border-radius: 7px;
                            font-size: 15px;
                        }

                        button {
                            width: 100%;
                            padding: 13px;
                            margin-top: 22px;
                            border: none;
                            border-radius: 7px;
                            background: #2874f0;
                            color: white;
                            font-size: 16px;
                            font-weight: bold;
                            cursor: pointer;
                        }

                        button:hover {
                            background: #1557c0;
                        }

                        .register {
                            text-align: center;
                            margin-top: 20px;
                        }

                        .register a {
                            color: #2874f0;
                            text-decoration: none;
                            font-weight: bold;
                        }

                        .message {
                            text-align: center;
                            color: #d63031;
                            margin-top: 15px;
                            font-weight: bold;
                        }

                        .admin-info {
                            margin-top: 20px;
                            padding: 12px;
                            background: #f1f5ff;
                            border-radius: 8px;
                            font-size: 13px;
                            color: #555;
                        }

                    </style>
                </head>

                <body>

                    <div class="container">

                        <div class="logo">
                            NagalakshmiMart
                        </div>

                        <div class="subtitle">
                            Online Shopping Website
                        </div>

                        <h2>Login</h2>

                        <form method="post" action="/login">

                            <label>Email</label>

                            <input
                                type="email"
                                name="email"
                                placeholder="Enter your email"
                                required>

                            <label>Password</label>

                            <input
                                type="password"
                                name="password"
                                placeholder="Enter your password"
                                required>

                            <button type="submit">
                                Login
                            </button>

                        </form>

                        <div class="message">
                            __MESSAGE__
                        </div>

                        <div class="register">

                            New user?
                            <a href="/register">
                                Create Account
                            </a>

                        </div>

                        <div class="admin-info">

                            <b>Demo Admin Login</b>

                            <br><br>

                            Email: admin@nagalakshmimart.com

                            <br>

                            Password: Admin@123

                        </div>

                    </div>

                </body>
                </html>
                """;

        return html.replace(
                "__MESSAGE__",
                escapeHtml(message)
        );
    }

    // =========================================================
    // REGISTER PAGE
    // =========================================================

    static String registerPage(String message) {

        String html = """
                <!DOCTYPE html>
                <html>
                <head>
                    <title>NagalakshmiMart - Register</title>
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1.0">

                    <style>

                        * {
                            box-sizing: border-box;
                        }

                        body {
                            margin: 0;
                            font-family: Arial, sans-serif;
                            background: linear-gradient(
                                135deg,
                                #2874f0,
                                #6c5ce7
                            );
                            min-height: 100vh;
                            display: flex;
                            justify-content: center;
                            align-items: center;
                        }

                        .container {
                            width: 400px;
                            max-width: 90%;
                            background: white;
                            padding: 35px;
                            border-radius: 15px;
                            box-shadow: 0 10px 30px
                                rgba(0,0,0,0.25);
                        }

                        .logo {
                            text-align: center;
                            color: #2874f0;
                            font-size: 30px;
                            font-weight: bold;
                            margin-bottom: 25px;
                        }

                        label {
                            display: block;
                            margin-top: 15px;
                            margin-bottom: 6px;
                            font-weight: bold;
                        }

                        input,
                        select {
                            width: 100%;
                            padding: 12px;
                            border: 1px solid #ccc;
                            border-radius: 7px;
                            font-size: 15px;
                        }

                        button {
                            width: 100%;
                            padding: 13px;
                            margin-top: 22px;
                            border: none;
                            border-radius: 7px;
                            background: #2874f0;
                            color: white;
                            font-size: 16px;
                            font-weight: bold;
                            cursor: pointer;
                        }

                        button:hover {
                            background: #1557c0;
                        }

                        .message {
                            text-align: center;
                            margin-top: 15px;
                            color: #d63031;
                            font-weight: bold;
                        }

                        .login {
                            text-align: center;
                            margin-top: 20px;
                        }

                        a {
                            color: #2874f0;
                            text-decoration: none;
                            font-weight: bold;
                        }

                    </style>
                </head>

                <body>

                    <div class="container">

                        <div class="logo">
                            NagalakshmiMart
                        </div>

                        <h2>Create Account</h2>

                        <form method="post" action="/register">

                            <label>Name</label>

                            <input
                                type="text"
                                name="name"
                                placeholder="Enter your name"
                                required>

                            <label>Email</label>

                            <input
                                type="email"
                                name="email"
                                placeholder="Enter your email"
                                required>

                            <label>Password</label>

                            <input
                                type="password"
                                name="password"
                                placeholder="Minimum 6 characters"
                                minlength="6"
                                required>

                            <label>Register As</label>

                            <select name="role">

                                <option value="BUYER">
                                    Buyer
                                </option>

                                <option value="SELLER">
                                    Seller
                                </option>

                            </select>

                            <button type="submit">
                                Register
                            </button>

                        </form>

                        <div class="message">
                            __MESSAGE__
                        </div>

                        <div class="login">

                            Already have an account?
                            <a href="/">
                                Login
                            </a>

                        </div>

                    </div>

                </body>
                </html>
                """;

        return html.replace(
                "__MESSAGE__",
                escapeHtml(message)
        );
    }

    // =========================================================
    // DASHBOARD PAGE
    // =========================================================

    static String dashboardPage(String name, String role) {

        String safeName = escapeHtml(name);

        String content;

        // ADMIN DASHBOARD
        if ("ADMIN".equals(role)) {

            content =
                    "<div class=\"card\">"
                            + "<h2>Admin Panel</h2>"
                            + "<p>Welcome, <b>"
                            + safeName
                            + "</b> (Admin)</p>"
                            + "<div class=\"feature\">Manage Users</div>"
                            + "<div class=\"feature\">Manage Products</div>"
                            + "<div class=\"feature\">Manage Orders</div>"
                            + "<div class=\"feature\">View Reports</div>"
                            + "</div>";

        }

        // SELLER DASHBOARD
        else if ("SELLER".equals(role)) {

            content =
                    "<div class=\"card\">"
                            + "<h2>Seller Dashboard</h2>"
                            + "<p>Welcome, <b>"
                            + safeName
                            + "</b> (Seller)</p>"
                            + "<div class=\"feature\">Add Products</div>"
                            + "<div class=\"feature\">Manage Products</div>"
                            + "<div class=\"feature\">View Orders</div>"
                            + "<div class=\"feature\">View Sales</div>"
                            + "</div>";

        }

        // BUYER DASHBOARD
        else {

            content =
                    "<div class=\"card\">"
                            + "<h2>Buyer Dashboard</h2>"
                            + "<p>Welcome, <b>"
                            + safeName
                            + "</b> (Buyer)</p>"
                            + "<div class=\"feature\">Browse Products</div>"
                            + "<div class=\"feature\">Search Products</div>"
                            + "<div class=\"feature\">My Wishlist</div>"
                            + "<div class=\"feature\">My Orders</div>"
                            + "</div>";
        }

        String html = """
                <!DOCTYPE html>
                <html>
                <head>

                    <title>NagalakshmiMart - Dashboard</title>

                    <meta name="viewport"
                          content="width=device-width, initial-scale=1.0">

                    <style>

                        * {
                            box-sizing: border-box;
                        }

                        body {
                            margin: 0;
                            font-family: Arial, sans-serif;
                            background: #f4f6f8;
                        }

                        .header {
                            background: #2874f0;
                            color: white;
                            padding: 18px 30px;
                            display: flex;
                            justify-content: space-between;
                            align-items: center;
                        }

                        .logo {
                            font-size: 25px;
                            font-weight: bold;
                        }

                        .logout {
                            color: white;
                            text-decoration: none;
                            background: #d63031;
                            padding: 10px 18px;
                            border-radius: 6px;
                        }

                        .main {
                            width: 90%;
                            max-width: 900px;
                            margin: 40px auto;
                        }

                        .card {
                            background: white;
                            padding: 30px;
                            border-radius: 15px;
                            box-shadow: 0 5px 20px
                                rgba(0,0,0,0.12);
                        }

                        .card h2 {
                            color: #2874f0;
                        }

                        .feature {
                            background: #f1f5ff;
                            padding: 18px;
                            margin-top: 15px;
                            border-radius: 8px;
                            font-size: 17px;
                            font-weight: bold;
                        }

                    </style>

                </head>

                <body>

                    <div class="header">

                        <div class="logo">
                            NagalakshmiMart
                        </div>

                        <a class="logout" href="/">
                            Logout
                        </a>

                    </div>

                    <div class="main">

                        __CONTENT__

                    </div>

                </body>
                </html>
                """;

        return html.replace("__CONTENT__", content);
    }
}
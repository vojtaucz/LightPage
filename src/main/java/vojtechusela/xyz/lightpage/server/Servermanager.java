package vojtechusela.xyz.lightpage.server;

import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import vojtechusela.xyz.lightpage.Main;
import vojtechusela.xyz.lightpage.db.Database;
import vojtechusela.xyz.lightpage.Main;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Servermanager {
    private static Javalin app;
    private static long startTime = 0;
    private static long ramLimitMb = 512; // Configurable RAM limit in MB (default 512)

    public static void startServer() {
        if (app != null) return;
        startTime = System.currentTimeMillis();

        // 1. Inicializace databáze (vytvoří tabulku a root účet)
        Database.init();

        // 2. Inicializace úložiště stránek
        UserPageManager.initializeStorage();

        app = Javalin.create(config -> {
            config.staticFiles.add(staticFiles -> {
                staticFiles.directory = "src/main/resources/public";
                staticFiles.location = Location.EXTERNAL;
            });
        }).start(3724);

        Database.addLog("INFO", "Server started on port 3724 (RAM limit: " + ramLimitMb + " MB).");

        // PROTECT GUARDS
        app.before("/adminpanel/*", ctx -> {
            if (ctx.sessionAttribute("user") == null) {
                ctx.redirect("/admin.html");
            }
        });

        app.before("/protected/*", ctx -> {
            if (ctx.sessionAttribute("user") == null) {
                ctx.redirect("/admin.html");
            }
        });

        // Prevent caching of HTML pages so edits (including 404) show immediately
        app.before(ctx -> {
            if (ctx.path().endsWith(".html") || ctx.path().startsWith("/pages/") || ctx.path().startsWith("/adminpanel/")) {
                ctx.header("Cache-Control", "no-cache, no-store, must-revalidate");
                ctx.header("Pragma", "no-cache");
                ctx.header("Expires", "0");
            }
        });

        // DEFAULT REDIRECTS
        app.get("/", ctx -> ctx.redirect("/pages/index.html"));

        // ADMIN PAGES REDIRECTS
        app.get("/admin", ctx -> ctx.redirect("/admin.html"));
        app.get("/editor", ctx -> ctx.redirect("/adminpanel/editor.html"));
        app.get("/adminpanel", ctx -> ctx.redirect("/adminpanel/index.html"));
        app.get("/adminpanel/", ctx -> ctx.redirect("/adminpanel/index.html"));
        app.get("/adminpanel/pages", ctx -> ctx.redirect("/adminpanel/pages.html"));
        app.get("/adminpanel/accounts", ctx -> ctx.redirect("/adminpanel/accounts.html"));
        app.get("/adminpanel/logs", ctx -> ctx.redirect("/adminpanel/logs.html"));

        // 404 REDIRECTS
        app.get("/404", ctx -> ctx.redirect("/pages/404.html"));
        app.get("/404/", ctx -> ctx.redirect("/pages/404.html"));
        app.get("/404/index.html", ctx -> ctx.redirect("/pages/404.html"));

        PageManager.registerRoutes(app);

        // API: Live server status for dashboard
        app.get("/api/status", ctx -> {
            Runtime rt = Runtime.getRuntime();
            long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
            long totalMb = rt.maxMemory() / (1024 * 1024);
            long uptimeSec = (System.currentTimeMillis() - startTime) / 1000;
            long uptimeH = uptimeSec / 3600;
            long uptimeM = (uptimeSec % 3600) / 60;
            long uptimeS = uptimeSec % 60;
            String uptimeStr = String.format("%dh %dm %ds", uptimeH, uptimeM, uptimeS);

            boolean ramExceeded = (usedMb > ramLimitMb);
            if (ramExceeded) {
                System.gc(); // Proactively attempt GC if exceeding limit
            }

            // Count pages on disk
            long pageCount = 0;
            try {
                var pagesDir = Paths.get("src/main/resources/public/pages");
                if (Files.exists(pagesDir)) {
                    try (var s = Files.list(pagesDir)) {
                        pageCount = s.filter(p -> p.toString().endsWith(".html")).count();
                    }
                }
            } catch (Exception ignored) {}

            // Count users in DB
            int userCount = Database.countUsers();

            Map<String, Object> status = new HashMap<>();
            status.put("ramUsedMb", usedMb);
            status.put("ramTotalMb", totalMb);
            status.put("ramLimitMb", ramLimitMb);
            status.put("ramPercent", ramLimitMb > 0 ? (int) Math.min((usedMb * 100) / ramLimitMb, 100) : 0);
            status.put("ramLimitExceeded", ramExceeded);
            status.put("uptime", uptimeStr);
            status.put("version", Main.VERSION);
            status.put("pageCount", pageCount);
            status.put("userCount", userCount);
            status.put("javaVersion", System.getProperty("java.version"));
            ctx.json(status);
        });

        // API: Who is currently logged in
        app.get("/api/whoami", ctx -> {
            String user = ctx.sessionAttribute("user");
            if (user != null) {
                String role = Database.getUserRole(user);
                boolean isSuperAdmin = Database.isSuperAdmin(user);
                Map<String, Object> resp = new HashMap<>();
                resp.put("username", user);
                resp.put("role", role);
                resp.put("isSuperAdmin", isSuperAdmin);
                ctx.json(resp);
            } else {
                ctx.status(401).json(Map.of("error", "Not logged in"));
            }
        });

        // API SECTION
        app.post("/api/login", ctx -> {
            String username = ctx.formParam("username");
            String password = ctx.formParam("password");

            // Ověření přes SQLite databázi
            if (Database.authenticate(username, password)) {
                ctx.sessionAttribute("user", username); // Uloží session do prohlížeče
                Database.addLog("INFO", "User logged in: " + username);
                ctx.json(Map.of("status", "success"));
            } else {
                Database.addLog("WARN", "Failed login attempt for username: " + (username != null ? username : "unknown"));
                ctx.status(401).json(Map.of("status", "error", "message", "Invalid login"));
            }
        });

        app.post("/api/logout", ctx -> {
            String user = ctx.sessionAttribute("user");
            if (user != null) {
                Database.addLog("INFO", "User logged out: " + user);
            }
            ctx.req().getSession().invalidate();
            ctx.redirect("/admin.html");
        });

        // API: List all users
        app.get("/api/users/list", ctx -> {
            List<Map<String, String>> users = new ArrayList<>();
            String sql = "SELECT username, role FROM users";

            try (Connection conn = Database.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    Map<String, String> u = new HashMap<>();
                    u.put("username", rs.getString("username"));
                    u.put("role", rs.getString("role") != null ? rs.getString("role") : "admin");
                    users.add(u);
                }
                ctx.json(users);
            } catch (SQLException e) {
                ctx.status(500).result("Database error");
            }
        });

        // API: Create new user
        app.post("/api/users/create", ctx -> {
            String caller = ctx.sessionAttribute("user");
            String username = ctx.formParam("username");
            String password = ctx.formParam("password");
            String role = ctx.formParam("role");

            if (username == null || username.isBlank() || password == null || password.isBlank()) {
                ctx.status(400).result("Username and password are required.");
                return;
            }

            if (role == null || (!role.equals("superadmin") && !role.equals("admin"))) {
                role = "admin";
            }

            // Only superadmins can create other superadmins
            if ("superadmin".equals(role) && !Database.isSuperAdmin(caller)) {
                role = "admin";
            }

            String sql = "INSERT INTO users(username, password, role) VALUES(?, ?, ?)";

            try (Connection conn = Database.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setString(1, username.trim());
                stmt.setString(2, password);
                stmt.setString(3, role);
                stmt.executeUpdate();

                Database.addLog("INFO", "User created: " + username + " (role: " + role + ") by " + (caller != null ? caller : "system"));
                ctx.status(200).result("User created successfully");
            } catch (SQLException e) {
                ctx.status(400).result("Username already exists.");
            }
        });

        // API: Delete user
        app.post("/api/users/delete", ctx -> {
            String caller = ctx.sessionAttribute("user");
            String username = ctx.formParam("username");

            if ("root".equals(username)) {
                ctx.status(403).result("Cannot delete root user.");
                return;
            }

            String sql = "DELETE FROM users WHERE username = ?";

            try (Connection conn = Database.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setString(1, username);
                int count = stmt.executeUpdate();
                if (count > 0) {
                    Database.addLog("WARN", "User deleted: " + username + " by " + (caller != null ? caller : "system"));
                    ctx.status(200).result("User deleted");
                } else {
                    ctx.status(404).result("User not found");
                }
            } catch (SQLException e) {
                ctx.status(500).result("Database error");
            }
        });

        // API: Change user password (only superadmins can do this)
        app.post("/api/users/password", ctx -> {
            String callerUsername = ctx.sessionAttribute("user");
            if (callerUsername == null) {
                ctx.status(401).result("Unauthorized");
                return;
            }
            // Check caller is superadmin
            if (!Database.isSuperAdmin(callerUsername)) {
                ctx.status(403).result("Only superadmins can change user passwords.");
                return;
            }

            String targetUser = ctx.formParam("username");
            String newPassword = ctx.formParam("password");

            if (targetUser == null || targetUser.isBlank() || newPassword == null || newPassword.isBlank()) {
                ctx.status(400).result("Username and new password are required.");
                return;
            }

            String sql = "UPDATE users SET password = ? WHERE username = ?";
            try (Connection conn = Database.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, newPassword);
                stmt.setString(2, targetUser);
                int updated = stmt.executeUpdate();
                if (updated > 0) {
                    Database.addLog("INFO", "Password changed for user '" + targetUser + "' by superadmin '" + callerUsername + "'");
                    ctx.status(200).result("Password updated successfully.");
                } else {
                    ctx.status(404).result("User not found.");
                }
            } catch (SQLException e) {
                ctx.status(500).result("Database error.");
            }
        });

        // API: Get current RAM limit
        app.get("/api/ram/limit", ctx -> {
            ctx.json(Map.of("ramLimitMb", ramLimitMb));
        });

        // API: Set RAM limit
        app.post("/api/ram/limit", ctx -> {
            String callerUsername = ctx.sessionAttribute("user");
            if (callerUsername == null) {
                ctx.status(401).result("Unauthorized");
                return;
            }
            String limitStr = ctx.formParam("limitMb");
            try {
                long limit = Long.parseLong(limitStr);
                if (limit < 64 || limit > 65536) {
                    ctx.status(400).result("Limit must be between 64 MB and 65536 MB.");
                    return;
                }
                ramLimitMb = limit;
                Database.addLog("INFO", "RAM limit set to " + limit + " MB by " + callerUsername);
                ctx.json(Map.of("status", "success", "ramLimitMb", ramLimitMb));
            } catch (NumberFormatException e) {
                ctx.status(400).result("Invalid number.");
            }
        });

        // API: Get system logs
        app.get("/api/logs", ctx -> {
            if (ctx.sessionAttribute("user") == null) {
                ctx.status(401).json(Map.of("error", "Unauthorized"));
                return;
            }
            ctx.json(Database.getLogs());
        });

        // API: Clear logs
        app.post("/api/logs/clear", ctx -> {
            String caller = ctx.sessionAttribute("user");
            if (caller == null) {
                ctx.status(401).result("Unauthorized");
                return;
            }
            Database.clearLogs();
            Database.addLog("WARN", "Logs cleared by " + caller);
            ctx.json(Map.of("status", "success"));
        });

        app.error(404, ctx -> {
            if (ctx.path().startsWith("/api/")) {
                ctx.status(404).json(Map.of("error", "Not Found"));
            } else {
                ctx.redirect("/pages/404.html");
            }
        });
    }

    public static void stopServer() {
        if (app != null) {
            Database.addLog("INFO", "Server stopped.");
            app.stop();
            app = null;
            startTime = 0;
        }
    }

    /** Returns seconds since server started, or -1 if not running. */
    public static long getUptimeSeconds() {
        if (app == null || startTime == 0) return -1;
        return (System.currentTimeMillis() - startTime) / 1000;
    }

    public static long getRamLimitMb() { return ramLimitMb; }
    public static void setRamLimitMb(long mb) {
        ramLimitMb = mb;
        Database.addLog("INFO", "RAM limit set to " + mb + " MB via application GUI");
    }
}
package vojtechusela.xyz.lightpage.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Database {
    private static final String DB_URL = "jdbc:sqlite:lightpage.db";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    public static void init() {
        String createUsersTableSql = """
            CREATE TABLE IF NOT EXISTS users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT UNIQUE NOT NULL,
                password TEXT NOT NULL,
                role TEXT NOT NULL DEFAULT 'admin'
            );
        """;

        String createLogsTableSql = """
            CREATE TABLE IF NOT EXISTS logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                timestamp DATETIME DEFAULT (datetime('now', 'localtime')),
                level TEXT NOT NULL,
                message TEXT NOT NULL
            );
        """;

        // Vloží účet root:root pouze pokud ještě neexistuje
        String insertRootSql = """
            INSERT OR IGNORE INTO users (username, password, role) 
            VALUES ('root', 'root', 'superadmin');
        """;

        // Přidá sloupec role, pokud ho stará DB nemá
        String addRoleColumn = "ALTER TABLE users ADD COLUMN role TEXT NOT NULL DEFAULT 'admin'";

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(createUsersTableSql);
            stmt.execute(createLogsTableSql);
            try { stmt.execute(addRoleColumn); } catch (SQLException ignored) {} // ignorovat pokud už existuje
            stmt.execute(insertRootSql);
            // Ujistit se že root má superadmin roli
            stmt.execute("UPDATE users SET role='superadmin' WHERE username='root'");
            System.out.println("[Database] SQLite initialized. Default login: root / root");
            addLog("INFO", "Database initialized.");
        } catch (SQLException e) {
            System.err.println("[Database] Initialization failed: " + e.getMessage());
        }
    }

    public static int countUsers() {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT COUNT(*) FROM users");
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    // Metoda pro ověření přihlašovacích údajů
    public static boolean authenticate(String username, String password) {
        if (username == null || password == null) return false;

        String sql = "SELECT id FROM users WHERE username = ? AND password = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            stmt.setString(2, password);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next(); // Vrací true, pokud byl uživatel nalezen
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean isSuperAdmin(String username) {
        if (username == null) return false;
        String sql = "SELECT role FROM users WHERE username = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return "superadmin".equalsIgnoreCase(rs.getString("role"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public static String getUserRole(String username) {
        if (username == null) return "guest";
        String sql = "SELECT role FROM users WHERE username = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String role = rs.getString("role");
                    return role != null ? role : "admin";
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "admin";
    }

    public static void addLog(String level, String message) {
        String sql = "INSERT INTO logs (timestamp, level, message) VALUES (datetime('now', 'localtime'), ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, level);
            stmt.setString(2, message);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[Database] Failed to add log: " + e.getMessage());
        }
    }

    public static void addLog(String message) {
        addLog("INFO", message);
    }

    public static List<Map<String, Object>> getLogs() {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT id, timestamp, level, message FROM logs ORDER BY id DESC LIMIT 200";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Map<String, Object> log = new HashMap<>();
                log.put("id", rs.getInt("id"));
                log.put("timestamp", rs.getString("timestamp"));
                log.put("level", rs.getString("level"));
                log.put("message", rs.getString("message"));
                list.add(log);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public static void clearLogs() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM logs");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static boolean resetRoot() {
        String sql = "UPDATE users SET password = 'root' WHERE username = 'root'";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
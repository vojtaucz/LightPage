package vojtechusela.xyz.lightpage.server;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class UserPageManager {
    private static final String PUBLIC_DIR = "src/main/resources/public";
    private static final String PAGES_DIR = "src/main/resources/public/pages";
    private static final String RESET_DIR = "src/main/resources/public/protected";

    public static void initializeStorage() {
        File folder = new File(PAGES_DIR);
        if (!folder.exists()) {
            folder.mkdirs();
        }

        // Create a default home page if it doesn't exist yet
        Path indexPath = Paths.get(PAGES_DIR, "index.html");
        if (!Files.exists(indexPath)) {
            String defaultHtml = "<html><body><h1>Welcome to Lightpage</h1><p>Edit this page in admin!</p></body></html>";
            savePage("index.html", defaultHtml);
        }

        // Create a default 404 page in pages directory if it doesn't exist yet
        Path fourZeroFourPath = Paths.get(PAGES_DIR, "404.html");
        if (!Files.exists(fourZeroFourPath)) {
            Path backupPath = Paths.get(RESET_DIR, "original404.html");
            if (Files.exists(backupPath)) {
                try {
                    Files.writeString(fourZeroFourPath, Files.readString(backupPath));
                } catch (IOException ignored) {}
            }
        }
    }

    public static void savePage(String fileName, String htmlContent) {
        try {
            Path filePath = Paths.get(PAGES_DIR, fileName);
            Files.createDirectories(filePath.getParent());
            Files.writeString(filePath, htmlContent);

            // Also keep 404/index.html in sync if 404 is saved
            if ("404.html".equalsIgnoreCase(fileName) || "404".equalsIgnoreCase(fileName)) {
                Path legacy404 = Paths.get(PUBLIC_DIR, "404", "index.html");
                Files.createDirectories(legacy404.getParent());
                Files.writeString(legacy404, htmlContent);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static boolean deletePage(String fileName) {
        try {
            Path filePath = Paths.get(PAGES_DIR, fileName);
            Files.delete(filePath);
            return true;
        } catch (IOException e) {
            e.printStackTrace();
        }
        return false;
    }

    public static boolean resetDefaultPage(boolean is404) {
        try {
            if (is404) {
                Path targetPath = Paths.get(PAGES_DIR, "404.html");
                Path legacyPath = Paths.get(PUBLIC_DIR, "404", "index.html");
                Path backupPath = Paths.get(RESET_DIR, "original404.html");

                if (!Files.exists(backupPath)) {
                    System.err.println("[UserPageManager] Backup 404 template not found at: " + backupPath);
                    return false;
                }

                String htmlContent = Files.readString(backupPath);
                Files.createDirectories(targetPath.getParent());
                Files.writeString(targetPath, htmlContent);

                Files.createDirectories(legacyPath.getParent());
                Files.writeString(legacyPath, htmlContent);

                // Also sync to target/classes if present
                try {
                    Path targetCls1 = Paths.get("target/classes/public/pages/404.html");
                    if (Files.exists(targetCls1.getParent())) Files.writeString(targetCls1, htmlContent);
                    Path targetCls2 = Paths.get("target/classes/public/404/index.html");
                    if (Files.exists(targetCls2.getParent())) Files.writeString(targetCls2, htmlContent);
                } catch (Exception ignored) {}

                return true;
            } else {
                Path targetPath = Paths.get(PAGES_DIR, "index.html");
                Path backupPath = Paths.get(RESET_DIR, "originallander.html");

                if (!Files.exists(backupPath)) {
                    System.err.println("[UserPageManager] Backup index template not found at: " + backupPath);
                    return false;
                }

                String htmlContent = Files.readString(backupPath);
                Files.createDirectories(targetPath.getParent());
                Files.writeString(targetPath, htmlContent);

                try {
                    Path targetCls = Paths.get("target/classes/public/pages/index.html");
                    if (Files.exists(targetCls.getParent())) Files.writeString(targetCls, htmlContent);
                } catch (Exception ignored) {}

                return true;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return false;
    }
}
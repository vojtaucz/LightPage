package vojtechusela.xyz.lightpage.server;
import io.javalin.Javalin;
import vojtechusela.xyz.lightpage.db.Database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

public class PageManager {

    // Default starter template injected on creation
    private static final String DEFAULT_TEMPLATE = """
        <!DOCTYPE html>
        <html lang="en">
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <title>LightPage - Newpage</title>
            <style>
                body { font-family: sans-serif; margin: 40px; }
            </style>
        </head>
        <body>
            <h1>Welcome to Your New Page</h1>
            <p>Start editing this content in the editor panel!</p>
        </body>
        </html>
        """;

    public static void registerRoutes(Javalin app) {

        app.post("/api/createpage", ctx -> {
            String user = ctx.sessionAttribute("user");
            if (user == null) {
                ctx.status(401).json(Map.of("error", "Unauthorized"));
                return;
            }

            String pageName = ctx.formParam("pageName");
            if (pageName == null || pageName.isBlank()) {
                pageName = "index"; // Default to index if no name provided
            }

            Path path = Paths.get("src/main/resources/public/pages/" + pageName + ".html");

            // Ensure parent folders exist
            Files.createDirectories(path.getParent());

            if (Files.exists(path)) {
                ctx.status(400).json(Map.of("error", "Page already exists"));
                return;
            }

            Files.writeString(path, DEFAULT_TEMPLATE);
            Database.addLog("INFO", "Page created: " + pageName + ".html by " + user);
            ctx.json(Map.of("status", "success", "message", "Page created", "page", pageName));
        });

        app.post("/api/savepage", ctx -> {
            String user = ctx.sessionAttribute("user");
            if (user == null) {
                ctx.status(401).json(Map.of("error", "Unauthorized"));
                return;
            }

            String pageName = ctx.formParam("pageName");
            String htmlContent = ctx.formParam("htmlContent");

            if (pageName == null || htmlContent == null) {
                ctx.status(400).json(Map.of("error", "Missing pageName or htmlContent"));
                return;
            }

            if (pageName.endsWith(".html")) {
                pageName = pageName.substring(0, pageName.length() - 5);
            }

            Path path = Paths.get("src/main/resources/public/pages/" + pageName + ".html");
            Files.createDirectories(path.getParent());
            Files.writeString(path, htmlContent);

            // Sync to target/classes if present
            try {
                Path targetPath = Paths.get("target/classes/public/pages/" + pageName + ".html");
                if (Files.exists(targetPath.getParent())) {
                    Files.writeString(targetPath, htmlContent);
                }
            } catch (Exception ignored) {}

            // If editing 404, also keep 404/index.html in sync everywhere
            if ("404".equals(pageName)) {
                try {
                    Path legacyPath = Paths.get("src/main/resources/public/404/index.html");
                    Files.createDirectories(legacyPath.getParent());
                    Files.writeString(legacyPath, htmlContent);

                    Path targetLegacy = Paths.get("target/classes/public/404/index.html");
                    if (Files.exists(targetLegacy.getParent())) {
                        Files.writeString(targetLegacy, htmlContent);
                    }
                } catch (Exception ignored) {}
            }

            Database.addLog("INFO", "Page saved: " + pageName + ".html by " + user);
            ctx.json(Map.of("status", "success", "message", "Page saved successfully"));
        });

        app.post("/api/deletepage", ctx -> {
            String user = ctx.sessionAttribute("user");
            String pageName = ctx.formParam("pageName");
            boolean success = UserPageManager.deletePage(pageName + ".html");
            if (success) {
                Database.addLog("WARN", "Page deleted: " + pageName + ".html by " + (user != null ? user : "system"));
                ctx.json(Map.of("status", "success"));
            } else {
                ctx.status(400).json(Map.of("status", "error"));
            }
        });

        // Reset system page
        app.post("/api/resetpage", ctx -> {
            String user = ctx.sessionAttribute("user");
            String pageName = ctx.formParam("pageName");
            boolean is404 = "404".equals(pageName);
            boolean success = UserPageManager.resetDefaultPage(is404);
            if (success) {
                Database.addLog("WARN", "Page reset: " + pageName + " by " + (user != null ? user : "system"));
                ctx.json(Map.of("status", "success"));
            } else {
                ctx.status(400).json(Map.of("status", "error"));
            }
        });

        // List all created pages
        app.get("/api/listpages", ctx -> {
            if (ctx.sessionAttribute("user") == null) {
                ctx.status(401).json(Map.of("error", "Unauthorized"));
                return;
            }

            java.nio.file.Path pagesDir = java.nio.file.Paths.get("src/main/resources/public/pages");
            java.util.List<String> pages = new java.util.ArrayList<>();

            if (java.nio.file.Files.exists(pagesDir)) {
                try (var stream = java.nio.file.Files.list(pagesDir)) {
                    stream.filter(path -> path.toString().endsWith(".html"))
                            .forEach(path -> {
                                String fileName = path.getFileName().toString();
                                pages.add(fileName.replace(".html", ""));
                            });
                }
            }

            ctx.json(pages);
        });
    }
}
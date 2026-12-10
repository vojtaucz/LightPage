package vojtechusela.xyz.lightpage.gui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.scene.text.Text;
import javafx.util.Duration;
import vojtechusela.xyz.lightpage.Launcher;
import vojtechusela.xyz.lightpage.db.Database;
import vojtechusela.xyz.lightpage.server.Servermanager;

import java.awt.*;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Paths;

public class fxmlController {

    @FXML private Text ramText;
    @FXML private Text ramLimitWarning;
    @FXML private TextField ramLimitInput;
    @FXML private Text ramLimitFeedback;

    @FXML private Text statusText;
    @FXML private Text statusDot;
    @FXML private Text versionText;
    @FXML private Text uptimeText;
    @FXML private Text pagesText;
    @FXML private Text usersText;

    private boolean serverRunning = false;

    @FXML
    public void initialize() {
        versionText.setText("Running Lightpage version: " + Launcher.VERSION);
        ramLimitInput.setText(String.valueOf(Servermanager.getRamLimitMb()));

        // Update all stats every 1 second
        Timeline timer = new Timeline(new KeyFrame(Duration.seconds(1), e -> updateStats()));
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void updateStats() {
        // RAM
        Runtime runtime = Runtime.getRuntime();
        long usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
        long allocatedMb = runtime.totalMemory() / (1024 * 1024);
        long limitMb = Servermanager.getRamLimitMb();
        long pct = limitMb > 0 ? (usedMb * 100) / limitMb : 0;

        ramText.setText("RAM: " + usedMb + " MB used / " + limitMb + " MB limit (" + pct + "%)");

        // Limit warning
        if (usedMb > limitMb) {
            ramLimitWarning.setVisible(true);
            ramLimitWarning.setText("⚠ Memory limit exceeded (" + usedMb + " MB > " + limitMb + " MB)!");
            System.gc(); // Proactively invoke garbage collection when limit exceeded
        } else {
            ramLimitWarning.setVisible(false);
        }

        // Server status + uptime
        long uptimeSec = Servermanager.getUptimeSeconds();
        if (uptimeSec >= 0) {
            serverRunning = true;
            long h = uptimeSec / 3600;
            long m = (uptimeSec % 3600) / 60;
            long s = uptimeSec % 60;
            statusText.setText("Server: RUNNING");
            statusText.setFill(javafx.scene.paint.Color.web("#198754"));
            statusDot.setFill(javafx.scene.paint.Color.web("#198754"));
            uptimeText.setText(String.format("Uptime: %dh %02dm %02ds", h, m, s));
        } else {
            serverRunning = false;
            statusText.setText("Server: STOPPED");
            statusText.setFill(javafx.scene.paint.Color.web("#dc3545"));
            statusDot.setFill(javafx.scene.paint.Color.web("#dc3545"));
            uptimeText.setText("Uptime: —");
        }

        // Page count & User count (run on background thread to keep UI smooth)
        new Thread(() -> {
            long pages = 0;
            try {
                var dir = Paths.get("src/main/resources/public/pages");
                if (Files.exists(dir)) {
                    try (var stream = Files.list(dir)) {
                        pages = stream.filter(p -> p.toString().endsWith(".html")).count();
                    }
                }
            } catch (IOException ignored) {}

            int users = Database.countUsers();
            final long finalPages = pages;
            final int finalUsers = users;

            Platform.runLater(() -> {
                pagesText.setText(String.valueOf(finalPages));
                usersText.setText(String.valueOf(finalUsers));
            });
        }).start();
    }

    @FXML
    protected void onSetRamLimitButtonClick() {
        try {
            String text = ramLimitInput.getText().trim();
            long limit = Long.parseLong(text);
            if (limit < 64 || limit > 65536) {
                ramLimitFeedback.setFill(javafx.scene.paint.Color.web("#dc3545"));
                ramLimitFeedback.setText("Limit must be between 64 and 65536 MB");
                return;
            }
            Servermanager.setRamLimitMb(limit);
            ramLimitFeedback.setFill(javafx.scene.paint.Color.web("#198754"));
            ramLimitFeedback.setText("RAM limit set to " + limit + " MB");
        } catch (NumberFormatException e) {
            ramLimitFeedback.setFill(javafx.scene.paint.Color.web("#dc3545"));
            ramLimitFeedback.setText("Please enter a valid numeric limit.");
        }
    }

    @FXML
    protected void onPreset256Click() {
        ramLimitInput.setText("256");
        onSetRamLimitButtonClick();
    }

    @FXML
    protected void onPreset512Click() {
        ramLimitInput.setText("512");
        onSetRamLimitButtonClick();
    }

    @FXML
    protected void onPreset1024Click() {
        ramLimitInput.setText("1024");
        onSetRamLimitButtonClick();
    }

    @FXML
    protected void onStartServerButtonClick() {
        Database.init();
        Servermanager.startServer();
        try {
            Desktop.getDesktop().browse(new URI("http://localhost:3724"));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    protected void onStopServerButtonClick() {
        Servermanager.stopServer();
    }

    @FXML
    protected void onAdminButtonPress() {
        try {
            Desktop.getDesktop().browse(new URI("http://localhost:3724/admin"));
        } catch (IOException | URISyntaxException e) {
            throw new RuntimeException(e);
        }
    }

    @FXML
    protected void onResRootaccClick() {
        Database.resetRoot();
    }
}

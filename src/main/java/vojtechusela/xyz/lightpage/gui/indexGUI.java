package vojtechusela.xyz.lightpage.gui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import vojtechusela.xyz.lightpage.server.Servermanager;

import java.io.IOException;

public class indexGUI extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/vojtechusela/xyz/lightpage/gui/main.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 320, 240);
        stage.setTitle("LightPage - Server");
        stage.setScene(scene);
        stage.show();
    }
    @Override
    public void stop() {
        Servermanager.stopServer();
    }
}

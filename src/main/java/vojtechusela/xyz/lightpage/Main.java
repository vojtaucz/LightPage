package vojtechusela.xyz.lightpage;

import javafx.application.Application;
import vojtechusela.xyz.lightpage.gui.indexGUI;

public class Launcher {
    public static final Double VERSION = 0.1;
    public static void main(String[] args) {
        System.out.println("Running LightPage Server Version " + VERSION);
        Application.launch(indexGUI.class, args);

    }
}

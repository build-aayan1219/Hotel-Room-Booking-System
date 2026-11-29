package com.hotelflow;

import javafx.application.Application;

/**
 * Launcher class that does not extend javafx.application.Application directly.
 * Required for packaging JavaFX applications into standard executable Fat JARs.
 */
public class Launcher {
    public static void main(String[] args) {
        Application.launch(GuiApp.class, args);
    }
}

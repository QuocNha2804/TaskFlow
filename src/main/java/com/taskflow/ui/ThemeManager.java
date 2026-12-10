package com.taskflow.ui;

import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import javafx.application.Application;
import javafx.scene.Scene;

public final class ThemeManager {

    private ThemeManager() {}

    public static void apply(Scene scene, boolean dark) {
        Application.setUserAgentStylesheet(
            dark ? new PrimerDark().getUserAgentStylesheet() : new PrimerLight().getUserAgentStylesheet()
        );
        scene.getStylesheets().setAll(
            ThemeManager.class.getResource("/css/common.css").toExternalForm(),
            ThemeManager.class.getResource(dark ? "/css/dark.css" : "/css/light.css").toExternalForm()
        );
    }
}

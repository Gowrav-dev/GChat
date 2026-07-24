package com.gchat;

import com.formdev.flatlaf.FlatDarkLaf;
import com.gchat.ui.AppTheme;
import com.gchat.ui.SplashLoginScreen;

import javax.swing.*;

public class App {

    public static void main(String[] args) {
        // Apply FlatLaf + M3 configuration before any Swing components are created
        try {
            UIManager.setLookAndFeel(new FlatDarkLaf());
        } catch (Exception e) {
            System.err.println("[App] FlatLaf could not be loaded, using system L&F.");
        }

        // M3 global overrides
        UIManager.put("TextComponent.arc", 12);
        UIManager.put("Button.arc", 50);
        UIManager.put("Component.arc", 12);
        UIManager.put("ProgressBar.arc", 8);
        UIManager.put("ScrollBar.width", 6);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new java.awt.Insets(2, 2, 2, 2));
        UIManager.put("TabbedPane.tabHeight", 40);
        UIManager.put("defaultFont", AppTheme.BODY_MEDIUM);

        // Launch splash screen on the EDT
        SwingUtilities.invokeLater(() -> {
            SplashLoginScreen splash = new SplashLoginScreen();
            splash.setVisible(true);
        });
    }
}

package com.samsbakery.main;

import com.samsbakery.ui.WelcomePanel;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Sam's Little Bakery");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setResizable(false);

            WelcomePanel welcomePanel = new WelcomePanel();
            window.add(welcomePanel);

            window.pack();
            window.setLocationRelativeTo(null); // Center on screen
            window.setVisible(true);
        });
    }
}
package com.samsbakery.main;

import com.samsbakery.ui.GamePanel;
import com.samsbakery.ui.WelcomePanel;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.CardLayout;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            // Start cozy background music loop
            SoundManager soundManager = new SoundManager();
            soundManager.playBackgroundMusic("assets/bgm.wav");

            JFrame window = new JFrame("Sam's Little Bakery");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setResizable(false);

            CardLayout cardLayout = new CardLayout();
            JPanel mainContainer = new JPanel(cardLayout);

            WelcomePanel welcomePanel = new WelcomePanel(() -> {
                cardLayout.show(mainContainer, "GAME");
            });

            GamePanel gamePanel = new GamePanel(() -> {
                cardLayout.show(mainContainer, "WELCOME");
            });

            mainContainer.add(welcomePanel, "WELCOME");
            mainContainer.add(gamePanel, "GAME");

            window.add(mainContainer);
            window.pack();
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }
}
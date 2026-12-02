package com.samsbakery.main;

import com.samsbakery.ui.GamePanel;
import com.samsbakery.ui.KitchenPanel;
import com.samsbakery.ui.WelcomePanel;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.CardLayout;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SoundManager bgmManager = new SoundManager();
            bgmManager.playBackgroundMusic("assets/bgm.wav");

            JFrame frame = new JFrame("Sam's Bakery");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);

            CardLayout cardLayout = new CardLayout();
            JPanel container = new JPanel(cardLayout);

            final GamePanel[] gamePanelHolder = new GamePanel[1];
            final KitchenPanel[] kitchenPanelHolder = new KitchenPanel[1];

            WelcomePanel welcomePanel = new WelcomePanel(() -> {
                cardLayout.show(container, "GAME");
            });

            gamePanelHolder[0] = new GamePanel(
                () -> cardLayout.show(container, "WELCOME"),
                (draft) -> {
                    kitchenPanelHolder[0].loadDraft(draft);
                    cardLayout.show(container, "KITCHEN");
                }
            );

            kitchenPanelHolder[0] = new KitchenPanel(
                (updatedDraft) -> {
                    gamePanelHolder[0].receiveKitchenReturn(updatedDraft);
                    cardLayout.show(container, "GAME");
                },
                (dt) -> {
                    gamePanelHolder[0].tickVipTimersFromKitchen(dt);
                    if (gamePanelHolder[0].isActiveKitchenVipExpired()) {
                        gamePanelHolder[0].receiveKitchenReturn(kitchenPanelHolder[0].exportDraft());
                        cardLayout.show(container, "GAME");
                    }
                }
            );

            container.add(welcomePanel, "WELCOME");
            container.add(gamePanelHolder[0], "GAME");
            container.add(kitchenPanelHolder[0], "KITCHEN");

            frame.add(container);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

            cardLayout.show(container, "WELCOME");
        });
    }
}
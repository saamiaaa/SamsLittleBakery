package com.samsbakery.ui;

import javax.imageio.ImageIO;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.awt.image.BufferedImageOp;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;

public class WelcomePanel extends JPanel {
    // Exact 1402:1122 aspect ratio scaled cleanly to fit Mac screens
    public static final int PANEL_WIDTH = 1000;
    public static final int PANEL_HEIGHT = 800;

    private BufferedImage originalBg;
    private BufferedImage blurredBg;
    private BufferedImage logoImg;

    private MenuButton playButton;
    private MenuButton settingsButton;
    private MenuButton aboutButton;

    public WelcomePanel() {
        setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        loadAssets();
        setupButtons();
        setupMouseControls();
    }

    private void loadAssets() {
        try {
            // Note: uppercase .PNG matches your assets folder screenshot!
            originalBg = ImageIO.read(new File("assets/bg_bakery.PNG"));
            blurredBg = createBlurredBackground(originalBg);
            logoImg = ImageIO.read(new File("assets/logo.png"));
        } catch (IOException e) {
            System.err.println("Could not load images. Double check file names in assets folder.");
            e.printStackTrace();
        }
    }

 // Blurs the background image once at startup for smooth 60 FPS rendering
    private BufferedImage createBlurredBackground(BufferedImage src) {
        if (src == null) return null;

        int size = 9; // Larger kernel = stronger blur (try 7, 9, or 11)
        float[] matrix = new float[size * size];
        Arrays.fill(matrix, 1.0f / (size * size));

        BufferedImageOp op = new ConvolveOp(new Kernel(size, size, matrix), ConvolveOp.EDGE_NO_OP, null);
        BufferedImage result = src;

        // Increase 6 to 8 or 10 if you want it even softer
        for (int i = 0; i < 8; i++) {
            result = op.filter(result, null);
        }
        return result;
    }

    private void setupButtons() {
        try {
            BufferedImage playImg = ImageIO.read(new File("assets/btn_play.png"));
            BufferedImage settingsImg = ImageIO.read(new File("assets/btn_settings.png"));
            BufferedImage aboutImg = ImageIO.read(new File("assets/btn_about.png"));

            int btnWidth = 230;
            int btnHeight = 76;
            int centerX = (PANEL_WIDTH - btnWidth) / 2;

            playButton = new MenuButton(playImg, centerX, 420, btnWidth, btnHeight);
            settingsButton = new MenuButton(settingsImg, centerX, 510, btnWidth, btnHeight);
            aboutButton = new MenuButton(aboutImg, centerX, 600, btnWidth, btnHeight);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void setupMouseControls() {
        MouseAdapter mouseAdapter = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (playButton != null) playButton.updateHover(e.getPoint());
                if (settingsButton != null) settingsButton.updateHover(e.getPoint());
                if (aboutButton != null) aboutButton.updateHover(e.getPoint());
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (playButton != null && playButton.isClicked(e.getPoint())) {
                    System.out.println("Play Now clicked!");
                } else if (settingsButton != null && settingsButton.isClicked(e.getPoint())) {
                    JOptionPane.showMessageDialog(
                        WelcomePanel.this,
                        "Sound Effects: ON\nMode: Cozy Bakery Shift",
                        "Settings",
                        JOptionPane.INFORMATION_MESSAGE
                    );
                } else if (aboutButton != null && aboutButton.isClicked(e.getPoint())) {
                    JOptionPane.showMessageDialog(
                        WelcomePanel.this,
                        "Sam's Little Bakery\nBuilt in Java Swing using OOP Principles.",
                        "About",
                        JOptionPane.INFORMATION_MESSAGE
                    );
                }
            }
        };

        addMouseListener(mouseAdapter);
        addMouseMotionListener(mouseAdapter);
    }

    // METHOD OVERRIDING: Custom drawing logic overriding JPanel's paintComponent
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        // 1. Draw blurred background
        if (blurredBg != null) {
            g2.drawImage(blurredBg, 0, 0, getWidth(), getHeight(), null);
            // Warm semi-transparent overlay so logo and buttons pop nicely
            g2.setColor(new Color(35, 22, 15, 60));
            g2.fillRect(0, 0, getWidth(), getHeight());
        }

        // 2. Draw centered Logo
        if (logoImg != null) {
            int logoWidth = 400;
            int logoHeight = 300;
            int logoX = (getWidth() - logoWidth) / 2;
            g2.drawImage(logoImg, logoX, 85, logoWidth, logoHeight, null);
        }

        // 3. Draw Buttons
        if (playButton != null) playButton.draw(g2);
        if (settingsButton != null) settingsButton.draw(g2);
        if (aboutButton != null) aboutButton.draw(g2);
    }
}
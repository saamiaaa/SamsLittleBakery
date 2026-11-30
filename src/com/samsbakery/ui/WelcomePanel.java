package com.samsbakery.ui;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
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
    public static final int PANEL_WIDTH = 1000;
    public static final int PANEL_HEIGHT = 800;

    private BufferedImage originalBg;
    private BufferedImage blurredBg;
    private BufferedImage logoImg;

    private MenuButton playButton;
    private MenuButton settingsButton;
    private MenuButton aboutButton;

    // POLYMORPHISM: Subclasses referenced via abstract parent ModalPopup
    private ModalPopup settingsPopup;
    private ModalPopup aboutPopup;

    public WelcomePanel() {
        setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        loadAssets();
        setupButtons();
        setupPopups();
        setupMouseControls();
    }

    private void loadAssets() {
        try {
            originalBg = ImageIO.read(new File("assets/bg_bakery.PNG"));
            blurredBg = createBlurredBackground(originalBg);
            logoImg = ImageIO.read(new File("assets/logo.png"));
        } catch (IOException e) {
            System.err.println("Could not load images. Double check file names in assets folder.");
            e.printStackTrace();
        }
    }

    private BufferedImage createBlurredBackground(BufferedImage src) {
        if (src == null) return null;

        int size = 9;
        float[] matrix = new float[size * size];
        Arrays.fill(matrix, 1.0f / (size * size));

        BufferedImageOp op = new ConvolveOp(new Kernel(size, size, matrix), ConvolveOp.EDGE_NO_OP, null);
        BufferedImage result = src;
        for (int i = 0; i < 6; i++) {
            result = op.filter(result, null);
        }
        return result;
    }

    private void setupButtons() {
        try {
            BufferedImage playImg = ImageIO.read(new File("assets/btn_play.png"));
            BufferedImage settingsImg = ImageIO.read(new File("assets/btn_settings.png"));
            BufferedImage aboutImg = ImageIO.read(new File("assets/btn_about.png"));

            int btnWidth = 225;
            int btnHeight = 74;
            int centerX = (PANEL_WIDTH - btnWidth) / 2;

            playButton = new MenuButton(playImg, centerX, 445, btnWidth, btnHeight);
            settingsButton = new MenuButton(settingsImg, centerX, 527, btnWidth, btnHeight);
            aboutButton = new MenuButton(aboutImg, centerX, 609, btnWidth, btnHeight);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void setupPopups() {
        settingsPopup = new SettingsPopup(PANEL_WIDTH, PANEL_HEIGHT);
        aboutPopup = new AboutPopup(PANEL_WIDTH, PANEL_HEIGHT);
    }

    private void setupMouseControls() {
        MouseAdapter mouseAdapter = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (!settingsPopup.isVisible() && !aboutPopup.isVisible()) {
                    if (playButton != null) playButton.updateHover(e.getPoint());
                    if (settingsButton != null) settingsButton.updateHover(e.getPoint());
                    if (aboutButton != null) aboutButton.updateHover(e.getPoint());
                }
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (settingsPopup.isVisible()) {
                    settingsPopup.handleClick(e.getPoint());
                    repaint();
                    return;
                }
                if (aboutPopup.isVisible()) {
                    aboutPopup.handleClick(e.getPoint());
                    repaint();
                    return;
                }

                if (playButton != null && playButton.isClicked(e.getPoint())) {
                    System.out.println("Play Now clicked!");
                } else if (settingsButton != null && settingsButton.isClicked(e.getPoint())) {
                    settingsPopup.setVisible(true);
                    repaint();
                } else if (aboutButton != null && aboutButton.isClicked(e.getPoint())) {
                    aboutPopup.setVisible(true);
                    repaint();
                }
            }
        };

        addMouseListener(mouseAdapter);
        addMouseMotionListener(mouseAdapter);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 1. Draw blurred background
        if (blurredBg != null) {
            g2.drawImage(blurredBg, -15, -15, getWidth() + 30, getHeight() + 30, null);
            g2.setColor(new Color(35, 22, 15, 60));
            g2.fillRect(0, 0, getWidth(), getHeight());
        }

        // 2. Draw larger centered Logo
        if (logoImg != null) {
            int logoWidth = 520;
            int logoHeight = 395;
            int logoX = (getWidth() - logoWidth) / 2;
            g2.drawImage(logoImg, logoX, 115, logoWidth, logoHeight, null);
        }

        // 3. Draw Buttons
        if (playButton != null) playButton.draw(g2);
        if (settingsButton != null) settingsButton.draw(g2);
        if (aboutButton != null) aboutButton.draw(g2);

        // 4. Subtle Arial footer text at the bottom corners
        g2.setFont(new Font("Arial", Font.BOLD, 14));
        g2.setColor(new Color(247, 239, 224, 215));
        g2.drawString("v1.0  •  CSE Java OOP Project", 24, getHeight() - 20);

        String hint = "Freshly Baked Daily";
        int hintW = g2.getFontMetrics().stringWidth(hint);
        g2.drawString(hint, getWidth() - hintW - 24, getHeight() - 20);

        // 5. Draw Popups on top if active
        settingsPopup.draw(g2);
        aboutPopup.draw(g2);
    }
}
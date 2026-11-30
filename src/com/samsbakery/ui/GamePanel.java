package com.samsbakery.ui;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class GamePanel extends JPanel {
    public static final int PANEL_WIDTH = 1000;
    public static final int PANEL_HEIGHT = 800;

    private BufferedImage bakeryBg;

    // ENCAPSULATION: Game state variables
    private int coins;
    private int currentDay;
    private boolean isPaused;
    private boolean isPauseHovered;

    private Rectangle pauseBtnBounds;
    private PausePopup pausePopup;
    private Runnable onExitToMenu;

    public GamePanel(Runnable onExitToMenu) {
        this.onExitToMenu = onExitToMenu;
        setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));

        this.coins = 0;
        this.currentDay = 1;
        this.isPaused = false;
        this.isPauseHovered = false;

        // Top-left cozy wooden button bounds
        this.pauseBtnBounds = new Rectangle(24, 20, 128, 50);
        this.pausePopup = new PausePopup(PANEL_WIDTH, PANEL_HEIGHT);

        loadAssets();
        setupMouseControls();
    }

    private void loadAssets() {
        try {
            bakeryBg = ImageIO.read(new File("assets/bg_bakery.PNG"));
        } catch (IOException e) {
            System.err.println("Error loading bg_bakery.PNG in GamePanel.");
            e.printStackTrace();
        }
    }

    public void addCoins(int amount) {
        this.coins += amount;
        repaint();
    }

    public int getCoins() { return coins; }
    public int getCurrentDay() { return currentDay; }
    public boolean isPaused() { return isPaused; }

    private void setupMouseControls() {
        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (!pausePopup.isVisible()) {
                    boolean hovered = pauseBtnBounds.contains(e.getPoint());
                    if (hovered != isPauseHovered) {
                        isPauseHovered = hovered;
                        repaint();
                    }
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (pausePopup.isVisible()) {
                    pausePopup.handleClick(e.getPoint());
                    isPaused = pausePopup.isVisible();

                    if (pausePopup.isExitRequested()) {
                        pausePopup.resetExitRequest();
                        if (onExitToMenu != null) {
                            onExitToMenu.run();
                        }
                    }
                    repaint();
                    return;
                }

                if (pauseBtnBounds.contains(e.getPoint())) {
                    isPaused = true;
                    isPauseHovered = false;
                    pausePopup.setVisible(true);
                    repaint();
                }
            }
        };

        addMouseListener(adapter);
        addMouseMotionListener(adapter);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 1. Crisp bakery storefront background
        if (bakeryBg != null) {
            g2.drawImage(bakeryBg, 0, 0, getWidth(), getHeight(), null);
        }

        // 2. Top-Left Pause / Resume Wooden Button
        drawPauseButton(g2);

        // 3. Top-Right Day & Coin Badges
        drawTopRightHUD(g2);

        // 4. Pause Overlay
        pausePopup.draw(g2);
    }

    private void drawPauseButton(Graphics2D g2) {
        int lift = isPauseHovered ? -2 : 0;
        int x = pauseBtnBounds.x;
        int y = pauseBtnBounds.y + lift;
        int w = pauseBtnBounds.width;
        int h = pauseBtnBounds.height;

        drawCozyBadgeFrame(g2, x, y, w, h, isPauseHovered);

        // Draw cute wooden pause bars or play triangle icon
        g2.setColor(new Color(148, 88, 54));
        if (isPaused) {
            int[] px = {x + 22, x + 22, x + 34};
            int[] py = {y + 17, y + 33, y + 25};
            g2.fillPolygon(px, py, 3);
        } else {
            g2.fillRoundRect(x + 21, y + 17, 5, 16, 2, 2);
            g2.fillRoundRect(x + 29, y + 17, 5, 16, 2, 2);
        }

        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 17));
        String label = isPaused ? "Resume" : "Pause";
        g2.drawString(label, x + 44, y + 31);
    }

    private void drawTopRightHUD(Graphics2D g2) {
        int badgeHeight = 50;
        int topY = 20;

        // --- 1. RIGHTMOST BADGE: COINS ---
        int coinWidth = 136;
        int coinX = getWidth() - coinWidth - 24;
        drawCozyBadgeFrame(g2, coinX, topY, coinWidth, badgeHeight, false);

        // Cute layered gold coin icon
        int cx = coinX + 18;
        int cy = topY + 12;
        g2.setColor(new Color(176, 114, 28)); // Coin outer rim
        g2.fillOval(cx, cy, 26, 26);
        g2.setColor(new Color(248, 198, 68)); // Bright gold body
        g2.fillOval(cx + 2, cy + 2, 22, 22);
        g2.setColor(new Color(255, 232, 138)); // Top-left shine arc
        g2.fillOval(cx + 5, cy + 4, 8, 5);

        g2.setColor(new Color(148, 92, 22));
        g2.setFont(new Font("Arial", Font.BOLD, 14));
        g2.drawString("$", cx + 9, cy + 18);

        // Coin count nicely centered in the remaining space
        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 19));
        String coinStr = String.valueOf(coins);
        int coinTextW = g2.getFontMetrics().stringWidth(coinStr);
        g2.drawString(coinStr, coinX + 52 + (68 - coinTextW) / 2, topY + 32);

        // --- 2. LEFT OF COIN BADGE: DAY BADGE ---
        int dayWidth = 132;
        int dayX = coinX - dayWidth - 14;
        drawCozyBadgeFrame(g2, dayX, topY, dayWidth, badgeHeight, false);

        // Cute mini calendar icon with terracotta-red top header
        int calX = dayX + 18;
        int calY = topY + 13;
        g2.setColor(new Color(110, 68, 46));
        g2.fillRoundRect(calX - 1, calY - 1, 24, 24, 5, 5);
        g2.setColor(new Color(255, 252, 245));
        g2.fillRoundRect(calX, calY, 22, 22, 4, 4);
        g2.setColor(new Color(204, 96, 82)); // Cute warm red top bar
        g2.fillRoundRect(calX, calY, 22, 7, 4, 4);
        g2.fillRect(calX, calY + 4, 22, 3);
        // Tiny calendar rings
        g2.setColor(new Color(95, 58, 38));
        g2.fillRect(calX + 5, calY - 2, 3, 4);
        g2.fillRect(calX + 14, calY - 2, 3, 4);

        // Day text
        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 18));
        g2.drawString("Day " + currentDay, dayX + 50, topY + 32);
    }

    // Reusable 3D Wooden & Cream Parchment Frame with Brass Corner Rivets
    private void drawCozyBadgeFrame(Graphics2D g2, int x, int y, int w, int h, boolean highlighted) {
        // 1. Soft drop shadow
        g2.setColor(new Color(45, 25, 15, 75));
        g2.fillRoundRect(x - 2, y + 2, w + 4, h + 4, 14, 14);

        // 2. Outer dark chocolate pixel border
        g2.setColor(new Color(78, 44, 28));
        g2.fillRoundRect(x - 4, y - 4, w + 8, h + 8, 14, 14);

        // 3. Warm mahogany wooden frame
        g2.setColor(new Color(146, 92, 58));
        g2.fillRoundRect(x - 2, y - 2, w + 4, h + 4, 11, 11);

        // 4. Top wooden bevel highlight
        g2.setColor(new Color(184, 124, 84));
        g2.fillRect(x + 4, y - 2, w - 8, 2);

        // 5. Cream parchment interior with subtle warm gradient
        Color topCream = highlighted ? new Color(255, 250, 240) : new Color(250, 243, 230);
        Color botCream = highlighted ? new Color(247, 236, 216) : new Color(238, 226, 205);
        g2.setPaint(new GradientPaint(x, y, topCream, x, y + h, botCream));
        g2.fillRoundRect(x, y, w, h, 8, 8);

        // 6. Subtle inner parchment line
        g2.setColor(new Color(212, 192, 162));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(x + 3, y + 3, w - 6, h - 6, 6, 6);

        // 7. Golden brass corner brackets with tiny dark rivet dots
        drawCornerBracket(g2, x - 2, y - 2);
        drawCornerBracket(g2, x + w - 7, y - 2);
        drawCornerBracket(g2, x - 2, y + h - 7);
        drawCornerBracket(g2, x + w - 7, y + h - 7);
    }

    private void drawCornerBracket(Graphics2D g2, int bx, int by) {
        g2.setColor(new Color(218, 168, 88));
        g2.fillRect(bx, by, 9, 9);
        g2.setColor(new Color(115, 74, 38));
        g2.drawRect(bx, by, 9, 9);
        g2.fillRect(bx + 4, by + 4, 2, 2); // Tiny brass pin
    }
}
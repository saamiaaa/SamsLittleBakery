package com.samsbakery.ui;

import com.samsbakery.model.AmbientParticle;
import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

public class GamePanel extends JPanel implements ActionListener {
    public static final int PANEL_WIDTH = 1000;
    public static final int PANEL_HEIGHT = 800;

    private BufferedImage bakeryBg;

    // ENCAPSULATION: Game state variables
    private int coins;
    private int currentDay;
    private boolean isPaused;
    private boolean isPauseHovered;

    // Animation state (ArrayList of AmbientParticle objects)
    private Timer animationTimer;
    private double animTime = 0.0;
    private ArrayList<AmbientParticle> ambientParticles;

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

        this.pauseBtnBounds = new Rectangle(24, 20, 128, 50);
        this.pausePopup = new PausePopup(PANEL_WIDTH, PANEL_HEIGHT);

        loadAssets();
        setupAmbientAnimations();
        setupMouseControls();

        // 60 FPS Timer (~16ms per frame)
        animationTimer = new Timer(16, this);
        animationTimer.start();
    }

    private void loadAssets() {
        try {
            bakeryBg = ImageIO.read(new File("assets/bg_bakery.PNG"));
        } catch (IOException e) {
            System.err.println("Error loading bg_bakery.PNG in GamePanel.");
            e.printStackTrace();
        }
    }

    private void setupAmbientAnimations() {
        ambientParticles = new ArrayList<>();

        // 1. Sleeping cat "z z z" floating above the right-side cushion
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.ZZZ, 845, 610, 0.35, 0.0, 15));
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.ZZZ, 855, 592, 0.35, 2.1, 13));

        // 2. Warm bread steam rising from the back bakery shelf
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.STEAM, 615, 415, 0.45, 0.0, 10));
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.STEAM, 650, 412, 0.40, 1.8, 10));
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.STEAM, 682, 416, 0.48, 3.4, 10));

        // 3. Sunlit golden dust motes drifting lazily across the storefront
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.SPARKLE, 180, 260, 0.25, 0.4, 5));
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.SPARKLE, 320, 420, 0.20, 1.9, 4));
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.SPARKLE, 760, 240, 0.28, 2.7, 5));
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.SPARKLE, 890, 360, 0.22, 4.1, 4));
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.SPARKLE, 490, 310, 0.18, 5.2, 4));
    }

    public void addCoins(int amount) {
        this.coins += amount;
        repaint();
    }

    public int getCoins() { return coins; }
    public int getCurrentDay() { return currentDay; }
    public boolean isPaused() { return isPaused; }

    @Override
    public void actionPerformed(ActionEvent e) {
        // Freeze animations cleanly while the game is paused!
        if (!isPaused) {
            animTime += 0.03;
            for (AmbientParticle p : ambientParticles) {
                p.update(animTime);
            }
            repaint();
        }
    }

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

        // 2. Warm breathing glow around the left street lantern & counter pendant lamp
        drawLanternGlow(g2, 106, 315, 78);
        drawLanternGlow(g2, 648, 342, 70);

        // 3. Draw all ambient particles (cat Zzzs, bread steam, sun motes)
        for (AmbientParticle p : ambientParticles) {
            p.draw(g2);
        }

        // 4. Top-Left Pause / Resume Wooden Button
        drawPauseButton(g2);

        // 5. Top-Right Day & Coin Badges
        drawTopRightHUD(g2);

        // 6. Pause Overlay
        pausePopup.draw(g2);
    }

    private void drawLanternGlow(Graphics2D g2, float centerX, float centerY, float baseRadius) {
        // Gentle sine-wave pulse so the lantern light flickers softly
        float pulse = (float) (Math.sin(animTime * 2.2) * 6.0);
        float radius = baseRadius + pulse;
        int alpha = (int) (42 + Math.sin(animTime * 2.2) * 12);

        Point2D center = new Point2D.Float(centerX, centerY);
        float[] dist = {0.0f, 1.0f};
        Color[] colors = {
            new Color(255, 226, 130, alpha),
            new Color(255, 210, 100, 0)
        };

        g2.setPaint(new RadialGradientPaint(center, radius, dist, colors));
        g2.fillOval((int) (centerX - radius), (int) (centerY - radius), (int) (radius * 2), (int) (radius * 2));
    }

    private void drawPauseButton(Graphics2D g2) {
        int lift = isPauseHovered ? -2 : 0;
        int x = pauseBtnBounds.x;
        int y = pauseBtnBounds.y + lift;
        int w = pauseBtnBounds.width;
        int h = pauseBtnBounds.height;

        drawCozyBadgeFrame(g2, x, y, w, h, isPauseHovered);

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

        // Rightmost badge: Coins
        int coinWidth = 136;
        int coinX = getWidth() - coinWidth - 24;
        drawCozyBadgeFrame(g2, coinX, topY, coinWidth, badgeHeight, false);

        int cx = coinX + 18;
        int cy = topY + 12;
        g2.setColor(new Color(176, 114, 28));
        g2.fillOval(cx, cy, 26, 26);
        g2.setColor(new Color(248, 198, 68));
        g2.fillOval(cx + 2, cy + 2, 22, 22);
        g2.setColor(new Color(255, 232, 138));
        g2.fillOval(cx + 5, cy + 4, 8, 5);

        g2.setColor(new Color(148, 92, 22));
        g2.setFont(new Font("Arial", Font.BOLD, 14));
        g2.drawString("$", cx + 9, cy + 18);

        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 19));
        String coinStr = String.valueOf(coins);
        int coinTextW = g2.getFontMetrics().stringWidth(coinStr);
        g2.drawString(coinStr, coinX + 52 + (68 - coinTextW) / 2, topY + 32);

        // Day badge
        int dayWidth = 132;
        int dayX = coinX - dayWidth - 14;
        drawCozyBadgeFrame(g2, dayX, topY, dayWidth, badgeHeight, false);

        int calX = dayX + 18;
        int calY = topY + 13;
        g2.setColor(new Color(110, 68, 46));
        g2.fillRoundRect(calX - 1, calY - 1, 24, 24, 5, 5);
        g2.setColor(new Color(255, 252, 245));
        g2.fillRoundRect(calX, calY, 22, 22, 4, 4);
        g2.setColor(new Color(204, 96, 82));
        g2.fillRoundRect(calX, calY, 22, 7, 4, 4);
        g2.fillRect(calX, calY + 4, 22, 3);
        g2.setColor(new Color(95, 58, 38));
        g2.fillRect(calX + 5, calY - 2, 3, 4);
        g2.fillRect(calX + 14, calY - 2, 3, 4);

        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 18));
        g2.drawString("Day " + currentDay, dayX + 50, topY + 32);
    }

    private void drawCozyBadgeFrame(Graphics2D g2, int x, int y, int w, int h, boolean highlighted) {
        g2.setColor(new Color(45, 25, 15, 75));
        g2.fillRoundRect(x - 2, y + 2, w + 4, h + 4, 14, 14);

        g2.setColor(new Color(78, 44, 28));
        g2.fillRoundRect(x - 4, y - 4, w + 8, h + 8, 14, 14);

        g2.setColor(new Color(146, 92, 58));
        g2.fillRoundRect(x - 2, y - 2, w + 4, h + 4, 11, 11);

        g2.setColor(new Color(184, 124, 84));
        g2.fillRect(x + 4, y - 2, w - 8, 2);

        Color topCream = highlighted ? new Color(255, 250, 240) : new Color(250, 243, 230);
        Color botCream = highlighted ? new Color(247, 236, 216) : new Color(238, 226, 205);
        g2.setPaint(new GradientPaint(x, y, topCream, x, y + h, botCream));
        g2.fillRoundRect(x, y, w, h, 8, 8);

        g2.setColor(new Color(212, 192, 162));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(x + 3, y + 3, w - 6, h - 6, 6, 6);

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
        g2.fillRect(bx + 4, by + 4, 2, 2);
    }
}
package com.samsbakery.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

// INHERITANCE: Extends our abstract ModalPopup class
public class PausePopup extends ModalPopup {
    private Rectangle playBtnBounds;
    private Rectangle exitBtnBounds;
    private boolean exitRequested;

    public PausePopup(int panelWidth, int panelHeight) {
        super("Game Paused", panelWidth, panelHeight, 420, 295);
        this.exitRequested = false;

        int btnWidth = 230;
        int btnHeight = 56;
        int centerX = boxBounds.x + (boxBounds.width - btnWidth) / 2;

        this.playBtnBounds = new Rectangle(centerX, boxBounds.y + 92, btnWidth, btnHeight);
        this.exitBtnBounds = new Rectangle(centerX, boxBounds.y + 166, btnWidth, btnHeight);
    }

    public boolean isExitRequested() {
        return exitRequested;
    }

    public void resetExitRequest() {
        this.exitRequested = false;
    }

    @Override
    public boolean handleClick(Point p) {
        if (!isVisible()) return false;

        if (playBtnBounds.contains(p)) {
            setVisible(false);
            return true;
        } else if (exitBtnBounds.contains(p)) {
            setVisible(false);
            exitRequested = true;
            return true;
        }
        return true;
    }

    @Override
    protected void onContentClick(Point p) {}

    @Override
    protected void drawContent(Graphics2D g2) {
        drawCozyModalButton(g2, playBtnBounds, "▶  Play", new Color(242, 248, 232), new Color(216, 234, 198));
        drawCozyModalButton(g2, exitBtnBounds, "✕  Exit", new Color(252, 236, 232), new Color(238, 208, 202));
    }

    @Override
    public void draw(Graphics2D g2) {
        if (!isVisible()) return;

        // 1. Dim background
        g2.setColor(new Color(25, 15, 10, 145));
        g2.fillRect(0, 0, 1200, 1000);

        int x = boxBounds.x;
        int y = boxBounds.y;
        int w = boxBounds.width;
        int h = boxBounds.height;

        // 2. Soft drop shadow + 3D Wooden Border
        g2.setColor(new Color(30, 16, 10, 110));
        g2.fillRoundRect(x - 4, y + 4, w + 8, h + 8, 18, 18);

        g2.setColor(new Color(78, 44, 28));
        g2.fillRoundRect(x - 6, y - 6, w + 12, h + 12, 16, 16);
        g2.setColor(new Color(146, 92, 58));
        g2.fillRoundRect(x - 3, y - 3, w + 6, h + 6, 12, 12);

        // 3. Cream parchment fill
        g2.setColor(new Color(248, 240, 225));
        g2.fillRoundRect(x, y, w, h, 8, 8);

        g2.setColor(new Color(212, 192, 162));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(x + 8, y + 8, w - 16, h - 16, 6, 6);

        // 4. Golden brass corner rivets
        drawBrassCorner(g2, x - 3, y - 3);
        drawBrassCorner(g2, x + w - 11, y - 3);
        drawBrassCorner(g2, x - 3, y + h - 11);
        drawBrassCorner(g2, x + w - 11, y + h - 11);

        // 5. Header Title
        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 25));
        String title = "Game Paused";
        int titleW = g2.getFontMetrics().stringWidth(title);
        g2.drawString(title, x + (w - titleW) / 2, y + 48);

        g2.setColor(new Color(212, 192, 162));
        g2.drawLine(x + 36, y + 64, x + w - 36, y + 64);

        // 6. Draw Play & Exit buttons
        drawContent(g2);
    }

    private void drawCozyModalButton(Graphics2D g2, Rectangle r, String text, Color topFill, Color botFill) {
        g2.setColor(new Color(78, 44, 28));
        g2.fillRoundRect(r.x - 4, r.y - 4, r.width + 8, r.height + 8, 14, 14);
        g2.setColor(new Color(146, 92, 58));
        g2.fillRoundRect(r.x - 2, r.y - 2, r.width + 4, r.height + 4, 11, 11);

        g2.setPaint(new GradientPaint(r.x, r.y, topFill, r.x, r.y + r.height, botFill));
        g2.fillRoundRect(r.x, r.y, r.width, r.height, 8, 8);

        drawBrassCorner(g2, r.x - 2, r.y - 2);
        drawBrassCorner(g2, r.x + r.width - 10, r.y - 2);
        drawBrassCorner(g2, r.x - 2, r.y + r.height - 10);
        drawBrassCorner(g2, r.x + r.width - 10, r.y + r.height - 10);

        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 20));
        int textW = g2.getFontMetrics().stringWidth(text);
        g2.drawString(text, r.x + (r.width - textW) / 2, r.y + 35);
    }

    private void drawBrassCorner(Graphics2D g2, int bx, int by) {
        g2.setColor(new Color(218, 168, 88));
        g2.fillRect(bx, by, 12, 12);
        g2.setColor(new Color(115, 74, 38));
        g2.drawRect(bx, by, 12, 12);
        g2.fillRect(bx + 5, by + 5, 2, 2);
    }
}
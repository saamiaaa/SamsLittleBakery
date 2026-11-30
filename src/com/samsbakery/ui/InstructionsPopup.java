package com.samsbakery.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

// ENCAPSULATION: Cozy wooden parchment popup showing game rules before Day 1 begins
public class InstructionsPopup {
    private boolean visible;
    private Rectangle boxBounds;
    private Rectangle startBtnBounds;
    private boolean isStartHovered;

    public InstructionsPopup(int panelWidth, int panelHeight) {
        this.visible = true; // Opens automatically when the game starts
        int w = 520;
        int h = 380;
        int x = (panelWidth - w) / 2;
        int y = (panelHeight - h) / 2;
        this.boxBounds = new Rectangle(x, y, w, h);

        int btnW = 200;
        int btnH = 52;
        this.startBtnBounds = new Rectangle(x + (w - btnW) / 2, y + h - 78, btnW, btnH);
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public void handleMouseMove(Point p) {
        if (!visible) return;
        isStartHovered = startBtnBounds.contains(p);
    }

    // Returns true when the player clicks "Start Bakery"
    public boolean handleClick(Point p) {
        if (!visible) return false;
        if (startBtnBounds.contains(p)) {
            visible = false;
            isStartHovered = false;
            return true;
        }
        return false;
    }

    public void draw(Graphics2D g2, int panelWidth, int panelHeight) {
        if (!visible) return;

        // 1. Soft warm dim overlay behind the popup
        g2.setColor(new Color(38, 22, 14, 135));
        g2.fillRect(0, 0, panelWidth, panelHeight);

        int x = boxBounds.x;
        int y = boxBounds.y;
        int w = boxBounds.width;
        int h = boxBounds.height;

        // 2. Wooden parchment card frame
        drawWoodFrame(g2, x, y, w, h);

        // 3. Title Banner
        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 26));
        String title = "Welcome to Sam's Bakery!";
        int titleW = g2.getFontMetrics().stringWidth(title);
        g2.drawString(title, x + (w - titleW) / 2, y + 54);

        // Divider line
        g2.setColor(new Color(208, 184, 148));
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(x + 40, y + 72, x + w - 40, y + 72);

        // 4. Clear, cozy step-by-step rules
        String[] rules = {
            "1. Watch customers walk in and check the order bubble",
            "    above the front customer's head.",
            "2. Click the matching pastries in the food boxes below.",
            "3. Serve accurately to earn coins + tips!",
            "4. As the day goes on, rush hour begins and more",
            "    customers will line up in the queue!"
        };

        g2.setFont(new Font("Arial", Font.PLAIN, 16));
        int textY = y + 106;
        for (int i = 0; i < rules.length; i++) {
            boolean isHeaderLine = rules[i].startsWith("1.") || rules[i].startsWith("2.")
                                || rules[i].startsWith("3.") || rules[i].startsWith("4.");
            g2.setFont(new Font("Arial", isHeaderLine ? Font.BOLD : Font.PLAIN, 15));
            g2.setColor(isHeaderLine ? new Color(88, 52, 34) : new Color(118, 76, 52));
            g2.drawString(rules[i], x + 46, textY);
            textY += isHeaderLine ? 24 : 28;
        }

        // 5. "Start Bakery" Button below
        int lift = isStartHovered ? -2 : 0;
        int bx = startBtnBounds.x;
        int by = startBtnBounds.y + lift;
        int bw = startBtnBounds.width;
        int bh = startBtnBounds.height;

        g2.setColor(new Color(68, 108, 58));
        g2.fillRoundRect(bx - 3, by - 3, bw + 6, bh + 6, 14, 14);

        Color topGreen = isStartHovered ? new Color(138, 192, 118) : new Color(118, 168, 102);
        Color botGreen = isStartHovered ? new Color(108, 158, 92) : new Color(94, 142, 80);
        g2.setPaint(new GradientPaint(bx, by, topGreen, bx, by + bh, botGreen));
        g2.fillRoundRect(bx, by, bw, bh, 10, 10);

        g2.setColor(new Color(235, 248, 226));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(bx + 3, by + 3, bw - 6, bh - 6, 8, 8);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.BOLD, 19));
        String btnText = "Start Bakery";
        int btnTextW = g2.getFontMetrics().stringWidth(btnText);
        g2.drawString(btnText, bx + (bw - btnTextW) / 2, by + 33);
    }

    private void drawWoodFrame(Graphics2D g2, int x, int y, int w, int h) {
        g2.setColor(new Color(35, 20, 12, 110));
        g2.fillRoundRect(x - 4, y + 4, w + 8, h + 8, 18, 18);

        g2.setColor(new Color(78, 44, 28));
        g2.fillRoundRect(x - 6, y - 6, w + 12, h + 12, 18, 18);

        g2.setColor(new Color(146, 92, 58));
        g2.fillRoundRect(x - 3, y - 3, w + 6, h + 6, 14, 14);

        g2.setPaint(new GradientPaint(x, y, new Color(252, 246, 234), x, y + h, new Color(238, 226, 205)));
        g2.fillRoundRect(x, y, w, h, 10, 10);

        g2.setColor(new Color(212, 192, 162));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(x + 4, y + 4, w - 8, h - 8, 8, 8);

        drawCornerRivet(g2, x - 3, y - 3);
        drawCornerRivet(g2, x + w - 8, y - 3);
        drawCornerRivet(g2, x - 3, y + h - 8);
        drawCornerRivet(g2, x + w - 8, y + h - 8);
    }

    private void drawCornerRivet(Graphics2D g2, int rx, int ry) {
        g2.setColor(new Color(218, 168, 88));
        g2.fillRect(rx, ry, 11, 11);
        g2.setColor(new Color(115, 74, 38));
        g2.drawRect(rx, ry, 11, 11);
        g2.fillRect(rx + 4, ry + 4, 3, 3);
    }
}
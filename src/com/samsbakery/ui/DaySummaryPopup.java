package com.samsbakery.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

// ENCAPSULATION: End-of-Day wooden parchment receipt showing daily performance & "Start Day X" button
public class DaySummaryPopup {
    private boolean visible;
    private Rectangle boxBounds;
    private Rectangle nextDayBtnBounds;
    private boolean isNextDayHovered;

    private int completedDay;
    private int customersServed;
    private int totalCustomers;
    private int vipsPleased;
    private int coinsEarnedToday;
    private int totalCoins;

    public DaySummaryPopup(int panelWidth, int panelHeight) {
        this.visible = false;
        int w = 460;
        int h = 410;
        int x = (panelWidth - w) / 2;
        int y = (panelHeight - h) / 2;
        this.boxBounds = new Rectangle(x, y, w, h);

        int btnW = 220;
        int btnH = 52;
        this.nextDayBtnBounds = new Rectangle(x + (w - btnW) / 2, y + h - 76, btnW, btnH);
    }

    public void show(int completedDay, int customersServed, int totalCustomers,
                     int vipsPleased, int coinsEarnedToday, int totalCoins) {
        this.completedDay = completedDay;
        this.customersServed = customersServed;
        this.totalCustomers = totalCustomers;
        this.vipsPleased = vipsPleased;
        this.coinsEarnedToday = coinsEarnedToday;
        this.totalCoins = totalCoins;
        this.isNextDayHovered = false;
        this.visible = true;
    }

    public boolean isVisible() {
        return visible;
    }

    public void handleMouseMove(Point p) {
        if (!visible) return;
        isNextDayHovered = nextDayBtnBounds.contains(p);
    }

    // Returns true when the player clicks "Start Day X"
    public boolean handleClick(Point p) {
        if (!visible) return false;
        if (nextDayBtnBounds.contains(p)) {
            visible = false;
            isNextDayHovered = false;
            return true;
        }
        return false;
    }

    public void draw(Graphics2D g2, int panelWidth, int panelHeight) {
        if (!visible) return;

        // 1. Warm dim backdrop
        g2.setColor(new Color(38, 22, 14, 140));
        g2.fillRect(0, 0, panelWidth, panelHeight);

        int x = boxBounds.x;
        int y = boxBounds.y;
        int w = boxBounds.width;
        int h = boxBounds.height;

        // 2. Wooden parchment receipt card
        drawWoodFrame(g2, x, y, w, h);

        // 3. Header Banner
        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 27));
        String title = "Day " + completedDay + " Complete!";
        int titleW = g2.getFontMetrics().stringWidth(title);
        g2.drawString(title, x + (w - titleW) / 2, y + 54);

        g2.setColor(new Color(146, 98, 66));
        g2.setFont(new Font("Arial", Font.ITALIC, 14));
        String sub = "~ Sam's Bakery Daily Receipt ~";
        int subW = g2.getFontMetrics().stringWidth(sub);
        g2.drawString(sub, x + (w - subW) / 2, y + 76);

        // Dashed receipt divider
        drawDashedLine(g2, x + 44, y + 92, x + w - 44);

        // 4. Receipt Rows
        int rowX = x + 52;
        int valRightX = x + w - 52;
        int rowY = y + 130;
        int gap = 42;

        drawReceiptRow(g2, "Customers Served:", customersServed + " / " + totalCustomers, rowX, valRightX, rowY, new Color(88, 52, 34));
        rowY += gap;
        drawReceiptRow(g2, "VIPs Pleased:", String.valueOf(vipsPleased), rowX, valRightX, rowY, new Color(196, 134, 24));
        rowY += gap;
        drawReceiptRow(g2, "Today's Earnings:", "+$" + coinsEarnedToday, rowX, valRightX, rowY, new Color(86, 148, 72));

        // Second dashed divider before Total Coins
        drawDashedLine(g2, x + 44, rowY + 20, x + w - 44);

        rowY += 54;
        g2.setFont(new Font("Arial", Font.BOLD, 20));
        g2.setColor(new Color(88, 52, 34));
        g2.drawString("Total Bakery Coins:", rowX, rowY);

        String totalStr = "$" + totalCoins;
        g2.setColor(new Color(188, 124, 24));
        int tw = g2.getFontMetrics().stringWidth(totalStr);
        g2.drawString(totalStr, valRightX - tw, rowY);

        // 5. "Start Day X" Button
        int lift = isNextDayHovered ? -2 : 0;
        int bx = nextDayBtnBounds.x;
        int by = nextDayBtnBounds.y + lift;
        int bw = nextDayBtnBounds.width;
        int bh = nextDayBtnBounds.height;

        g2.setColor(new Color(68, 108, 58));
        g2.fillRoundRect(bx - 3, by - 3, bw + 6, bh + 6, 14, 14);

        Color topGreen = isNextDayHovered ? new Color(138, 192, 118) : new Color(118, 168, 102);
        Color botGreen = isNextDayHovered ? new Color(108, 158, 92) : new Color(94, 142, 80);
        g2.setPaint(new GradientPaint(bx, by, topGreen, bx, by + bh, botGreen));
        g2.fillRoundRect(bx, by, bw, bh, 10, 10);

        g2.setColor(new Color(235, 248, 226));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(bx + 3, by + 3, bw - 6, bh - 6, 8, 8);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.BOLD, 19));
        String btnText = "Start Day " + (completedDay + 1);
        int btnTextW = g2.getFontMetrics().stringWidth(btnText);
        g2.drawString(btnText, bx + (bw - btnTextW) / 2, by + 33);
    }

    private void drawReceiptRow(Graphics2D g2, String label, String value, int leftX, int rightX, int y, Color valColor) {
        g2.setFont(new Font("Arial", Font.BOLD, 17));
        g2.setColor(new Color(104, 66, 44));
        g2.drawString(label, leftX, y);

        g2.setColor(valColor);
        int vw = g2.getFontMetrics().stringWidth(value);
        g2.drawString(value, rightX - vw, y);
    }

    private void drawDashedLine(Graphics2D g2, int x1, int y, int x2) {
        g2.setColor(new Color(198, 174, 138));
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{6, 5}, 0));
        g2.drawLine(x1, y, x2, y);
        g2.setStroke(new BasicStroke(1f));
    }

    private void drawWoodFrame(Graphics2D g2, int x, int y, int w, int h) {
        g2.setColor(new Color(35, 20, 12, 115));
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
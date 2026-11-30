package com.samsbakery.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

// ABSTRACTION: Base blueprint for all cozy wooden-framed popups
public abstract class ModalPopup {
    // ENCAPSULATION: Protected/private fields for layout and state
    protected Rectangle boxBounds;
    protected Rectangle closeBtnBounds;
    private String title;
    private boolean visible;

    // CONSTRUCTOR #1: Custom width and height, automatically centered
    public ModalPopup(String title, int panelWidth, int panelHeight, int boxWidth, int boxHeight) {
        this.title = title;
        int x = (panelWidth - boxWidth) / 2;
        int y = (panelHeight - boxHeight) / 2;
        this.boxBounds = new Rectangle(x, y, boxWidth, boxHeight);
        this.closeBtnBounds = new Rectangle(x + (boxWidth - 130) / 2, y + boxHeight - 62, 130, 42);
        this.visible = false;
    }

    // CONSTRUCTOR OVERLOADING #2: Default 460x320 modal size
    public ModalPopup(String title, int panelWidth, int panelHeight) {
        this(title, panelWidth, panelHeight, 460, 320);
    }

    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }

    // Handles clicks inside the popup (returns true if popup consumed the click)
    public boolean handleClick(Point p) {
        if (!visible) return false;

        if (closeBtnBounds.contains(p)) {
            visible = false;
            return true;
        }
        onContentClick(p);
        return true; // Blocks clicks from hitting buttons behind the popup
    }

    // Abstract methods to be overridden by subclasses (Polymorphism)
    protected abstract void onContentClick(Point p);
    protected abstract void drawContent(Graphics2D g2);

    // Draws the matching cream parchment card with warm brown wooden border & brass corners
    public void draw(Graphics2D g2) {
        if (!visible) return;

        // 1. Dim the screen behind the popup
        g2.setColor(new Color(25, 15, 10, 130));
        g2.fillRect(0, 0, 1200, 1000);

        int x = boxBounds.x;
        int y = boxBounds.y;
        int w = boxBounds.width;
        int h = boxBounds.height;

        // 2. Outer dark brown pixel border & warm wood frame
        g2.setColor(new Color(82, 48, 32));
        g2.fillRoundRect(x - 6, y - 6, w + 12, h + 12, 16, 16);

        g2.setColor(new Color(138, 86, 56));
        g2.fillRoundRect(x - 3, y - 3, w + 6, h + 6, 12, 12);

        // 3. Cream parchment background
        g2.setColor(new Color(247, 239, 224));
        g2.fillRoundRect(x, y, w, h, 8, 8);

        // 4. Inner subtle border line
        g2.setColor(new Color(205, 185, 155));
        g2.setStroke(new BasicStroke(2));
        g2.drawRoundRect(x + 8, y + 8, w - 16, h - 16, 6, 6);

        // 5. Golden brass corner accents (matching your buttons!)
        g2.setColor(new Color(214, 166, 92));
        int corner = 14;
        g2.fillRect(x - 3, y - 3, corner, corner);
        g2.fillRect(x + w - corner + 3, y - 3, corner, corner);
        g2.fillRect(x - 3, y + h - corner + 3, corner, corner);
        g2.fillRect(x + w - corner + 3, y + h - corner + 3, corner, corner);

        // 6. Header Title
        g2.setColor(new Color(95, 58, 38));
        g2.setFont(new Font("SansSerif", Font.BOLD, 26));
        int titleWidth = g2.getFontMetrics().stringWidth(title);
        g2.drawString(title, x + (w - titleWidth) / 2, y + 48);

        // Divider line under title
        g2.setColor(new Color(210, 190, 165));
        g2.drawLine(x + 35, y + 62, x + w - 35, y + 62);

        // 7. Subclass-specific content (Polymorphic dispatch)
        drawContent(g2);

        // 8. Matching wooden "OK" close button
        g2.setColor(new Color(82, 48, 32));
        g2.fillRoundRect(closeBtnBounds.x - 2, closeBtnBounds.y - 2, closeBtnBounds.width + 4, closeBtnBounds.height + 4, 10, 10);
        g2.setColor(new Color(166, 108, 72));
        g2.fillRoundRect(closeBtnBounds.x, closeBtnBounds.y, closeBtnBounds.width, closeBtnBounds.height, 8, 8);

        g2.setColor(new Color(255, 248, 235));
        g2.setFont(new Font("SansSerif", Font.BOLD, 18));
        String okText = "Close";
        int okW = g2.getFontMetrics().stringWidth(okText);
        g2.drawString(okText, closeBtnBounds.x + (closeBtnBounds.width - okW) / 2, closeBtnBounds.y + 27);
    }
}
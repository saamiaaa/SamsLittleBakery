package com.samsbakery.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

// INHERITANCE: Extends ModalPopup
public class SettingsPopup extends ModalPopup {
    private boolean soundEnabled = true;
    private boolean hardMode = false;

    private Rectangle soundToggleBtn;
    private Rectangle modeToggleBtn;

    public SettingsPopup(int panelWidth, int panelHeight) {
        super("Settings", panelWidth, panelHeight);
        soundToggleBtn = new Rectangle(boxBounds.x + 260, boxBounds.y + 92, 120, 34);
        modeToggleBtn = new Rectangle(boxBounds.x + 260, boxBounds.y + 148, 120, 34);
    }

    public boolean isSoundEnabled() { return soundEnabled; }
    public boolean isHardMode() { return hardMode; }

    // METHOD OVERRIDING
    @Override
    protected void onContentClick(Point p) {
        if (soundToggleBtn.contains(p)) {
            soundEnabled = !soundEnabled;
        } else if (modeToggleBtn.contains(p)) {
            hardMode = !hardMode;
        }
    }

    // METHOD OVERRIDING
    @Override
    protected void drawContent(Graphics2D g2) {
        g2.setFont(new Font("SansSerif", Font.BOLD, 19));
        g2.setColor(new Color(102, 65, 45));

        // Row 1: Sound Effects
        g2.drawString("Sound Effects:", boxBounds.x + 55, boxBounds.y + 115);
        drawTogglePill(g2, soundToggleBtn, soundEnabled ? "ON" : "OFF", soundEnabled);

        // Row 2: Shift Speed
        g2.drawString("Bakery Pace:", boxBounds.x + 55, boxBounds.y + 171);
        drawTogglePill(g2, modeToggleBtn, hardMode ? "RUSH" : "COZY", !hardMode);
    }

    private void drawTogglePill(Graphics2D g2, Rectangle rect, String label, boolean active) {
        g2.setColor(active ? new Color(122, 168, 108) : new Color(196, 120, 108));
        g2.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 12, 12);
        g2.setColor(new Color(82, 48, 32));
        g2.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 12, 12);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 15));
        int textW = g2.getFontMetrics().stringWidth(label);
        g2.drawString(label, rect.x + (rect.width - textW) / 2, rect.y + 22);
    }
}
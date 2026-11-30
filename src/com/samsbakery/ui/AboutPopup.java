package com.samsbakery.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;

// INHERITANCE: Extends ModalPopup
public class AboutPopup extends ModalPopup {

    public AboutPopup(int panelWidth, int panelHeight) {
        super("About & How to Play", panelWidth, panelHeight, 500, 340);
    }

    @Override
    protected void onContentClick(Point p) {
        // Informational screen only
    }

    @Override
    protected void drawContent(Graphics2D g2) {
        g2.setColor(new Color(98, 62, 42));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 17));

        int textX = boxBounds.x + 42;
        int startY = boxBounds.y + 98;
        int lineGap = 30;

        g2.drawString("Welcome to Sam's Little Bakery!", textX, startY);
        g2.drawString("1. Wait for customers to arrive at the counter.", textX, startY + lineGap);
        g2.drawString("2. Drag their requested pastry into the paper bag.", textX, startY + lineGap * 2);
        g2.drawString("3. Drag the packed bag to the customer to earn coins!", textX, startY + lineGap * 3);

        g2.setFont(new Font("SansSerif", Font.ITALIC, 15));
        g2.setColor(new Color(145, 98, 72));
        g2.drawString("A cozy game by Samia Akhter", textX, startY + lineGap * 4 + 8);
    }
}
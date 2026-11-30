package com.samsbakery.model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

// Demonstrates CLASS, ENCAPSULATION, and CONSTRUCTOR OVERLOADING for ambient bakery animations
public class AmbientParticle {
    public enum Type { ZZZ, STEAM, SPARKLE, LEAF, PLANT_LEAF }

    private Type type;
    private double x, y;
    private double startX, startY;
    private double speedX, speedY;
    private double phase;
    private double angle;
    private float alpha;
    private int size;
    private Color leafColor;

    // CONSTRUCTOR #1: General particles (ZZZ, STEAM, SPARKLE)
    public AmbientParticle(Type type, double x, double y, double speedY, double phase, int size) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.startX = x;
        this.startY = y;
        this.speedX = 0;
        this.speedY = speedY;
        this.phase = phase;
        this.angle = 0;
        this.alpha = 1.0f;
        this.size = size;
    }

    // CONSTRUCTOR OVERLOADING #2: Drifting sky autumn leaf
    public AmbientParticle(double x, double y, double speedX, double speedY, double phase, int size, Color leafColor) {
        this(Type.LEAF, x, y, speedY, phase, size);
        this.speedX = speedX;
        this.leafColor = leafColor;
    }

    // CONSTRUCTOR OVERLOADING #3: Anchored swaying plant leaf on bushes/vines
    public AmbientParticle(double anchorX, double anchorY, double phase, int size, Color leafColor) {
        this(Type.PLANT_LEAF, anchorX, anchorY, 0, phase, size);
        this.leafColor = leafColor;
    }

    public void update(double time) {
        if (type == Type.ZZZ) {
            y -= speedY;
            x = startX + Math.sin(time * 3.0 + phase) * 6;
            double traveled = startY - y;
            alpha = (float) Math.max(0.0, 1.0 - (traveled / 55.0));

            if (traveled >= 55.0) {
                y = startY;
                x = startX;
                alpha = 1.0f;
            }
        } else if (type == Type.STEAM) {
            y -= speedY;
            x = startX + Math.sin(time * 2.6 + phase) * 8;
            double traveled = startY - y;
            alpha = (float) Math.max(0.0, 0.58 - (traveled / 70.0) * 0.58);

            if (traveled >= 70.0) {
                y = startY;
                x = startX;
                alpha = 0.58f;
            }
        } else if (type == Type.SPARKLE) {
            y += speedY;
            x = startX + Math.sin(time * 1.8 + phase) * 14;
            alpha = (float) (0.35 + 0.45 * Math.sin(time * 3.5 + phase));
            if (alpha < 0) alpha = 0;

            if (y > 760) {
                y = 140;
            }
        } else if (type == Type.LEAF) {
            // Faster breezy drift across the sky
            x += speedX + Math.sin(time * 2.2 + phase) * 0.75;
            y += speedY + Math.cos(time * 1.9 + phase) * 0.22;
            angle = Math.sin(time * 2.8 + phase) * 0.75;

            if (x > 1030 || y > 340) {
                x = -25;
                y = 20 + (phase * 35) % 190;
            }
        } else if (type == Type.PLANT_LEAF) {
            // Gentle anchored wind sway on the bakery plants and hanging vines
            angle = Math.sin(time * 2.6 + phase) * 0.32;
            x = startX + Math.sin(time * 2.6 + phase) * 2.0;
        }
    }

    public void draw(Graphics2D g2) {
        int a = Math.min(255, Math.max(0, (int) (alpha * 255)));

        if (type == Type.ZZZ) {
            g2.setFont(new Font("Arial", Font.BOLD, size));
            g2.setColor(new Color(88, 52, 34, a));
            g2.drawString("z", (int) x + 1, (int) y + 1);
            g2.setColor(new Color(255, 248, 232, a));
            g2.drawString("z", (int) x, (int) y);
        } else if (type == Type.STEAM) {
            g2.setColor(new Color(255, 252, 245, a));
            g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawArc((int) x, (int) y, 10, 14, 90, 180);
            g2.drawArc((int) x, (int) y - 12, 10, 14, 270, 180);
        } else if (type == Type.SPARKLE) {
            g2.setColor(new Color(255, 242, 185, a));
            g2.fillOval((int) x, (int) y, size, size);
        } else if (type == Type.LEAF && leafColor != null) {
            AffineTransform oldTransform = g2.getTransform();
            g2.translate(x, y);
            g2.rotate(angle);

            g2.setColor(new Color(92, 52, 32, 190));
            g2.fillOval(-size / 2 - 1, -size / 4 - 1, size + 2, size / 2 + 2);

            g2.setColor(leafColor);
            g2.fillOval(-size / 2, -size / 4, size, size / 2);

            g2.setColor(new Color(120, 68, 38, 180));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawLine(-size / 2 - 3, 0, size / 4, 0);

            g2.setTransform(oldTransform);
        } else if (type == Type.PLANT_LEAF && leafColor != null) {
            AffineTransform oldTransform = g2.getTransform();
            g2.translate(x, y);
            g2.rotate(angle);

            // Pixel-style leaf pivoting from its stem base (0, 0)
            g2.setColor(new Color(56, 78, 46, 210)); // Dark olive outline
            g2.fillOval(-1, -size / 4 - 1, size + 2, size / 2 + 2);

            g2.setColor(leafColor);
            g2.fillOval(0, -size / 4, size, size / 2);

            // Tiny bright leaf highlight
            g2.setColor(new Color(220, 238, 155, 160));
            g2.fillOval(2, -size / 6, size / 2, size / 5);

            g2.setTransform(oldTransform);
        }
    }
}
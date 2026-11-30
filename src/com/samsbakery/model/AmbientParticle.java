package com.samsbakery.model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

// Demonstrates CLASS, ENCAPSULATION, and CONSTRUCTORS for ambient bakery animations
public class AmbientParticle {
    public enum Type { ZZZ, STEAM, SPARKLE }

    private Type type;
    private double x, y;
    private double startX, startY;
    private double speedY;
    private double phase;
    private float alpha;
    private int size;

    // PARAMETERIZED CONSTRUCTOR
    public AmbientParticle(Type type, double x, double y, double speedY, double phase, int size) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.startX = x;
        this.startY = y;
        this.speedY = speedY;
        this.phase = phase;
        this.alpha = 1.0f;
        this.size = size;
    }

    public void update(double time) {
        if (type == Type.ZZZ) {
            // Drifts gently up and right from the sleeping cat
            y -= speedY;
            x = startX + Math.sin(time * 2.5 + phase) * 6;
            double traveled = startY - y;
            alpha = (float) Math.max(0.0, 1.0 - (traveled / 55.0));

            if (traveled >= 55.0) {
                y = startY;
                x = startX;
                alpha = 1.0f;
            }
        } else if (type == Type.STEAM) {
            // Curls softly upward from the warm bread shelf
            y -= speedY;
            x = startX + Math.sin(time * 2.0 + phase) * 8;
            double traveled = startY - y;
            alpha = (float) Math.max(0.0, 0.55 - (traveled / 70.0) * 0.55);

            if (traveled >= 70.0) {
                y = startY;
                x = startX;
                alpha = 0.55f;
            }
        } else if (type == Type.SPARKLE) {
            // Floats lazily in the afternoon sunlight
            y += speedY;
            x = startX + Math.sin(time * 1.4 + phase) * 14;
            alpha = (float) (0.35 + 0.45 * Math.sin(time * 3.0 + phase));
            if (alpha < 0) alpha = 0;

            if (y > 760) {
                y = 140;
            }
        }
    }

    public void draw(Graphics2D g2) {
        int a = Math.min(255, Math.max(0, (int) (alpha * 255)));

        if (type == Type.ZZZ) {
            // Dark outline + warm cream "z" above the sleeping cat
            g2.setFont(new Font("Arial", Font.BOLD, size));
            g2.setColor(new Color(88, 52, 34, a));
            g2.drawString("z", (int) x + 1, (int) y + 1);
            g2.setColor(new Color(255, 248, 232, a));
            g2.drawString("z", (int) x, (int) y);
        } else if (type == Type.STEAM) {
            // Soft curved steam wisp
            g2.setColor(new Color(255, 252, 245, a));
            g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawArc((int) x, (int) y, 10, 14, 90, 180);
            g2.drawArc((int) x, (int) y - 12, 10, 14, 270, 180);
        } else if (type == Type.SPARKLE) {
            // Tiny golden dust mote in the sunbeams
            g2.setColor(new Color(255, 242, 185, a));
            g2.fillOval((int) x, (int) y, size, size);
        }
    }
}
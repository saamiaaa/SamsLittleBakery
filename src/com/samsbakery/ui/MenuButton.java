package com.samsbakery.ui;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

public class MenuButton {
    // ENCAPSULATION: Private fields accessed only through class methods
    private BufferedImage image;
    private Rectangle bounds;
    private boolean isHovered;

    // CONSTRUCTOR #1: Custom width and height
    public MenuButton(BufferedImage image, int x, int y, int width, int height) {
        this.image = image;
        this.bounds = new Rectangle(x, y, width, height);
        this.isHovered = false;
    }

    // CONSTRUCTOR OVERLOADING #2: Uses the image's natural width and height
    public MenuButton(BufferedImage image, int x, int y) {
        this(image, x, y, image != null ? image.getWidth() : 200, image != null ? image.getHeight() : 70);
    }

    public void updateHover(Point mousePoint) {
        if (mousePoint != null) {
            this.isHovered = bounds.contains(mousePoint);
        }
    }

    public boolean isClicked(Point clickPoint) {
        return bounds.contains(clickPoint);
    }

    public void draw(Graphics2D g2) {
        if (image == null) return;

        // Slight zoom effect when mouse hovers over the button
        if (isHovered) {
            g2.drawImage(image, bounds.x - 5, bounds.y - 3, bounds.width + 10, bounds.height + 6, null);
        } else {
            g2.drawImage(image, bounds.x, bounds.y, bounds.width, bounds.height, null);
        }
    }
}
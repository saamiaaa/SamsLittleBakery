package com.samsbakery.model;

import java.awt.Graphics2D;
import java.awt.Rectangle;

// ABSTRACTION: Base class for all visible objects in the bakery scene
public abstract class Entity {
    protected double x;
    protected double y;
    protected int width;
    protected int height;

    public Entity(double x, double y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public abstract void update(double time);
    public abstract void draw(Graphics2D g2);

    public Rectangle getBounds() {
        return new Rectangle((int) x, (int) y, width, height);
    }

    public double getX() { return x; }
    public double getY() { return y; }
}
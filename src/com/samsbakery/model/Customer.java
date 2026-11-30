package com.samsbakery.model;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// INHERITANCE & ABSTRACTION: Base class for RegularCustomer and VipCustomer
public abstract class Customer extends Entity {
    public enum State { WALKING_IN, WAITING_IN_QUEUE, ORDERING, LEAVING_HAPPY, LEAVING_SAD }

    protected State state;
    protected double targetX;
    protected int queueSlot;
    protected double walkSpeed;
    protected List<BakeryItem> remainingOrder;
    protected int totalOrderValue;

    protected BufferedImage sprite;
    protected String customerTitle;
    protected double walkCycle;
    protected double bobOffset;
    protected double walkTilt;

    public static final int GROUND_Y = 786;
    public static final int TARGET_VISIBLE_HEIGHT = 212;

    public Customer(String imagePath, String customerTitle, double startX, int queueSlot, double walkSpeedPerSec) {
        super(startX, GROUND_Y - TARGET_VISIBLE_HEIGHT, 145, TARGET_VISIBLE_HEIGHT);
        this.customerTitle = customerTitle;
        this.queueSlot = queueSlot;
        this.targetX = calculateSlotX(queueSlot);
        this.walkSpeed = walkSpeedPerSec;
        this.state = State.WALKING_IN;
        this.remainingOrder = new ArrayList<>();

        loadAndTrimSprite(imagePath);
        generateOrder();
        recalculateOrderValue();
    }

    protected void recalculateOrderValue() {
        totalOrderValue = 0;
        for (BakeryItem item : remainingOrder) {
            totalOrderValue += item.getPrice();
        }
    }

    private void loadAndTrimSprite(String path) {
        try {
            BufferedImage raw = ImageIO.read(new File(path));
            if (raw != null) {
                int minX = raw.getWidth(), minY = raw.getHeight(), maxX = 0, maxY = 0;
                for (int py = 0; py < raw.getHeight(); py++) {
                    for (int px = 0; px < raw.getWidth(); px++) {
                        int alpha = (raw.getRGB(px, py) >> 24) & 0xff;
                        if (alpha > 15) {
                            if (px < minX) minX = px;
                            if (px > maxX) maxX = px;
                            if (py < minY) minY = py;
                            if (py > maxY) maxY = py;
                        }
                    }
                }

                if (maxX >= minX && maxY >= minY) {
                    this.sprite = raw.getSubimage(minX, minY, (maxX - minX) + 1, (maxY - minY) + 1);
                } else {
                    this.sprite = raw;
                }

                double aspect = (double) sprite.getWidth() / sprite.getHeight();
                this.height = TARGET_VISIBLE_HEIGHT;
                this.width = (int) Math.round(TARGET_VISIBLE_HEIGHT * aspect);
                this.y = GROUND_Y - this.height;
            }
        } catch (IOException e) {
            System.err.println("Could not load customer sprite: " + path);
        }
    }

    public static double calculateSlotX(int slot) {
        return 435.0 - (slot * 115.0);
    }

    public void advanceQueueSlot(int newSlot) {
        this.queueSlot = newSlot;
        this.targetX = calculateSlotX(newSlot);
        if (state == State.WAITING_IN_QUEUE || state == State.WALKING_IN) {
            this.state = State.WALKING_IN;
        }
    }

    // POLYMORPHISM: Overridden by RegularCustomer and VipCustomer
    protected abstract void generateOrder();
    public abstract int calculateTip();

    // Optional hooks overridden by VipCustomer for crown & patience timer
    protected void drawHeadAccessory(Graphics2D g2, int centerX, int topHeadY) {}
    protected double getPatienceRatio() { return -1.0; } // -1 means no patience bar

    public List<BakeryItem> getRemainingOrder() { return remainingOrder; }
    public int getTotalOrderValue() { return totalOrderValue; }
    public State getState() { return state; }
    public int getQueueSlot() { return queueSlot; }

    // Delivers a single item (by drag-and-drop or click): returns true if it matched an ordered item
    public boolean deliverItem(BakeryItem item) {
        if (state != State.ORDERING) return false;
        for (int i = 0; i < remainingOrder.size(); i++) {
            if (remainingOrder.get(i).getType() == item.getType()) {
                remainingOrder.remove(i);
                return true;
            }
        }
        return false;
    }

    public boolean isOrderComplete() {
        return remainingOrder.isEmpty();
    }

    // Generous drop hitbox covering both the customer and their speech bubble
    public Rectangle getDropZoneBounds() {
        return new Rectangle((int) x - 25, (int) y - 105, width + 50, height + 105);
    }

    public void leaveStore(boolean happy) {
        this.state = happy ? State.LEAVING_HAPPY : State.LEAVING_SAD;
    }

    public boolean isOffScreen() {
        return x > 1080;
    }

    public void updateWithDelta(double dt, double totalTime) {
        if (state == State.WALKING_IN) {
            double distRemaining = targetX - x;
            double speedFactor = (distRemaining < 55.0) ? Math.max(0.35, distRemaining / 55.0) : 1.0;
            x += walkSpeed * speedFactor * dt;

            walkCycle += dt * 11.0 * speedFactor;
            bobOffset = Math.abs(Math.sin(walkCycle)) * 5.0 * speedFactor;
            walkTilt = Math.sin(walkCycle) * 0.035 * speedFactor;

            if (x >= targetX - 0.5) {
                x = targetX;
                bobOffset = 0;
                walkTilt = 0;
                state = (queueSlot == 0) ? State.ORDERING : State.WAITING_IN_QUEUE;
            }
        } else if (state == State.WAITING_IN_QUEUE || state == State.ORDERING) {
            bobOffset = Math.sin(totalTime * 2.4) * 1.4;
            walkTilt = 0;
        } else {
            x += (walkSpeed * 1.35) * dt;
            walkCycle += dt * 13.0;
            bobOffset = Math.abs(Math.sin(walkCycle)) * 5.5;
            walkTilt = Math.sin(walkCycle) * 0.04;
        }
    }

    @Override
    public void update(double time) {
        updateWithDelta(0.016, time);
    }

    @Override
    public void draw(Graphics2D g2) {
        double drawX = x;
        double drawY = y - bobOffset;

        // 1. Cobblestone ground shadow
        g2.setColor(new Color(45, 25, 15, 80));
        g2.fillOval((int) Math.round(drawX + width / 6.0), GROUND_Y - 8, (width * 2) / 3, 14);

        // 2. Customer sprite
        if (sprite != null) {
            AffineTransform old = g2.getTransform();
            g2.translate(drawX + width / 2.0, drawY + height / 2.0);
            g2.rotate(walkTilt);
            g2.drawImage(sprite, -width / 2, -height / 2, width, height, null);
            g2.setTransform(old);
        }

        int centerX = (int) Math.round(drawX + width / 2.0);
        int topHeadY = (int) Math.round(drawY);

        // 3. Polymorphic head accessory (e.g., VIP Golden Crown!)
        drawHeadAccessory(g2, centerX, topHeadY);

        // 4. Order speech bubble (shifted slightly higher if wearing a crown)
        int bubbleAnchorY = (getPatienceRatio() >= 0) ? topHeadY - 24 : topHeadY - 8;
        if (state == State.ORDERING) {
            drawOrderBubble(g2, centerX, bubbleAnchorY);
        } else if (state == State.LEAVING_HAPPY) {
            drawReactionBadge(g2, centerX, bubbleAnchorY, "♥", new Color(224, 88, 102));
        } else if (state == State.LEAVING_SAD) {
            drawReactionBadge(g2, centerX, bubbleAnchorY, "?", new Color(138, 92, 68));
        }
    }

    private void drawOrderBubble(Graphics2D g2, int centerX, int bottomY) {
        int itemCount = Math.max(1, remainingOrder.size());
        int bubbleW = Math.max(108, itemCount * 56 + 26);
        int bubbleH = 76;
        int bx = centerX - bubbleW / 2;
        int by = bottomY - bubbleH;

        g2.setColor(new Color(45, 25, 15, 75));
        g2.fillRoundRect(bx - 2, by + 3, bubbleW + 4, bubbleH + 4, 16, 16);

        g2.setColor(new Color(88, 52, 34));
        g2.fillRoundRect(bx - 3, by - 3, bubbleW + 6, bubbleH + 6, 16, 16);

        g2.setColor(new Color(252, 246, 234));
        g2.fillRoundRect(bx, by, bubbleW, bubbleH, 12, 12);

        int[] tx = {centerX - 8, centerX + 8, centerX};
        int[] ty = {by + bubbleH, by + bubbleH, by + bubbleH + 10};
        g2.fillPolygon(tx, ty, 3);
        g2.setColor(new Color(88, 52, 34));
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(centerX - 8, by + bubbleH + 1, centerX, by + bubbleH + 10);
        g2.drawLine(centerX + 8, by + bubbleH + 1, centerX, by + bubbleH + 10);

        // Patience Timer Bar above the speech bubble (for VIP Customers!)
        double patience = getPatienceRatio();
        if (patience >= 0) {
            int barW = bubbleW - 12;
            int barH = 9;
            int barX = bx + 6;
            int barY = by - 16;

            g2.setColor(new Color(78, 44, 28));
            g2.fillRoundRect(barX - 2, barY - 2, barW + 4, barH + 4, 8, 8);
            g2.setColor(new Color(235, 222, 198));
            g2.fillRoundRect(barX, barY, barW, barH, 6, 6);

            Color fill = (patience > 0.5) ? new Color(114, 178, 92)
                       : (patience > 0.25) ? new Color(238, 178, 62)
                       : new Color(218, 84, 78);
            g2.setColor(fill);
            g2.fillRoundRect(barX, barY, Math.max(4, (int) (barW * patience)), barH, 6, 6);
        }

        // Remaining ordered items inside the bubble
        int startX = bx + (bubbleW - (remainingOrder.size() * 54)) / 2 + 27;
        for (int i = 0; i < remainingOrder.size(); i++) {
            BakeryItem item = remainingOrder.get(i);
            int iconX = startX + i * 54;
            item.drawIcon(g2, iconX, by + 30, 40);

            g2.setColor(new Color(95, 58, 38));
            g2.setFont(new Font("Arial", Font.BOLD, 10));
            String shortName = item.getName();
            int nw = g2.getFontMetrics().stringWidth(shortName);
            g2.drawString(shortName, iconX - nw / 2, by + 64);
        }
    }

    private void drawReactionBadge(Graphics2D g2, int centerX, int bottomY, String symbol, Color color) {
        g2.setColor(new Color(252, 246, 234));
        g2.fillOval(centerX - 18, bottomY - 38, 36, 36);
        g2.setColor(new Color(88, 52, 34));
        g2.drawOval(centerX - 18, bottomY - 38, 36, 36);

        g2.setColor(color);
        g2.setFont(new Font("Arial", Font.BOLD, 20));
        int sw = g2.getFontMetrics().stringWidth(symbol);
        g2.drawString(symbol, centerX - sw / 2, bottomY - 13);
    }
}
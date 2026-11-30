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
    public enum State { WALKING_IN, WAITING_IN_QUEUE, ORDERING, LEAVING_HAPPY, LEAVING_SAD, LEAVING_ANGRY }

    protected State state;
    protected double targetX;
    protected int queueSlot;
    protected double walkSpeed;
    protected List<BakeryItem> order;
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
        this.order = new ArrayList<>();

        loadAndTrimSprite(imagePath);
        generateOrder();
        recalculateOrderValue();
    }

    protected void recalculateOrderValue() {
        totalOrderValue = 0;
        for (BakeryItem item : order) {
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

    protected void drawHeadAccessory(Graphics2D g2, int centerX, int topHeadY) {}
    protected double getPatienceRatio() { return -1.0; }

    public List<BakeryItem> getOrder() { return order; }
    public int getTotalOrderValue() { return totalOrderValue; }
    public State getState() { return state; }
    public int getQueueSlot() { return queueSlot; }

    // Checks if a packed ShoppingBag contains the exact pastries requested (any order)
    public boolean matchesBag(List<BakeryItem> bagItems) {
        if (order.size() != bagItems.size()) return false;
        List<BakeryItem.ItemType> needed = new ArrayList<>();
        for (BakeryItem item : order) {
            needed.add(item.getType());
        }
        for (BakeryItem packed : bagItems) {
            if (!needed.remove(packed.getType())) {
                return false;
            }
        }
        return needed.isEmpty();
    }

    public Rectangle getDropZoneBounds() {
        return new Rectangle((int) x - 30, (int) y - 110, width + 60, height + 110);
    }

    public void leaveHappy() {
        this.state = State.LEAVING_HAPPY;
    }

    public void leaveSad() {
        this.state = State.LEAVING_SAD;
    }

    public void leaveAngry() {
        this.state = State.LEAVING_ANGRY;
    }

    public boolean isLeaving() {
        return state == State.LEAVING_HAPPY || state == State.LEAVING_SAD || state == State.LEAVING_ANGRY;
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
            // Walks faster if angry!
            double exitMultiplier = (state == State.LEAVING_ANGRY) ? 1.65 : 1.3;
            x += (walkSpeed * exitMultiplier) * dt;
            walkCycle += dt * 13.5;
            bobOffset = Math.abs(Math.sin(walkCycle)) * 5.5;
            walkTilt = Math.sin(walkCycle) * 0.045;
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

        // 3. Polymorphic head accessory (VIP Crown)
        drawHeadAccessory(g2, centerX, topHeadY);

        // 4. Order speech bubble or exit reaction dialog box
        int bubbleAnchorY = (getPatienceRatio() >= 0) ? topHeadY - 24 : topHeadY - 8;
        if (state == State.ORDERING) {
            drawOrderBubble(g2, centerX, bubbleAnchorY);
        } else if (state == State.LEAVING_HAPPY) {
            drawReactionBubble(g2, centerX, bubbleAnchorY, "♥", new Color(224, 88, 102));
        } else if (state == State.LEAVING_SAD) {
            drawReactionBubble(g2, centerX, bubbleAnchorY, "?", new Color(138, 92, 68));
        } else if (state == State.LEAVING_ANGRY) {
            drawAngryBubble(g2, centerX, bubbleAnchorY);
        }
    }

    private void drawOrderBubble(Graphics2D g2, int centerX, int bottomY) {
        int itemCount = Math.max(1, order.size());
        int bubbleW = Math.max(108, itemCount * 56 + 26);
        int bubbleH = 76;
        int bx = centerX - bubbleW / 2;
        int by = bottomY - bubbleH;

        drawSpeechBubbleFrame(g2, centerX, bx, by, bubbleW, bubbleH, new Color(252, 246, 234));

        // Patience Timer Bar above the speech bubble (for VIP Customers!)
        double patience = getPatienceRatio();
        if (patience >= 0) {
            int barW = bubbleW - 10;
            int barH = 10;
            int barX = bx + 5;
            int barY = by - 17;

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

        // Ordered pastry icons inside the speech bubble
        int startX = bx + (bubbleW - (order.size() * 54)) / 2 + 27;
        for (int i = 0; i < order.size(); i++) {
            BakeryItem item = order.get(i);
            int iconX = startX + i * 54;
            item.drawIcon(g2, iconX, by + 30, 40);

            g2.setColor(new Color(95, 58, 38));
            g2.setFont(new Font("Arial", Font.BOLD, 10));
            String shortName = item.getName();
            int nw = g2.getFontMetrics().stringWidth(shortName);
            g2.drawString(shortName, iconX - nw / 2, by + 64);
        }
    }

    private void drawReactionBubble(Graphics2D g2, int centerX, int bottomY, String symbol, Color color) {
        int bw = 54;
        int bh = 46;
        int bx = centerX - bw / 2;
        int by = bottomY - bh;
        drawSpeechBubbleFrame(g2, centerX, bx, by, bw, bh, new Color(252, 246, 234));

        g2.setColor(color);
        g2.setFont(new Font("Arial", Font.BOLD, 22));
        int sw = g2.getFontMetrics().stringWidth(symbol);
        g2.drawString(symbol, centerX - sw / 2, by + 31);
    }

    // Distinct angry dialog box with furrowed eyebrows & red tint when VIP times out or gets wrong bag!
    private void drawAngryBubble(Graphics2D g2, int centerX, int bottomY) {
        int bw = 64;
        int bh = 52;
        int bx = centerX - bw / 2;
        int by = bottomY - bh;
        drawSpeechBubbleFrame(g2, centerX, bx, by, bw, bh, new Color(255, 224, 220));

        // Cute angry pixel face inside the dialog box (> < + frown)
        g2.setColor(new Color(204, 58, 52));
        g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        // Furrowed angry eyebrows
        g2.drawLine(centerX - 14, by + 15, centerX - 4, by + 20);
        g2.drawLine(centerX + 14, by + 15, centerX + 4, by + 20);

        // Eyes
        g2.fillOval(centerX - 11, by + 21, 5, 5);
        g2.fillOval(centerX + 6, by + 21, 5, 5);

        // Angry frown mouth
        g2.drawArc(centerX - 8, by + 32, 16, 10, 20, 140);
    }

    private void drawSpeechBubbleFrame(Graphics2D g2, int centerX, int bx, int by, int bw, int bh, Color fill) {
        g2.setColor(new Color(45, 25, 15, 75));
        g2.fillRoundRect(bx - 2, by + 3, bw + 4, bh + 4, 16, 16);

        g2.setColor(new Color(88, 52, 34));
        g2.fillRoundRect(bx - 3, by - 3, bw + 6, bh + 6, 16, 16);

        g2.setColor(fill);
        g2.fillRoundRect(bx, by, bw, bh, 12, 12);

        int[] tx = {centerX - 7, centerX + 7, centerX};
        int[] ty = {by + bh, by + bh, by + bh + 9};
        g2.fillPolygon(tx, ty, 3);
        g2.setColor(new Color(88, 52, 34));
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(centerX - 7, by + bh + 1, centerX, by + bh + 9);
        g2.drawLine(centerX + 7, by + bh + 1, centerX, by + bh + 9);
    }
}
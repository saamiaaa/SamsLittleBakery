package com.samsbakery.model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;

// INHERITANCE & POLYMORPHISM: VIP Guest wearing a golden crown, ordering 2-3 items with Patience Bar & +$3 tip!
public class VipCustomer extends Customer {
    private static final String[] VIP_SPRITES = {
        "assets/cust_businessman.png",
        "assets/cust_adventurer.png",
        "assets/cust_painter.png"
    };

    private final double maxPatienceSeconds;
    private double remainingPatienceSeconds;

    public VipCustomer(int sequenceIndex, int queueSlot, int day) {
        super(
            VIP_SPRITES[sequenceIndex % VIP_SPRITES.length],
            "VIP Guest",
            -145 - (queueSlot * 120),
            queueSlot,
            (day == 1) ? 195.0 : 235.0
        );
        this.maxPatienceSeconds = Math.max(12.0, 18.0 - (day - 1) * 1.5);
        this.remainingPatienceSeconds = maxPatienceSeconds;

        this.remainingOrder.clear();
        generateOrder();
        recalculateOrderValue();
    }

    @Override
    protected void generateOrder() {
        Random rand = new Random();
        BakeryItem.ItemType[] menu = BakeryItem.ItemType.values();
        int count = 2 + rand.nextInt(2); // Orders 2 or 3 items
        for (int i = 0; i < count; i++) {
            remainingOrder.add(new BakeryItem(menu[rand.nextInt(menu.length)]));
        }
    }

    @Override
    public void updateWithDelta(double dt, double totalTime) {
        super.updateWithDelta(dt, totalTime);

        // Patience counts down once the VIP reaches the counter to order!
        if (state == State.ORDERING) {
            remainingPatienceSeconds -= dt;
            if (remainingPatienceSeconds <= 0) {
                remainingPatienceSeconds = 0;
                leaveStore(false);
            }
        }
    }

    @Override
    protected double getPatienceRatio() {
        return Math.max(0.0, remainingPatienceSeconds / maxPatienceSeconds);
    }

    @Override
    public int calculateTip() {
        // Double tip (+$3) when served before patience runs out!
        return (remainingPatienceSeconds > 0) ? 3 : 0;
    }

    @Override
    protected void drawHeadAccessory(Graphics2D g2, int centerX, int topHeadY) {
        // Cute pixel-art golden crown floating right above the VIP's head
        int cw = 28;
        int ch = 16;
        int cx = centerX - cw / 2;
        int cy = topHeadY - 12;

        int[] px = {cx, cx, cx + 7, cx + 14, cx + 21, cx + cw, cx + cw};
        int[] py = {cy + ch, cy + 4, cy + 10, cy, cy + 10, cy + 4, cy + ch};

        g2.setColor(new Color(248, 198, 58));
        g2.fillPolygon(px, py, 7);

        g2.setColor(new Color(128, 78, 22));
        g2.setStroke(new BasicStroke(1.8f));
        g2.drawPolygon(px, py, 7);

        // Tiny ruby gem in the center of the crown
        g2.setColor(new Color(224, 72, 86));
        g2.fillOval(centerX - 2, cy + 9, 5, 5);
    }
}
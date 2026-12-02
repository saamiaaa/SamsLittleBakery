package com.samsbakery.model;

import com.samsbakery.ui.SoundManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;

// INHERITANCE & POLYMORPHISM: VIP Guest with Crown, 32s Patience Bar, Angry Exit on timeout & +$3 bonus tip!
public class VipCustomer extends Customer {
    private static final String[] VIP_SPRITES = {
        "assets/cust_businessman.png",
        "assets/cust_adventurer.png",
        "assets/cust_painter.png"
    };

    private final double maxPatienceSeconds;
    private double remainingPatienceSeconds;
    private boolean patienceExpiredHandled = false;

    public VipCustomer(int sequenceIndex, int queueSlot, int day) {
        super(
            VIP_SPRITES[sequenceIndex % VIP_SPRITES.length],
            "VIP Guest",
            -145 - (queueSlot * 120),
            queueSlot,
            (day <= 2) ? 175.0 : 215.0
        );
        this.maxPatienceSeconds = Math.max(18.0, 32.0 - (day - 1) * 2.0);
        this.remainingPatienceSeconds = maxPatienceSeconds;

        this.order.clear();
        generateOrder();
        recalculateOrderValue();
    }

    @Override
    protected void generateOrder() {
        Random rand = new Random();
        BakeryItem.ItemType[] menu = BakeryItem.ItemType.values();
        int count = 2 + rand.nextInt(2);
        for (int i = 0; i < count; i++) {
            order.add(new BakeryItem(menu[rand.nextInt(menu.length)]));
        }
    }

    public void tickPatienceOnly(double dt) {
        if (state == State.ORDERING && !patienceExpiredHandled) {
            remainingPatienceSeconds -= dt;
            if (remainingPatienceSeconds <= 0) {
                remainingPatienceSeconds = 0;
                patienceExpiredHandled = true;
                leaveAngry();
                SoundManager.playBuzzSound();
            }
        }
    }

    @Override
    public void updateWithDelta(double dt, double totalTime) {
        super.updateWithDelta(dt, totalTime);
        if (state == State.ORDERING) {
            tickPatienceOnly(dt);
        }
    }

    @Override
    public boolean isPatienceExpired() {
        return patienceExpiredHandled || (state == State.ORDERING && remainingPatienceSeconds <= 0);
    }

    @Override
    public double getPatienceRatio() {
        return Math.max(0.0, remainingPatienceSeconds / maxPatienceSeconds);
    }

    @Override
    public int calculateTip() {
        return (remainingPatienceSeconds > 0) ? 3 : 0;
    }

    @Override
    protected void drawHeadAccessory(Graphics2D g2, int centerX, int topHeadY) {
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

        g2.setColor(new Color(224, 72, 86));
        g2.fillOval(centerX - 2, cy + 9, 5, 5);
    }
}
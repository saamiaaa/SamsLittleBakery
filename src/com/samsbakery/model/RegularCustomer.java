package com.samsbakery.model;

import java.util.Random;

// INHERITANCE & POLYMORPHISM: Standard customer ordering 1-2 items with +$1 tip
public class RegularCustomer extends Customer {
    private static final String[] CUSTOMER_SPRITES = {
        "assets/cust_schoolgirl.png",
        "assets/cust_businessman.png",
        "assets/cust_elderly.png",
        "assets/cust_painter.png",
        "assets/cust_adventurer.png"
    };

    private static final String[] CUSTOMER_TITLES = {
        "Schoolgirl", "Businessman", "Elderly Guest", "Painter", "Adventurer"
    };

    private final int orderItemCount;

    public RegularCustomer(int sequenceIndex, int queueSlot, int day) {
        super(
            CUSTOMER_SPRITES[sequenceIndex % CUSTOMER_SPRITES.length],
            CUSTOMER_TITLES[sequenceIndex % CUSTOMER_TITLES.length],
            -145 - (queueSlot * 120),
            queueSlot,
            (day == 1) ? 165.0 : 210.0
        );
        this.orderItemCount = (sequenceIndex % 2 == 0) ? 1 : 2;
        this.remainingOrder.clear();
        generateOrder();
        recalculateOrderValue();
    }

    @Override
    protected void generateOrder() {
        Random rand = new Random();
        BakeryItem.ItemType[] menu = BakeryItem.ItemType.values();
        int count = (orderItemCount > 0) ? orderItemCount : 1;
        for (int i = 0; i < count; i++) {
            remainingOrder.add(new BakeryItem(menu[rand.nextInt(menu.length)]));
        }
    }

    @Override
    public int calculateTip() {
        return 1;
    }
}
package com.samsbakery.model;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

// ENCAPSULATION: Exposes all 19 bakery sprites as distinct items in the scrollable tray
public class BakeryItem {
    public enum ItemType {
        CROISSANT("Croissant", 3, "assets/croissant.png"),

        CUPCAKE("Cupcake", 4, "assets/cupcake.png"),
        CUPCAKE_1("Cupcake", 4, "assets/cupcake_1.png"),
        CUPCAKE_2("Cupcake", 4, "assets/cupcake_2.png"),
        CUPCAKE_3("Cupcake", 4, "assets/cupcake_3.png"),
        CUPCAKE_4("Cupcake", 4, "assets/cupcake_4.png"),

        BREAD("Bread", 3, "assets/bread.png"),
        BREAD_1("Bread", 3, "assets/bread_1.png"),
        BREAD_2("Bread", 3, "assets/bread_2.png"),
        BREAD_3("Bread", 3, "assets/bread_3.png"),

        COOKIE("Cookie", 2, "assets/cookie.png"),
        COOKIE_1("Cookie", 2, "assets/cookie_1.png"),
        COOKIE_2("Cookie", 2, "assets/cookie_2.png"),

        DONUT("Donut", 3, "assets/donut.png"),
        EGG_SANDWICH("Sandwich", 5, "assets/egg_sandwich.png"),
        PASTRY("Pastry", 4, "assets/pastry.png"),
        PASTRY_1("Pastry", 4, "assets/pastry_1.png"),
        PIE("Pie", 5, "assets/pie.png"),
        PRETZEL("Pretzel", 3, "assets/pretzel.png");

        private final String displayName;
        private final int price;
        private final String imagePath;

        ItemType(String displayName, int price, String imagePath) {
            this.displayName = displayName;
            this.price = price;
            this.imagePath = imagePath;
        }

        public String getDisplayName() { return displayName; }
        public int getPrice() { return price; }
        public String getImagePath() { return imagePath; }
    }

    private static final Map<ItemType, BufferedImage> SPRITE_CACHE = new EnumMap<>(ItemType.class);
    private final ItemType type;

    public BakeryItem(ItemType type) {
        this.type = type;
        ensureSpritesLoaded();
    }

    public static void ensureSpritesLoaded() {
        if (!SPRITE_CACHE.isEmpty()) return;
        for (ItemType item : ItemType.values()) {
            try {
                SPRITE_CACHE.put(item, ImageIO.read(new File(item.getImagePath())));
            } catch (IOException e) {
                System.err.println("Could not load item sprite: " + item.getImagePath());
            }
        }
    }

    public ItemType getType() { return type; }
    public String getName() { return type.getDisplayName(); }
    public int getPrice() { return type.getPrice(); }

    public BufferedImage getSprite() {
        ensureSpritesLoaded();
        return SPRITE_CACHE.get(type);
    }

    // Draws this pastry preserving its natural aspect ratio centered at (cx, cy)
    public void drawIcon(Graphics2D g2, int cx, int cy, int maxSize) {
        BufferedImage img = getSprite();
        if (img == null) return;
        double scale = (double) maxSize / Math.max(img.getWidth(), img.getHeight());
        int drawW = (int) Math.round(img.getWidth() * scale);
        int drawH = (int) Math.round(img.getHeight() * scale);
        g2.drawImage(img, cx - drawW / 2, cy - drawH / 2, drawW, drawH, null);
    }
}
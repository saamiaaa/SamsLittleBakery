package com.samsbakery.model;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

// ENCAPSULATION: Maps menu items to all your custom pastry PNG sprites & chalkboard prices
public class BakeryItem {
    public enum ItemType {
        CROISSANT("Croissant", 3, new String[]{"assets/croissant.png"}),
        CUPCAKE("Cupcake", 4, new String[]{
            "assets/cupcake.png",
            "assets/cupcake_1.png",
            "assets/cupcake_2.png",
            "assets/cupcake_3.png"
        }),
        BREAD("Bread", 3, new String[]{
            "assets/bread.png",
            "assets/bread_1.png"
        }),
        COOKIE("Cookie", 2, new String[]{"assets/cookie.png"});

        private final String displayName;
        private final int price;
        private final String[] imagePaths;

        ItemType(String displayName, int price, String[] imagePaths) {
            this.displayName = displayName;
            this.price = price;
            this.imagePaths = imagePaths;
        }

        public String getDisplayName() { return displayName; }
        public int getPrice() { return price; }
        public String[] getImagePaths() { return imagePaths; }
    }

    private static final Map<ItemType, List<BufferedImage>> SPRITE_VARIANTS = new EnumMap<>(ItemType.class);
    private static final Random RAND = new Random();

    private final ItemType type;
    private final int variantIndex;

    public BakeryItem(ItemType type) {
        this.type = type;
        ensureSpritesLoaded();
        List<BufferedImage> list = SPRITE_VARIANTS.get(type);
        this.variantIndex = (list != null && !list.isEmpty()) ? RAND.nextInt(list.size()) : 0;
    }

    public static void ensureSpritesLoaded() {
        if (!SPRITE_VARIANTS.isEmpty()) return;
        for (ItemType item : ItemType.values()) {
            List<BufferedImage> images = new ArrayList<>();
            for (String path : item.getImagePaths()) {
                try {
                    images.add(ImageIO.read(new File(path)));
                } catch (IOException e) {
                    System.err.println("Could not load item sprite: " + path);
                }
            }
            SPRITE_VARIANTS.put(item, images);
        }
    }

    public ItemType getType() { return type; }
    public String getName() { return type.getDisplayName(); }
    public int getPrice() { return type.getPrice(); }

    public BufferedImage getSprite() {
        ensureSpritesLoaded();
        List<BufferedImage> list = SPRITE_VARIANTS.get(type);
        if (list == null || list.isEmpty()) return null;
        return list.get(variantIndex % list.size());
    }

    // Draws this specific item variant preserving its natural aspect ratio centered at (cx, cy)
    public void drawIcon(Graphics2D g2, int cx, int cy, int maxSize) {
        drawSpriteCentered(g2, getSprite(), cx, cy, maxSize);
    }

    // Draws the default icon (variant 0) for UI tray slots
    public static void drawDefaultIcon(Graphics2D g2, ItemType type, int cx, int cy, int maxSize) {
        ensureSpritesLoaded();
        List<BufferedImage> list = SPRITE_VARIANTS.get(type);
        if (list != null && !list.isEmpty()) {
            drawSpriteCentered(g2, list.get(0), cx, cy, maxSize);
        }
    }

    private static void drawSpriteCentered(Graphics2D g2, BufferedImage img, int cx, int cy, int maxSize) {
        if (img == null) return;
        double scale = (double) maxSize / Math.max(img.getWidth(), img.getHeight());
        int drawW = (int) Math.round(img.getWidth() * scale);
        int drawH = (int) Math.round(img.getHeight() * scale);
        g2.drawImage(img, cx - drawW / 2, cy - drawH / 2, drawW, drawH, null);
    }
}
package com.samsbakery.model;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.EnumMap;
import java.util.Map;

// ENCAPSULATION: Auto-trims ingredient sprites cleanly and maps recipes for all 19 bakery items
public class IngredientItem {
    public enum Type {
        // Sheet 1 (3x3)
        FLOUR("Flour", "flour.png", 1, 0, 0),
        DOUGH("Dough", "dough.png", 1, 0, 1),
        BATTER("Batter", "batter.png", 1, 0, 2),
        STRAWBERRY_FROSTING("Berry Icing", "strawberry_frosting.png", 1, 1, 0),
        CHOCOLATE_GLAZE("Choco Glaze", "chocolate_glaze.png", 1, 1, 1),
        HONEY_BUTTER("Butter/Honey", "honey_butter.png", 1, 1, 2),
        STRAWBERRIES("Berries", "strawberries.png", 1, 2, 0),
        SAVORY_FILLING("Egg & Ham", "savory_filling.png", 1, 2, 1),
        SUGAR_CINNAMON("Sugar/Spice", "sugar_cinnamon.png", 1, 2, 2),

        // Sheet 2 (4x4)
        MILK("Milk", "milk.png", 2, 0, 0),
        EGGS("Eggs", "eggs.png", 2, 0, 1),
        CREAM("Cream", "cream.png", 2, 0, 2),
        VANILLA("Vanilla", "vanilla.png", 2, 1, 1),
        CHOC_CHIPS("Choc Chips", "choc_chips.png", 2, 1, 2),
        JAM("Berry Jam", "jam.png", 2, 1, 3),
        CHEESE("Cheese", "cheese.png", 2, 2, 2),
        HERBS("Fresh Herbs", "herbs.png", 2, 3, 1);

        public final String displayName;
        public final String individualFileName;
        public final int sheetIndex;
        public final int row;
        public final int col;

        Type(String displayName, String individualFileName, int sheetIndex, int row, int col) {
            this.displayName = displayName;
            this.individualFileName = individualFileName;
            this.sheetIndex = sheetIndex;
            this.row = row;
            this.col = col;
        }
    }

    public static class Recipe {
        public final Type base;
        public final Type mixer;
        public final Type topping;

        public Recipe(Type base, Type mixer, Type topping) {
            this.base = base;
            this.mixer = mixer;
            this.topping = topping;
        }
    }

    private static final Map<Type, BufferedImage> SPRITES = new EnumMap<>(Type.class);
    private static BufferedImage ashSprite;
    private static boolean loaded = false;

    private final Type type;

    public IngredientItem(Type type) {
        this.type = type;
        ensureSpritesLoaded();
    }

    public Type getType() {
        return type;
    }

    public String getName() {
        return type.displayName;
    }

    public static void ensureSpritesLoaded() {
        if (loaded) return;
        loaded = true;
        try {
            BufferedImage sheet1 = loadIfExists("assets/ingredients_sheet.png");
            BufferedImage sheet2 = loadIfExists("assets/ingredients_sheet_2.png");

            for (Type t : Type.values()) {
                // 1. Check if user saved an individual file in assets/ingredients/ first
                BufferedImage individual = loadIfExists("assets/ingredients/" + t.individualFileName);
                if (individual != null) {
                    SPRITES.put(t, stripWhiteAndTrim(individual));
                    continue;
                }

                // 2. Otherwise slice generously from sprite sheet & auto-trim to exact icon bounds
                if (t.sheetIndex == 1 && sheet1 != null) {
                    SPRITES.put(t, sliceGenerousAndTrim(sheet1, 3, 3, t.row, t.col));
                } else if (t.sheetIndex == 2 && sheet2 != null) {
                    SPRITES.put(t, sliceGenerousAndTrim(sheet2, 4, 4, t.row, t.col));
                }
            }

            if (sheet2 != null) {
                ashSprite = sliceGenerousAndTrim(sheet2, 4, 4, 3, 0);
            }
        } catch (Exception e) {
            System.err.println("Could not load ingredient sprites: " + e.getMessage());
        }
    }

    private static BufferedImage loadIfExists(String path) {
        try {
            File f = new File(path);
            if (f.exists()) return ImageIO.read(f);
        } catch (Exception ignored) {}
        return null;
    }

    // Expands sample window slightly so offset icons aren't clipped, then trims transparent borders
    private static BufferedImage sliceGenerousAndTrim(BufferedImage sheet, int rows, int cols, int r, int c) {
        int cellW = sheet.getWidth() / cols;
        int cellH = sheet.getHeight() / rows;

        // Small inward inset on shared borders to avoid neighbor bleed, except outer edges
        int insetX = cellW / 14;
        int insetY = cellH / 14;

        int x = Math.max(0, c * cellW + (c == 0 ? 0 : insetX));
        int y = Math.max(0, r * cellH + (r == 0 ? 0 : insetY));
        int right = Math.min(sheet.getWidth(), (c + 1) * cellW - (c == cols - 1 ? 0 : insetX));
        int bottom = Math.min(sheet.getHeight(), (r + 1) * cellH - (r == rows - 1 ? 0 : insetY));

        BufferedImage sub = sheet.getSubimage(x, y, Math.max(1, right - x), Math.max(1, bottom - y));
        return stripWhiteAndTrim(sub);
    }

    private static BufferedImage stripWhiteAndTrim(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage transparent = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        int minX = w, minY = h, maxX = -1, maxY = -1;

        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                int argb = src.getRGB(px, py);
                int alpha = (argb >> 24) & 0xFF;
                int red = (argb >> 16) & 0xFF;
                int green = (argb >> 8) & 0xFF;
                int blue = argb & 0xFF;

                // Treat near-white pixels as transparent background
                if (alpha < 20 || (red > 238 && green > 238 && blue > 238)) {
                    transparent.setRGB(px, py, 0x00000000);
                } else {
                    transparent.setRGB(px, py, argb);
                    if (px < minX) minX = px;
                    if (px > maxX) maxX = px;
                    if (py < minY) minY = py;
                    if (py > maxY) maxY = py;
                }
            }
        }

        if (maxX >= minX && maxY >= minY) {
            return transparent.getSubimage(minX, minY, (maxX - minX) + 1, (maxY - minY) + 1);
        }
        return transparent;
    }

    public void drawIcon(Graphics2D g2, int centerX, int centerY, int size) {
        ensureSpritesLoaded();
        BufferedImage img = SPRITES.get(type);
        if (img != null) {
            double scale = (double) size / Math.max(img.getWidth(), img.getHeight());
            int dw = Math.max(1, (int) Math.round(img.getWidth() * scale));
            int dh = Math.max(1, (int) Math.round(img.getHeight() * scale));
            g2.drawImage(img, centerX - dw / 2, centerY - dh / 2, dw, dh, null);
        } else {
            g2.setColor(new Color(224, 184, 128));
            g2.fillOval(centerX - size / 2, centerY - size / 2, size, size);
            g2.setColor(new Color(88, 52, 34));
            g2.setFont(new Font("Arial", Font.BOLD, 10));
            g2.drawString(type.displayName, centerX - 18, centerY + 4);
        }
    }

    public static void drawAshIcon(Graphics2D g2, int centerX, int centerY, int size) {
        ensureSpritesLoaded();
        if (ashSprite != null) {
            double scale = (double) size / Math.max(ashSprite.getWidth(), ashSprite.getHeight());
            int dw = Math.max(1, (int) Math.round(ashSprite.getWidth() * scale));
            int dh = Math.max(1, (int) Math.round(ashSprite.getHeight() * scale));
            g2.drawImage(ashSprite, centerX - dw / 2, centerY - dh / 2, dw, dh, null);
        } else {
            g2.setColor(new Color(95, 95, 100));
            g2.fillOval(centerX - size / 2, centerY - size / 3, size, (int) (size * 0.65));
        }
    }

    public static Recipe getRecipeFor(BakeryItem item) {
        String key = item.getType().name().toUpperCase();

        if (key.contains("SANDWICH") || key.contains("QUICHE") || key.contains("SAVORY") || key.contains("EGG")) {
            return new Recipe(Type.FLOUR, Type.EGGS, Type.SAVORY_FILLING);
        }
        if (key.contains("PRETZEL") || key.contains("BAGEL") || key.contains("CHEESE")) {
            return new Recipe(Type.DOUGH, Type.MILK, Type.CHEESE);
        }
        if (key.contains("BAGUETTE") || key.contains("BREAD") || key.contains("LOAF") || key.contains("ROLL")) {
            return new Recipe(Type.FLOUR, Type.HONEY_BUTTER, Type.HERBS);
        }
        if (key.contains("CROISSANT") || key.contains("DANISH") || key.contains("BISCUIT")) {
            return new Recipe(Type.DOUGH, Type.HONEY_BUTTER, Type.SUGAR_CINNAMON);
        }
        if (key.contains("CHOC") || key.contains("BROWNIE")) {
            return new Recipe(Type.BATTER, Type.MILK, Type.CHOCOLATE_GLAZE);
        }
        if (key.contains("COOKIE")) {
            return new Recipe(Type.DOUGH, Type.EGGS, Type.CHOC_CHIPS);
        }
        if (key.contains("TART") || key.contains("PIE") || key.contains("BERRY") || key.contains("STRAWBERRY")) {
            return new Recipe(Type.DOUGH, Type.CREAM, Type.STRAWBERRIES);
        }
        if (key.contains("DONUT") || key.contains("MACARON")) {
            return new Recipe(Type.BATTER, Type.VANILLA, Type.JAM);
        }
        return new Recipe(Type.BATTER, Type.CREAM, Type.STRAWBERRY_FROSTING);
    }
}
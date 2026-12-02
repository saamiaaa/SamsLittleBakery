package com.samsbakery.model;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.EnumMap;
import java.util.Map;

// ENCAPSULATION: Slices ingredients_sheet.png & ingredients_sheet_2.png and maps recipes for all 19 items
public class IngredientItem {
    public enum Type {
        // Sheet 1 (3x3)
        FLOUR("Flour", 1, 0, 0),
        DOUGH("Dough", 1, 0, 1),
        BATTER("Batter", 1, 0, 2),
        STRAWBERRY_FROSTING("Berry Icing", 1, 1, 0),
        CHOCOLATE_GLAZE("Choco Glaze", 1, 1, 1),
        HONEY_BUTTER("Butter/Honey", 1, 1, 2),
        STRAWBERRIES("Berries", 1, 2, 0),
        SAVORY_FILLING("Egg & Ham", 1, 2, 1),
        SUGAR_CINNAMON("Sugar/Spice", 1, 2, 2),

        // Sheet 2 (4x4)
        MILK("Milk", 2, 0, 0),
        EGGS("Eggs", 2, 0, 1),
        CREAM("Cream", 2, 0, 2),
        VANILLA("Vanilla", 2, 1, 1),
        CHOC_CHIPS("Choc Chips", 2, 1, 2),
        JAM("Berry Jam", 2, 1, 3),
        CHEESE("Cheese", 2, 2, 2),
        HERBS("Fresh Herbs", 2, 3, 1);

        public final String displayName;
        public final int sheetIndex;
        public final int row;
        public final int col;

        Type(String displayName, int sheetIndex, int row, int col) {
            this.displayName = displayName;
            this.sheetIndex = sheetIndex;
            this.row = row;
            this.col = col;
        }
    }

    public static class Recipe {
        public final Type base;
        public final Type mixer;
        public final Type topping;
        public final String hintText;

        public Recipe(Type base, Type mixer, Type topping) {
            this.base = base;
            this.mixer = mixer;
            this.topping = topping;
            this.hintText = base.displayName + " + " + mixer.displayName + " -> Bake -> " + topping.displayName;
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
            BufferedImage sheet1 = ImageIO.read(new File("assets/ingredients_sheet.png"));
            BufferedImage sheet2 = ImageIO.read(new File("assets/ingredients_sheet_2.png"));

            for (Type t : Type.values()) {
                if (t.sheetIndex == 1 && sheet1 != null) {
                    SPRITES.put(t, sliceCell(sheet1, 3, 3, t.row, t.col));
                } else if (t.sheetIndex == 2 && sheet2 != null) {
                    SPRITES.put(t, sliceCell(sheet2, 4, 4, t.row, t.col));
                }
            }
            if (sheet2 != null) {
                ashSprite = sliceCell(sheet2, 4, 4, 3, 0);
            }
        } catch (Exception e) {
            System.err.println("Could not load ingredient sprite sheets: " + e.getMessage());
        }
    }

    private static BufferedImage sliceCell(BufferedImage sheet, int rows, int cols, int r, int c) {
        int cellW = sheet.getWidth() / cols;
        int cellH = sheet.getHeight() / rows;
        int padX = Math.max(2, cellW / 18);
        int padY = Math.max(2, cellH / 18);

        int x = Math.min(sheet.getWidth() - 1, c * cellW + padX);
        int y = Math.min(sheet.getHeight() - 1, r * cellH + padY);
        int w = Math.max(1, Math.min(sheet.getWidth() - x, cellW - padX * 2));
        int h = Math.max(1, Math.min(sheet.getHeight() - y, cellH - padY * 2));

        BufferedImage raw = sheet.getSubimage(x, y, w, h);
        BufferedImage clean = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        // Strip near-white background pixels cleanly
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                int argb = raw.getRGB(px, py);
                int red = (argb >> 16) & 0xFF;
                int green = (argb >> 8) & 0xFF;
                int blue = argb & 0xFF;
                if (red > 240 && green > 240 && blue > 240) {
                    clean.setRGB(px, py, 0x00000000);
                } else {
                    clean.setRGB(px, py, argb);
                }
            }
        }
        return clean;
    }

    public void drawIcon(Graphics2D g2, int centerX, int centerY, int size) {
        ensureSpritesLoaded();
        BufferedImage img = SPRITES.get(type);
        if (img != null) {
            double scale = (double) size / Math.max(img.getWidth(), img.getHeight());
            int dw = (int) Math.round(img.getWidth() * scale);
            int dh = (int) Math.round(img.getHeight() * scale);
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
            int dw = (int) Math.round(ashSprite.getWidth() * scale);
            int dh = (int) Math.round(ashSprite.getHeight() * scale);
            g2.drawImage(ashSprite, centerX - dw / 2, centerY - dh / 2, dw, dh, null);
        } else {
            g2.setColor(new Color(95, 95, 100));
            g2.fillOval(centerX - size / 2, centerY - size / 3, size, (int) (size * 0.65));
        }
    }

    // Maps every BakeryItem in the menu to an intuitive 3-ingredient recipe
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
        // Default for Cupcakes, Cakes & Muffins
        return new Recipe(Type.BATTER, Type.CREAM, Type.STRAWBERRY_FROSTING);
    }
}
package com.samsbakery.model;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.EnumMap;
import java.util.Map;

public class IngredientItem {
    public enum Type {
        FLOUR("Flour", "flour.png"),
        DOUGH("Dough", "dough.png"),
        BATTER("Batter", "batter.png"),
        MILK("Milk", "milk.png"),
        EGGS("Eggs", "eggs.png"),
        CREAM("Cream", "cream.png"),
        HONEY_BUTTER("Butter/Honey", "honey_butter.png"),
        VANILLA("Vanilla", "vanilla.png"),
        STRAWBERRY_FROSTING("Strawberry Icing", "strawberry_frosting.png"),
        CHOCOLATE_GLAZE("Choco Glaze", "chocolate_glaze.png"),
        CHOC_CHIPS("Choc Chips", "choc_chips.png"),
        STRAWBERRIES("Berries", "strawberries.png"),
        JAM("Berry Jam", "jam.png"),
        SUGAR("Sugar", "sugar.png"),
        CINNAMON("Cinnamon", "cinnamon.png"),
        SESAME_SEEDS("Sesame", "sesame_seeds.png"),
        CHEESE("Cheese", "cheese.png"),
        HERBS("Fresh Herbs", "herbs.png"),
        SAVORY_FILLING("Egg & Ham", "savory_filling.png");

        public final String displayName;
        public final String fileName;

        Type(String displayName, String fileName) {
            this.displayName = displayName;
            this.fileName = fileName;
        }
    }

    public enum Tool {
        EMPTY_BOWL("empty_bowl.png"),
        BOWL_DOUGH("bowl_dough.png"),
        BOWL_BATTER("bowl_batter.png"),
        BOWL_FLOUR("bowl_flour.png"),
        ROLLING_PIN_BOARD("rolling_pin_board.png"),
        MIXING_BOWL("mixing_bowl.png"),
        BAKING_TRAY("baking_tray.png"),
        EMPTY_PLATE("empty_plate.png"),
        WHISK("whisk.png"),
        ROLLING_PIN("rolling_pin.png"),
        PIPING_BAG("piping_bag.png"),
        ASH("ash.png"),
    	RESTOCK_PANTRY_JAR("restock_pantry_jar.png"),
        RESTOCK_DOUGH_CRATE("restock_dough_crate.png"),
        RESTOCK_TOPPING_BASKET("restock_topping_basket.png");

        public final String fileName;

        Tool(String fileName) {
            this.fileName = fileName;
        }
    }

    public static class Recipe {
        public final Type base;
        public final Type mixer;
        public final Type topping;
        public final Type altTopping;

        public Recipe(Type base, Type mixer, Type topping) {
            this(base, mixer, topping, null);
        }

        public Recipe(Type base, Type mixer, Type topping, Type altTopping) {
            this.base = base;
            this.mixer = mixer;
            this.topping = topping;
            this.altTopping = altTopping;
        }

        public boolean matchesTopping(Type candidate) {
            return candidate == topping || (altTopping != null && candidate == altTopping);
        }

        public String toppingLabel() {
            if (altTopping != null) {
                return topping.displayName + " or " + altTopping.displayName;
            }
            return topping.displayName;
        }
    }

    private static final Map<Type, BufferedImage> INGREDIENT_SPRITES = new EnumMap<>(Type.class);
    private static final Map<Tool, BufferedImage> TOOL_SPRITES = new EnumMap<>(Tool.class);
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

        for (Type t : Type.values()) {
            BufferedImage img = loadIngredientFile(t.fileName);
            if (t == Type.EGGS && img == null) {
                img = loadIngredientFile("egss.png");
            }
            if (img != null) {
                INGREDIENT_SPRITES.put(t, stripWhiteAndTrim(img));
            }
        }

        for (Tool tool : Tool.values()) {
            BufferedImage img = loadIngredientFile(tool.fileName);
            if (img != null) {
                TOOL_SPRITES.put(tool, stripWhiteAndTrim(img));
            }
        }
    }

    private static BufferedImage loadIngredientFile(String fileName) {
        try {
            File f = new File("assets/ingredients/" + fileName);
            if (f.exists()) {
                return ImageIO.read(f);
            }
        } catch (Exception e) {
            System.err.println("Could not load assets/ingredients/" + fileName + ": " + e.getMessage());
        }
        return null;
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
        drawImageCentered(g2, INGREDIENT_SPRITES.get(type), centerX, centerY, size, type.displayName);
    }

    public static void drawTool(Graphics2D g2, Tool tool, int centerX, int centerY, int size) {
        ensureSpritesLoaded();
        drawImageCentered(g2, TOOL_SPRITES.get(tool), centerX, centerY, size, tool.name());
    }

    public static void drawToolUpsideDown(Graphics2D g2, Tool tool, int centerX, int centerY, int size) {
        ensureSpritesLoaded();
        BufferedImage img = TOOL_SPRITES.get(tool);
        if (img != null) {
            double scale = (double) size / Math.max(img.getWidth(), img.getHeight());
            int dw = Math.max(1, (int) Math.round(img.getWidth() * scale));
            int dh = Math.max(1, (int) Math.round(img.getHeight() * scale));
            AffineTransform oldTx = g2.getTransform();
            g2.translate(centerX, centerY);
            g2.rotate(Math.PI);
            g2.drawImage(img, -dw / 2, -dh / 2, dw, dh, null);
            g2.setTransform(oldTx);
        } else {
            drawTool(g2, tool, centerX, centerY, size);
        }
    }

    public static void drawToolAnimated(Graphics2D g2, Tool tool, int centerX, int centerY, int size, double angleRad, double scaleX, double scaleY) {
        ensureSpritesLoaded();
        BufferedImage img = TOOL_SPRITES.get(tool);
        if (img != null) {
            double baseScale = (double) size / Math.max(img.getWidth(), img.getHeight());
            int dw = Math.max(1, (int) Math.round(img.getWidth() * baseScale));
            int dh = Math.max(1, (int) Math.round(img.getHeight() * baseScale));
            AffineTransform oldTx = g2.getTransform();
            g2.translate(centerX, centerY);
            g2.rotate(angleRad);
            g2.scale(scaleX, scaleY);
            g2.drawImage(img, -dw / 2, -dh / 2, dw, dh, null);
            g2.setTransform(oldTx);
        } else {
            drawTool(g2, tool, centerX, centerY, size);
        }
    }

    private static void drawImageCentered(Graphics2D g2, BufferedImage img, int centerX, int centerY, int size, String fallback) {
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
            g2.drawString(fallback, centerX - 18, centerY + 4);
        }
    }

    public static Recipe getRecipeFor(BakeryItem item) {
        String combined = (item.getName() + " " + item.getType().name()).toUpperCase();

        if (combined.contains("CHOC") || combined.contains("BROWNIE") || combined.contains("FUDGE") || combined.contains("MOCHA")) {
            if (combined.contains("COOKIE")) {
                return new Recipe(Type.DOUGH, Type.EGGS, Type.CHOC_CHIPS);
            }
            return new Recipe(Type.BATTER, Type.MILK, Type.CHOCOLATE_GLAZE);
        }

        if (combined.contains("STRAWBERRY") || combined.contains("BERRY") || combined.contains("RASPBERRY") || combined.contains("BLUEBERRY")) {
            if (combined.contains("TART") || combined.contains("PIE") || combined.contains("SHORTCAKE")) {
                return new Recipe(Type.DOUGH, Type.CREAM, Type.STRAWBERRIES);
            }
            if (combined.contains("DONUT") || combined.contains("MACARON") || combined.contains("JAM")) {
                return new Recipe(Type.BATTER, Type.VANILLA, Type.JAM);
            }
            return new Recipe(Type.BATTER, Type.CREAM, Type.STRAWBERRY_FROSTING);
        }

        if (combined.contains("SANDWICH") || combined.contains("QUICHE") || combined.contains("SAVORY") || combined.contains("HAM") || combined.contains("EGG")) {
            return new Recipe(Type.FLOUR, Type.EGGS, Type.SAVORY_FILLING);
        }
        if (combined.contains("PRETZEL") || combined.contains("BAGEL") || combined.contains("CHEESE")) {
            return new Recipe(Type.DOUGH, Type.MILK, Type.CHEESE);
        }
        if (combined.contains("BAGUETTE") || combined.contains("BREAD") || combined.contains("LOAF") || combined.contains("ROLL") || combined.contains("HERB") || combined.contains("SESAME")) {
            return new Recipe(Type.FLOUR, Type.HONEY_BUTTER, combined.contains("HERB") ? Type.HERBS : Type.SESAME_SEEDS);
        }

        if (combined.contains("CROISSANT") || combined.contains("DANISH") || combined.contains("BISCUIT") || combined.contains("CINNAMON")) {
            return new Recipe(Type.DOUGH, Type.HONEY_BUTTER, Type.CINNAMON);
        }
        if (combined.contains("COOKIE")) {
            return new Recipe(Type.DOUGH, Type.EGGS, Type.CHOC_CHIPS);
        }
        if (combined.contains("DONUT") || combined.contains("SUGAR")) {
            return new Recipe(Type.BATTER, Type.VANILLA, Type.STRAWBERRY_FROSTING, Type.SUGAR);
        }
        if (combined.contains("MACARON")) {
            return new Recipe(Type.BATTER, Type.VANILLA, Type.SUGAR);
        }
        if (combined.contains("TART") || combined.contains("PIE")) {
            return new Recipe(Type.DOUGH, Type.CREAM, Type.STRAWBERRIES);
        }

        return new Recipe(Type.BATTER, Type.CREAM, Type.STRAWBERRY_FROSTING);
    }
}
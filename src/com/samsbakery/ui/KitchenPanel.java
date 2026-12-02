package com.samsbakery.ui;

import com.samsbakery.model.BakeryItem;
import com.samsbakery.model.IngredientItem;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

// ENCAPSULATION & STATE MACHINE: Interactive Code-Drawn Kitchen Station with Scrollable Shelf
public class KitchenPanel extends JPanel implements ActionListener {
    public static final int PANEL_WIDTH = 1000;
    public static final int PANEL_HEIGHT = 800;

    private enum CookStage {
        EMPTY_BOWL,
        HAS_BASE,
        NEEDS_MIXING,
        READY_TO_BAKE,
        BAKING,
        BURNT,
        NEEDS_TOPPING,
        ITEM_DONE
    }

    private List<BakeryItem> orderItems = new ArrayList<>();
    private List<BakeryItem> packedBag = new ArrayList<>();
    private int currentOrderIndex = 0;

    private CookStage stage = CookStage.EMPTY_BOWL;
    private IngredientItem.Type addedBase = null;
    private int mixClicks = 0;
    private static final int REQUIRED_MIX_CLICKS = 4;

    private double bakeSeconds = 0.0;
    private static final double GOLDEN_START = 2.2;
    private static final double GOLDEN_END = 4.4;
    private static final double BURN_TIME = 5.4;

    private String statusBanner = "Drag the Base ingredient into the Mixing Bowl!";
    private double puffAnim = 0.0;
    private double animTime = 0.0;

    // Interactive Hitboxes
    private Rectangle backToCounterBtn = new Rectangle(24, 20, 195, 48);
    private Rectangle resetBowlBtn = new Rectangle(24, 726, 150, 44);
    private Rectangle ovenBounds = new Rectangle(44, 150, 235, 250);
    private Rectangle bowlBounds = new Rectangle(315, 235, 210, 185);
    private Rectangle plateBounds = new Rectangle(315, 465, 210, 185);

    // Scrollable 3x4 Ingredient Shelf (12 visible slots at a time)
    private static final int SHELF_COLS = 4;
    private static final int SHELF_ROWS = 3;
    private IngredientItem[] allIngredients;
    private int shelfRowOffset = 0;
    private Rectangle shelfCardBounds = new Rectangle(548, 130, 428, 520);
    private Rectangle[] visibleSlotBounds;
    private Rectangle shelfUpBtn = new Rectangle(712, 140, 46, 30);
    private Rectangle shelfDownBtn = new Rectangle(768, 140, 46, 30);

    private IngredientItem draggedIngredient = null;
    private boolean draggingMixedDough = false;
    private Point cursorPoint = null;

    private Timer timer;
    private long lastFrameNanos;
    private final Consumer<List<BakeryItem>> onReturnToCounter;

    public KitchenPanel(Consumer<List<BakeryItem>> onReturnToCounter) {
        this.onReturnToCounter = onReturnToCounter;
        setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        setDoubleBuffered(true);

        IngredientItem.ensureSpritesLoaded();
        setupShelfSlots();
        setupMouseControls();

        lastFrameNanos = System.nanoTime();
        timer = new Timer(16, this);
        timer.setCoalesce(true);
        timer.start();
    }

    private void setupShelfSlots() {
        IngredientItem.Type[] types = IngredientItem.Type.values();
        allIngredients = new IngredientItem[types.length];
        for (int i = 0; i < types.length; i++) {
            allIngredients[i] = new IngredientItem(types[i]);
        }

        visibleSlotBounds = new Rectangle[SHELF_COLS * SHELF_ROWS];
        int startX = 562;
        int startY = 182;
        int w = 96;
        int h = 136;
        int gapX = 10;
        int gapY = 12;

        for (int r = 0; r < SHELF_ROWS; r++) {
            for (int c = 0; c < SHELF_COLS; c++) {
                int idx = r * SHELF_COLS + c;
                visibleSlotBounds[idx] = new Rectangle(startX + c * (w + gapX), startY + r * (h + gapY), w, h);
            }
        }
    }

    private int getMaxRowOffset() {
        int totalRows = (int) Math.ceil((double) allIngredients.length / SHELF_COLS);
        return Math.max(0, totalRows - SHELF_ROWS);
    }

    public void startOrder(List<BakeryItem> customerOrder) {
        this.orderItems = new ArrayList<>(customerOrder);
        this.packedBag = new ArrayList<>();
        this.currentOrderIndex = 0;
        this.shelfRowOffset = 0;
        resetStationForCurrentItem();
        repaint();
    }

    private void resetStationForCurrentItem() {
        stage = CookStage.EMPTY_BOWL;
        addedBase = null;
        mixClicks = 0;
        bakeSeconds = 0.0;
        draggedIngredient = null;
        draggingMixedDough = false;

        if (currentOrderIndex < orderItems.size()) {
            BakeryItem target = orderItems.get(currentOrderIndex);
            IngredientItem.Recipe rec = IngredientItem.getRecipeFor(target);
            statusBanner = "Step 1: Drag " + rec.base.displayName + " into the Mixing Bowl!";
        } else {
            statusBanner = "All items packed! Click 'Serve Order' at top-left!";
        }
    }

    private BakeryItem getActiveTargetItem() {
        if (currentOrderIndex < orderItems.size()) {
            return orderItems.get(currentOrderIndex);
        }
        return null;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        long now = System.nanoTime();
        double dt = Math.min(0.05, (now - lastFrameNanos) / 1_000_000_000.0);
        lastFrameNanos = now;

        animTime += dt * 3.0;
        if (puffAnim > 0) {
            puffAnim = Math.max(0.0, puffAnim - dt * 2.2);
        }

        if (stage == CookStage.BAKING) {
            bakeSeconds += dt;
            if (bakeSeconds >= GOLDEN_START && bakeSeconds <= GOLDEN_END) {
                statusBanner = "GOLDEN ZONE! Click the Oven to take it out!";
            } else if (bakeSeconds > GOLDEN_END && bakeSeconds < BURN_TIME) {
                statusBanner = "HURRY! Getting too hot — click the Oven!";
            } else if (bakeSeconds >= BURN_TIME) {
                stage = CookStage.BURNT;
                SoundManager.playBuzzSound();
                statusBanner = "Oh no, it burnt! Click the Oven to clear ashes.";
            }
        }

        repaint();
    }

    private void setupMouseControls() {
        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (shelfCardBounds.contains(e.getPoint())) {
                    if (e.getWheelRotation() > 0 && shelfRowOffset < getMaxRowOffset()) {
                        shelfRowOffset++;
                        repaint();
                    } else if (e.getWheelRotation() < 0 && shelfRowOffset > 0) {
                        shelfRowOffset--;
                        repaint();
                    }
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                Point p = e.getPoint();

                if (stage == CookStage.READY_TO_BAKE && bowlBounds.contains(p)) {
                    draggingMixedDough = true;
                    cursorPoint = p;
                    repaint();
                    return;
                }

                if (currentOrderIndex < orderItems.size()) {
                    for (int i = 0; i < visibleSlotBounds.length; i++) {
                        int actualIndex = shelfRowOffset * SHELF_COLS + i;
                        if (actualIndex < allIngredients.length && visibleSlotBounds[i].contains(p)) {
                            draggedIngredient = allIngredients[actualIndex];
                            cursorPoint = p;
                            repaint();
                            return;
                        }
                    }
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (draggedIngredient != null || draggingMixedDough) {
                    cursorPoint = e.getPoint();
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                Point p = e.getPoint();

                if (draggingMixedDough) {
                    if (ovenBounds.contains(p) && stage == CookStage.READY_TO_BAKE) {
                        stage = CookStage.BAKING;
                        bakeSeconds = 0.0;
                        SoundManager.playBagSound();
                        statusBanner = "Baking... Pull it out in the GREEN/GOLD zone!";
                    }
                    draggingMixedDough = false;
                    cursorPoint = null;
                    repaint();
                    return;
                }

                if (draggedIngredient != null) {
                    handleIngredientDrop(draggedIngredient.getType(), p);
                    draggedIngredient = null;
                    cursorPoint = null;
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                Point p = e.getPoint();

                // Shelf Scroll Up / Down Arrows
                if (shelfUpBtn.contains(p) && shelfRowOffset > 0) {
                    SoundManager.playClickSound();
                    shelfRowOffset--;
                    repaint();
                    return;
                }
                if (shelfDownBtn.contains(p) && shelfRowOffset < getMaxRowOffset()) {
                    SoundManager.playClickSound();
                    shelfRowOffset++;
                    repaint();
                    return;
                }

                // Return to Countertop button
                if (backToCounterBtn.contains(p)) {
                    SoundManager.playClickSound();
                    if (onReturnToCounter != null) {
                        onReturnToCounter.accept(new ArrayList<>(packedBag));
                    }
                    return;
                }

                // Reset Bowl / Retry current item
                if (resetBowlBtn.contains(p) && currentOrderIndex < orderItems.size()) {
                    SoundManager.playClickSound();
                    resetStationForCurrentItem();
                    repaint();
                    return;
                }

                // Rapid Clicks on Bowl to Knead / Whisk
                if (stage == CookStage.NEEDS_MIXING && bowlBounds.contains(p)) {
                    mixClicks++;
                    puffAnim = 1.0;
                    SoundManager.playClickSound();
                    if (mixClicks >= REQUIRED_MIX_CLICKS) {
                        stage = CookStage.READY_TO_BAKE;
                        statusBanner = "Well mixed! Drag the dough from the Bowl into the Oven!";
                    } else {
                        statusBanner = "Keep mixing! (" + mixClicks + "/" + REQUIRED_MIX_CLICKS + " clicks)";
                    }
                    repaint();
                    return;
                }

                // Pull Baked Item out of Oven
                if (stage == CookStage.BAKING && ovenBounds.contains(p)) {
                    if (bakeSeconds < GOLDEN_START) {
                        SoundManager.playBuzzSound();
                        statusBanner = "Still raw! Let it bake until the Golden Zone!";
                    } else {
                        stage = CookStage.NEEDS_TOPPING;
                        SoundManager.playCashSound();
                        BakeryItem target = getActiveTargetItem();
                        IngredientItem.Recipe rec = IngredientItem.getRecipeFor(target);
                        statusBanner = "Freshly baked! Now drag " + rec.topping.displayName + " onto the Plate!";
                    }
                    repaint();
                    return;
                }

                // Clear Burnt Ashes from Oven
                if (stage == CookStage.BURNT && ovenBounds.contains(p)) {
                    SoundManager.playClickSound();
                    resetStationForCurrentItem();
                    repaint();
                }
            }
        };

        addMouseListener(adapter);
        addMouseMotionListener(adapter);
        addMouseWheelListener(adapter);
    }

    private void handleIngredientDrop(IngredientItem.Type dropped, Point p) {
        BakeryItem target = getActiveTargetItem();
        if (target == null) return;
        IngredientItem.Recipe rec = IngredientItem.getRecipeFor(target);

        if (stage == CookStage.EMPTY_BOWL && bowlBounds.contains(p)) {
            if (dropped == rec.base) {
                addedBase = dropped;
                stage = CookStage.HAS_BASE;
                puffAnim = 1.0;
                SoundManager.playBagSound();
                statusBanner = "Great! Now add " + rec.mixer.displayName + " to the Bowl!";
            } else {
                SoundManager.playBuzzSound();
                statusBanner = "Wrong base! This recipe needs " + rec.base.displayName + ".";
            }
            return;
        }

        if (stage == CookStage.HAS_BASE && bowlBounds.contains(p)) {
            if (dropped == rec.mixer) {
                stage = CookStage.NEEDS_MIXING;
                mixClicks = 0;
                puffAnim = 1.0;
                SoundManager.playBagSound();
                statusBanner = "Click the Mixing Bowl 4 times to mix!";
            } else {
                SoundManager.playBuzzSound();
                statusBanner = "Not quite! Add " + rec.mixer.displayName + " next.";
            }
            return;
        }

        if (stage == CookStage.NEEDS_TOPPING && plateBounds.contains(p)) {
            if (dropped == rec.topping) {
                SoundManager.playCashSound();
                packedBag.add(target);
                currentOrderIndex++;
                if (currentOrderIndex < orderItems.size()) {
                    resetStationForCurrentItem();
                    statusBanner = "Packed! Next item: add " + IngredientItem.getRecipeFor(getActiveTargetItem()).base.displayName + "!";
                } else {
                    stage = CookStage.ITEM_DONE;
                    statusBanner = "Order complete! Click 'Serve Order' at top-left!";
                }
            } else {
                SoundManager.playBuzzSound();
                statusBanner = "Wrong topping! Finish it with " + rec.topping.displayName + ".";
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 1. Warm Cozy Wooden Kitchen Wall & Countertop Backdrop
        g2.setPaint(new GradientPaint(0, 0, new Color(118, 76, 52), 0, 480, new Color(86, 52, 36)));
        g2.fillRect(0, 0, getWidth(), 480);

        g2.setColor(new Color(68, 40, 26, 95));
        for (int y = 90; y < 480; y += 64) {
            g2.fillRect(0, y, getWidth(), 3);
        }

        g2.setPaint(new GradientPaint(0, 470, new Color(196, 142, 92), 0, getHeight(), new Color(156, 104, 64)));
        g2.fillRect(0, 470, getWidth(), getHeight() - 470);
        g2.setColor(new Color(98, 60, 36));
        g2.fillRect(0, 468, getWidth(), 8);

        drawTopHUD(g2);
        drawBrickOven(g2);
        drawMixingBowlStation(g2);
        drawPlatingStation(g2);
        drawIngredientShelf(g2);
        drawBottomBanner(g2);

        if (draggedIngredient != null && cursorPoint != null) {
            g2.setColor(new Color(255, 240, 180, 140));
            g2.fillOval(cursorPoint.x - 28, cursorPoint.y - 28, 56, 56);
            draggedIngredient.drawIcon(g2, cursorPoint.x, cursorPoint.y, 52);
        } else if (draggingMixedDough && cursorPoint != null) {
            g2.setColor(new Color(246, 218, 168));
            g2.fillOval(cursorPoint.x - 24, cursorPoint.y - 20, 48, 40);
            g2.setColor(new Color(148, 102, 58));
            g2.drawOval(cursorPoint.x - 24, cursorPoint.y - 20, 48, 40);
        }

        Toolkit.getDefaultToolkit().sync();
    }

    private void drawTopHUD(Graphics2D g2) {
        boolean allDone = (currentOrderIndex >= orderItems.size() && !orderItems.isEmpty());
        drawWoodCard(g2, backToCounterBtn.x, backToCounterBtn.y, backToCounterBtn.width, backToCounterBtn.height, allDone);
        g2.setColor(allDone ? new Color(64, 128, 52) : new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 16));
        String backLabel = allDone ? "Serve Order (" + packedBag.size() + ")" : "< Back to Counter";
        g2.drawString(backLabel, backToCounterBtn.x + 18, backToCounterBtn.y + 30);

        int ticketX = 240;
        int ticketY = 14;
        int ticketW = 736;
        int ticketH = 104;
        drawWoodCard(g2, ticketX, ticketY, ticketW, ticketH, false);

        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 16));
        g2.drawString("ORDER TICKET (" + packedBag.size() + "/" + orderItems.size() + " Packed):", ticketX + 18, ticketY + 26);

        int itemX = ticketX + 20;
        for (int i = 0; i < orderItems.size(); i++) {
            BakeryItem item = orderItems.get(i);
            boolean done = i < currentOrderIndex;
            boolean active = i == currentOrderIndex;

            int boxW = 225;
            int boxH = 58;
            int bx = itemX + i * (boxW + 12);
            int by = ticketY + 36;

            g2.setColor(done ? new Color(218, 244, 210) : (active ? new Color(255, 246, 214) : new Color(240, 230, 214)));
            g2.fillRoundRect(bx, by, boxW, boxH, 10, 10);
            g2.setColor(active ? new Color(218, 152, 48) : new Color(176, 146, 114));
            g2.setStroke(new BasicStroke(active ? 2.2f : 1.2f));
            g2.drawRoundRect(bx, by, boxW, boxH, 10, 10);

            item.drawIcon(g2, bx + 28, by + 29, 40);

            g2.setColor(new Color(78, 44, 28));
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.drawString(done ? "DONE!" : item.getName(), bx + 54, by + 22);

            IngredientItem.Recipe rec = IngredientItem.getRecipeFor(item);
            g2.setFont(new Font("Arial", Font.PLAIN, 10));
            g2.setColor(new Color(118, 76, 52));
            g2.drawString(rec.base.displayName + " + " + rec.mixer.displayName, bx + 54, by + 37);
            g2.drawString("Top: " + rec.topping.displayName, bx + 54, by + 50);
        }
    }

    private void drawBrickOven(Graphics2D g2) {
        int x = ovenBounds.x;
        int y = ovenBounds.y;
        int w = ovenBounds.width;
        int h = ovenBounds.height;

        g2.setColor(new Color(142, 62, 46));
        g2.fillRoundRect(x, y, w, h, 18, 18);
        g2.setColor(new Color(82, 36, 26));
        g2.setStroke(new BasicStroke(3f));
        g2.drawRoundRect(x, y, w, h, 18, 18);

        g2.setColor(new Color(250, 238, 214));
        g2.setFont(new Font("Arial", Font.BOLD, 16));
        g2.drawString("BRICK OVEN", x + 66, y + 28);

        int winX = x + 28;
        int winY = y + 44;
        int winW = w - 56;
        int winH = 135;

        boolean hot = (stage == CookStage.BAKING || stage == CookStage.BURNT);
        int glowPulse = (int) (Math.sin(animTime * 4.0) * 18);
        g2.setColor(hot ? new Color(248, Math.max(100, Math.min(220, 148 + glowPulse)), 48) : new Color(56, 36, 30));
        g2.fillRoundRect(winX, winY, winW, winH, 14, 14);
        g2.setColor(new Color(218, 168, 88));
        g2.setStroke(new BasicStroke(3f));
        g2.drawRoundRect(winX, winY, winW, winH, 14, 14);

        if (stage == CookStage.BAKING) {
            g2.setColor(new Color(242, 198, 128));
            g2.fillOval(winX + winW / 2 - 34, winY + winH / 2 - 16, 68, 38);
        } else if (stage == CookStage.BURNT) {
            IngredientItem.drawAshIcon(g2, winX + winW / 2, winY + winH / 2 + 4, 68);
        } else {
            g2.setColor(new Color(220, 196, 168, 170));
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.drawString("Drop Mixed Dough Here", winX + 20, winY + winH / 2 + 4);
        }

        int barX = x + 24;
        int barY = y + 198;
        int barW = w - 48;
        int barH = 24;
        g2.setColor(new Color(62, 34, 24));
        g2.fillRoundRect(barX, barY, barW, barH, 8, 8);

        int goldStartPx = barX + (int) ((GOLDEN_START / BURN_TIME) * barW);
        int goldWidthPx = (int) (((GOLDEN_END - GOLDEN_START) / BURN_TIME) * barW);
        g2.setColor(new Color(118, 188, 92));
        g2.fillRect(goldStartPx, barY + 2, goldWidthPx, barH - 4);

        if (stage == CookStage.BAKING || stage == CookStage.BURNT) {
            double ratio = Math.min(1.0, bakeSeconds / BURN_TIME);
            int markerX = barX + (int) (ratio * (barW - 6));
            g2.setColor(Color.WHITE);
            g2.fillRect(markerX, barY - 3, 6, barH + 6);
        }
    }

    private void drawMixingBowlStation(Graphics2D g2) {
        drawWoodCard(g2, bowlBounds.x, bowlBounds.y, bowlBounds.width, bowlBounds.height,
                     stage == CookStage.NEEDS_MIXING || stage == CookStage.READY_TO_BAKE);

        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 15));
        g2.drawString("1. MIXING BOWL", bowlBounds.x + 42, bowlBounds.y + 24);

        int cx = bowlBounds.x + bowlBounds.width / 2;
        int cy = bowlBounds.y + 98;

        g2.setColor(new Color(236, 222, 198));
        g2.fillArc(cx - 56, cy - 26, 112, 78, 180, 180);
        g2.setColor(new Color(138, 86, 54));
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawArc(cx - 56, cy - 26, 112, 78, 180, 180);
        g2.drawOval(cx - 56, cy - 2, 112, 22);

        if (stage == CookStage.HAS_BASE && addedBase != null) {
            new IngredientItem(addedBase).drawIcon(g2, cx, cy - 4, 52);
        } else if (stage == CookStage.NEEDS_MIXING) {
            int squish = (int) (puffAnim * 8);
            g2.setColor(new Color(242, 214, 164));
            g2.fillOval(cx - 38 - squish, cy - 14 + squish / 2, 76 + squish * 2, 32 - squish);
            g2.setColor(new Color(88, 52, 34));
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.drawString("CLICK TO MIX (" + mixClicks + "/" + REQUIRED_MIX_CLICKS + ")", bowlBounds.x + 28, bowlBounds.y + 166);
        } else if (stage == CookStage.READY_TO_BAKE) {
            g2.setColor(new Color(244, 212, 152));
            g2.fillOval(cx - 36, cy - 16, 72, 34);
            g2.setColor(new Color(78, 142, 64));
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.drawString("DRAG TO OVEN ->", bowlBounds.x + 44, bowlBounds.y + 166);
        }
    }

    private void drawPlatingStation(Graphics2D g2) {
        drawWoodCard(g2, plateBounds.x, plateBounds.y, plateBounds.width, plateBounds.height,
                     stage == CookStage.NEEDS_TOPPING);

        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 15));
        g2.drawString("2. TOPPING PLATE", plateBounds.x + 36, plateBounds.y + 24);

        int cx = plateBounds.x + plateBounds.width / 2;
        int cy = plateBounds.y + 104;

        g2.setColor(new Color(252, 250, 245));
        g2.fillOval(cx - 68, cy - 22, 136, 54);
        g2.setColor(new Color(214, 182, 118));
        g2.setStroke(new BasicStroke(2f));
        g2.drawOval(cx - 68, cy - 22, 136, 54);

        if (stage == CookStage.NEEDS_TOPPING) {
            g2.setColor(new Color(224, 164, 88));
            g2.fillRoundRect(cx - 34, cy - 24, 68, 36, 18, 18);
            g2.setColor(new Color(148, 92, 42));
            g2.drawRoundRect(cx - 34, cy - 24, 68, 36, 18, 18);
            g2.setColor(new Color(168, 86, 48));
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.drawString("Add Frosting / Topping!", plateBounds.x + 36, plateBounds.y + 166);
        } else if (stage == CookStage.ITEM_DONE && !packedBag.isEmpty()) {
            BakeryItem lastFinished = packedBag.get(packedBag.size() - 1);
            lastFinished.drawIcon(g2, cx, cy - 10, 62);
        }
    }

    private void drawIngredientShelf(Graphics2D g2) {
        drawWoodCard(g2, shelfCardBounds.x, shelfCardBounds.y, shelfCardBounds.width, shelfCardBounds.height, false);

        // Shelf Title + Page Indicator
        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 15));
        g2.drawString("PANTRY SHELF", shelfCardBounds.x + 18, shelfCardBounds.y + 30);

        int maxOffset = getMaxRowOffset();
        g2.setFont(new Font("Arial", Font.BOLD, 12));
        g2.setColor(new Color(128, 86, 56));
        g2.drawString("Row " + (shelfRowOffset + 1) + "/" + (maxOffset + 1), shelfCardBounds.x + 286, shelfCardBounds.y + 30);

        // Up / Down Scroll Buttons
        drawMiniScrollBtn(g2, shelfUpBtn, true, shelfRowOffset > 0);
        drawMiniScrollBtn(g2, shelfDownBtn, false, shelfRowOffset < maxOffset);

        // 3x4 Visible Slots
        for (int i = 0; i < visibleSlotBounds.length; i++) {
            int actualIndex = shelfRowOffset * SHELF_COLS + i;
            if (actualIndex >= allIngredients.length) break;

            Rectangle r = visibleSlotBounds[i];
            IngredientItem item = allIngredients[actualIndex];

            g2.setColor(new Color(252, 246, 234));
            g2.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
            g2.setColor(new Color(186, 148, 108));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(r.x, r.y, r.width, r.height, 10, 10);

            item.drawIcon(g2, r.x + r.width / 2, r.y + 54, 62);

            g2.setColor(new Color(78, 44, 28));
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            int tw = g2.getFontMetrics().stringWidth(item.getName());
            g2.drawString(item.getName(), r.x + (r.width - tw) / 2, r.y + 120);
        }
    }

    private void drawMiniScrollBtn(Graphics2D g2, Rectangle r, boolean up, boolean enabled) {
        g2.setColor(enabled ? new Color(248, 236, 212) : new Color(224, 212, 194));
        g2.fillRoundRect(r.x, r.y, r.width, r.height, 8, 8);
        g2.setColor(enabled ? new Color(138, 86, 54) : new Color(178, 162, 144));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(r.x, r.y, r.width, r.height, 8, 8);

        int mx = r.x + r.width / 2;
        int my = r.y + r.height / 2;
        g2.setColor(enabled ? new Color(108, 62, 36) : new Color(168, 154, 138));
        int[] px = {mx - 7, mx + 7, mx};
        int[] py = up ? new int[]{my + 4, my + 4, my - 5} : new int[]{my - 4, my - 4, my + 5};
        g2.fillPolygon(px, py, 3);
    }

    private void drawBottomBanner(Graphics2D g2) {
        drawWoodCard(g2, resetBowlBtn.x, resetBowlBtn.y, resetBowlBtn.width, resetBowlBtn.height, false);
        g2.setColor(new Color(168, 72, 64));
        g2.setFont(new Font("Arial", Font.BOLD, 14));
        g2.drawString("Reset Station", resetBowlBtn.x + 26, resetBowlBtn.y + 27);

        drawWoodCard(g2, 194, 726, 782, 44, false);
        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 16));
        g2.drawString(statusBanner, 218, 754);
    }

    private void drawWoodCard(Graphics2D g2, int x, int y, int w, int h, boolean glow) {
        g2.setColor(new Color(45, 25, 15, 80));
        g2.fillRoundRect(x - 2, y + 2, w + 4, h + 4, 14, 14);
        g2.setColor(new Color(78, 44, 28));
        g2.fillRoundRect(x - 4, y - 4, w + 8, h + 8, 14, 14);
        g2.setColor(new Color(146, 92, 58));
        g2.fillRoundRect(x - 2, y - 2, w + 4, h + 4, 11, 11);

        Color top = glow ? new Color(232, 252, 224) : new Color(250, 243, 230);
        Color bot = glow ? new Color(208, 240, 198) : new Color(238, 226, 205);
        g2.setPaint(new GradientPaint(x, y, top, x, y + h, bot));
        g2.fillRoundRect(x, y, w, h, 8, 8);
    }
}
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
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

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

    private static class KitchenParticle {
        double x, y, vx, vy, life, maxLife, size;
        Color color;

        KitchenParticle(double x, double y, double vx, double vy, double life, double size, Color color) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.life = life;
            this.maxLife = life;
            this.size = size;
            this.color = color;
        }
    }

    private List<BakeryItem> orderItems = new ArrayList<>();
    private List<BakeryItem> packedBag = new ArrayList<>();
    private int currentOrderIndex = 0;

    private CookStage stage = CookStage.EMPTY_BOWL;
    private IngredientItem.Type addedBase = null;
    private double mixProgress = 0.0;
    private Point lastStirPoint = null;
    private double stirAngle = 0.0;

    private double bakeSeconds = 0.0;
    private static final double GOLDEN_START = 2.2;
    private static final double GOLDEN_END = 4.4;
    private static final double BURN_TIME = 5.5;
    private double steamSpawnTimer = 0.0;

    private String statusBanner = "Drag the Base ingredient into the Mixing Bowl!";
    private String popTagText = "";
    private double popTagTimer = 0.0;
    private double actionAnim = 0.0;
    private double animTime = 0.0;
    private final Random rng = new Random();
    private final List<KitchenParticle> particles = new ArrayList<>();

    private Rectangle backToCounterBtn = new Rectangle(24, 20, 195, 48);
    private Rectangle resetBowlBtn = new Rectangle(24, 726, 150, 44);
    private Rectangle ovenBounds = new Rectangle(44, 150, 235, 250);
    private Rectangle bowlBounds = new Rectangle(315, 235, 210, 185);
    private Rectangle plateBounds = new Rectangle(315, 465, 210, 185);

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
        this.particles.clear();
        resetStationForCurrentItem();
        repaint();
    }

    private void resetStationForCurrentItem() {
        stage = CookStage.EMPTY_BOWL;
        addedBase = null;
        mixProgress = 0.0;
        lastStirPoint = null;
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

    private IngredientItem.Tool getBowlToolForBase(IngredientItem.Type base) {
        if (base == IngredientItem.Type.DOUGH) return IngredientItem.Tool.BOWL_DOUGH;
        if (base == IngredientItem.Type.BATTER) return IngredientItem.Tool.BOWL_BATTER;
        if (base == IngredientItem.Type.FLOUR) return IngredientItem.Tool.BOWL_FLOUR;
        return IngredientItem.Tool.MIXING_BOWL;
    }

    private void spawnBurst(int cx, int cy, int count, Color baseColor, boolean upward) {
        for (int i = 0; i < count; i++) {
            double angle = rng.nextDouble() * Math.PI * 2;
            double speed = 28 + rng.nextDouble() * 65;
            double vx = Math.cos(angle) * speed;
            double vy = upward ? -(35 + rng.nextDouble() * 55) : Math.sin(angle) * speed - 20;
            double life = 0.45 + rng.nextDouble() * 0.35;
            double size = 5 + rng.nextDouble() * 6;
            particles.add(new KitchenParticle(cx, cy, vx, vy, life, size, baseColor));
        }
    }

    private void showPopTag(String text) {
        popTagText = text;
        popTagTimer = 1.1;
    }

    private void advanceMix(double amount) {
        if (stage != CookStage.NEEDS_MIXING) return;
        mixProgress = Math.min(1.0, mixProgress + amount);
        stirAngle += amount * 16.0;
        actionAnim = 1.0;

        int cx = bowlBounds.x + bowlBounds.width / 2;
        int cy = bowlBounds.y + 98;
        spawnBurst(cx, cy - 8, 2, new Color(255, 244, 214, 210), true);

        if (mixProgress >= 1.0) {
            stage = CookStage.READY_TO_BAKE;
            SoundManager.playCashSound();
            showPopTag(addedBase == IngredientItem.Type.DOUGH ? "Rolled!" : "Mixed!");
            spawnBurst(cx, cy, 12, new Color(255, 218, 125, 220), false);
            statusBanner = "Smooth & ready! Drag the tray from the Bowl into the Oven!";
        } else {
            int pct = (int) Math.round(mixProgress * 100);
            statusBanner = "Swirl or click inside to work the dough/batter! (" + pct + "%)";
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        long now = System.nanoTime();
        double dt = Math.min(0.05, (now - lastFrameNanos) / 1_000_000_000.0);
        lastFrameNanos = now;

        animTime += dt * 3.0;
        if (actionAnim > 0) {
            actionAnim = Math.max(0.0, actionAnim - dt * 2.5);
        }
        if (popTagTimer > 0) {
            popTagTimer = Math.max(0.0, popTagTimer - dt);
        }

        Iterator<KitchenParticle> it = particles.iterator();
        while (it.hasNext()) {
            KitchenParticle p = it.next();
            p.life -= dt;
            if (p.life <= 0) {
                it.remove();
            } else {
                p.x += p.vx * dt;
                p.y += p.vy * dt;
                p.vy += 95 * dt;
            }
        }

        if (stage == CookStage.BAKING) {
            bakeSeconds += dt;
            steamSpawnTimer += dt;
            if (steamSpawnTimer >= 0.22) {
                steamSpawnTimer = 0.0;
                int sx = ovenBounds.x + ovenBounds.width / 2 + rng.nextInt(36) - 18;
                int sy = ovenBounds.y + 135;
                particles.add(new KitchenParticle(sx, sy, rng.nextDouble() * 14 - 7, -38 - rng.nextDouble() * 20,
                        0.75, 8 + rng.nextDouble() * 5, new Color(255, 250, 240, 140)));
            }

            if (bakeSeconds >= GOLDEN_START && bakeSeconds <= GOLDEN_END) {
                statusBanner = "GOLDEN ZONE! Click the Oven to pull it out!";
            } else if (bakeSeconds > GOLDEN_END && bakeSeconds < BURN_TIME) {
                statusBanner = "HURRY! Getting too hot — click the Oven!";
            } else if (bakeSeconds >= BURN_TIME) {
                stage = CookStage.BURNT;
                SoundManager.playBuzzSound();
                showPopTag("Burnt!");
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

                if (stage == CookStage.NEEDS_MIXING && bowlBounds.contains(p)) {
                    lastStirPoint = p;
                    advanceMix(0.25);
                    repaint();
                    return;
                }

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
                Point p = e.getPoint();

                if (stage == CookStage.NEEDS_MIXING && bowlBounds.contains(p)) {
                    if (lastStirPoint != null) {
                        double dist = p.distance(lastStirPoint);
                        if (dist >= 12) {
                            advanceMix(Math.min(0.14, dist / 180.0));
                            lastStirPoint = p;
                        }
                    } else {
                        lastStirPoint = p;
                    }
                    repaint();
                    return;
                }

                if (draggedIngredient != null || draggingMixedDough) {
                    cursorPoint = p;
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                Point p = e.getPoint();
                lastStirPoint = null;

                if (draggingMixedDough) {
                    if (ovenBounds.contains(p) && stage == CookStage.READY_TO_BAKE) {
                        stage = CookStage.BAKING;
                        bakeSeconds = 0.0;
                        SoundManager.playBagSound();
                        showPopTag("Baking!");
                        statusBanner = "Baking... Watch it rise & pull out in the GREEN zone!";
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

                if (backToCounterBtn.contains(p)) {
                    SoundManager.playClickSound();
                    if (onReturnToCounter != null) {
                        onReturnToCounter.accept(new ArrayList<>(packedBag));
                    }
                    return;
                }

                if (resetBowlBtn.contains(p) && currentOrderIndex < orderItems.size()) {
                    SoundManager.playClickSound();
                    resetStationForCurrentItem();
                    repaint();
                    return;
                }

                if (stage == CookStage.BAKING && ovenBounds.contains(p)) {
                    if (bakeSeconds < GOLDEN_START) {
                        SoundManager.playBuzzSound();
                        showPopTag("Too Raw!");
                        statusBanner = "Still raw! Let it bake until the GREEN Golden Zone!";
                    } else {
                        stage = CookStage.NEEDS_TOPPING;
                        actionAnim = 1.0;
                        SoundManager.playCashSound();
                        showPopTag("Golden Bake!");
                        spawnBurst(plateBounds.x + plateBounds.width / 2, plateBounds.y + 100, 12,
                                new Color(255, 224, 110, 220), false);
                        BakeryItem target = getActiveTargetItem();
                        IngredientItem.Recipe rec = IngredientItem.getRecipeFor(target);
                        statusBanner = "Golden & warm! Drag " + rec.topping.displayName + " onto the Plate!";
                    }
                    repaint();
                    return;
                }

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
                actionAnim = 1.0;
                SoundManager.playBagSound();
                spawnBurst(bowlBounds.x + bowlBounds.width / 2, bowlBounds.y + 92, 8,
                        new Color(255, 245, 220, 210), true);
                statusBanner = "Nice! Now add " + rec.mixer.displayName + " to the Bowl!";
            } else {
                SoundManager.playBuzzSound();
                statusBanner = "Wrong base! This recipe needs " + rec.base.displayName + ".";
            }
            return;
        }

        if (stage == CookStage.HAS_BASE && bowlBounds.contains(p)) {
            if (dropped == rec.mixer) {
                stage = CookStage.NEEDS_MIXING;
                mixProgress = 0.0;
                actionAnim = 1.0;
                SoundManager.playBagSound();
                spawnBurst(bowlBounds.x + bowlBounds.width / 2, bowlBounds.y + 92, 8,
                        new Color(255, 232, 185, 210), true);
                statusBanner = (addedBase == IngredientItem.Type.DOUGH)
                    ? "Swirl or click to roll out the dough on the board!"
                    : "Swirl your mouse or click inside the Bowl to mix!";
            } else {
                SoundManager.playBuzzSound();
                statusBanner = "Not quite! Add " + rec.mixer.displayName + " next.";
            }
            return;
        }

        if (stage == CookStage.NEEDS_TOPPING && plateBounds.contains(p)) {
            if (dropped == rec.topping) {
                actionAnim = 1.0;
                SoundManager.playCashSound();
                int pcx = plateBounds.x + plateBounds.width / 2;
                int pcy = plateBounds.y + 98;
                Color burstCol = (dropped == IngredientItem.Type.STRAWBERRY_FROSTING || dropped == IngredientItem.Type.STRAWBERRIES || dropped == IngredientItem.Type.JAM)
                    ? new Color(245, 118, 142, 230)
                    : (dropped == IngredientItem.Type.CHOCOLATE_GLAZE || dropped == IngredientItem.Type.CHOC_CHIPS)
                    ? new Color(118, 72, 46, 230)
                    : new Color(255, 216, 102, 230);
                spawnBurst(pcx, pcy, 16, burstCol, false);
                showPopTag("Yummy!");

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

    private void drawTrayWithDough(Graphics2D g2, int cx, int cy, int traySize, double bakeRatio, boolean isBurnt) {
        IngredientItem.drawTool(g2, IngredientItem.Tool.BAKING_TRAY, cx, cy + 4, traySize);

        if (isBurnt) {
            IngredientItem.drawTool(g2, IngredientItem.Tool.ASH, cx, cy - 4, (int) (traySize * 0.65));
            return;
        }

        BakeryItem target = getActiveTargetItem();
        String key = (target != null) ? (target.getName() + " " + target.getType().name()).toUpperCase() : "";

        double t = Math.max(0.0, Math.min(1.0, bakeRatio));
        int r = (int) Math.round(246 + (196 - 246) * t);
        int g = (int) Math.round(220 + (132 - 220) * t);
        int b = (int) Math.round(168 + (58 - 168) * t);
        Color rawColor = new Color(r, g, b);
        Color shadeColor = new Color(Math.max(0, r - 38), Math.max(0, g - 36), Math.max(0, b - 28));

        int puff = (int) Math.round(t * 5.0);
        int doughY = cy - 6 - puff / 2;

        if (key.contains("DONUT") || key.contains("BAGEL")) {
            g2.setColor(rawColor);
            g2.fillOval(cx - 18, doughY - 10 - puff / 2, 36, 22 + puff);
            g2.setColor(shadeColor);
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval(cx - 18, doughY - 10 - puff / 2, 36, 22 + puff);
            g2.setColor(new Color(185, 138, 96));
            g2.fillOval(cx - 6, doughY - 3, 12, 8);
        } else if (key.contains("BREAD") || key.contains("BAGUETTE") || key.contains("LOAF")) {
            g2.setColor(rawColor);
            g2.fillRoundRect(cx - 22, doughY - 11 - puff / 2, 44, 22 + puff, 16, 16);
            g2.setColor(shadeColor);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(cx - 22, doughY - 11 - puff / 2, 44, 22 + puff, 16, 16);
            g2.drawLine(cx - 8, doughY - 7, cx - 4, doughY + 4);
            g2.drawLine(cx + 4, doughY - 7, cx + 8, doughY + 4);
        } else if (key.contains("PRETZEL")) {
            g2.setColor(rawColor);
            g2.setStroke(new BasicStroke(5f + (float) (t * 1.5), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawOval(cx - 16, doughY - 9, 32, 18);
            g2.drawArc(cx - 12, doughY - 14, 14, 14, 0, 270);
            g2.drawArc(cx - 2, doughY - 14, 14, 14, -90, 270);
        } else {
            int[] offsetsX = {-12, 12, 0};
            int[] offsetsY = {2, 2, -6};
            for (int i = 0; i < offsetsX.length; i++) {
                int mx = cx + offsetsX[i];
                int my = doughY + offsetsY[i] - puff / 2;
                g2.setColor(rawColor);
                g2.fillOval(mx - 9, my - 7, 18, 14 + puff / 2);
                g2.setColor(shadeColor);
                g2.setStroke(new BasicStroke(1.6f));
                g2.drawOval(mx - 9, my - 7, 18, 14 + puff / 2);
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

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

        for (KitchenParticle p : particles) {
            float alphaRatio = (float) Math.max(0.0, Math.min(1.0, p.life / p.maxLife));
            Color c = new Color(p.color.getRed(), p.color.getGreen(), p.color.getBlue(),
                    (int) (p.color.getAlpha() * alphaRatio));
            g2.setColor(c);
            g2.fillOval((int) Math.round(p.x - p.size / 2), (int) Math.round(p.y - p.size / 2),
                    (int) Math.round(p.size), (int) Math.round(p.size));
        }

        if (popTagTimer > 0 && !popTagText.isEmpty()) {
            double floatUp = (1.1 - popTagTimer) * 28.0;
            g2.setFont(new Font("Arial", Font.BOLD, 17));
            g2.setColor(new Color(78, 44, 28));
            g2.drawString(popTagText, 382, (int) (222 - floatUp));
            g2.setColor(new Color(255, 232, 110));
            g2.drawString(popTagText, 380, (int) (220 - floatUp));
        }

        if (draggedIngredient != null && cursorPoint != null) {
            g2.setColor(new Color(255, 240, 180, 140));
            g2.fillOval(cursorPoint.x - 28, cursorPoint.y - 28, 56, 56);
            draggedIngredient.drawIcon(g2, cursorPoint.x, cursorPoint.y, 52);
        } else if (draggingMixedDough && cursorPoint != null) {
            drawTrayWithDough(g2, cursorPoint.x, cursorPoint.y, 58, 0.0, false);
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
        int glowPulse = (int) (Math.sin(animTime * 4.5) * 20);
        g2.setColor(hot ? new Color(248, Math.max(105, Math.min(225, 152 + glowPulse)), 48) : new Color(56, 36, 30));
        g2.fillRoundRect(winX, winY, winW, winH, 14, 14);
        g2.setColor(new Color(218, 168, 88));
        g2.setStroke(new BasicStroke(3f));
        g2.drawRoundRect(winX, winY, winW, winH, 14, 14);

        if (stage == CookStage.BAKING) {
            double bakeRatio = Math.min(1.0, bakeSeconds / BURN_TIME);
            int traySize = 70 + (int) (bakeRatio * 12);
            int riseY = (int) (bakeRatio * 6);
            drawTrayWithDough(g2, winX + winW / 2, winY + winH / 2 + 4 - riseY, traySize, bakeRatio, false);
        } else if (stage == CookStage.BURNT) {
            drawTrayWithDough(g2, winX + winW / 2, winY + winH / 2 + 4, 76, 1.0, true);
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

        int wobbleX = (int) (Math.sin(animTime * 8.0) * actionAnim * 4.0);
        int cx = bowlBounds.x + bowlBounds.width / 2 + wobbleX;
        int cy = bowlBounds.y + 98;

        if (stage == CookStage.EMPTY_BOWL) {
            IngredientItem.drawTool(g2, IngredientItem.Tool.EMPTY_BOWL, cx, cy, 82);
        } else if (stage == CookStage.HAS_BASE) {
            IngredientItem.drawTool(g2, getBowlToolForBase(addedBase), cx, cy, 84);
        } else if (stage == CookStage.NEEDS_MIXING) {
            if (addedBase == IngredientItem.Type.DOUGH) {
                // Smooth back-and-forth rolling motion with subtle tilt & dough stretch
                double wave = Math.sin(stirAngle * 1.4);
                int rollX = (int) (wave * 10);
                int rollY = (int) (Math.cos(stirAngle * 2.8) * 3);
                double tilt = wave * 0.09;
                double stretchX = 1.0 + Math.abs(wave) * 0.06;
                double squashY = 1.0 - Math.abs(wave) * 0.04;
                IngredientItem.drawToolAnimated(
                    g2, IngredientItem.Tool.ROLLING_PIN_BOARD,
                    cx + rollX, cy + rollY, 92, tilt, stretchX, squashY
                );
            } else {
                IngredientItem.drawTool(g2, getBowlToolForBase(addedBase), cx, cy + 4, 82);
                int orbitX = (int) (Math.cos(stirAngle) * 14);
                int orbitY = (int) (Math.sin(stirAngle) * 6) - 24;
                IngredientItem.drawToolUpsideDown(g2, IngredientItem.Tool.WHISK, cx + orbitX, cy + orbitY, 52);
            }

            int pct = (int) Math.round(mixProgress * 100);
            g2.setColor(new Color(88, 52, 34));
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.drawString("SWIRL OR CLICK TO MIX (" + pct + "%)", bowlBounds.x + 18, bowlBounds.y + 166);
        } else if (stage == CookStage.READY_TO_BAKE) {
            drawTrayWithDough(g2, cx, cy, 82, 0.0, false);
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

        if (stage == CookStage.NEEDS_TOPPING) {
            IngredientItem.drawTool(g2, IngredientItem.Tool.EMPTY_PLATE, cx, cy + 8, 84);
            int bagTilt = (int) (Math.sin(animTime * 4.0) * 5);
            IngredientItem.drawTool(g2, IngredientItem.Tool.PIPING_BAG, cx + 32 + bagTilt, cy - 24, 54);
            g2.setColor(new Color(168, 86, 48));
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.drawString("Drag Topping onto Plate!", plateBounds.x + 34, plateBounds.y + 166);
        } else if (stage == CookStage.ITEM_DONE && !packedBag.isEmpty()) {
            IngredientItem.drawTool(g2, IngredientItem.Tool.EMPTY_PLATE, cx, cy + 12, 82);
            BakeryItem lastFinished = packedBag.get(packedBag.size() - 1);
            lastFinished.drawIcon(g2, cx, cy - 10, 62);
        } else {
            IngredientItem.drawTool(g2, IngredientItem.Tool.EMPTY_PLATE, cx, cy, 80);
        }
    }

    private void drawIngredientShelf(Graphics2D g2) {
        drawWoodCard(g2, shelfCardBounds.x, shelfCardBounds.y, shelfCardBounds.width, shelfCardBounds.height, false);

        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 15));
        g2.drawString("PANTRY SHELF", shelfCardBounds.x + 18, shelfCardBounds.y + 30);

        int maxOffset = getMaxRowOffset();
        g2.setFont(new Font("Arial", Font.BOLD, 12));
        g2.setColor(new Color(128, 86, 56));
        g2.drawString("Row " + (shelfRowOffset + 1) + "/" + (maxOffset + 1), shelfCardBounds.x + 286, shelfCardBounds.y + 30);

        drawMiniScrollBtn(g2, shelfUpBtn, true, shelfRowOffset > 0);
        drawMiniScrollBtn(g2, shelfDownBtn, false, shelfRowOffset < maxOffset);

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
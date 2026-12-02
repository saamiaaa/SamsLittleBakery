package com.samsbakery.ui;

import com.samsbakery.model.AmbientParticle;
import com.samsbakery.model.BakeryItem;
import com.samsbakery.model.Customer;
import com.samsbakery.model.RegularCustomer;
import com.samsbakery.model.VipCustomer;
import javax.imageio.ImageIO;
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
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class GamePanel extends JPanel implements ActionListener {
    public static final int PANEL_WIDTH = 1000;
    public static final int PANEL_HEIGHT = 800;

    private BufferedImage bakeryBg;
    private BufferedImage bagEmptyImg;
    private BufferedImage bagFullImg;

    // ENCAPSULATION: Game state & daily receipt tracking variables
    private int coins;
    private int currentDay;
    private boolean isPaused;
    private boolean isPauseHovered;
    private boolean hasGameStarted;
    private boolean inKitchenMode = false;

    private int customersServedToday = 0;
    private int vipsPleasedToday = 0;
    private int coinsEarnedToday = 0;
    private double endOfDayPauseTimer = -1.0;

    // Sequential Customer Queue & Persistent Kitchen Drafts
    private List<Customer> customerQueue;
    private final Map<Customer, KitchenPanel.OrderDraft> kitchenDrafts = new IdentityHashMap<>();
    private Customer activeKitchenCustomer = null;

    private int totalCustomersSpawned = 0;
    private int customersCompletedToday = 0;
    private int customersPerDay = 6;
    private double spawnCountdownSeconds = 2.2;

    // Countertop Kitchen Button & Shopping Bag
    private Rectangle goToKitchenBounds;
    private boolean isKitchenBtnHovered = false;
    private List<BakeryItem> bagItems;
    private Rectangle bagBoxBounds;
    private Rectangle clearBagBounds;
    private boolean isDraggingBag = false;
    private Point dragCursorPoint = null;

    private String feedbackText = "";
    private double feedbackSeconds = 0.0;

    // High-precision delta-time animation clock
    private Timer animationTimer;
    private long lastFrameNanos;
    private double animTime = 0.0;
    private double blinkClock = 0.0;
    private boolean isSamBlinking = false;
    private ArrayList<AmbientParticle> ambientParticles;

    private Rectangle pauseBtnBounds;
    private PausePopup pausePopup;
    private InstructionsPopup instructionsPopup;
    private DaySummaryPopup daySummaryPopup;
    private Runnable onExitToMenu;
    private Consumer<KitchenPanel.OrderDraft> onOpenKitchenDraft;

    public GamePanel(Runnable onExitToMenu, Consumer<KitchenPanel.OrderDraft> onOpenKitchenDraft) {
        this.onExitToMenu = onExitToMenu;
        this.onOpenKitchenDraft = onOpenKitchenDraft;
        setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        setDoubleBuffered(true);

        this.coins = 0;
        this.currentDay = 1;
        this.isPaused = false;
        this.isPauseHovered = false;
        this.hasGameStarted = false;

        this.customerQueue = new ArrayList<>();
        this.bagItems = new ArrayList<>();

        this.pauseBtnBounds = new Rectangle(24, 20, 128, 50);
        this.pausePopup = new PausePopup(PANEL_WIDTH, PANEL_HEIGHT);
        this.instructionsPopup = new InstructionsPopup(PANEL_WIDTH, PANEL_HEIGHT);
        this.daySummaryPopup = new DaySummaryPopup(PANEL_WIDTH, PANEL_HEIGHT);

        loadAssets();
        SoundManager.init();
        BakeryItem.ensureSpritesLoaded();
        setupCounterHitboxes();
        setupAmbientAnimations();
        setupMouseControls();

        lastFrameNanos = System.nanoTime();
        animationTimer = new Timer(14, this);
        animationTimer.setCoalesce(true);
        animationTimer.start();
    }

    private void setupCounterHitboxes() {
        int y = 696;
        goToKitchenBounds = new Rectangle(310, y, 240, 84);
        bagBoxBounds = new Rectangle(570, y, 86, 84);
        clearBagBounds = new Rectangle(668, y + 24, 62, 36);
    }

    // Called by Main.java when returning from KitchenPanel with saved draft + packed bag
    public void receiveKitchenReturn(KitchenPanel.OrderDraft updatedDraft) {
        this.inKitchenMode = false;
        if (activeKitchenCustomer != null && updatedDraft != null) {
            kitchenDrafts.put(activeKitchenCustomer, updatedDraft);
            if (!updatedDraft.packedBag.isEmpty()) {
                this.bagItems.clear();
                this.bagItems.addAll(updatedDraft.packedBag);
                this.feedbackText = "Freshly baked! Drag Bag to Customer!";
                this.feedbackSeconds = 2.2;
            }
        }
        this.activeKitchenCustomer = null;
        this.lastFrameNanos = System.nanoTime();
        repaint();
    }

    public void receiveBakedBagFromKitchen(List<BakeryItem> freshlyBaked) {
        this.inKitchenMode = false;
        this.activeKitchenCustomer = null;
        if (freshlyBaked != null && !freshlyBaked.isEmpty()) {
            this.bagItems.clear();
            this.bagItems.addAll(freshlyBaked);
            this.feedbackText = "Freshly baked! Drag Bag to Customer!";
            this.feedbackSeconds = 2.2;
        }
        this.lastFrameNanos = System.nanoTime();
        repaint();
    }

    public void tickVipTimersFromKitchen(double dt) {
        if (isPaused || daySummaryPopup.isVisible()) return;
        for (Customer c : customerQueue) {
            if (c instanceof VipCustomer) {
                ((VipCustomer) c).tickPatienceOnly(dt);
                if (c.isPatienceExpired() && c.getState() == Customer.State.LEAVING_ANGRY) {
                    kitchenDrafts.remove(c);
                    if (c == activeKitchenCustomer) {
                        activeKitchenCustomer = null;
                    }
                }
            }
        }
    }

    public boolean isActiveKitchenVipExpired() {
        return activeKitchenCustomer != null && activeKitchenCustomer.isPatienceExpired();
    }

    private void spawnNextInQueue() {
        if (totalCustomersSpawned >= customersPerDay) return;

        int slotIndex = customerQueue.size();
        Customer next;

        if (totalCustomersSpawned >= 2 && totalCustomersSpawned % 3 == 2) {
            next = new VipCustomer(totalCustomersSpawned, slotIndex, currentDay);
        } else {
            next = new RegularCustomer(totalCustomersSpawned, slotIndex, currentDay);
        }

        customerQueue.add(next);
        totalCustomersSpawned++;
    }

    private int getAllowedQueueCapacity() {
        if (currentDay <= 2) {
            return (customersCompletedToday == 0) ? 1 : 2;
        }
        return 4;
    }

    private double getNextSpawnInterval() {
        if (currentDay == 1) return 3.4;
        if (currentDay == 2) return 2.8;
        return 1.5;
    }

    private void loadAssets() {
        try {
            bakeryBg = ImageIO.read(new File("assets/bg_bakery.PNG"));
            bagEmptyImg = ImageIO.read(new File("assets/bag_empty.png"));
            bagFullImg = ImageIO.read(new File("assets/bag_full.png"));
        } catch (IOException e) {
            System.err.println("Error loading assets in GamePanel.");
            e.printStackTrace();
        }
    }

    private void setupAmbientAnimations() {
        ambientParticles = new ArrayList<>();

        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.ZZZ, 845, 610, 0.52, 0.0, 15));
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.ZZZ, 855, 592, 0.52, 2.1, 13));

        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.STEAM, 615, 415, 0.68, 0.0, 10));
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.STEAM, 650, 412, 0.62, 1.8, 10));
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.STEAM, 682, 416, 0.72, 3.4, 10));

        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.SPARKLE, 180, 260, 0.38, 0.4, 5));
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.SPARKLE, 320, 420, 0.32, 1.9, 4));
        ambientParticles.add(new AmbientParticle(AmbientParticle.Type.SPARKLE, 760, 240, 0.42, 2.7, 5));

        Color goldLeaf = new Color(236, 178, 72, 235);
        Color orangeLeaf = new Color(224, 122, 68, 235);
        Color redLeaf = new Color(198, 88, 74, 230);

        ambientParticles.add(new AmbientParticle(80, 55, 1.05, 0.36, 0.0, 14, goldLeaf));
        ambientParticles.add(new AmbientParticle(340, 35, 0.90, 0.30, 1.7, 12, orangeLeaf));
        ambientParticles.add(new AmbientParticle(620, 75, 1.15, 0.40, 3.2, 13, redLeaf));
        ambientParticles.add(new AmbientParticle(830, 45, 0.85, 0.32, 4.5, 14, goldLeaf));
        ambientParticles.add(new AmbientParticle(210, 120, 0.98, 0.35, 5.4, 11, orangeLeaf));

        Color sageGreen = new Color(118, 156, 86, 235);
        Color brightLeafGreen = new Color(148, 184, 96, 235);
        Color deepVineGreen = new Color(92, 132, 74, 235);

        ambientParticles.add(new AmbientParticle(386, 352, 0.2, 13, sageGreen));
        ambientParticles.add(new AmbientParticle(408, 385, 1.5, 12, brightLeafGreen));
        ambientParticles.add(new AmbientParticle(394, 412, 2.8, 11, deepVineGreen));

        ambientParticles.add(new AmbientParticle(292, 636, 0.7, 14, brightLeafGreen));
        ambientParticles.add(new AmbientParticle(328, 642, 2.1, 13, sageGreen));
        ambientParticles.add(new AmbientParticle(310, 622, 3.4, 12, brightLeafGreen));

        ambientParticles.add(new AmbientParticle(95, 515, 1.1, 13, sageGreen));
        ambientParticles.add(new AmbientParticle(148, 535, 2.5, 12, deepVineGreen));

        ambientParticles.add(new AmbientParticle(235, 222, 0.5, 14, brightLeafGreen));
        ambientParticles.add(new AmbientParticle(795, 225, 1.9, 14, sageGreen));
        ambientParticles.add(new AmbientParticle(868, 212, 3.1, 13, brightLeafGreen));
    }

    public void addCoins(int amount) {
        this.coins += amount;
        this.coinsEarnedToday += amount;
        repaint();
    }

    public int getCoins() { return coins; }
    public int getCurrentDay() { return currentDay; }
    public boolean isPaused() { return isPaused; }

    @Override
    public void actionPerformed(ActionEvent e) {
        long now = System.nanoTime();
        double dt = Math.min(0.05, (now - lastFrameNanos) / 1_000_000_000.0);
        lastFrameNanos = now;

        if (!isPaused && !inKitchenMode) {
            animTime += dt * 3.0;

            blinkClock += dt;
            if (!isSamBlinking && blinkClock >= 1.5) {
                isSamBlinking = true;
                blinkClock = 0.0;
            } else if (isSamBlinking && blinkClock >= 0.13) {
                isSamBlinking = false;
                blinkClock = 0.0;
            }

            if (feedbackSeconds > 0) {
                feedbackSeconds -= dt;
                if (feedbackSeconds <= 0) feedbackText = "";
            }

            if (hasGameStarted && !daySummaryPopup.isVisible()) {
                if (customerQueue.size() < getAllowedQueueCapacity() && totalCustomersSpawned < customersPerDay) {
                    spawnCountdownSeconds -= dt;
                    if (spawnCountdownSeconds <= 0) {
                        spawnNextInQueue();
                        spawnCountdownSeconds = getNextSpawnInterval();
                    }
                }

                boolean queueShifted = false;
                for (int i = customerQueue.size() - 1; i >= 0; i--) {
                    Customer c = customerQueue.get(i);
                    c.updateWithDelta(dt, animTime);
                    if (c.isOffScreen()) {
                        if (c.getState() == Customer.State.LEAVING_ANGRY || c.getState() == Customer.State.LEAVING_SAD) {
                            customersCompletedToday++;
                        }
                        kitchenDrafts.remove(c);
                        customerQueue.remove(i);
                        queueShifted = true;
                    }
                }

                if (queueShifted) {
                    for (int i = 0; i < customerQueue.size(); i++) {
                        customerQueue.get(i).advanceQueueSlot(i);
                    }
                }

                if (customerQueue.isEmpty() && totalCustomersSpawned >= customersPerDay) {
                    if (endOfDayPauseTimer < 0) {
                        endOfDayPauseTimer = 0.85;
                    } else {
                        endOfDayPauseTimer -= dt;
                        if (endOfDayPauseTimer <= 0) {
                            endOfDayPauseTimer = -1.0;
                            SoundManager.playCashSound();
                            daySummaryPopup.show(
                                currentDay,
                                customersServedToday,
                                customersPerDay,
                                vipsPleasedToday,
                                coinsEarnedToday,
                                coins
                            );
                        }
                    }
                }
            }

            for (AmbientParticle p : ambientParticles) {
                p.update(animTime);
            }
            repaint();
        }
    }

    private void startNextDay() {
        currentDay++;
        totalCustomersSpawned = 0;
        customersCompletedToday = 0;
        customersServedToday = 0;
        vipsPleasedToday = 0;
        coinsEarnedToday = 0;
        customersPerDay = (currentDay <= 2) ? 6 : 9;
        spawnCountdownSeconds = 2.0;
        kitchenDrafts.clear();
        activeKitchenCustomer = null;
        bagItems.clear();

        feedbackText = (currentDay == 3) ? "Day 3: Rush Hour!" : "Day " + currentDay + " Started!";
        feedbackSeconds = 2.4;
    }

    private void deliverBagToFrontCustomer() {
        if (customerQueue.isEmpty() || bagItems.isEmpty()) return;
        Customer front = customerQueue.get(0);
        if (front.getState() != Customer.State.ORDERING) return;

        kitchenDrafts.remove(front);

        if (front.matchesBag(bagItems)) {
            int tip = front.calculateTip();
            int earned = front.getTotalOrderValue() + tip;
            addCoins(earned);
            SoundManager.playCashSound();

            front.leaveHappy();
            customersCompletedToday++;
            customersServedToday++;

            if (front instanceof VipCustomer) {
                vipsPleasedToday++;
                feedbackText = "VIP Bonus! +$" + earned + "!";
            } else {
                feedbackText = "+$" + earned + " Coins!";
            }
            feedbackSeconds = 1.8;
        } else {
            SoundManager.playBuzzSound();
            if (front instanceof VipCustomer) {
                front.leaveAngry();
            } else {
                front.leaveSad();
            }
            customersCompletedToday++;
            feedbackText = "Wrong order!";
            feedbackSeconds = 1.6;
        }

        bagItems.clear();
    }

    private boolean hasOrderingCustomer() {
        return !customerQueue.isEmpty() && customerQueue.get(0).getState() == Customer.State.ORDERING;
    }

    private void setupMouseControls() {
        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (instructionsPopup.isVisible()) {
                    instructionsPopup.handleMouseMove(e.getPoint());
                    repaint();
                    return;
                }

                if (daySummaryPopup.isVisible()) {
                    daySummaryPopup.handleMouseMove(e.getPoint());
                    repaint();
                    return;
                }

                if (!pausePopup.isVisible()) {
                    boolean pauseHov = pauseBtnBounds.contains(e.getPoint());
                    boolean kitchenHov = goToKitchenBounds.contains(e.getPoint()) && hasOrderingCustomer();
                    if (pauseHov != isPauseHovered || kitchenHov != isKitchenBtnHovered) {
                        isPauseHovered = pauseHov;
                        isKitchenBtnHovered = kitchenHov;
                        repaint();
                    }
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (instructionsPopup.isVisible() || daySummaryPopup.isVisible()
                        || pausePopup.isVisible() || isPaused) return;

                if (!bagItems.isEmpty() && bagBoxBounds.contains(e.getPoint())) {
                    isDraggingBag = true;
                    dragCursorPoint = e.getPoint();
                    repaint();
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (isDraggingBag) {
                    dragCursorPoint = e.getPoint();
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (isDraggingBag) {
                    if (!customerQueue.isEmpty()) {
                        Customer front = customerQueue.get(0);
                        if (front.getState() == Customer.State.ORDERING
                                && front.getDropZoneBounds().contains(e.getPoint())) {
                            deliverBagToFrontCustomer();
                        }
                    }
                    isDraggingBag = false;
                    dragCursorPoint = null;
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (instructionsPopup.isVisible()) {
                    if (instructionsPopup.handleClick(e.getPoint())) {
                        SoundManager.playClickSound();
                        hasGameStarted = true;
                        spawnCountdownSeconds = 2.0;
                        lastFrameNanos = System.nanoTime();
                    }
                    repaint();
                    return;
                }

                if (daySummaryPopup.isVisible()) {
                    if (daySummaryPopup.handleClick(e.getPoint())) {
                        SoundManager.playClickSound();
                        startNextDay();
                        lastFrameNanos = System.nanoTime();
                    }
                    repaint();
                    return;
                }

                if (pausePopup.isVisible()) {
                    SoundManager.playClickSound();
                    pausePopup.handleClick(e.getPoint());
                    isPaused = pausePopup.isVisible();

                    if (pausePopup.isExitRequested()) {
                        pausePopup.resetExitRequest();
                        if (onExitToMenu != null) {
                            onExitToMenu.run();
                        }
                    }
                    lastFrameNanos = System.nanoTime();
                    repaint();
                    return;
                }

                if (pauseBtnBounds.contains(e.getPoint())) {
                    SoundManager.playClickSound();
                    isPaused = true;
                    isPauseHovered = false;
                    pausePopup.setVisible(true);
                    repaint();
                    return;
                }

                if (goToKitchenBounds.contains(e.getPoint()) && hasOrderingCustomer()) {
                    SoundManager.playClickSound();
                    Customer front = customerQueue.get(0);
                    activeKitchenCustomer = front;
                    inKitchenMode = true;

                    KitchenPanel.OrderDraft draft = kitchenDrafts.computeIfAbsent(
                        front,
                        (cust) -> new KitchenPanel.OrderDraft(cust.getOrder())
                    );
                    if (front instanceof VipCustomer) {
                        draft.vipPatienceRatio = front.getPatienceRatio();
                    } else {
                        draft.vipPatienceRatio = -1.0;
                    }

                    if (onOpenKitchenDraft != null) {
                        onOpenKitchenDraft.accept(draft);
                    }
                    return;
                }

                if (!bagItems.isEmpty() && clearBagBounds.contains(e.getPoint())) {
                    SoundManager.playClickSound();
                    bagItems.clear();
                    if (!customerQueue.isEmpty()) {
                        kitchenDrafts.remove(customerQueue.get(0));
                    }
                    repaint();
                }
            }
        };

        addMouseListener(adapter);
        addMouseMotionListener(adapter);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (bakeryBg != null) {
            g2.drawImage(bakeryBg, 0, 0, getWidth(), getHeight(), null);
        }

        if (isSamBlinking) {
            drawSamBlink(g2);
        }

        drawLanternGlow(g2, 106, 315, 78);
        drawLanternGlow(g2, 648, 342, 70);

        for (AmbientParticle p : ambientParticles) {
            p.draw(g2);
        }

        for (int i = customerQueue.size() - 1; i >= 0; i--) {
            customerQueue.get(i).draw(g2);
        }

        drawCounterKitchenAndBag(g2);

        if (isDraggingBag && dragCursorPoint != null && bagFullImg != null) {
            g2.drawImage(bagFullImg, dragCursorPoint.x - 28, dragCursorPoint.y - 30, 56, 60, null);
        }

        if (!feedbackText.isEmpty()) {
            g2.setFont(new Font("Arial", Font.BOLD, 22));
            g2.setColor(new Color(88, 52, 34));
            g2.drawString(feedbackText, 382, 412);
            g2.setColor(new Color(255, 232, 110));
            g2.drawString(feedbackText, 380, 410);
        }

        drawPauseButton(g2);
        drawTopRightHUD(g2);
        instructionsPopup.draw(g2, getWidth(), getHeight());
        daySummaryPopup.draw(g2, getWidth(), getHeight());
        pausePopup.draw(g2);

        Toolkit.getDefaultToolkit().sync();
    }

    private void drawCounterKitchenAndBag(Graphics2D g2) {
        boolean readyToCook = hasOrderingCustomer();
        boolean hasSavedDraft = readyToCook && kitchenDrafts.containsKey(customerQueue.get(0));
        int lift = (readyToCook && isKitchenBtnHovered) ? -2 : 0;

        drawCozyBadgeFrame(g2, goToKitchenBounds.x, goToKitchenBounds.y + lift,
                           goToKitchenBounds.width, goToKitchenBounds.height, readyToCook);

        g2.setColor(readyToCook ? new Color(188, 86, 44) : new Color(156, 134, 114));
        g2.setFont(new Font("Arial", Font.BOLD, 18));
        String title = !readyToCook ? "Waiting for Order..." : (hasSavedDraft ? "Resume Order ->" : "Cook Order ->");
        g2.drawString(title, goToKitchenBounds.x + (readyToCook ? 46 : 34), goToKitchenBounds.y + lift + 38);

        g2.setColor(new Color(118, 78, 52));
        g2.setFont(new Font("Arial", Font.PLAIN, 12));
        String sub = !readyToCook ? "Customers arriving soon" : (hasSavedDraft ? "Continue in Kitchen" : "Enter Kitchen to Bake");
        g2.drawString(sub, goToKitchenBounds.x + 56, goToKitchenBounds.y + lift + 62);

        boolean hasItems = !bagItems.isEmpty();
        drawCozyBadgeFrame(g2, bagBoxBounds.x, bagBoxBounds.y, bagBoxBounds.width, bagBoxBounds.height, hasItems && !isDraggingBag);

        if (!isDraggingBag) {
            BufferedImage activeBag = hasItems ? bagFullImg : bagEmptyImg;
            if (activeBag != null) {
                double scale = 48.0 / Math.max(activeBag.getWidth(), activeBag.getHeight());
                int bw = (int) Math.round(activeBag.getWidth() * scale);
                int bh = (int) Math.round(activeBag.getHeight() * scale);
                g2.drawImage(activeBag,
                             bagBoxBounds.x + (bagBoxBounds.width - bw) / 2,
                             bagBoxBounds.y + 34 - bh / 2,
                             bw, bh, null);
            }
        }

        g2.setColor(hasItems ? new Color(118, 168, 86) : new Color(138, 96, 68));
        g2.setFont(new Font("Arial", Font.BOLD, 11));
        String bagLabel = hasItems ? ("Bag (" + bagItems.size() + ")") : "Bag";
        int lw = g2.getFontMetrics().stringWidth(bagLabel);
        g2.drawString(bagLabel, bagBoxBounds.x + (bagBoxBounds.width - lw) / 2, bagBoxBounds.y + 73);

        if (hasItems && !isDraggingBag) {
            drawCozyBadgeFrame(g2, clearBagBounds.x, clearBagBounds.y, clearBagBounds.width, clearBagBounds.height, false);
            g2.setColor(new Color(168, 76, 68));
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.drawString("Clear", clearBagBounds.x + 15, clearBagBounds.y + 22);
        }
    }

    private void drawSamBlink(Graphics2D g2) {
        Color skinTone = new Color(246, 207, 185);
        if (bakeryBg != null) {
            int sampleX = (int) (569.0 / PANEL_WIDTH * bakeryBg.getWidth());
            int sampleY = (int) (455.0 / PANEL_HEIGHT * bakeryBg.getHeight());
            skinTone = new Color(bakeryBg.getRGB(sampleX, sampleY));
        }

        g2.setColor(skinTone);
        g2.fillRoundRect(548, 445, 13, 13, 4, 4);
        g2.fillRoundRect(582, 445, 13, 13, 4, 4);

        g2.setColor(new Color(74, 42, 32));
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawArc(549, 448, 11, 7, 190, 160);
        g2.drawArc(583, 448, 11, 7, 190, 160);
    }

    private void drawLanternGlow(Graphics2D g2, float centerX, float centerY, float baseRadius) {
        float pulse = (float) (Math.sin(animTime * 2.5) * 6.0);
        float radius = baseRadius + pulse;
        int alpha = (int) (42 + Math.sin(animTime * 2.5) * 12);

        Point2D center = new Point2D.Float(centerX, centerY);
        float[] dist = {0.0f, 1.0f};
        Color[] colors = {
            new Color(255, 226, 130, alpha),
            new Color(255, 210, 100, 0)
        };

        g2.setPaint(new RadialGradientPaint(center, radius, dist, colors));
        g2.fillOval((int) (centerX - radius), (int) (centerY - radius), (int) (radius * 2), (int) (radius * 2));
    }

    private void drawPauseButton(Graphics2D g2) {
        int lift = isPauseHovered ? -2 : 0;
        int x = pauseBtnBounds.x;
        int y = pauseBtnBounds.y + lift;
        int w = pauseBtnBounds.width;
        int h = pauseBtnBounds.height;

        drawCozyBadgeFrame(g2, x, y, w, h, isPauseHovered);

        g2.setColor(new Color(148, 88, 54));
        if (isPaused) {
            int[] px = {x + 22, x + 22, x + 34};
            int[] py = {y + 17, y + 33, y + 25};
            g2.fillPolygon(px, py, 3);
        } else {
            g2.fillRoundRect(x + 21, y + 17, 5, 16, 2, 2);
            g2.fillRoundRect(x + 29, y + 17, 5, 16, 2, 2);
        }

        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 17));
        String label = isPaused ? "Resume" : "Pause";
        g2.drawString(label, x + 44, y + 31);
    }

    private void drawTopRightHUD(Graphics2D g2) {
        int badgeHeight = 50;
        int topY = 20;

        int coinWidth = 136;
        int coinX = getWidth() - coinWidth - 24;
        drawCozyBadgeFrame(g2, coinX, topY, coinWidth, badgeHeight, false);

        int cx = coinX + 18;
        int cy = topY + 12;
        g2.setColor(new Color(176, 114, 28));
        g2.fillOval(cx, cy, 26, 26);
        g2.setColor(new Color(248, 198, 68));
        g2.fillOval(cx + 2, cy + 2, 22, 22);
        g2.setColor(new Color(255, 232, 138));
        g2.fillOval(cx + 5, cy + 4, 8, 5);

        g2.setColor(new Color(148, 92, 22));
        g2.setFont(new Font("Arial", Font.BOLD, 14));
        g2.drawString("$", cx + 9, cy + 18);

        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 19));
        String coinStr = String.valueOf(coins);
        int coinTextW = g2.getFontMetrics().stringWidth(coinStr);
        g2.drawString(coinStr, coinX + 52 + (68 - coinTextW) / 2, topY + 32);

        int dayWidth = 132;
        int dayX = coinX - dayWidth - 14;
        drawCozyBadgeFrame(g2, dayX, topY, dayWidth, badgeHeight, false);

        int calX = dayX + 18;
        int calY = topY + 13;
        g2.setColor(new Color(110, 68, 46));
        g2.fillRoundRect(calX - 1, calY - 1, 24, 24, 5, 5);
        g2.setColor(new Color(255, 252, 245));
        g2.fillRoundRect(calX, calY, 22, 22, 4, 4);
        g2.setColor(new Color(204, 96, 82));
        g2.fillRoundRect(calX, calY, 22, 7, 4, 4);
        g2.fillRect(calX, calY + 4, 22, 3);
        g2.setColor(new Color(95, 58, 38));
        g2.fillRect(calX + 5, calY - 2, 3, 4);
        g2.fillRect(calX + 14, calY - 2, 3, 4);

        g2.setColor(new Color(88, 52, 34));
        g2.setFont(new Font("Arial", Font.BOLD, 18));
        g2.drawString("Day " + currentDay, dayX + 50, topY + 32);
    }

    private void drawCozyBadgeFrame(Graphics2D g2, int x, int y, int w, int h, boolean highlighted) {
        g2.setColor(new Color(45, 25, 15, 75));
        g2.fillRoundRect(x - 2, y + 2, w + 4, h + 4, 14, 14);

        g2.setColor(new Color(78, 44, 28));
        g2.fillRoundRect(x - 4, y - 4, w + 8, h + 8, 14, 14);

        g2.setColor(new Color(146, 92, 58));
        g2.fillRoundRect(x - 2, y - 2, w + 4, h + 4, 11, 11);

        g2.setColor(new Color(184, 124, 84));
        g2.fillRect(x + 4, y - 2, w - 8, 2);

        Color topCream = highlighted ? new Color(255, 250, 240) : new Color(250, 243, 230);
        Color botCream = highlighted ? new Color(247, 236, 216) : new Color(238, 226, 205);
        g2.setPaint(new GradientPaint(x, y, topCream, x, y + h, botCream));
        g2.fillRoundRect(x, y, w, h, 8, 8);

        g2.setColor(new Color(212, 192, 162));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(x + 3, y + 3, w - 6, h - 6, 6, 6);

        drawCornerBracket(g2, x - 2, y - 2);
        drawCornerBracket(g2, x + w - 7, y - 2);
        drawCornerBracket(g2, x - 2, y + h - 7);
        drawCornerBracket(g2, x + w - 7, y + h - 7);
    }

    private void drawCornerBracket(Graphics2D g2, int bx, int by) {
        g2.setColor(new Color(218, 168, 88));
        g2.fillRect(bx, by, 9, 9);
        g2.setColor(new Color(115, 74, 38));
        g2.drawRect(bx, by, 9, 9);
        g2.fillRect(bx + 4, by + 4, 2, 2);
    }
}
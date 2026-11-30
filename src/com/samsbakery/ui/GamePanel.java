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
import java.util.List;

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

    private int customersServedToday = 0;
    private int vipsPleasedToday = 0;
    private int coinsEarnedToday = 0;
    private double endOfDayPauseTimer = -1.0;

    // Sequential Customer Queue (Day 1 & Day 2 are calm; Rush starts on Day 3+)
    private List<Customer> customerQueue;
    private int totalCustomersSpawned = 0;
    private int customersCompletedToday = 0;
    private int customersPerDay = 6;
    private double spawnCountdownSeconds = 2.2;

    // Scrollable 19-Item Pastry Carousel + Matching Shopping Bag Box
    private BakeryItem[] allMenuItems;
    private int trayScrollOffset = 0;
    private Rectangle[] itemSlotBounds;
    private Rectangle leftArrowBounds;
    private Rectangle rightArrowBounds;
    private boolean isLeftArrowHovered;
    private boolean isRightArrowHovered;

    // Shopping Bag & Two-Stage Drag-and-Drop State
    private List<BakeryItem> bagItems;
    private Rectangle bagBoxBounds;
    private Rectangle clearBagBounds;
    private BakeryItem draggedItem = null;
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

    public GamePanel(Runnable onExitToMenu) {
        this.onExitToMenu = onExitToMenu;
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
        BakeryItem.ItemType[] types = BakeryItem.ItemType.values();
        allMenuItems = new BakeryItem[types.length];
        for (int i = 0; i < types.length; i++) {
            allMenuItems[i] = new BakeryItem(types[i]);
        }

        itemSlotBounds = new Rectangle[4];
        int startX = 330;
        int y = 696;
        int w = 76;
        int h = 84;
        for (int i = 0; i < 4; i++) {
            itemSlotBounds[i] = new Rectangle(startX + i * 86, y, w, h);
        }

        leftArrowBounds = new Rectangle(startX - 44, y + 18, 34, 48);
        rightArrowBounds = new Rectangle(startX + 4 * 86 + 2, y + 18, 34, 48);

        int bagX = rightArrowBounds.x + rightArrowBounds.width + 14;
        bagBoxBounds = new Rectangle(bagX, y, w, h);
        clearBagBounds = new Rectangle(bagX + w + 12, y + 24, 58, 36);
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

        if (!isPaused) {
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
                        customerQueue.remove(i);
                        queueShifted = true;
                    }
                }

                if (queueShifted) {
                    for (int i = 0; i < customerQueue.size(); i++) {
                        customerQueue.get(i).advanceQueueSlot(i);
                    }
                }

                // Pause briefly after the final customer leaves, then show the End-of-Day Receipt!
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
        bagItems.clear();

        feedbackText = (currentDay == 3) ? "Day 3: Rush Hour!" : "Day " + currentDay + " Started!";
        feedbackSeconds = 2.4;
    }

    private void deliverBagToFrontCustomer() {
        if (customerQueue.isEmpty() || bagItems.isEmpty()) return;
        Customer front = customerQueue.get(0);
        if (front.getState() != Customer.State.ORDERING) return;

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
                    boolean leftHov = leftArrowBounds.contains(e.getPoint());
                    boolean rightHov = rightArrowBounds.contains(e.getPoint());
                    if (pauseHov != isPauseHovered || leftHov != isLeftArrowHovered || rightHov != isRightArrowHovered) {
                        isPauseHovered = pauseHov;
                        isLeftArrowHovered = leftHov;
                        isRightArrowHovered = rightHov;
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
                    return;
                }

                for (int i = 0; i < itemSlotBounds.length; i++) {
                    if (itemSlotBounds[i].contains(e.getPoint())) {
                        draggedItem = allMenuItems[trayScrollOffset + i];
                        dragCursorPoint = e.getPoint();
                        repaint();
                        return;
                    }
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (draggedItem != null || isDraggingBag) {
                    dragCursorPoint = e.getPoint();
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (draggedItem != null) {
                    Rectangle generousBagDrop = new Rectangle(bagBoxBounds.x - 14, bagBoxBounds.y - 16,
                                                              bagBoxBounds.width + 28, bagBoxBounds.height + 28);
                    if (generousBagDrop.contains(e.getPoint())) {
                        if (bagItems.size() < 3) {
                            bagItems.add(draggedItem);
                            SoundManager.playBagSound();
                        }
                    }
                    draggedItem = null;
                    dragCursorPoint = null;
                    repaint();
                    return;
                }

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
                // 1. Initial Start Instructions Popup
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

                // 2. End-of-Day Summary Receipt Popup ("Start Day X" button)
                if (daySummaryPopup.isVisible()) {
                    if (daySummaryPopup.handleClick(e.getPoint())) {
                        SoundManager.playClickSound();
                        startNextDay();
                        lastFrameNanos = System.nanoTime();
                    }
                    repaint();
                    return;
                }

                // 3. Pause Popup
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

                // 4. Top-Left Pause Button
                if (pauseBtnBounds.contains(e.getPoint())) {
                    SoundManager.playClickSound();
                    isPaused = true;
                    isPauseHovered = false;
                    pausePopup.setVisible(true);
                    repaint();
                    return;
                }

                // 5. Left Arrow (<)
                if (leftArrowBounds.contains(e.getPoint())) {
                    if (trayScrollOffset > 0) {
                        SoundManager.playClickSound();
                        trayScrollOffset--;
                        repaint();
                    }
                    return;
                }

                // 6. Right Arrow (>)
                if (rightArrowBounds.contains(e.getPoint())) {
                    if (trayScrollOffset < allMenuItems.length - 4) {
                        SoundManager.playClickSound();
                        trayScrollOffset++;
                        repaint();
                    }
                    return;
                }

                // 7. Clear Bag Button
                if (!bagItems.isEmpty() && clearBagBounds.contains(e.getPoint())) {
                    SoundManager.playClickSound();
                    bagItems.clear();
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

        // 1. Crisp bakery storefront background
        if (bakeryBg != null) {
            g2.drawImage(bakeryBg, 0, 0, getWidth(), getHeight(), null);
        }

        // 2. Sam's blinking eyes overlay
        if (isSamBlinking) {
            drawSamBlink(g2);
        }

        // 3. Warm lantern glow
        drawLanternGlow(g2, 106, 315, 78);
        drawLanternGlow(g2, 648, 342, 70);

        // 4. Ambient particles
        for (AmbientParticle p : ambientParticles) {
            p.draw(g2);
        }

        // 5. Draw customer queue
        for (int i = customerQueue.size() - 1; i >= 0; i--) {
            customerQueue.get(i).draw(g2);
        }

        // 6. Scrollable 4-Slot Pastry Tray + Matching Shopping Bag Box
        drawBakeryTrayAndBag(g2);

        // 7. Dragged Pastry OR Dragged Filled Shopping Bag following the cursor
        if (draggedItem != null && dragCursorPoint != null) {
            g2.setColor(new Color(255, 240, 180, 130));
            g2.fillOval(dragCursorPoint.x - 28, dragCursorPoint.y - 28, 56, 56);
            draggedItem.drawIcon(g2, dragCursorPoint.x, dragCursorPoint.y, 54);
        } else if (isDraggingBag && dragCursorPoint != null && bagFullImg != null) {
            g2.drawImage(bagFullImg, dragCursorPoint.x - 28, dragCursorPoint.y - 30, 56, 60, null);
        }

        // 8. Floating coin/VIP feedback text
        if (!feedbackText.isEmpty()) {
            g2.setFont(new Font("Arial", Font.BOLD, 22));
            g2.setColor(new Color(88, 52, 34));
            g2.drawString(feedbackText, 412, 412);
            g2.setColor(new Color(255, 232, 110));
            g2.drawString(feedbackText, 410, 410);
        }

        // 9. Top-Left Pause / Resume Wooden Button
        drawPauseButton(g2);

        // 10. Top-Right Day & Coin Badges
        drawTopRightHUD(g2);

        // 11. Automatic Start Instructions Popup
        instructionsPopup.draw(g2, getWidth(), getHeight());

        // 12. End-of-Day Summary Receipt Popup
        daySummaryPopup.draw(g2, getWidth(), getHeight());

        // 13. Pause Overlay
        pausePopup.draw(g2);

        Toolkit.getDefaultToolkit().sync();
    }

    private void drawBakeryTrayAndBag(Graphics2D g2) {
        boolean canScrollLeft = trayScrollOffset > 0;
        drawScrollArrowButton(g2, leftArrowBounds, true, canScrollLeft, isLeftArrowHovered && canScrollLeft);

        for (int i = 0; i < 4; i++) {
            int menuIndex = trayScrollOffset + i;
            BakeryItem displayItem = allMenuItems[menuIndex];
            Rectangle r = itemSlotBounds[i];

            boolean isBeingDragged = (draggedItem != null && draggedItem == displayItem);
            drawCozyBadgeFrame(g2, r.x, r.y, r.width, r.height, isBeingDragged);
            displayItem.drawIcon(g2, r.x + r.width / 2, r.y + 34, 46);

            g2.setColor(new Color(88, 52, 34));
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            String priceTag = "$" + displayItem.getPrice();
            int pw = g2.getFontMetrics().stringWidth(priceTag);
            g2.drawString(priceTag, r.x + (r.width - pw) / 2, r.y + 73);
        }

        boolean canScrollRight = trayScrollOffset < allMenuItems.length - 4;
        drawScrollArrowButton(g2, rightArrowBounds, false, canScrollRight, isRightArrowHovered && canScrollRight);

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
            g2.drawString("Clear", clearBagBounds.x + 13, clearBagBounds.y + 22);
        }
    }

    private void drawScrollArrowButton(Graphics2D g2, Rectangle bounds, boolean isLeft, boolean enabled, boolean hovered) {
        int lift = hovered ? -2 : 0;
        int x = bounds.x;
        int y = bounds.y + lift;
        int w = bounds.width;
        int h = bounds.height;

        drawCozyBadgeFrame(g2, x, y, w, h, hovered);

        g2.setColor(enabled ? new Color(118, 66, 38) : new Color(185, 165, 142));
        int midX = x + w / 2;
        int midY = y + h / 2;

        int[] px;
        int[] py = {midY - 9, midY + 9, midY};
        if (isLeft) {
            px = new int[]{midX + 5, midX + 5, midX - 6};
        } else {
            px = new int[]{midX - 5, midX - 5, midX + 6};
        }
        g2.fillPolygon(px, py, 3);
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
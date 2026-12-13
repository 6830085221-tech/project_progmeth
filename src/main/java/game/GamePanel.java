package game;

import enemy.BaseEnemy;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import protector.BaseTank;
import protector.BombTank;
import protector.ClosestEnemyStrategy;
import protector.DoubleTank;
import protector.FirstOnPathStrategy;
import protector.LaserTank;
import protector.SingleTank;
import protector.StrongestEnemyStrategy;
import protector.TargetingStrategy;

/**
 * Swing game canvas and HUD panel handling rendering, grid-snapped tower placement,
 * placed-tank inspection (upgrade, sell, targeting mode), pause/2x speed controls,
 * and the 60 FPS update timer.
 */
public class GamePanel extends JPanel {
    private static final int WIDTH = GameWorld.MAP_WIDTH;
    private static final int MAP_HEIGHT = GameWorld.MAP_HEIGHT;
    private static final int BAR_HEIGHT = 110;
    private static final int FRAME_DELAY_MS = 16;
    private static final int HQ_HALF_SIZE = 64;
    private static final String[] TANK_NAMES = {"Bolt", "Duo", "Beam", "Boom"};
    private static final int[] TANK_PRICES = {
            SingleTank.PRICE, DoubleTank.PRICE, LaserTank.PRICE, BombTank.PRICE
    };
    private static final int[] TANK_RANGES = {
            SingleTank.RANGE, DoubleTank.RANGE, LaserTank.RANGE, BombTank.RANGE
    };

    /** Simulation world rendered and controlled by this panel. */
    private final GameWorld world;
    /** Shop buttons for selecting a tank type to place. */
    private final Rectangle[] shopButtons = new Rectangle[TANK_NAMES.length];
    /** Button to upgrade the currently inspected tank. */
    private final Rectangle upgradeButton = new Rectangle(315, MAP_HEIGHT + 18, 145, 74);
    /** Button to cycle targeting strategy on the inspected tank. */
    private final Rectangle strategyButton = new Rectangle(470, MAP_HEIGHT + 18, 145, 74);
    /** Button to sell the currently inspected tank. */
    private final Rectangle sellButton = new Rectangle(625, MAP_HEIGHT + 18, 120, 74);
    /** Button to pause or resume gameplay. */
    private final Rectangle pauseButton = new Rectangle(768, MAP_HEIGHT + 12, 84, 40);
    /** Button to toggle 1x / 2x game speed. */
    private final Rectangle speedButton = new Rectangle(858, MAP_HEIGHT + 12, 84, 40);
    /** Button to mute or unmute sound effects. */
    private final Rectangle soundButton = new Rectangle(768, MAP_HEIGHT + 58, 84, 40);
    /** Button to start a new game / choose difficulty. */
    private final Rectangle restartButton = new Rectangle(858, MAP_HEIGHT + 58, 84, 40);
    /** Difficulty selection cards shown on startup and on New Game. */
    private final Rectangle[] difficultyButtons = {
            new Rectangle(140, 220, 210, 145),
            new Rectangle(375, 220, 210, 145),
            new Rectangle(610, 220, 210, 145)
    };
    /** Swing timer driving the frame update and repaint loop. */
    private final Timer gameLoopTimer;
    /** Whether the player is currently choosing a difficulty preset. */
    private boolean selectingDifficulty = true;
    /** Currently selected shop tank index, or {@code -1} if none. */
    private int selected = -1;
    /** Currently inspected placed tank, or {@code null} if none. */
    private BaseTank inspectedTank;
    /** Latest mouse pointer position within the panel. */
    private Point mouse;

    /**
     * Constructs the game panel bound to the specified {@link GameWorld}.
     *
     * @param world simulation world to render and control
     */
    public GamePanel(GameWorld world) {
        this.world = world;
        setPreferredSize(new Dimension(WIDTH, MAP_HEIGHT + BAR_HEIGHT));
        for (int i = 0; i < shopButtons.length; i++) {
            shopButtons[i] = new Rectangle(155 + i * 150, MAP_HEIGHT + 10, 140, 90);
        }

        MouseAdapter listener = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                handleClick(event);
            }

            @Override
            public void mouseMoved(MouseEvent event) {
                mouse = event.getPoint();
            }

            @Override
            public void mouseExited(MouseEvent event) {
                mouse = null;
            }
        };
        addMouseListener(listener);
        addMouseMotionListener(listener);

        gameLoopTimer = new Timer(FRAME_DELAY_MS, event -> {
            if (!selectingDifficulty) {
                world.update();
            }
            repaint();
        });
        gameLoopTimer.start();
    }

    /**
     * Stops the Swing animation timer when the window closes.
     */
    public void stopLoop() {
        gameLoopTimer.stop();
    }

    private void handleClick(MouseEvent event) {
        Point point = event.getPoint();
        if (selectingDifficulty) {
            handleDifficultyClick(point);
            return;
        }
        if (SwingUtilities.isRightMouseButton(event)) {
            selected = -1;
            inspectedTank = null;
            return;
        }
        if (handleGlobalButtons(point)) {
            return;
        }
        if (!world.isPlaying()) {
            return;
        }
        if (inspectedTank != null && handleInspectorButtons(point)) {
            return;
        }
        if (inspectedTank == null && selectShopButton(point)) {
            return;
        }
        handleMapClick(point);
    }

    private void handleDifficultyClick(Point point) {
        GameWorld.Difficulty[] levels = GameWorld.Difficulty.values();
        for (int i = 0; i < difficultyButtons.length; i++) {
            if (difficultyButtons[i].contains(point)) {
                world.reset(levels[i]);
                selected = -1;
                inspectedTank = null;
                selectingDifficulty = false;
                return;
            }
        }
    }

    private boolean handleGlobalButtons(Point point) {
        if (pauseButton.contains(point) && world.isPlaying()) {
            world.togglePause();
            return true;
        }
        if (speedButton.contains(point) && world.isPlaying()) {
            world.toggleSpeed();
            return true;
        }
        if (soundButton.contains(point)) {
            SoundManager.toggleMute();
            return true;
        }
        if (restartButton.contains(point)) {
            world.shutdown();
            selected = -1;
            inspectedTank = null;
            selectingDifficulty = true;
            return true;
        }
        return false;
    }

    private boolean handleInspectorButtons(Point point) {
        if (upgradeButton.contains(point)) {
            world.upgradeTank(inspectedTank);
            return true;
        }
        if (strategyButton.contains(point)) {
            cycleTargetingStrategy(inspectedTank);
            return true;
        }
        if (sellButton.contains(point)) {
            world.sellTank(inspectedTank);
            inspectedTank = null;
            return true;
        }
        return false;
    }

    private void cycleTargetingStrategy(BaseTank tank) {
        TargetingStrategy current = tank.getTargetingStrategy();
        if (current instanceof FirstOnPathStrategy) {
            tank.setTargetingStrategy(new StrongestEnemyStrategy());
        } else if (current instanceof StrongestEnemyStrategy) {
            tank.setTargetingStrategy(new ClosestEnemyStrategy());
        } else {
            tank.setTargetingStrategy(new FirstOnPathStrategy());
        }
    }

    private boolean selectShopButton(Point point) {
        for (int i = 0; i < shopButtons.length; i++) {
            if (shopButtons[i].contains(point)) {
                selected = world.getMoney() >= TANK_PRICES[i] ? i : -1;
                inspectedTank = null;
                return true;
            }
        }
        return false;
    }

    private void handleMapClick(Point point) {
        if (point.y >= MAP_HEIGHT) {
            return;
        }
        if (selected >= 0) {
            BaseTank tank = createTank(selected, point.x, point.y);
            if (world.placeTank(tank)) {
                selected = -1;
            }
            return;
        }
        int col = GameWorld.toGridCol(point.x);
        int row = GameWorld.toGridRow(point.y);
        inspectedTank = world.getTankAtCell(col, row);
    }

    private BaseTank createTank(int type, int x, int y) {
        switch (type) {
            case 0:
                return new SingleTank(x, y, world);
            case 1:
                return new DoubleTank(x, y, world);
            case 2:
                return new LaserTank(x, y, world);
            default:
                return new BombTank(x, y, world);
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g2d = (Graphics2D) graphics.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        g2d.drawImage(Images.load("background"), 0, 0, null);
        g2d.drawImage(Images.load("hq"), GameWorld.HQ_X - HQ_HALF_SIZE,
                GameWorld.HQ_Y - HQ_HALF_SIZE, null);
        drawPlacementGrid(g2d);
        drawInspectedHighlight(g2d);
        for (BaseTank tank : world.getTanks()) {
            tank.draw(g2d);
        }
        for (BaseEnemy enemy : world.getEnemies()) {
            enemy.draw(g2d);
        }
        for (BaseTank tank : world.getTanks()) {
            tank.drawEffect(g2d);
        }

        drawPreview(g2d);
        drawStatus(g2d);
        drawPausedBanner(g2d);
        drawResult(g2d);
        drawDifficultyOverlay(g2d);
        drawBar(g2d);
        g2d.dispose();
    }

    private void drawPlacementGrid(Graphics2D graphics) {
        if (selected < 0 || !world.isPlaying()) {
            return;
        }
        int cellSize = GameWorld.GRID_SIZE;
        for (int row = 0; row < GameWorld.GRID_ROWS; row++) {
            for (int col = 0; col < GameWorld.GRID_COLS; col++) {
                boolean buildable = world.canPlaceAtCell(col, row);
                int cellX = col * cellSize;
                int cellY = GameWorld.GRID_OFFSET_Y + row * cellSize;
                graphics.setColor(buildable
                        ? new Color(160, 240, 140, 28) : new Color(220, 60, 60, 32));
                graphics.fillRect(cellX, cellY, cellSize, cellSize);
                graphics.setColor(new Color(255, 255, 255, 45));
                graphics.drawRect(cellX, cellY, cellSize, cellSize);
            }
        }
    }

    private void drawInspectedHighlight(Graphics2D graphics) {
        if (inspectedTank == null || !world.isPlaying()) {
            return;
        }
        int range = inspectedTank.getEffectiveRange();
        int cellX = inspectedTank.getGridCol() * GameWorld.GRID_SIZE;
        int cellY = GameWorld.GRID_OFFSET_Y + inspectedTank.getGridRow() * GameWorld.GRID_SIZE;
        graphics.setColor(new Color(255, 215, 80, 50));
        graphics.fillRect(cellX, cellY, GameWorld.GRID_SIZE, GameWorld.GRID_SIZE);
        graphics.setColor(new Color(255, 215, 80, 40));
        graphics.fillOval(inspectedTank.getX() - range, inspectedTank.getY() - range,
                range * 2, range * 2);
        graphics.setColor(new Color(255, 215, 80));
        graphics.drawOval(inspectedTank.getX() - range, inspectedTank.getY() - range,
                range * 2, range * 2);
    }

    private void drawPreview(Graphics2D graphics) {
        if (selected < 0 || mouse == null || mouse.y < GameWorld.GRID_OFFSET_Y
                || mouse.y >= MAP_HEIGHT) {
            return;
        }
        int col = GameWorld.toGridCol(mouse.x);
        int row = GameWorld.toGridRow(mouse.y);
        int snapX = GameWorld.toPixelCenterX(col);
        int snapY = GameWorld.toPixelCenterY(row);
        int range = TANK_RANGES[selected];
        boolean valid = world.canPlaceAtCell(col, row);

        int cellX = col * GameWorld.GRID_SIZE;
        int cellY = GameWorld.GRID_OFFSET_Y + row * GameWorld.GRID_SIZE;
        graphics.setColor(valid ? new Color(120, 255, 120, 75) : new Color(255, 60, 60, 95));
        graphics.fillRect(cellX, cellY, GameWorld.GRID_SIZE, GameWorld.GRID_SIZE);
        graphics.setColor(valid ? new Color(255, 255, 255, 45) : new Color(255, 40, 40, 70));
        graphics.fillOval(snapX - range, snapY - range, range * 2, range * 2);
        graphics.setColor(valid ? Color.WHITE : Color.RED);
        graphics.drawOval(snapX - range, snapY - range, range * 2, range * 2);
        drawIcon(graphics, selected, snapX, snapY, 0.78);
    }

    private void drawIcon(Graphics2D graphics, int type, int centerX, int centerY) {
        drawIcon(graphics, type, centerX, centerY, 0.72);
    }

    private void drawIcon(Graphics2D graphics, int type, int centerX, int centerY, double scale) {
        BufferedImage body = Images.load("tank" + (type + 1) + "_body");
        BufferedImage turret = Images.load("tank" + (type + 1) + "_turret");
        int bodyW = (int) Math.round(body.getWidth() * scale);
        int bodyH = (int) Math.round(body.getHeight() * scale);
        int turretW = (int) Math.round(turret.getWidth() * scale);
        int turretH = (int) Math.round(turret.getHeight() * scale);
        graphics.drawImage(body, centerX - bodyW / 2, centerY - bodyH / 2, bodyW, bodyH, null);
        graphics.drawImage(turret, centerX - turretW / 2, centerY - turretH / 2, turretW, turretH, null);
    }

    private void drawStatus(Graphics2D graphics) {
        drawProgressBar(graphics, 20, 12, 430, 20, world.getProgress(),
                new Color(230, 190, 60), timeText());
        int maxHp = world.getHqMaxHp();
        double hpRatio = (double) world.getHqHp() / maxHp;
        Color hpColor = hpRatio < 0.3 ? new Color(230, 80, 70) : new Color(100, 220, 80);
        drawProgressBar(graphics, 490, 12, 430, 20, hpRatio, hpColor,
                "HQ " + world.getHqHp() + "/" + maxHp);
    }

    private String timeText() {
        String diffTag = "[" + world.getDifficulty().getDisplayName() + "] ";
        if (world.getTimeLeft() <= 0) {
            return diffTag + "Time's up! Clear remaining enemies.";
        }
        int seconds = (int) Math.ceil(world.getTimeLeft());
        String speedTag = world.getSpeedMultiplier() > 1 ? " [2x]" : "";
        return String.format("%sSurvive %d:%02d%s", diffTag, seconds / 60, seconds % 60, speedTag);
    }

    private void drawProgressBar(Graphics2D graphics, int x, int y, int width, int height,
            double ratio, Color color, String text) {
        graphics.setColor(new Color(0, 0, 0, 150));
        graphics.fillRoundRect(x, y, width, height, 10, 10);
        graphics.setColor(color);
        graphics.fillRoundRect(x, y, (int) (width * Math.max(0.0, Math.min(1.0, ratio))),
                height, 10, 10);
        graphics.setColor(Color.WHITE);
        graphics.drawRoundRect(x, y, width, height, 10, 10);
        graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 13));
        graphics.setColor(Color.BLACK);
        graphics.drawString(text, x + 11, y + 16);
        graphics.setColor(Color.WHITE);
        graphics.drawString(text, x + 10, y + 15);
    }

    private void drawPausedBanner(Graphics2D graphics) {
        if (!world.isPlaying() || !world.isPaused()) {
            return;
        }
        graphics.setColor(new Color(0, 0, 0, 120));
        graphics.fillRect(0, 0, WIDTH, MAP_HEIGHT);
        graphics.setColor(new Color(255, 215, 80));
        graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 52));
        drawCentered(graphics, "PAUSED", MAP_HEIGHT / 2);
    }

    private void drawResult(Graphics2D graphics) {
        GameWorld.State state = world.getState();
        if (state == GameWorld.State.PLAYING) {
            return;
        }
        boolean won = state == GameWorld.State.WON;
        graphics.setColor(new Color(0, 0, 0, 170));
        graphics.fillRect(0, 0, WIDTH, MAP_HEIGHT);
        graphics.setColor(won ? new Color(255, 215, 80) : new Color(230, 80, 70));
        graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 56));
        drawCentered(graphics, won ? "Congratulations!" : "Game Over", MAP_HEIGHT / 2 - 10);
        graphics.setColor(Color.WHITE);
        graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 34));
        drawCentered(graphics, won ? "You Win!" : "You Lose!", MAP_HEIGHT / 2 + 40);
        graphics.setFont(new Font(Font.DIALOG, Font.PLAIN, 18));
        drawCentered(graphics, "Click New to play again", MAP_HEIGHT / 2 + 85);
    }

    private void drawDifficultyOverlay(Graphics2D graphics) {
        if (!selectingDifficulty) {
            return;
        }
        graphics.setColor(new Color(0, 0, 0, 185));
        graphics.fillRect(0, 0, WIDTH, MAP_HEIGHT);
        graphics.setColor(new Color(255, 215, 80));
        graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 48));
        drawCentered(graphics, "TOWER DEFENSE", 130);
        graphics.setColor(Color.WHITE);
        graphics.setFont(new Font(Font.DIALOG, Font.PLAIN, 20));
        drawCentered(graphics, "Select Difficulty", 175);

        GameWorld.Difficulty[] levels = GameWorld.Difficulty.values();
        Color[] accents = {
                new Color(95, 210, 110),
                new Color(245, 200, 75),
                new Color(235, 85, 75)
        };
        String[] subtitles = {"Light Waves", "Balanced", "Intense"};

        for (int i = 0; i < levels.length; i++) {
            drawDifficultyCard(graphics, difficultyButtons[i], levels[i], accents[i], subtitles[i]);
        }
    }

    private void drawDifficultyCard(Graphics2D graphics, Rectangle rect,
            GameWorld.Difficulty level, Color accent, String subtitle) {
        boolean hovered = mouse != null && rect.contains(mouse);
        graphics.setColor(hovered ? new Color(68, 76, 58) : new Color(46, 52, 40));
        graphics.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 16, 16);
        graphics.setColor(accent);
        graphics.setStroke(new BasicStroke(hovered ? 3.5f : 2.0f));
        graphics.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 16, 16);
        graphics.setStroke(new BasicStroke(1));

        graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 26));
        drawCenteredInRect(graphics, level.getDisplayName().toUpperCase(), rect, rect.y + 42);
        graphics.setColor(Color.WHITE);
        graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 14));
        drawCenteredInRect(graphics, subtitle, rect, rect.y + 72);
        graphics.setColor(new Color(210, 220, 200));
        graphics.setFont(new Font(Font.DIALOG, Font.PLAIN, 13));
        drawCenteredInRect(graphics, "Start: $" + level.getStartMoney()
                + "  |  HQ: " + level.getHqMaxHp(), rect, rect.y + 104);
        drawCenteredInRect(graphics, String.format("Rewards: %d%%",
                Math.round(level.getRewardMultiplier() * 100)), rect, rect.y + 126);
    }

    private void drawCenteredInRect(Graphics2D graphics, String text, Rectangle rect, int y) {
        int textX = rect.x + (rect.width - graphics.getFontMetrics().stringWidth(text)) / 2;
        graphics.drawString(text, textX, y);
    }

    private void drawCentered(Graphics2D graphics, String text, int y) {
        graphics.drawString(text, (WIDTH - graphics.getFontMetrics().stringWidth(text)) / 2, y);
    }

    private void drawBar(Graphics2D graphics) {
        graphics.setColor(new Color(38, 42, 30));
        graphics.fillRect(0, MAP_HEIGHT, WIDTH, BAR_HEIGHT);
        graphics.setColor(new Color(150, 130, 80));
        graphics.fillRect(0, MAP_HEIGHT, WIDTH, 3);
        drawBalance(graphics);
        if (inspectedTank != null && world.isPlaying()) {
            drawInspectorBar(graphics);
        } else {
            drawShopButtons(graphics);
        }
        drawActionButtons(graphics);
    }

    private void drawBalance(Graphics2D graphics) {
        graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 15));
        graphics.setColor(Color.WHITE);
        graphics.drawString("Balance", 20, MAP_HEIGHT + 30);
        graphics.setColor(new Color(255, 215, 80));
        graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 28));
        graphics.drawString("$" + world.getMoney(), 20, MAP_HEIGHT + 64);
        graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 13));
        boolean nearlyFull = world.getUsedTankSlots() >= world.getMaxTanks() - 2;
        graphics.setColor(nearlyFull ? new Color(255, 130, 90) : new Color(195, 215, 175));
        graphics.drawString("Units " + world.getUsedTankSlots() + "/" + world.getMaxTanks(),
                20, MAP_HEIGHT + 90);
    }

    private void drawShopButtons(Graphics2D graphics) {
        for (int i = 0; i < shopButtons.length; i++) {
            Rectangle button = shopButtons[i];
            boolean affordable = world.getMoney() >= TANK_PRICES[i];
            graphics.setColor(new Color(74, 80, 56));
            graphics.fillRoundRect(button.x, button.y, button.width, button.height, 12, 12);
            drawIcon(graphics, i, button.x + 66, button.y + 33);
            graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 13));
            graphics.setColor(affordable ? Color.WHITE : Color.GRAY);
            graphics.drawString(TANK_NAMES[i], button.x + 10, button.y + 80);
            graphics.setColor(affordable ? new Color(255, 215, 80) : new Color(220, 90, 80));
            graphics.drawString("$" + TANK_PRICES[i], button.x + 96, button.y + 80);
            if (i == selected) {
                graphics.setColor(new Color(255, 215, 80));
                graphics.setStroke(new BasicStroke(3));
                graphics.drawRoundRect(button.x, button.y, button.width, button.height, 12, 12);
                graphics.setStroke(new BasicStroke(1));
            }
        }
    }

    private void drawInspectorBar(Graphics2D graphics) {
        graphics.setColor(new Color(62, 68, 48));
        graphics.fillRoundRect(155, MAP_HEIGHT + 12, 150, 86, 12, 12);
        graphics.setColor(new Color(255, 215, 80));
        graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 15));
        graphics.drawString(inspectedTank.getDisplayName()
                + " Lv." + inspectedTank.getLevel() + "/" + BaseTank.MAX_LEVEL,
                165, MAP_HEIGHT + 34);
        graphics.setColor(Color.WHITE);
        graphics.setFont(new Font(Font.DIALOG, Font.PLAIN, 12));
        graphics.drawString(String.format("Rng:%d  Dmg:%.2fx",
                inspectedTank.getEffectiveRange(), inspectedTank.getDamageMultiplier()),
                165, MAP_HEIGHT + 56);
        boolean maxLevel = inspectedTank.getLevel() == BaseTank.MAX_LEVEL;
        graphics.setColor(maxLevel ? new Color(120, 240, 150) : new Color(195, 205, 175));
        graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 11));
        graphics.drawString("Lv3: " + inspectedTank.getLevel3Perk(), 165, MAP_HEIGHT + 80);

        boolean canUp = inspectedTank.canUpgrade();
        int upCost = inspectedTank.getUpgradeCost();
        boolean canAfford = canUp && world.getMoney() >= upCost;
        Color upColor = canAfford ? new Color(60, 130, 80) : new Color(85, 85, 85);
        String upLabel = canUp ? "Upgrade $" + upCost : "MAX LEVEL";
        drawHudButton(graphics, upgradeButton, upColor, upLabel);

        String targetLabel = "Target: " + strategyLabel(inspectedTank.getTargetingStrategy());
        drawHudButton(graphics, strategyButton, new Color(65, 95, 135), targetLabel);

        String sellLabel = "Sell +$" + inspectedTank.getSellValue();
        drawHudButton(graphics, sellButton, new Color(150, 65, 50), sellLabel);
    }

    private String strategyLabel(TargetingStrategy strategy) {
        if (strategy instanceof StrongestEnemyStrategy) {
            return "Strong";
        }
        if (strategy instanceof ClosestEnemyStrategy) {
            return "Close";
        }
        return "First";
    }

    private void drawActionButtons(Graphics2D graphics) {
        Color pauseColor = world.isPaused() ? new Color(185, 140, 45) : new Color(75, 90, 110);
        drawHudButton(graphics, pauseButton, pauseColor, world.isPaused() ? "Resume" : "Pause");

        Color speedColor = world.getSpeedMultiplier() > 1
                ? new Color(185, 115, 45) : new Color(75, 90, 110);
        drawHudButton(graphics, speedButton, speedColor, world.getSpeedMultiplier() + "x");

        Color soundColor = SoundManager.isMuted()
                ? new Color(90, 90, 90) : new Color(65, 115, 75);
        drawHudButton(graphics, soundButton, soundColor, SoundManager.isMuted() ? "Muted" : "SFX ON");

        drawHudButton(graphics, restartButton, new Color(130, 60, 45), "New");
    }

    private void drawHudButton(Graphics2D graphics, Rectangle rect, Color bgColor, String label) {
        graphics.setColor(bgColor);
        graphics.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 10, 10);
        graphics.setColor(Color.WHITE);
        graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 13));
        int textX = rect.x + (rect.width - graphics.getFontMetrics().stringWidth(label)) / 2;
        int textY = rect.y + (rect.height + graphics.getFontMetrics().getAscent()) / 2 - 2;
        graphics.drawString(label, textX, textY);
    }
}

package protector;

import enemy.BaseEnemy;
import game.GameWorld;
import game.Images;
import game.Renderable;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.Objects;

/**
 * Abstract base class for all defensive tanks placed on the map grid.
 * Each tank runs an independent targeting/attack loop on a daemon worker thread
 * via {@link Runnable} rather than subclassing {@link Thread}.
 */
public abstract class BaseTank implements Runnable, Renderable {
    /** Maximum upgrade level a tank can reach. */
    public static final int MAX_LEVEL = 3;

    private static final int IDLE_POLL_MS = 50;
    private static final int PAUSE_POLL_MS = 30;
    private static final int MUZZLE_OFFSET = 28;
    private static final double SPRITE_SCALE = 0.78;
    private static final double[] UPGRADE_COST_FACTORS = {0.50, 0.95};
    private static final double[] LEVEL_DAMAGE_MULTIPLIERS = {1.0, 1.35, 2.0};
    private static final double SELL_REFUND_RATE = 0.7;
    private static final double RANGE_BONUS_PER_LEVEL = 0.10;

    private final int gridCol;
    private final int gridRow;
    private final int x;
    private final int y;
    /** Parent game world containing this tank. */
    protected final GameWorld world;
    private final BufferedImage body;
    private final BufferedImage turret;
    private volatile TargetingStrategy targetingStrategy;
    private volatile int level = 1;
    /** Current turret rotation angle in radians. */
    protected volatile double angle = 0;
    private volatile Thread workerThread;

    /**
     * Creates a tank snapped to the grid cell containing {@code (x, y)}.
     *
     * @param x         horizontal pixel coordinate (snapped to grid cell center)
     * @param y         vertical pixel coordinate (snapped to grid cell center)
     * @param world     parent game world
     * @param imageName base sprite prefix ({@code _body} and {@code _turret})
     */
    protected BaseTank(int x, int y, GameWorld world, String imageName) {
        this(x, y, world, imageName, new FirstOnPathStrategy());
    }

    /**
     * Creates a tank snapped to the grid cell containing {@code (x, y)} with a targeting strategy.
     *
     * @param x                 horizontal pixel coordinate (snapped to grid cell center)
     * @param y                 vertical pixel coordinate (snapped to grid cell center)
     * @param world             parent game world
     * @param imageName         base sprite prefix ({@code _body} and {@code _turret})
     * @param targetingStrategy strategy used to select targets
     */
    protected BaseTank(int x, int y, GameWorld world, String imageName,
            TargetingStrategy targetingStrategy) {
        this.gridCol = GameWorld.toGridCol(x);
        this.gridRow = GameWorld.toGridRow(y);
        this.x = GameWorld.toPixelCenterX(this.gridCol);
        this.y = GameWorld.toPixelCenterY(this.gridRow);
        this.world = Objects.requireNonNull(world, "world must not be null");
        this.targetingStrategy = Objects.requireNonNull(targetingStrategy,
                "targetingStrategy must not be null");
        this.body = Images.load(imageName + "_body");
        this.turret = Images.load(imageName + "_turret");
    }

    /**
     * Returns the snapped horizontal center coordinate in pixels.
     *
     * @return center x-coordinate in pixels
     */
    public int getX() {
        return x;
    }

    /**
     * Returns the snapped vertical center coordinate in pixels.
     *
     * @return center y-coordinate in pixels
     */
    public int getY() {
        return y;
    }

    /**
     * Returns the grid column index occupied by this tank.
     *
     * @return grid column index
     */
    public int getGridCol() {
        return gridCol;
    }

    /**
     * Returns the grid row index occupied by this tank.
     *
     * @return grid row index
     */
    public int getGridRow() {
        return gridRow;
    }

    /**
     * Returns the current upgrade level (1 to {@link #MAX_LEVEL}).
     *
     * @return current level
     */
    public int getLevel() {
        return level;
    }

    /**
     * Returns whether this tank can be upgraded further.
     *
     * @return {@code true} if {@link #getLevel()} is below {@link #MAX_LEVEL}
     */
    public boolean canUpgrade() {
        return level < MAX_LEVEL;
    }

    /**
     * Returns the cost to upgrade this tank to the next level, or {@code 0} at max level.
     *
     * @return upgrade cost in dollars
     */
    public int getUpgradeCost() {
        if (!canUpgrade()) {
            return 0;
        }
        return (int) Math.round(getPrice() * UPGRADE_COST_FACTORS[level - 1]);
    }

    /**
     * Returns the refund received when selling this tank (70% of total invested cost).
     *
     * @return sell refund in dollars
     */
    public int getSellValue() {
        int invested = getPrice();
        for (int lv = 1; lv < level; lv++) {
            invested += (int) Math.round(getPrice() * UPGRADE_COST_FACTORS[lv - 1]);
        }
        return (int) Math.round(invested * SELL_REFUND_RATE);
    }

    /**
     * Increments the tank level by one if not yet at {@link #MAX_LEVEL}.
     *
     * @return {@code true} if upgraded, {@code false} if already max level
     */
    public boolean upgrade() {
        if (!canUpgrade()) {
            return false;
        }
        level++;
        return true;
    }

    /**
     * Returns the effective attack range in pixels, including level bonuses.
     *
     * @return effective range in pixels
     */
    public int getEffectiveRange() {
        double levelFactor = 1.0 + RANGE_BONUS_PER_LEVEL * (level - 1);
        return (int) Math.round(getRange() * levelFactor);
    }

    /**
     * Returns the damage multiplier granted by the current upgrade level.
     *
     * @return effective damage multiplier
     */
    public double getDamageMultiplier() {
        return LEVEL_DAMAGE_MULTIPLIERS[level - 1];
    }

    /**
     * Returns the active targeting strategy used by this tank.
     *
     * @return current {@link TargetingStrategy}
     */
    public TargetingStrategy getTargetingStrategy() {
        return targetingStrategy;
    }

    /**
     * Replaces the targeting strategy used by this tank at runtime.
     *
     * @param targetingStrategy new targeting strategy
     */
    public void setTargetingStrategy(TargetingStrategy targetingStrategy) {
        this.targetingStrategy = Objects.requireNonNull(targetingStrategy,
                "targetingStrategy must not be null");
    }

    /**
     * Returns the display name for this tank type.
     *
     * @return short display name
     */
    public abstract String getDisplayName();

    /**
     * Returns a short description of this tank's signature level-3 power spike.
     *
     * @return level-3 perk label
     */
    public abstract String getLevel3Perk();

    /**
     * Returns the base purchase price of this tank.
     *
     * @return purchase price in dollars
     */
    public abstract int getPrice();

    /**
     * Returns the base attack range of this tank in pixels.
     *
     * @return base range in pixels
     */
    public abstract int getRange();

    /**
     * Performs one attack cycle against the selected target.
     *
     * @param target the target enemy to attack
     * @throws InterruptedException if the worker thread is interrupted while waiting
     */
    protected abstract void attack(BaseEnemy target) throws InterruptedException;

    /**
     * Draws projectile, beam, or explosion visual effects produced by this tank.
     *
     * @param graphics the 2D graphics context
     */
    public abstract void drawEffect(Graphics2D graphics);

    /**
     * Starts this tank's daemon worker thread if not already started.
     */
    public synchronized void start() {
        if (workerThread != null && workerThread.isAlive()) {
            return;
        }
        workerThread = new Thread(this, getClass().getSimpleName() + "-" + gridCol + "," + gridRow);
        workerThread.setDaemon(true);
        workerThread.start();
    }

    /**
     * Stops this tank's worker thread cleanly via interruption.
     */
    public synchronized void stop() {
        if (workerThread != null) {
            workerThread.interrupt();
        }
    }

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                if (world.isPaused()) {
                    Thread.sleep(PAUSE_POLL_MS);
                    continue;
                }
                BaseEnemy target = findTarget();
                if (target != null) {
                    aim(target);
                    attack(target);
                } else {
                    Thread.sleep(IDLE_POLL_MS);
                }
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Sleeps for {@code baseMs} scaled by the world's speed multiplier, pausing while
     * the game is paused.
     *
     * @param baseMs duration in milliseconds at 1x speed
     * @throws InterruptedException if interrupted while sleeping
     */
    protected void sleepScaled(int baseMs) throws InterruptedException {
        int remaining = Math.max(1, baseMs / world.getSpeedMultiplier());
        while (remaining > 0) {
            if (world.isPaused()) {
                Thread.sleep(PAUSE_POLL_MS);
                continue;
            }
            int chunk = Math.min(remaining, PAUSE_POLL_MS);
            Thread.sleep(chunk);
            remaining -= chunk;
        }
    }

    /**
     * Returns whether the given enemy is within this tank's effective attack range.
     *
     * @param enemy enemy to test
     * @return {@code true} if distance is less than or equal to {@link #getEffectiveRange()}
     */
    public boolean isInRange(BaseEnemy enemy) {
        return distanceTo(enemy) <= getEffectiveRange();
    }

    /**
     * Computes Euclidean distance in pixels from this tank to the given enemy.
     *
     * @param enemy target enemy
     * @return distance in pixels
     */
    public double distanceTo(BaseEnemy enemy) {
        return Math.hypot(enemy.getX() - x, enemy.getY() - y);
    }

    private BaseEnemy findTarget() {
        if (!world.isPlaying() || world.isPaused()) {
            return null;
        }
        return targetingStrategy.selectTarget(this, world.getEnemies());
    }

    /**
     * Rotates the turret to point toward the specified enemy.
     *
     * @param target enemy to aim at
     */
    protected void aim(BaseEnemy target) {
        angle = Math.atan2(target.getY() - y, target.getX() - x);
    }

    /**
     * Returns the horizontal pixel coordinate of the turret muzzle tip.
     *
     * @return muzzle x-coordinate
     */
    protected int muzzleX() {
        return x + (int) (Math.cos(angle) * MUZZLE_OFFSET);
    }

    /**
     * Returns the vertical pixel coordinate of the turret muzzle tip.
     *
     * @return muzzle y-coordinate
     */
    protected int muzzleY() {
        return y + (int) (Math.sin(angle) * MUZZLE_OFFSET);
    }

    @Override
    public void draw(Graphics2D graphics) {
        int bodyW = (int) Math.round(body.getWidth() * SPRITE_SCALE);
        int bodyH = (int) Math.round(body.getHeight() * SPRITE_SCALE);
        graphics.drawImage(body, x - bodyW / 2, y - bodyH / 2, bodyW, bodyH, null);

        AffineTransform transform = new AffineTransform();
        transform.translate(x, y);
        transform.rotate(angle);
        transform.scale(SPRITE_SCALE, SPRITE_SCALE);
        transform.translate(-turret.getWidth() / 2.0, -turret.getHeight() / 2.0);
        graphics.drawImage(turret, transform, null);
        if (level > 1) {
            drawLevelBadge(graphics);
        }
    }

    private void drawLevelBadge(Graphics2D graphics) {
        int badgeX = x + 4;
        int badgeY = y - 28;
        graphics.setColor(new Color(20, 20, 20, 210));
        graphics.fillRoundRect(badgeX, badgeY, 24, 14, 5, 5);
        graphics.setColor(new Color(255, 215, 80));
        graphics.drawRoundRect(badgeX, badgeY, 24, 14, 5, 5);
        graphics.setFont(new Font(Font.DIALOG, Font.BOLD, 9));
        graphics.drawString("Lv" + level, badgeX + 4, badgeY + 10);
    }

    @Override
    public String toString() {
        return String.format("%s[cell=(%d,%d), lv=%d, price=%d, range=%d]",
                getClass().getSimpleName(), gridCol, gridRow, level, getPrice(), getEffectiveRange());
    }
}

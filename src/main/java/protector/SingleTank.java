package protector;

import enemy.BaseEnemy;
import game.GameWorld;
import game.SoundManager;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Affordable single-shot defense tank ("Bolt") that spikes at Lv.3 into a
 * long-range rapid-fire sharpshooter.
 */
public class SingleTank extends BaseTank {
    /** Base purchase price in dollars. */
    public static final int PRICE = 100;
    /** Base attack range in pixels. */
    public static final int RANGE = 150;
    /** Base damage dealt per shot at level 1. */
    public static final double DAMAGE = 1.0;

    private static final int FLY_TIME_MS = 150;
    private static final int[] COOLDOWN_BY_LEVEL_MS = {1000, 900, 420};
    private static final double[] RANGE_SCALE_BY_LEVEL = {1.0, 1.10, 1.38};
    private static final double[] DAMAGE_SCALE_BY_LEVEL = {1.0, 1.30, 1.65};
    private static final int OUTER_RADIUS = 5;
    private static final int INNER_RADIUS = 3;
    private static final Color OUTER_COLOR = new Color(255, 170, 40);
    private static final Color INNER_COLOR = new Color(255, 245, 180);

    private volatile long shotTime = 0;
    private volatile int hitX;
    private volatile int hitY;

    /**
     * Creates a single-shot tank snapped to the grid cell containing {@code (x, y)}.
     *
     * @param x     horizontal pixel coordinate
     * @param y     vertical pixel coordinate
     * @param world parent game world
     */
    public SingleTank(int x, int y, GameWorld world) {
        super(x, y, world, "tank1", new FirstOnPathStrategy());
    }

    @Override
    public String getDisplayName() {
        return "Bolt";
    }

    @Override
    public String getLevel3Perk() {
        return "Rapid Sniper";
    }

    @Override
    public int getPrice() {
        return PRICE;
    }

    @Override
    public int getRange() {
        return RANGE;
    }

    @Override
    public int getEffectiveRange() {
        return (int) Math.round(RANGE * RANGE_SCALE_BY_LEVEL[getLevel() - 1]);
    }

    @Override
    public double getDamageMultiplier() {
        return DAMAGE_SCALE_BY_LEVEL[getLevel() - 1];
    }

    /**
     * Returns the reload cooldown in milliseconds for the current upgrade level.
     *
     * @return cooldown in milliseconds
     */
    public int getCooldownMs() {
        return COOLDOWN_BY_LEVEL_MS[getLevel() - 1];
    }

    @Override
    protected void attack(BaseEnemy target) throws InterruptedException {
        hitX = (int) target.getX();
        hitY = (int) target.getY();
        shotTime = System.currentTimeMillis();
        SoundManager.play("shoot");
        sleepScaled(FLY_TIME_MS);
        world.damage(target, DAMAGE * getDamageMultiplier());
        sleepScaled(getCooldownMs());
    }

    @Override
    public void drawEffect(Graphics2D graphics) {
        double flyDuration = FLY_TIME_MS / (double) world.getSpeedMultiplier();
        double progress = (System.currentTimeMillis() - shotTime) / flyDuration;
        if (progress > 1.0) {
            return;
        }
        int boltX = (int) (muzzleX() + (hitX - muzzleX()) * progress);
        int boltY = (int) (muzzleY() + (hitY - muzzleY()) * progress);
        graphics.setColor(OUTER_COLOR);
        graphics.fillOval(boltX - OUTER_RADIUS, boltY - OUTER_RADIUS,
                OUTER_RADIUS * 2, OUTER_RADIUS * 2);
        graphics.setColor(INNER_COLOR);
        graphics.fillOval(boltX - INNER_RADIUS, boltY - INNER_RADIUS,
                INNER_RADIUS * 2, INNER_RADIUS * 2);
    }
}

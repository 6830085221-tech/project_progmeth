package protector;

import enemy.BaseEnemy;
import game.GameWorld;
import game.SoundManager;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Twin-barrel defense tank ("Duo"). At Lv.1-2 both barrels focus one target;
 * at Lv.3 it unlocks dual-target fire against two distinct enemies simultaneously.
 */
public class DoubleTank extends BaseTank {
    /** Base purchase price in dollars. */
    public static final int PRICE = 220;
    /** Base attack range in pixels. */
    public static final int RANGE = 150;
    /** Base damage dealt per single-target volley at level 1. */
    public static final double DAMAGE = 2.0;

    private static final int FLY_TIME_MS = 150;
    private static final int COOLDOWN_MS = 800;
    private static final double[] DAMAGE_SCALE_BY_LEVEL = {1.0, 1.35, 1.75};
    private static final double BARREL_OFFSET = 6.0;
    private static final int OUTER_DIAMETER = 9;
    private static final int INNER_DIAMETER = 5;
    private static final Color OUTER_COLOR = new Color(255, 170, 40);
    private static final Color INNER_COLOR = new Color(255, 245, 180);

    private volatile long shotTime = 0;
    private volatile int hitX1;
    private volatile int hitY1;
    private volatile int hitX2;
    private volatile int hitY2;
    private volatile boolean splitShot = false;

    /**
     * Creates a twin-barrel tank snapped to the grid cell containing {@code (x, y)}.
     *
     * @param x     horizontal pixel coordinate
     * @param y     vertical pixel coordinate
     * @param world parent game world
     */
    public DoubleTank(int x, int y, GameWorld world) {
        super(x, y, world, "tank2", new FirstOnPathStrategy());
    }

    @Override
    public String getDisplayName() {
        return "Duo";
    }

    @Override
    public String getLevel3Perk() {
        return "Dual Target";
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
    public double getDamageMultiplier() {
        return DAMAGE_SCALE_BY_LEVEL[getLevel() - 1];
    }

    /**
     * Selects an optional second distinct in-range enemy when this tank is at {@link #MAX_LEVEL}.
     *
     * @param primary primary target already chosen
     * @param enemies active enemy list
     * @return a second distinct in-range enemy, or {@code null} if unavailable or below Lv.3
     */
    public BaseEnemy selectSecondaryTarget(BaseEnemy primary, List<BaseEnemy> enemies) {
        if (getLevel() < MAX_LEVEL || primary == null) {
            return null;
        }
        List<BaseEnemy> others = new ArrayList<>();
        for (BaseEnemy enemy : enemies) {
            if (enemy != primary && isInRange(enemy)) {
                others.add(enemy);
            }
        }
        return others.isEmpty() ? null : getTargetingStrategy().selectTarget(this, others);
    }

    @Override
    protected void attack(BaseEnemy target) throws InterruptedException {
        BaseEnemy secondary = selectSecondaryTarget(target, world.getEnemies());
        hitX1 = (int) target.getX();
        hitY1 = (int) target.getY();
        if (secondary != null) {
            hitX2 = (int) secondary.getX();
            hitY2 = (int) secondary.getY();
            splitShot = true;
        } else {
            hitX2 = hitX1;
            hitY2 = hitY1;
            splitShot = false;
        }
        shotTime = System.currentTimeMillis();
        SoundManager.play("shoot");
        sleepScaled(FLY_TIME_MS);

        double damage = DAMAGE * getDamageMultiplier();
        if (secondary != null) {
            world.damage(target, damage);
            world.damage(secondary, damage);
        } else {
            world.damage(target, damage);
        }
        sleepScaled(COOLDOWN_MS);
    }

    @Override
    public void drawEffect(Graphics2D graphics) {
        double flyDuration = FLY_TIME_MS / (double) world.getSpeedMultiplier();
        double progress = (System.currentTimeMillis() - shotTime) / flyDuration;
        if (progress > 1.0) {
            return;
        }
        double sideX = -Math.sin(angle) * BARREL_OFFSET;
        double sideY = Math.cos(angle) * BARREL_OFFSET;
        if (splitShot) {
            drawBolt(graphics, muzzleX() - sideX, muzzleY() - sideY, hitX1, hitY1, progress);
            drawBolt(graphics, muzzleX() + sideX, muzzleY() + sideY, hitX2, hitY2, progress);
        } else {
            drawBolt(graphics, muzzleX() - sideX, muzzleY() - sideY, hitX1 - sideX, hitY1 - sideY, progress);
            drawBolt(graphics, muzzleX() + sideX, muzzleY() + sideY, hitX1 + sideX, hitY1 + sideY, progress);
        }
    }

    private void drawBolt(Graphics2D graphics, double startX, double startY,
            double endX, double endY, double progress) {
        int boltX = (int) (startX + (endX - startX) * progress);
        int boltY = (int) (startY + (endY - startY) * progress);
        graphics.setColor(OUTER_COLOR);
        graphics.fillOval(boltX - 4, boltY - 4, OUTER_DIAMETER, OUTER_DIAMETER);
        graphics.setColor(INNER_COLOR);
        graphics.fillOval(boltX - 2, boltY - 2, INNER_DIAMETER, INNER_DIAMETER);
    }
}

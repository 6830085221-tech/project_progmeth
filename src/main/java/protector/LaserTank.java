package protector;

import enemy.BaseEnemy;
import game.GameWorld;
import game.SoundManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Continuous-beam defense tank ("Beam") prioritizing the highest-HP enemy in range,
 * spiking at Lv.3 with massive overcharged single-target damage.
 */
public class LaserTank extends BaseTank {
    /** Base purchase price in dollars. */
    public static final int PRICE = 450;
    /** Base attack range in pixels. */
    public static final int RANGE = 160;
    /** Base damage dealt per tick at level 1. */
    public static final double DAMAGE = 0.35;

    private static final int TICK_MS = 100;
    private static final double[] DAMAGE_SCALE_BY_LEVEL = {1.0, 1.35, 2.60};
    private static final long SOUND_INTERVAL_MS = 350;
    private static final int IMPACT_RADIUS = 6;
    private static final Color GLOW_COLOR = new Color(60, 200, 255, 90);
    private static final Color OVERCHARGE_GLOW = new Color(110, 235, 255, 130);
    private static final Color CORE_COLOR = new Color(220, 250, 255);

    private volatile BaseEnemy beamTarget;
    private long lastSoundTime = 0;

    /**
     * Creates a laser tank snapped to the grid cell containing {@code (x, y)}.
     *
     * @param x     horizontal pixel coordinate
     * @param y     vertical pixel coordinate
     * @param world parent game world
     */
    public LaserTank(int x, int y, GameWorld world) {
        super(x, y, world, "tank3", new StrongestEnemyStrategy());
    }

    @Override
    public String getDisplayName() {
        return "Beam";
    }

    @Override
    public String getLevel3Perk() {
        return "Overcharge";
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

    @Override
    protected void attack(BaseEnemy target) throws InterruptedException {
        beamTarget = target;
        long now = System.currentTimeMillis();
        if (now - lastSoundTime >= SOUND_INTERVAL_MS) {
            SoundManager.play("laser");
            lastSoundTime = now;
        }
        sleepScaled(TICK_MS);
        world.damage(target, DAMAGE * getDamageMultiplier());
        beamTarget = null;
    }

    @Override
    public void drawEffect(Graphics2D graphics) {
        BaseEnemy target = beamTarget;
        if (target == null) {
            return;
        }
        int targetX = (int) target.getX();
        int targetY = (int) target.getY();
        boolean overcharged = getLevel() == MAX_LEVEL;
        graphics.setColor(overcharged ? OVERCHARGE_GLOW : GLOW_COLOR);
        graphics.setStroke(new BasicStroke(overcharged ? 15 : 10,
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.drawLine(muzzleX(), muzzleY(), targetX, targetY);
        graphics.setColor(CORE_COLOR);
        graphics.setStroke(new BasicStroke(overcharged ? 5 : 3));
        graphics.drawLine(muzzleX(), muzzleY(), targetX, targetY);
        int radius = overcharged ? IMPACT_RADIUS + 3 : IMPACT_RADIUS;
        graphics.fillOval(targetX - radius, targetY - radius, radius * 2, radius * 2);
        graphics.setStroke(new BasicStroke(1));
    }
}

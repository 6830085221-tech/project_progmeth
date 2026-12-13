package protector;

import enemy.BaseEnemy;
import game.GameWorld;
import game.SoundManager;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Heavy area-of-effect artillery tank ("Boom") launching arcing bombs,
 * spiking at Lv.3 with a massive splash radius and heavy cluster damage.
 */
public class BombTank extends BaseTank {
    /** Base purchase price in dollars. */
    public static final int PRICE = 650;
    /** Base attack range in pixels. */
    public static final int RANGE = 190;
    /** Base splash damage dealt per bomb at level 1. */
    public static final double DAMAGE = 3.0;
    /** Base explosion splash radius in pixels at level 1. */
    public static final int BLAST_RADIUS = 70;

    private static final int[] BLAST_BY_LEVEL = {70, 82, 115};
    private static final double[] DAMAGE_SCALE_BY_LEVEL = {1.0, 1.35, 2.10};
    private static final int FLY_TIME_MS = 400;
    private static final int COOLDOWN_MS = 2500;
    private static final int EXPLOSION_DURATION_MS = 500;
    private static final double ARC_HEIGHT = 50.0;
    private static final int RELOAD_BAR_WIDTH = 42;
    private static final int RELOAD_BAR_HEIGHT = 4;
    private static final int RELOAD_BAR_OFFSET_Y = 26;

    private volatile long shotTime = 0;
    private volatile int hitX;
    private volatile int hitY;

    /**
     * Creates a bomb tank snapped to the grid cell containing {@code (x, y)}.
     *
     * @param x     horizontal pixel coordinate
     * @param y     vertical pixel coordinate
     * @param world parent game world
     */
    public BombTank(int x, int y, GameWorld world) {
        super(x, y, world, "tank4", new FirstOnPathStrategy());
    }

    @Override
    public String getDisplayName() {
        return "Boom";
    }

    @Override
    public String getLevel3Perk() {
        return "Mega Blast";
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
     * Returns the explosion splash radius in pixels for the current upgrade level.
     *
     * @return effective blast radius in pixels
     */
    public int getEffectiveBlastRadius() {
        return BLAST_BY_LEVEL[getLevel() - 1];
    }

    @Override
    protected void attack(BaseEnemy target) throws InterruptedException {
        hitX = (int) target.getX();
        hitY = (int) target.getY();
        shotTime = System.currentTimeMillis();
        sleepScaled(FLY_TIME_MS);
        SoundManager.play("explosion");
        double scaledDamage = DAMAGE * getDamageMultiplier();
        int blastRadius = getEffectiveBlastRadius();
        for (BaseEnemy enemy : world.getEnemies()) {
            if (Math.hypot(enemy.getX() - hitX, enemy.getY() - hitY) <= blastRadius) {
                world.damage(enemy, scaledDamage);
            }
        }
        sleepScaled(COOLDOWN_MS - FLY_TIME_MS);
    }

    @Override
    public void drawEffect(Graphics2D graphics) {
        int speed = world.getSpeedMultiplier();
        long elapsedMs = System.currentTimeMillis() - shotTime;
        double flyDuration = FLY_TIME_MS / (double) speed;
        double cooldownDuration = COOLDOWN_MS / (double) speed;
        drawReloadBar(graphics, elapsedMs, cooldownDuration);

        if (elapsedMs < flyDuration) {
            drawProjectile(graphics, elapsedMs / flyDuration);
        } else if (elapsedMs < flyDuration + EXPLOSION_DURATION_MS) {
            drawExplosion(graphics, (elapsedMs - flyDuration) / (double) EXPLOSION_DURATION_MS);
        }
    }

    private void drawReloadBar(Graphics2D graphics, long elapsedMs, double cooldownDuration) {
        int barX = getX() - RELOAD_BAR_WIDTH / 2;
        int barY = getY() + RELOAD_BAR_OFFSET_Y;
        graphics.setColor(new Color(30, 30, 30));
        graphics.fillRect(barX, barY, RELOAD_BAR_WIDTH, RELOAD_BAR_HEIGHT);
        graphics.setColor(elapsedMs >= cooldownDuration
                ? new Color(255, 90, 40) : new Color(230, 190, 60));
        int fillWidth = (int) (RELOAD_BAR_WIDTH * Math.min(1.0, elapsedMs / cooldownDuration));
        graphics.fillRect(barX, barY, fillWidth, RELOAD_BAR_HEIGHT);
    }

    private void drawProjectile(Graphics2D graphics, double progress) {
        int bombX = (int) (getX() + (hitX - getX()) * progress);
        int bombY = (int) (getY() + (hitY - getY()) * progress
                - Math.sin(progress * Math.PI) * ARC_HEIGHT);
        graphics.setColor(new Color(30, 28, 25));
        graphics.fillOval(bombX - 8, bombY - 8, 16, 16);
        graphics.setColor(new Color(255, 160, 40));
        graphics.fillOval(bombX - 3, bombY - 10, 6, 6);
    }

    private void drawExplosion(Graphics2D graphics, double progress) {
        int blast = getEffectiveBlastRadius();
        int alpha = (int) (230 * (1.0 - progress));
        drawCircle(graphics, (int) (blast * (0.5 + 0.5 * progress)),
                new Color(90, 60, 40, alpha));
        drawCircle(graphics, (int) (blast * (0.4 + 0.4 * progress)),
                new Color(255, 120, 20, alpha));
        drawCircle(graphics, (int) (blast * 0.35 * (1.0 - progress)),
                new Color(255, 240, 150, alpha));
    }

    private void drawCircle(Graphics2D graphics, int radius, Color color) {
        graphics.setColor(color);
        graphics.fillOval(hitX - radius, hitY - radius, radius * 2, radius * 2);
    }
}

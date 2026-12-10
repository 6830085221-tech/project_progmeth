package protector;

import enemy.BaseEnemy;
import game.GameWorld;
import java.awt.Color;
import java.awt.Graphics2D;

public class BombTank extends BaseTank {
    public static final int PRICE = 650, RANGE = 190;
    private static final double DAMAGE = 3;
    private static final int BLAST = 70;
    private static final int FLY_TIME = 400;
    private static final int COOLDOWN = 2500;
    private volatile long shotTime = 0;
    private volatile int hitX, hitY;

    public BombTank(int x, int y, GameWorld world) {
        super(x, y, world, "tank4");
    }

    @Override public int getPrice() { return PRICE; }
    @Override public int getRange() { return RANGE; }

    @Override
    protected void attack(BaseEnemy target) throws InterruptedException {
        hitX = (int) target.getX();
        hitY = (int) target.getY();
        shotTime = System.currentTimeMillis();
        Thread.sleep(FLY_TIME);
        for (BaseEnemy e : world.enemies) {
            if (Math.hypot(e.getX() - hitX, e.getY() - hitY) <= BLAST) {
                world.damage(e, DAMAGE);
            }
        }
        Thread.sleep(COOLDOWN - FLY_TIME);
    }

    @Override
    public void drawEffect(Graphics2D g) {
        long time = System.currentTimeMillis() - shotTime;

        g.setColor(new Color(30, 30, 30));
        g.fillRect(x - 24, y + 30, 48, 5);
        g.setColor(time >= COOLDOWN ? new Color(255, 90, 40) : new Color(230, 190, 60));
        g.fillRect(x - 24, y + 30, (int) (48 * Math.min(1.0, (double) time / COOLDOWN)), 5);

        if (time < FLY_TIME) {
            double p = (double) time / FLY_TIME;
            int bx = (int) (x + (hitX - x) * p);
            int by = (int) (y + (hitY - y) * p - Math.sin(p * Math.PI) * 50);
            g.setColor(new Color(30, 28, 25));
            g.fillOval(bx - 8, by - 8, 16, 16);
            g.setColor(new Color(255, 160, 40));
            g.fillOval(bx - 3, by - 10, 6, 6);
        } else if (time < FLY_TIME + 500) {
            double p = (time - FLY_TIME) / 500.0;
            int alpha = (int) (230 * (1 - p));
            drawCircle(g, (int) (BLAST * (0.5 + 0.5 * p)), new Color(90, 60, 40, alpha));
            drawCircle(g, (int) (BLAST * (0.4 + 0.4 * p)), new Color(255, 120, 20, alpha));
            drawCircle(g, (int) (BLAST * 0.35 * (1 - p)), new Color(255, 240, 150, alpha));
        }
    }

    private void drawCircle(Graphics2D g, int r, Color color) {
        g.setColor(color);
        g.fillOval(hitX - r, hitY - r, r * 2, r * 2);
    }
}

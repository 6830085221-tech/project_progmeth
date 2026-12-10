package protector;

import enemy.BaseEnemy;
import game.GameWorld;
import java.awt.Color;
import java.awt.Graphics2D;

public class DoubleTank extends BaseTank {
    public static final int PRICE = 250, RANGE = 150;
    private static final double DAMAGE = 2;
    private static final int FLY_TIME = 150, COOLDOWN = 1000;
    private volatile long shotTime = 0;
    private volatile int hitX, hitY;

    public DoubleTank(int x, int y, GameWorld world) {
        super(x, y, world, "tank2");
    }

    @Override public int getPrice() { return PRICE; }
    @Override public int getRange() { return RANGE; }

    @Override
    protected void attack(BaseEnemy target) throws InterruptedException {
        hitX = (int) target.getX();
        hitY = (int) target.getY();
        shotTime = System.currentTimeMillis();
        Thread.sleep(FLY_TIME);
        world.damage(target, DAMAGE);
        Thread.sleep(COOLDOWN);
    }

    @Override
    public void drawEffect(Graphics2D g) {
        double p = (System.currentTimeMillis() - shotTime) / (double) FLY_TIME;
        if (p > 1) return;

        double sideX = -Math.sin(angle) * 6, sideY = Math.cos(angle) * 6;
        for (int side = -1; side <= 1; side += 2) {
            int bx = (int) (muzzleX() + (hitX - muzzleX()) * p + sideX * side);
            int by = (int) (muzzleY() + (hitY - muzzleY()) * p + sideY * side);
            g.setColor(new Color(255, 170, 40));
            g.fillOval(bx - 4, by - 4, 9, 9);
            g.setColor(new Color(255, 245, 180));
            g.fillOval(bx - 2, by - 2, 5, 5);
        }
    }
}

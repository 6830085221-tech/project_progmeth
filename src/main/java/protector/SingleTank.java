package protector;

import enemy.BaseEnemy;
import game.GameWorld;
import java.awt.Color;
import java.awt.Graphics2D;

public class SingleTank extends BaseTank {
    public static final int PRICE = 100, RANGE = 150;
    private static final double DAMAGE = 1;
    private static final int FLY_TIME = 150, COOLDOWN = 1000;
    private volatile long shotTime = 0;
    private volatile int hitX, hitY;

    public SingleTank(int x, int y, GameWorld world) {
        super(x, y, world, "tank1");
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
        int bx = (int) (muzzleX() + (hitX - muzzleX()) * p);
        int by = (int) (muzzleY() + (hitY - muzzleY()) * p);
        g.setColor(new Color(255, 170, 40));
        g.fillOval(bx - 5, by - 5, 10, 10);
        g.setColor(new Color(255, 245, 180));
        g.fillOval(bx - 3, by - 3, 6, 6);
    }
}

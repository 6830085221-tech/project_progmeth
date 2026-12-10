package protector;

import enemy.BaseEnemy;
import game.GameWorld;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

public class LaserTank extends BaseTank {
    public static final int PRICE = 450, RANGE = 160;
    private static final double DAMAGE = 0.35;
    private static final int TICK = 100;
    private volatile BaseEnemy beamTarget;

    public LaserTank(int x, int y, GameWorld world) {
        super(x, y, world, "tank3");
    }

    @Override public int getPrice() { return PRICE; }
    @Override public int getRange() { return RANGE; }

    @Override
    protected void attack(BaseEnemy target) throws InterruptedException {
        beamTarget = target;
        Thread.sleep(TICK);
        world.damage(target, DAMAGE);
        beamTarget = null;
    }

    @Override
    public void drawEffect(Graphics2D g) {
        BaseEnemy t = beamTarget;
        if (t == null) return;
        int tx = (int) t.getX(), ty = (int) t.getY();
        g.setColor(new Color(60, 200, 255, 90));
        g.setStroke(new BasicStroke(10, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(muzzleX(), muzzleY(), tx, ty);
        g.setColor(new Color(220, 250, 255));
        g.setStroke(new BasicStroke(3));
        g.drawLine(muzzleX(), muzzleY(), tx, ty);
        g.fillOval(tx - 6, ty - 6, 12, 12);
    }
}

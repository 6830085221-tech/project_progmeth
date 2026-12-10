package protector;

import enemy.BaseEnemy;
import game.GameWorld;
import game.Images;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

public abstract class BaseTank extends Thread {
    public final int x, y;
    protected final GameWorld world;
    private final BufferedImage body, turret;
    protected volatile double angle = 0;

    protected BaseTank(int x, int y, GameWorld world, String imageName) {
        this.x = x;
        this.y = y;
        this.world = world;
        this.body = Images.load(imageName + "_body");
        this.turret = Images.load(imageName + "_turret");
        setDaemon(true);
    }

    public abstract int getPrice();
    public abstract int getRange();

    protected abstract void attack(BaseEnemy target) throws InterruptedException;

    public abstract void drawEffect(Graphics2D g);

    @Override
    public void run() {
        try {
            while (true) {
                BaseEnemy target = findTarget();
                if (target != null) {
                    aim(target);
                    attack(target);
                } else {
                    Thread.sleep(50);
                }
            }
        } catch (InterruptedException e) {
        }
    }

    private BaseEnemy findTarget() {
        if (!world.isPlaying()) return null;
        BaseEnemy best = null;
        for (BaseEnemy e : world.enemies) {
            boolean inRange = Math.hypot(e.getX() - x, e.getY() - y) <= getRange();
            if (inRange && (best == null || e.getTravelled() > best.getTravelled())) {
                best = e;
            }
        }
        return best;
    }

    protected void aim(BaseEnemy target) {
        angle = Math.atan2(target.getY() - y, target.getX() - x);
    }

    protected int muzzleX() { return x + (int) (Math.cos(angle) * 36); }
    protected int muzzleY() { return y + (int) (Math.sin(angle) * 36); }

    public void draw(Graphics2D g) {
        g.drawImage(body, x - body.getWidth() / 2, y - body.getHeight() / 2, null);
        AffineTransform t = new AffineTransform();
        t.translate(x, y);
        t.rotate(angle);
        t.translate(-turret.getWidth() / 2.0, -turret.getHeight() / 2.0);
        g.drawImage(turret, t, null);
    }
}

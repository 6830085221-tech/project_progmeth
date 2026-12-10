package enemy;

import game.GameWorld;
import game.Images;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public abstract class BaseEnemy {
    private volatile double x, y;
    private final double maxHp;
    private volatile double hp;
    private final int reward;
    private final int leakDamage;
    private final double speed;
    private final BufferedImage image;
    private volatile double travelled = 0;
    private int nextPoint = 1;

    protected BaseEnemy(double hp, int reward, int leakDamage, double speed, String imageName) {
        this.x = GameWorld.PATH[0][0];
        this.y = GameWorld.PATH[0][1];
        this.maxHp = hp;
        this.hp = hp;
        this.reward = reward;
        this.leakDamage = leakDamage;
        this.speed = speed;
        this.image = Images.load(imageName);
    }

    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public int getReward() { return reward; }
    public int getLeakDamage() { return leakDamage; }
    public double getTravelled() { return travelled; }
    public boolean isDead() { return hp <= 0.001; }

    public void takeDamage(double amount) {
        hp -= amount;
    }

    public boolean move(double seconds) {
        double left = speed * seconds;
        while (left > 0 && nextPoint < GameWorld.PATH.length) {
            double dx = GameWorld.PATH[nextPoint][0] - x;
            double dy = GameWorld.PATH[nextPoint][1] - y;
            double distance = Math.hypot(dx, dy);
            if (distance <= left) {
                setPosition(GameWorld.PATH[nextPoint][0], GameWorld.PATH[nextPoint][1]);
                travelled += distance;
                left -= distance;
                nextPoint++;
            } else {
                setPosition(x + dx / distance * left, y + dy / distance * left);
                travelled += left;
                left = 0;
            }
        }
        return nextPoint >= GameWorld.PATH.length;
    }

    public void draw(Graphics2D g) {
        int w = image.getWidth(), h = image.getHeight();
        g.drawImage(image, (int) x - w / 2, (int) y - h / 2, null);

        int barY = (int) y - h / 2 - 4;
        g.setColor(new Color(40, 20, 20));
        g.fillRect((int) x - 20, barY, 40, 5);
        g.setColor(new Color(100, 220, 80));
        g.fillRect((int) x - 20, barY, (int) (40 * Math.max(0, hp) / maxHp), 5);
    }
}

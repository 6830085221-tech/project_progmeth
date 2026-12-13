package enemy;

import game.Damageable;
import game.GameWorld;
import game.Images;
import game.Renderable;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Abstract base class for all enemy units moving along the map path toward HQ.
 */
public abstract class BaseEnemy implements Renderable, Damageable, Comparable<BaseEnemy> {
    private static final double DEATH_EPSILON = 0.001;
    private static final int HP_BAR_WIDTH = 40;
    private static final int HP_BAR_HEIGHT = 5;
    private static final int HP_BAR_OFFSET_Y = 4;
    private static final Color HP_BAR_BG = new Color(40, 20, 20);
    private static final Color HP_BAR_FILL = new Color(100, 220, 80);

    private volatile double x;
    private volatile double y;
    private final double maxHp;
    private volatile double hp;
    private final int reward;
    private final int leakDamage;
    private final double speed;
    private final BufferedImage image;
    private volatile double travelled = 0;
    private int nextPoint = 1;

    /**
     * Creates a new enemy positioned at the start of {@link GameWorld#PATH}.
     *
     * @param hp         initial and maximum hit points
     * @param reward     money awarded when destroyed
     * @param leakDamage HQ damage dealt if this enemy reaches the end of the path
     * @param speed      movement speed in pixels per second
     * @param imageName  sprite resource name (without {@code .png})
     */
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

    /**
     * Updates the enemy's current map coordinates.
     *
     * @param x horizontal position in pixels
     * @param y vertical position in pixels
     */
    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Returns the current horizontal position in pixels.
     *
     * @return x-coordinate in pixels
     */
    public double getX() {
        return x;
    }

    /**
     * Returns the current vertical position in pixels.
     *
     * @return y-coordinate in pixels
     */
    public double getY() {
        return y;
    }

    @Override
    public double getHp() {
        return hp;
    }

    @Override
    public double getMaxHp() {
        return maxHp;
    }

    /**
     * Returns the dollar reward granted when this enemy is destroyed.
     *
     * @return reward in dollars
     */
    public int getReward() {
        return reward;
    }

    /**
     * Returns the HQ damage dealt if this enemy reaches the end of the path.
     *
     * @return leak damage amount
     */
    public int getLeakDamage() {
        return leakDamage;
    }

    /**
     * Returns the movement speed in pixels per second.
     *
     * @return speed in pixels per second
     */
    public double getSpeed() {
        return speed;
    }

    /**
     * Returns total distance travelled along the path in pixels.
     *
     * @return distance travelled in pixels
     */
    public double getTravelled() {
        return travelled;
    }

    @Override
    public boolean isDead() {
        return hp <= DEATH_EPSILON;
    }

    @Override
    public void takeDamage(double amount) {
        if (amount > 0) {
            hp -= amount;
        }
    }

    /**
     * Advances the enemy along {@link GameWorld#PATH} for the elapsed time step.
     *
     * @param seconds elapsed seconds since the previous update
     * @return {@code true} if the enemy reached the final HQ waypoint
     */
    public boolean move(double seconds) {
        double remainingDistance = speed * seconds;
        while (remainingDistance > 0 && nextPoint < GameWorld.PATH.length) {
            double dx = GameWorld.PATH[nextPoint][0] - x;
            double dy = GameWorld.PATH[nextPoint][1] - y;
            double segmentDistance = Math.hypot(dx, dy);
            if (segmentDistance <= remainingDistance) {
                setPosition(GameWorld.PATH[nextPoint][0], GameWorld.PATH[nextPoint][1]);
                travelled += segmentDistance;
                remainingDistance -= segmentDistance;
                nextPoint++;
            } else {
                setPosition(x + dx / segmentDistance * remainingDistance,
                        y + dy / segmentDistance * remainingDistance);
                travelled += remainingDistance;
                remainingDistance = 0;
            }
        }
        return nextPoint >= GameWorld.PATH.length;
    }

    @Override
    public void draw(Graphics2D graphics) {
        int width = image.getWidth();
        int height = image.getHeight();
        graphics.drawImage(image, (int) x - width / 2, (int) y - height / 2, null);

        int barX = (int) x - HP_BAR_WIDTH / 2;
        int barY = (int) y - height / 2 - HP_BAR_OFFSET_Y;
        graphics.setColor(HP_BAR_BG);
        graphics.fillRect(barX, barY, HP_BAR_WIDTH, HP_BAR_HEIGHT);
        graphics.setColor(HP_BAR_FILL);
        int fillWidth = (int) (HP_BAR_WIDTH * Math.max(0, hp) / maxHp);
        graphics.fillRect(barX, barY, fillWidth, HP_BAR_HEIGHT);
    }

    @Override
    public int compareTo(BaseEnemy other) {
        return Double.compare(this.travelled, other.travelled);
    }

    @Override
    public String toString() {
        return String.format("%s[hp=%.1f/%.1f, pos=(%.0f,%.0f)]",
                getClass().getSimpleName(), hp, maxHp, x, y);
    }
}

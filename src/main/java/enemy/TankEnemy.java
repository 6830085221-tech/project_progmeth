package enemy;

/**
 * Slow, heavily armored boss-class enemy with high HP, reward, and leak damage.
 */
public class TankEnemy extends BaseEnemy {
    /** Base hit points before time scaling. */
    public static final double BASE_HP = 14.0;
    /** Money reward when destroyed. */
    public static final int REWARD = 155;
    /** HQ damage if this enemy leaks. */
    public static final int LEAK_DAMAGE = 4;
    /** Movement speed in pixels per second. */
    public static final double SPEED = 30.0;

    /**
     * Creates a tank enemy scaled by the current difficulty multiplier.
     *
     * @param hpScale hit-point multiplier based on elapsed game time
     */
    public TankEnemy(double hpScale) {
        super(BASE_HP * hpScale, REWARD, LEAK_DAMAGE, SPEED, "enemy_tank");
    }
}

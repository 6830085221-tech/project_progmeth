package enemy;

/**
 * Medium-speed armored enemy with higher HP, reward, and leak damage.
 */
public class StrongEnemy extends BaseEnemy {
    /** Base hit points before time scaling. */
    public static final double BASE_HP = 6.0;
    /** Money reward when destroyed. */
    public static final int REWARD = 65;
    /** HQ damage if this enemy leaks. */
    public static final int LEAK_DAMAGE = 2;
    /** Movement speed in pixels per second. */
    public static final double SPEED = 45.0;

    /**
     * Creates a strong enemy scaled by the current difficulty multiplier.
     *
     * @param hpScale hit-point multiplier based on elapsed game time
     */
    public StrongEnemy(double hpScale) {
        super(BASE_HP * hpScale, REWARD, LEAK_DAMAGE, SPEED, "enemy_strong");
    }
}

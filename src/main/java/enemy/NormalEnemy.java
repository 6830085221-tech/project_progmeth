package enemy;

/**
 * Standard fast enemy with low HP and reward.
 */
public class NormalEnemy extends BaseEnemy {
    /** Base hit points before time scaling. */
    public static final double BASE_HP = 3.0;
    /** Money reward when destroyed. */
    public static final int REWARD = 25;
    /** HQ damage if this enemy leaks. */
    public static final int LEAK_DAMAGE = 1;
    /** Movement speed in pixels per second. */
    public static final double SPEED = 60.0;

    /**
     * Creates a normal enemy scaled by the current difficulty multiplier.
     *
     * @param hpScale hit-point multiplier based on elapsed game time
     */
    public NormalEnemy(double hpScale) {
        super(BASE_HP * hpScale, REWARD, LEAK_DAMAGE, SPEED, "enemy_normal");
    }
}

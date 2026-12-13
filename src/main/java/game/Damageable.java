package game;

/**
 * Represents an entity capable of receiving damage and being destroyed.
 */
public interface Damageable {

    /**
     * Applies damage to this entity.
     *
     * @param amount non-negative damage amount to subtract from current HP
     */
    void takeDamage(double amount);

    /**
     * Returns whether this entity has been destroyed.
     *
     * @return {@code true} if remaining HP is depleted, {@code false} otherwise
     */
    boolean isDead();

    /**
     * Returns the current remaining hit points.
     *
     * @return current HP
     */
    double getHp();

    /**
     * Returns the maximum hit points.
     *
     * @return maximum HP
     */
    double getMaxHp();
}

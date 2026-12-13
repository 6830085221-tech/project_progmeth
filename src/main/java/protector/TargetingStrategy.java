package protector;

import enemy.BaseEnemy;
import java.util.List;

/**
 * Strategy interface for choosing which in-range enemy a tank should attack.
 */
@FunctionalInterface
public interface TargetingStrategy {

    /**
     * Selects the best target for {@code tank} from the given active enemies.
     *
     * @param tank    the tank searching for a target
     * @param enemies the currently active enemies in the world
     * @return the chosen {@link BaseEnemy} within range, or {@code null} if none
     */
    BaseEnemy selectTarget(BaseTank tank, List<BaseEnemy> enemies);
}

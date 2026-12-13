package protector;

import enemy.BaseEnemy;
import java.util.List;

/**
 * Targets the in-range enemy that has travelled the furthest along the path.
 */
public class FirstOnPathStrategy implements TargetingStrategy {

    /** Creates a new first-on-path targeting strategy. */
    public FirstOnPathStrategy() {
    }

    @Override
    public BaseEnemy selectTarget(BaseTank tank, List<BaseEnemy> enemies) {
        BaseEnemy best = null;
        for (BaseEnemy enemy : enemies) {
            if (!tank.isInRange(enemy)) {
                continue;
            }
            if (best == null || enemy.compareTo(best) > 0) {
                best = enemy;
            }
        }
        return best;
    }
}

package protector;

import enemy.BaseEnemy;
import java.util.List;

/**
 * Targets the in-range enemy with the highest current hit points.
 */
public class StrongestEnemyStrategy implements TargetingStrategy {

    /** Creates a new strongest-enemy targeting strategy. */
    public StrongestEnemyStrategy() {
    }

    @Override
    public BaseEnemy selectTarget(BaseTank tank, List<BaseEnemy> enemies) {
        BaseEnemy best = null;
        for (BaseEnemy enemy : enemies) {
            if (!tank.isInRange(enemy)) {
                continue;
            }
            if (best == null || enemy.getHp() > best.getHp()) {
                best = enemy;
            }
        }
        return best;
    }
}

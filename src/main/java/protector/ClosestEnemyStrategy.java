package protector;

import enemy.BaseEnemy;
import java.util.List;

/**
 * Targets the in-range enemy physically closest to the tank.
 */
public class ClosestEnemyStrategy implements TargetingStrategy {

    /** Creates a new closest-enemy targeting strategy. */
    public ClosestEnemyStrategy() {
    }

    @Override
    public BaseEnemy selectTarget(BaseTank tank, List<BaseEnemy> enemies) {
        BaseEnemy best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BaseEnemy enemy : enemies) {
            double distance = tank.distanceTo(enemy);
            if (distance <= tank.getEffectiveRange() && distance < bestDistance) {
                best = enemy;
                bestDistance = distance;
            }
        }
        return best;
    }
}

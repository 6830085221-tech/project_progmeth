package enemy;

public class StrongEnemy extends BaseEnemy {
    public StrongEnemy(double hpScale) {
        super(6 * hpScale, 75, 2, 45, "enemy_strong");
    }
}

package enemy;

public class NormalEnemy extends BaseEnemy {
    public NormalEnemy(double hpScale) {
        super(3 * hpScale, 25, 1, 60, "enemy_normal");
    }
}

package enemy;

public class TankEnemy extends BaseEnemy {
    public TankEnemy(double hpScale) {
        super(14 * hpScale, 180, 4, 30, "enemy_tank");
    }
}

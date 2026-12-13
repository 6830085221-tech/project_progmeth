package protector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import enemy.BaseEnemy;
import enemy.NormalEnemy;
import enemy.TankEnemy;
import game.GameWorld;
import game.SoundManager;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TankAndStrategyTest {

    private GameWorld world;

    @BeforeEach
    void setUp() {
        SoundManager.setMuted(true);
        world = new GameWorld();
    }

    @Test
    void tankSubclassesExposeExpectedPricesRangesAndDefaultStrategies() {
        SingleTank single = new SingleTank(40, 40, world);
        DoubleTank dbl = new DoubleTank(120, 40, world);
        LaserTank laser = new LaserTank(200, 40, world);
        BombTank bomb = new BombTank(280, 40, world);

        assertEquals(SingleTank.PRICE, single.getPrice());
        assertEquals(DoubleTank.PRICE, dbl.getPrice());
        assertEquals(LaserTank.PRICE, laser.getPrice());
        assertEquals(BombTank.PRICE, bomb.getPrice());

        assertEquals(BombTank.RANGE, bomb.getRange());
        assertInstanceOf(FirstOnPathStrategy.class, single.getTargetingStrategy());
        assertInstanceOf(StrongestEnemyStrategy.class, laser.getTargetingStrategy());
    }

    @Test
    void targetingStrategiesSelectExpectedInRangeEnemy() {
        SingleTank tank = new SingleTank(200, 200, world); // center (200, 200), range 150

        NormalEnemy furthest = new NormalEnemy(1.0);
        furthest.move(5.0);
        furthest.setPosition(280, 200); // distance 80, travelled 300, hp 3

        TankEnemy strongest = new TankEnemy(1.0);
        strongest.move(1.0);
        strongest.setPosition(300, 200); // distance 100, travelled 30, hp 14

        NormalEnemy closest = new NormalEnemy(1.0);
        closest.move(2.0);
        closest.setPosition(220, 200); // distance 20, travelled 120, hp 3

        TankEnemy outOfRange = new TankEnemy(5.0);
        outOfRange.setPosition(900, 500); // distance > 150

        List<BaseEnemy> enemies = List.of(furthest, strongest, closest, outOfRange);

        assertSame(furthest, new FirstOnPathStrategy().selectTarget(tank, enemies));
        assertSame(strongest, new StrongestEnemyStrategy().selectTarget(tank, enemies));
        assertSame(closest, new ClosestEnemyStrategy().selectTarget(tank, enemies));
    }

    @Test
    void strategiesReturnNullWhenNoEnemyInRange() {
        SingleTank tank = new SingleTank(40, 40, world);
        NormalEnemy farEnemy = new NormalEnemy(1.0);
        farEnemy.setPosition(900, 500);

        List<BaseEnemy> enemies = List.of(farEnemy);
        assertNull(new FirstOnPathStrategy().selectTarget(tank, enemies));
        assertNull(new StrongestEnemyStrategy().selectTarget(tank, enemies));
        assertNull(new ClosestEnemyStrategy().selectTarget(tank, enemies));
    }

    @Test
    void tankCanSwitchTargetingStrategyAtRuntime() {
        SingleTank tank = new SingleTank(40, 40, world);
        ClosestEnemyStrategy closest = new ClosestEnemyStrategy();
        tank.setTargetingStrategy(closest);
        assertSame(closest, tank.getTargetingStrategy());
    }

    @Test
    void level3PowerSpikesAreUniquePerTankSubclass() {
        // Bolt Lv.3: big fire-rate and range spike
        SingleTank bolt = new SingleTank(200, 200, world);
        int lv1Cooldown = bolt.getCooldownMs();
        bolt.upgrade(); // Lv.2 modest
        bolt.upgrade(); // Lv.3 spike
        assertEquals(207, bolt.getEffectiveRange());
        assertEquals(420, bolt.getCooldownMs());
        assertEquals(true, bolt.getCooldownMs() < lv1Cooldown / 2);

        // Duo Lv.1-2: 1 target; Lv.3: dual distinct targets
        DoubleTank duo = new DoubleTank(200, 200, world);
        NormalEnemy first = new NormalEnemy(1.0);
        first.setPosition(230, 200);
        NormalEnemy second = new NormalEnemy(1.0);
        second.setPosition(250, 200);
        List<BaseEnemy> pair = List.of(first, second);
        assertNull(duo.selectSecondaryTarget(first, pair)); // Lv.1
        duo.upgrade();
        assertNull(duo.selectSecondaryTarget(first, pair)); // Lv.2
        duo.upgrade();
        assertSame(second, duo.selectSecondaryTarget(first, pair)); // Lv.3 dual-target!

        // Beam Lv.3: overcharged single-target damage (2.6x)
        LaserTank beam = new LaserTank(200, 200, world);
        beam.upgrade();
        assertEquals(1.35, beam.getDamageMultiplier(), 0.001);
        beam.upgrade();
        assertEquals(2.60, beam.getDamageMultiplier(), 0.001);

        // Boom Lv.3: massive splash radius spike (70 -> 82 -> 115)
        BombTank boom = new BombTank(200, 200, world);
        assertEquals(70, boom.getEffectiveBlastRadius());
        boom.upgrade();
        assertEquals(82, boom.getEffectiveBlastRadius());
        boom.upgrade();
        assertEquals(115, boom.getEffectiveBlastRadius());
    }
}

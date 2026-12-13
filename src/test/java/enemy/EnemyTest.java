package enemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.GameWorld;
import org.junit.jupiter.api.Test;

class EnemyTest {

    @Test
    void enemySubclassesApplyHpScaleAndDistinctStats() {
        NormalEnemy normal = new NormalEnemy(2.0);
        StrongEnemy strong = new StrongEnemy(2.0);
        TankEnemy tank = new TankEnemy(2.0);

        assertEquals(6.0, normal.getMaxHp(), 0.001);
        assertEquals(12.0, strong.getMaxHp(), 0.001);
        assertEquals(28.0, tank.getMaxHp(), 0.001);

        assertTrue(normal.getSpeed() > strong.getSpeed());
        assertTrue(strong.getSpeed() > tank.getSpeed());
        assertTrue(tank.getReward() > strong.getReward());
        assertTrue(tank.getLeakDamage() > normal.getLeakDamage());
    }

    @Test
    void takeDamageUpdatesHpAndDeathState() {
        StrongEnemy enemy = new StrongEnemy(1.0);
        enemy.takeDamage(-5.0);
        assertEquals(StrongEnemy.BASE_HP, enemy.getHp(), 0.001);

        enemy.takeDamage(2.5);
        assertEquals(StrongEnemy.BASE_HP - 2.5, enemy.getHp(), 0.001);
        assertFalse(enemy.isDead());

        enemy.takeDamage(10.0);
        assertTrue(enemy.isDead());
    }

    @Test
    void moveFollowsPathAndSignalsArrivalAtHq() {
        NormalEnemy enemy = new NormalEnemy(1.0);
        assertEquals(GameWorld.PATH[0][0], enemy.getX(), 0.001);
        assertEquals(GameWorld.PATH[0][1], enemy.getY(), 0.001);

        boolean reachedAfterShortStep = enemy.move(1.0);
        assertFalse(reachedAfterShortStep);
        assertEquals(NormalEnemy.SPEED, enemy.getTravelled(), 0.01);

        boolean reachedAfterLongStep = enemy.move(100.0);
        assertTrue(reachedAfterLongStep);
        int lastIdx = GameWorld.PATH.length - 1;
        assertEquals(GameWorld.PATH[lastIdx][0], enemy.getX(), 0.001);
        assertEquals(GameWorld.PATH[lastIdx][1], enemy.getY(), 0.001);
    }

    @Test
    void compareToOrdersEnemiesByTravelledDistance() {
        NormalEnemy leader = new NormalEnemy(1.0);
        NormalEnemy trailer = new NormalEnemy(1.0);

        leader.move(3.0);
        trailer.move(1.0);

        assertTrue(leader.compareTo(trailer) > 0);
        assertTrue(trailer.compareTo(leader) < 0);
    }
}

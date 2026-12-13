package game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import enemy.NormalEnemy;
import enemy.TankEnemy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import protector.BombTank;
import protector.SingleTank;

class GameWorldTest {

    private GameWorld world;

    @BeforeEach
    void setUp() {
        SoundManager.setMuted(true);
        world = new GameWorld();
    }

    @AfterEach
    void tearDown() {
        world.shutdown();
    }

    @Test
    void initialStateHasExpectedDefaults() {
        assertEquals(GameWorld.START_MONEY, world.getMoney());
        assertEquals(GameWorld.HQ_MAX_HP, world.getHqHp());
        assertEquals(GameWorld.Difficulty.NORMAL, world.getDifficulty());
        assertEquals(GameWorld.State.PLAYING, world.getState());
        assertTrue(world.isPlaying());
        assertTrue(world.getTanks().isEmpty());
        assertTrue(world.getEnemies().isEmpty());
    }

    @Test
    void difficultyPresetsConfigureMoneyHqAndRewards() {
        GameWorld easyWorld = new GameWorld(GameWorld.Difficulty.EASY);
        assertEquals(GameWorld.Difficulty.EASY, easyWorld.getDifficulty());
        assertEquals(400, easyWorld.getMoney());
        assertEquals(25, easyWorld.getHqMaxHp());
        assertEquals(25, easyWorld.getHqHp());

        GameWorld hardWorld = new GameWorld(GameWorld.Difficulty.HARD);
        assertEquals(GameWorld.Difficulty.HARD, hardWorld.getDifficulty());
        assertEquals(250, hardWorld.getMoney());
        assertEquals(15, hardWorld.getHqMaxHp());
        assertEquals(15, hardWorld.getHqHp());

        easyWorld.reset(GameWorld.Difficulty.HARD);
        assertEquals(GameWorld.Difficulty.HARD, easyWorld.getDifficulty());
        assertEquals(250, easyWorld.getMoney());
        assertEquals(15, easyWorld.getHqHp());
    }

    @Test
    void gridConversionSnapsPixelsToCellCenter() {
        assertEquals(0, GameWorld.toGridCol(15));
        assertEquals(0, GameWorld.toGridRow(25));
        assertEquals(30, GameWorld.toPixelCenterX(0));
        assertEquals(50, GameWorld.toPixelCenterY(0));
        assertEquals(GameWorld.GRID_COLS - 1, GameWorld.toGridCol(959));
        assertEquals(GameWorld.GRID_ROWS - 1, GameWorld.toGridRow(559));
    }

    @Test
    void canPlaceRejectsOutOfBoundsHqAndPathCells() {
        assertFalse(world.canPlaceAtCell(-1, 0));
        assertFalse(world.canPlaceAtCell(GameWorld.GRID_COLS, 0));
        assertFalse(world.canPlaceAtCell(0, -1));
        assertFalse(world.canPlaceAtCell(0, GameWorld.GRID_ROWS));

        // Cell (1, 3) is inside HQ clearance zone
        assertFalse(world.canPlaceAtCell(1, 3));
        assertEquals(GameWorld.TileType.HQ, world.getTileType(1, 3));
        // Cell (9, 4) lies directly on the vertical road
        assertFalse(world.canPlaceAtCell(9, 4));
        assertEquals(GameWorld.TileType.PATH, world.getTileType(9, 4));
        // Cell (6, 4) is inside the left inner loop (3 cols wide)
        assertTrue(world.canPlaceAtCell(6, 4));
        assertEquals(GameWorld.TileType.NORMAL, world.getTileType(6, 4));
        assertEquals(GameWorld.MAX_TANKS, world.getMaxTanks());
        assertEquals(0, world.getUsedTankSlots());
    }

    @Test
    void deploymentCapPreventsExceedingMaxTanks() {
        world.addMoney(5000);
        int placed = 0;
        for (int col = 0; col < GameWorld.GRID_COLS && placed < GameWorld.MAX_TANKS; col++) {
            int cx = GameWorld.toPixelCenterX(col);
            int cy = GameWorld.toPixelCenterY(0);
            assertTrue(world.placeTank(new SingleTank(cx, cy, world)));
            placed++;
        }
        assertEquals(GameWorld.MAX_TANKS, world.getUsedTankSlots());
        assertFalse(world.canPlaceAtCell(14, 0));
        assertFalse(world.placeTank(new SingleTank(
                GameWorld.toPixelCenterX(14), GameWorld.toPixelCenterY(0), world)));
    }

    @Test
    void placeTankSnapsToGridDeductsMoneyAndBlocksDuplicateCell() {
        SingleTank tank = new SingleTank(375, 275, world); // inside cell (6, 4), center (390, 290)
        assertEquals(6, tank.getGridCol());
        assertEquals(4, tank.getGridRow());
        assertEquals(390, tank.getX());
        assertEquals(290, tank.getY());

        assertTrue(world.placeTank(tank));
        assertEquals(GameWorld.START_MONEY - SingleTank.PRICE, world.getMoney());
        assertEquals(1, world.getTanks().size());
        assertEquals(1, world.getUsedTankSlots());
        assertFalse(world.canPlaceAtCell(6, 4));

        SingleTank duplicate = new SingleTank(405, 305, world);
        assertFalse(world.placeTank(duplicate));
        assertEquals(1, world.getTanks().size());
    }

    @Test
    void placeTankFailsWhenInsufficientMoney() {
        BombTank expensive = new BombTank(390, 290, world);
        assertFalse(world.placeTank(expensive));
        assertEquals(GameWorld.START_MONEY, world.getMoney());
        assertTrue(world.getTanks().isEmpty());
    }

    @Test
    void damageKillsEnemyAndAwardsMoney() {
        NormalEnemy enemy = new NormalEnemy(1.0);
        world.addEnemy(enemy);

        world.damage(enemy, 1.0);
        assertFalse(enemy.isDead());
        assertEquals(1, world.getEnemies().size());
        assertEquals(GameWorld.START_MONEY, world.getMoney());

        world.damage(enemy, 2.5);
        assertTrue(enemy.isDead());
        assertTrue(world.getEnemies().isEmpty());
        assertEquals(GameWorld.START_MONEY + NormalEnemy.REWARD, world.getMoney());
    }

    @Test
    void leakingEnemiesDrainHqHpAndTriggerLoss() {
        for (int i = 0; i < 5; i++) {
            TankEnemy boss = new TankEnemy(1.0);
            world.addEnemy(boss);
        }
        // Advance long enough for all 5 TankEnemies (leak damage 4 each = 20 total) to reach HQ
        world.step(120.0);

        assertEquals(0, world.getHqHp());
        assertEquals(GameWorld.State.LOST, world.getState());
        assertFalse(world.isPlaying());
    }

    @Test
    void survivingDurationWithNoEnemiesTriggersWin() {
        world.step(GameWorld.DURATION + 1.0);
        assertEquals(GameWorld.State.WON, world.getState());
        assertEquals(0.0, world.getTimeLeft(), 0.001);
        assertEquals(1.0, world.getProgress(), 0.001);
    }

    @Test
    void upgradeTankDeductsMoneyIncreasesStatsAndCapsAtMaxLevel() {
        SingleTank tank = new SingleTank(390, 290, world); // cell (6, 4)
        assertTrue(world.placeTank(tank)); // balance: 300 - 100 = 200
        assertEquals(tank, world.getTankAtCell(6, 4));

        int lv1Range = tank.getEffectiveRange();
        int lv1UpgradeCost = tank.getUpgradeCost(); // 50% = $50
        assertEquals(50, lv1UpgradeCost);
        assertTrue(world.upgradeTank(tank)); // lv 2 -> balance 150
        assertEquals(2, tank.getLevel());
        assertEquals(GameWorld.START_MONEY - SingleTank.PRICE - lv1UpgradeCost, world.getMoney());
        assertTrue(tank.getEffectiveRange() > lv1Range);
        assertEquals(1.30, tank.getDamageMultiplier(), 0.001);

        int lv2UpgradeCost = tank.getUpgradeCost(); // 95% = $95 -> balance 55
        assertEquals(95, lv2UpgradeCost);
        assertTrue(world.upgradeTank(tank)); // lv 3 (MAX - Rapid Sniper spike)
        assertEquals(protector.BaseTank.MAX_LEVEL, tank.getLevel());
        assertEquals(200 - lv1UpgradeCost - lv2UpgradeCost, world.getMoney());
        assertEquals(1.65, tank.getDamageMultiplier(), 0.001);
        assertFalse(tank.canUpgrade());
        assertFalse(world.upgradeTank(tank));
    }

    @Test
    void sellTankRemovesTankFreesCellAndRefundsInvestedValue() {
        SingleTank tank = new SingleTank(390, 290, world); // cell (6, 4)
        assertTrue(world.placeTank(tank)); // balance 200
        assertTrue(world.upgradeTank(tank)); // cost 50, balance 150, total invested 150

        int expectedRefund = tank.getSellValue();
        int balanceBeforeSell = world.getMoney();
        int refund = world.sellTank(tank);

        assertEquals(expectedRefund, refund);
        assertEquals(balanceBeforeSell + expectedRefund, world.getMoney());
        assertTrue(world.getTanks().isEmpty());
        assertTrue(world.canPlaceAtCell(6, 4));
    }

    @Test
    void pauseStopsSimulationAndSpeedTogglesBetweenOneAndTwo() {
        NormalEnemy enemy = new NormalEnemy(1.0);
        world.addEnemy(enemy);
        double startX = enemy.getX();

        assertTrue(world.togglePause());
        assertTrue(world.isPaused());
        world.step(5.0);
        assertEquals(startX, enemy.getX(), 0.001);
        assertEquals(GameWorld.DURATION, world.getTimeLeft(), 0.001);

        assertFalse(world.togglePause());
        world.step(1.0);
        assertTrue(enemy.getTravelled() > 0);

        assertEquals(1, world.getSpeedMultiplier());
        assertEquals(GameWorld.FAST_SPEED, world.toggleSpeed());
        assertEquals(1, world.toggleSpeed());
    }

    @Test
    void resetRestoresFreshMatchState() {
        SingleTank tank = new SingleTank(390, 290, world);
        assertTrue(world.placeTank(tank));
        world.addEnemy(new NormalEnemy(1.0));
        world.toggleSpeed();
        world.togglePause();
        world.step(10.0);

        world.reset();

        assertEquals(GameWorld.START_MONEY, world.getMoney());
        assertEquals(GameWorld.HQ_MAX_HP, world.getHqHp());
        assertEquals(GameWorld.State.PLAYING, world.getState());
        assertFalse(world.isPaused());
        assertEquals(1, world.getSpeedMultiplier());
        assertTrue(world.getTanks().isEmpty());
        assertTrue(world.getEnemies().isEmpty());
        assertTrue(world.canPlaceAtCell(6, 4));
    }
}

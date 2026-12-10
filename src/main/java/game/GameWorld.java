package game;

import enemy.BaseEnemy;
import enemy.NormalEnemy;
import enemy.StrongEnemy;
import enemy.TankEnemy;
import protector.BaseTank;

import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

public class GameWorld {

    public enum State { PLAYING, WON, LOST }

    public static final int DURATION = 180, HQ_MAX_HP = 20;
    private static final int START_MONEY = 300;
    private static final double FIRST_SPAWN_DELAY = 3;
    private static final double SPAWN_START = 2.0, SPAWN_END = 0.4;
    private static final double HP_SCALE_END = 5.5;

    public final List<BaseTank> tanks = new CopyOnWriteArrayList<>();
    public final List<BaseEnemy> enemies = new CopyOnWriteArrayList<>();
    private final Random random = new Random();
    private int money = START_MONEY;
    private volatile int hqHp = HQ_MAX_HP;
    private volatile State state = State.PLAYING;
    private double elapsed = 0;
    private double spawnTimer = FIRST_SPAWN_DELAY;
    private long lastUpdate = System.nanoTime();

    public static final int[][] PATH = {
            {1000, 420}, {860, 420}, {830, 412}, {808, 390},
            {800, 360}, {800, 220}, {792, 190}, {770, 168},
            {740, 160}, {620, 160}, {590, 168}, {568, 190},
            {560, 220}, {560, 360}, {552, 390}, {530, 412},
            {500, 420}, {380, 420}, {350, 412}, {328, 390},
            {320, 360}, {320, 320}, {312, 290}, {290, 268},
            {260, 260}, {90, 260}
    };

    public synchronized int getMoney() {
        return money;
    }

    public synchronized void addMoney(int amount) {
        money += amount;
    }

    public int getHqHp() { return hqHp; }
    public State getState() { return state; }
    public boolean isPlaying() { return state == State.PLAYING; }
    public double getProgress() { return Math.min(1.0, elapsed / DURATION); }
    public double getTimeLeft() { return Math.max(0, DURATION - elapsed); }

    public synchronized boolean placeTank(BaseTank tank) {
        if (!isPlaying() || money < tank.getPrice() || !canPlace(tank.x, tank.y)) {
            return false;
        }
        addMoney(-tank.getPrice());
        tanks.add(tank);
        tank.start();
        return true;
    }

    public boolean canPlace(int x, int y) {
        if (x < 32 || x > 928 || y < 32 || y > 528) return false;
        if (Math.hypot(x - 90, y - 260) < 90) return false;
        for (BaseTank t : tanks) {
            if (Math.hypot(x - t.x, y - t.y) < 60) return false;
        }
        for (int i = 0; i < PATH.length - 1; i++) {
            double distance = java.awt.geom.Line2D.ptSegDist(
                    PATH[i][0], PATH[i][1], PATH[i + 1][0], PATH[i + 1][1], x, y);
            if (distance < 62) return false;
        }
        return true;
    }

    public synchronized void damage(BaseEnemy target, double amount) {
        if (!enemies.contains(target)) return;
        target.takeDamage(amount);
        if (target.isDead()) {
            enemies.remove(target);
            addMoney(target.getReward());
        }
    }

    private synchronized void leak(BaseEnemy enemy) {
        if (enemies.remove(enemy)) {
            hqHp -= enemy.getLeakDamage();
        }
    }

    public void update() {
        long now = System.nanoTime();
        double seconds = Math.min((now - lastUpdate) / 1e9, 0.1);
        lastUpdate = now;
        if (!isPlaying()) return;

        elapsed += seconds;
        spawnEnemies(seconds);
        moveEnemies(seconds);
        checkEnd();
    }

    private void spawnEnemies(double seconds) {
        if (elapsed >= DURATION) return;
        spawnTimer -= seconds;
        if (spawnTimer <= 0) {
            enemies.add(randomEnemy());
            spawnTimer = SPAWN_START + (SPAWN_END - SPAWN_START) * getProgress();
        }
    }

    private BaseEnemy randomEnemy() {
        double progress = getProgress();
        double hpScale = 1 + (HP_SCALE_END - 1) * progress;
        double tankChance = progress < 0.2 ? 0 : 0.05 + 0.2 * progress;
        double strongChance = 0.1 + 0.3 * progress;
        double roll = random.nextDouble();
        if (roll < tankChance) return new TankEnemy(hpScale);
        if (roll < tankChance + strongChance) return new StrongEnemy(hpScale);
        return new NormalEnemy(hpScale);
    }

    private void moveEnemies(double seconds) {
        for (BaseEnemy e : enemies) {
            if (e.move(seconds)) leak(e);
        }
    }

    private void checkEnd() {
        if (hqHp <= 0) {
            hqHp = 0;
            state = State.LOST;
        } else if (elapsed >= DURATION && enemies.isEmpty()) {
            state = State.WON;
        }
    }

    public synchronized void reset() {
        for (BaseTank t : tanks) t.interrupt();
        tanks.clear();
        enemies.clear();
        money = START_MONEY;
        hqHp = HQ_MAX_HP;
        elapsed = 0;
        spawnTimer = FIRST_SPAWN_DELAY;
        lastUpdate = System.nanoTime();
        state = State.PLAYING;
    }
}

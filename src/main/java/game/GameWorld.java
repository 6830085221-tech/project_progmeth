package game;

import enemy.BaseEnemy;
import enemy.NormalEnemy;
import enemy.StrongEnemy;
import enemy.TankEnemy;
import java.awt.geom.Line2D;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import protector.BaseTank;

/**
 * Core simulation state and rules for the Tower Defense game, including
 * terrain-typed grid placement, upgrades, selling, pause/speed controls,
 * wave spawning, economy, and win/loss evaluation.
 */
public class GameWorld {

    /**
     * Playable difficulty presets controlling economy, HQ health, and enemy wave scaling.
     */
    public enum Difficulty {
        /** Amateur-friendly preset with generous economy and gentler waves. */
        EASY("Easy", 400, 25, 2.2, 0.65, 3.0, 1.2),
        /** Standard balanced preset. */
        NORMAL("Normal", 300, 20, 2.0, 0.45, 4.5, 1.0),
        /** High-intensity veteran preset with tighter economy and stronger enemies. */
        HARD("Hard", 250, 15, 1.8, 0.35, 6.0, 0.85);

        private final String displayName;
        private final int startMoney;
        private final int hqMaxHp;
        private final double spawnStart;
        private final double spawnEnd;
        private final double hpScaleEnd;
        private final double rewardMultiplier;

        Difficulty(String displayName, int startMoney, int hqMaxHp,
                double spawnStart, double spawnEnd, double hpScaleEnd, double rewardMultiplier) {
            this.displayName = displayName;
            this.startMoney = startMoney;
            this.hqMaxHp = hqMaxHp;
            this.spawnStart = spawnStart;
            this.spawnEnd = spawnEnd;
            this.hpScaleEnd = hpScaleEnd;
            this.rewardMultiplier = rewardMultiplier;
        }

        /**
         * Returns the human-readable difficulty name.
         *
         * @return display name
         */
        public String getDisplayName() {
            return displayName;
        }

        /**
         * Returns the starting money for this difficulty.
         *
         * @return starting balance in dollars
         */
        public int getStartMoney() {
            return startMoney;
        }

        /**
         * Returns the maximum HQ hit points for this difficulty.
         *
         * @return maximum HQ HP
         */
        public int getHqMaxHp() {
            return hqMaxHp;
        }

        /**
         * Returns the initial enemy spawn interval in seconds.
         *
         * @return starting spawn interval
         */
        public double getSpawnStart() {
            return spawnStart;
        }

        /**
         * Returns the final enemy spawn interval in seconds at full duration.
         *
         * @return ending spawn interval
         */
        public double getSpawnEnd() {
            return spawnEnd;
        }

        /**
         * Returns the maximum enemy HP multiplier reached at full duration.
         *
         * @return final HP scale factor
         */
        public double getHpScaleEnd() {
            return hpScaleEnd;
        }

        /**
         * Returns the reward multiplier applied when enemies are destroyed.
         *
         * @return reward scale factor
         */
        public double getRewardMultiplier() {
            return rewardMultiplier;
        }
    }

    /**
     * Lifecycle states of a match.
     */
    public enum State {
        /** Match is actively running. */
        PLAYING,
        /** Player survived the full duration and cleared all enemies. */
        WON,
        /** Headquarters hit points reached zero. */
        LOST
    }

    /**
     * Terrain types for each cell on the {@value #GRID_COLS}x{@value #GRID_ROWS} map grid.
     */
    public enum TileType {
        /** Standard buildable ground. */
        NORMAL(true),
        /** Out-of-bounds or obstructed cell where tanks cannot be built. */
        BLOCKED(false),
        /** Enemy road tile where tanks cannot be built. */
        PATH(false),
        /** Headquarters protected zone where tanks cannot be built. */
        HQ(false);

        private final boolean buildable;

        TileType(boolean buildable) {
            this.buildable = buildable;
        }

        /**
         * Returns whether tanks may be placed on this terrain type.
         *
         * @return {@code true} if buildable
         */
        public boolean isBuildable() {
            return buildable;
        }
    }

    /** Playable map width in pixels. */
    public static final int MAP_WIDTH = 960;
    /** Playable map height in pixels. */
    public static final int MAP_HEIGHT = 560;
    /** Vertical pixel offset where the grid begins (below top status bars). */
    public static final int GRID_OFFSET_Y = 20;
    /** Width and height of each placement grid tile in pixels. */
    public static final int GRID_SIZE = 60;
    /** Number of horizontal grid columns. */
    public static final int GRID_COLS = MAP_WIDTH / GRID_SIZE;
    /** Number of vertical grid rows. */
    public static final int GRID_ROWS = (MAP_HEIGHT - GRID_OFFSET_Y) / GRID_SIZE;
    /** Maximum number of tanks that can be deployed simultaneously. */
    public static final int MAX_TANKS = 14;
    /** Horizontal center coordinate of the HQ in pixels. */
    public static final int HQ_X = 90;
    /** Vertical center coordinate of the HQ in pixels. */
    public static final int HQ_Y = 260;
    /** Total survival duration in seconds required to win. */
    public static final int DURATION = 180;
    /** Maximum hit points of the HQ. */
    public static final int HQ_MAX_HP = 20;
    /** Starting player balance in dollars. */
    public static final int START_MONEY = 300;
    /** Fast-forward speed multiplier. */
    public static final int FAST_SPEED = 2;

    private static final double HQ_CLEARANCE = 82.0;
    private static final double PATH_CLEARANCE = 48.0;
    private static final double FIRST_SPAWN_DELAY = 3.0;
    private static final double MAX_TICK_SECONDS = 0.1;

    private final TileType[][] grid = new TileType[GRID_ROWS][GRID_COLS];
    private final List<BaseTank> tanks = new CopyOnWriteArrayList<>();
    private final List<BaseEnemy> enemies = new CopyOnWriteArrayList<>();
    private final Random random = new Random();
    private volatile Difficulty difficulty;
    private int money;
    private volatile int hqHp;
    private volatile State state = State.PLAYING;
    private volatile boolean paused = false;
    private volatile int speedMultiplier = 1;
    private double elapsed = 0;
    private double spawnTimer = FIRST_SPAWN_DELAY;
    private long lastUpdate = System.nanoTime();

    /** Ordered waypoint coordinates defining the enemy path from spawn to HQ. */
    public static final int[][] PATH = {
            {1000, 420}, {860, 420}, {830, 412}, {808, 390},
            {800, 360}, {800, 220}, {792, 190}, {770, 168},
            {740, 160}, {620, 160}, {590, 168}, {568, 190},
            {560, 220}, {560, 360}, {552, 390}, {530, 412},
            {500, 420}, {380, 420}, {350, 412}, {328, 390},
            {320, 360}, {320, 320}, {312, 290}, {290, 268},
            {260, 260}, {90, 260}
    };

    /**
     * Creates a new game world initialized to {@link Difficulty#NORMAL} and {@link State#PLAYING}.
     */
    public GameWorld() {
        this(Difficulty.NORMAL);
    }

    /**
     * Creates a new game world initialized with the specified {@link Difficulty}.
     *
     * @param difficulty selected difficulty preset
     */
    public GameWorld(Difficulty difficulty) {
        this.difficulty = difficulty != null ? difficulty : Difficulty.NORMAL;
        this.money = this.difficulty.getStartMoney();
        this.hqHp = this.difficulty.getHqMaxHp();
        initializeGrid();
    }

    /**
     * Returns the active difficulty preset.
     *
     * @return current {@link Difficulty}
     */
    public Difficulty getDifficulty() {
        return difficulty;
    }

    /**
     * Returns the maximum HQ hit points for the active difficulty.
     *
     * @return maximum HQ HP
     */
    public int getHqMaxHp() {
        return difficulty.getHqMaxHp();
    }

    private void initializeGrid() {
        for (int row = 0; row < GRID_ROWS; row++) {
            for (int col = 0; col < GRID_COLS; col++) {
                int centerX = toPixelCenterX(col);
                int centerY = toPixelCenterY(row);
                if (Math.hypot(centerX - HQ_X, centerY - HQ_Y) < HQ_CLEARANCE) {
                    grid[row][col] = TileType.HQ;
                } else if (!isClearOfPath(centerX, centerY)) {
                    grid[row][col] = TileType.PATH;
                } else {
                    grid[row][col] = TileType.NORMAL;
                }
            }
        }
    }

    /**
     * Returns the maximum number of tanks that can be deployed at once.
     *
     * @return deployment capacity limit
     */
    public int getMaxTanks() {
        return MAX_TANKS;
    }

    /**
     * Returns the number of tanks currently deployed on the map.
     *
     * @return active tank count
     */
    public int getUsedTankSlots() {
        return tanks.size();
    }

    private boolean isInBounds(int col, int row) {
        return col >= 0 && col < GRID_COLS && row >= 0 && row < GRID_ROWS;
    }

    /**
     * Returns the terrain {@link TileType} at the given grid coordinates,
     * or {@link TileType#BLOCKED} if out of bounds.
     *
     * @param col grid column index
     * @param row grid row index
     * @return terrain type of the cell
     */
    public TileType getTileType(int col, int row) {
        if (!isInBounds(col, row)) {
            return TileType.BLOCKED;
        }
        return grid[row][col];
    }

    /**
     * Converts a horizontal pixel coordinate into its grid column index.
     *
     * @param pixelX x-coordinate in pixels
     * @return grid column index
     */
    public static int toGridCol(int pixelX) {
        return Math.floorDiv(pixelX, GRID_SIZE);
    }

    /**
     * Converts a vertical pixel coordinate into its grid row index.
     *
     * @param pixelY y-coordinate in pixels
     * @return grid row index
     */
    public static int toGridRow(int pixelY) {
        return Math.floorDiv(pixelY - GRID_OFFSET_Y, GRID_SIZE);
    }

    /**
     * Returns the horizontal pixel center of a grid column.
     *
     * @param col grid column index
     * @return center x-coordinate in pixels
     */
    public static int toPixelCenterX(int col) {
        return col * GRID_SIZE + GRID_SIZE / 2;
    }

    /**
     * Returns the vertical pixel center of a grid row.
     *
     * @param row grid row index
     * @return center y-coordinate in pixels
     */
    public static int toPixelCenterY(int row) {
        return GRID_OFFSET_Y + row * GRID_SIZE + GRID_SIZE / 2;
    }

    /**
     * Returns an unmodifiable view of all placed tanks.
     *
     * @return active tanks
     */
    public List<BaseTank> getTanks() {
        return Collections.unmodifiableList(tanks);
    }

    /**
     * Returns an unmodifiable view of all active enemies.
     *
     * @return active enemies
     */
    public List<BaseEnemy> getEnemies() {
        return Collections.unmodifiableList(enemies);
    }

    /**
     * Returns the player's current money balance.
     *
     * @return current balance in dollars
     */
    public synchronized int getMoney() {
        return money;
    }

    /**
     * Adjusts the player's money balance by the given delta.
     *
     * @param amount positive or negative dollar delta
     */
    public synchronized void addMoney(int amount) {
        money += amount;
    }

    /**
     * Returns the current remaining HQ hit points.
     *
     * @return remaining HQ HP
     */
    public int getHqHp() {
        return hqHp;
    }

    /**
     * Returns the current match state.
     *
     * @return current {@link State}
     */
    public State getState() {
        return state;
    }

    /**
     * Returns whether the match is currently active.
     *
     * @return {@code true} if state is {@link State#PLAYING}
     */
    public boolean isPlaying() {
        return state == State.PLAYING;
    }

    /**
     * Returns whether simulation updates are currently paused.
     *
     * @return {@code true} if paused
     */
    public boolean isPaused() {
        return paused;
    }

    /**
     * Sets the simulation pause state.
     *
     * @param paused {@code true} to pause, {@code false} to resume
     */
    public void setPaused(boolean paused) {
        this.paused = paused;
        this.lastUpdate = System.nanoTime();
    }

    /**
     * Toggles the simulation pause state and returns the updated state.
     *
     * @return {@code true} if now paused, {@code false} if resumed
     */
    public boolean togglePause() {
        setPaused(!paused);
        return paused;
    }

    /**
     * Returns the current simulation speed multiplier ({@code 1} or {@value #FAST_SPEED}).
     *
     * @return active speed multiplier
     */
    public int getSpeedMultiplier() {
        return speedMultiplier;
    }

    /**
     * Sets the simulation speed multiplier (clamped to {@code 1} or {@value #FAST_SPEED}).
     *
     * @param multiplier desired speed multiplier
     */
    public void setSpeedMultiplier(int multiplier) {
        this.speedMultiplier = multiplier >= FAST_SPEED ? FAST_SPEED : 1;
    }

    /**
     * Toggles simulation speed between {@code 1x} and {@code 2x}.
     *
     * @return the updated speed multiplier
     */
    public int toggleSpeed() {
        speedMultiplier = speedMultiplier == 1 ? FAST_SPEED : 1;
        return speedMultiplier;
    }

    /**
     * Returns elapsed survival progress in the range {@code [0.0, 1.0]}.
     *
     * @return normalized survival progress
     */
    public double getProgress() {
        return Math.min(1.0, elapsed / DURATION);
    }

    /**
     * Returns remaining survival time in seconds.
     *
     * @return remaining seconds until wave spawning stops
     */
    public double getTimeLeft() {
        return Math.max(0.0, DURATION - elapsed);
    }

    /**
     * Adds an enemy directly to the active enemy list.
     *
     * @param enemy enemy instance to spawn
     */
    public void addEnemy(BaseEnemy enemy) {
        if (enemy != null) {
            enemies.add(enemy);
        }
    }

    /**
     * Returns the tank occupying the specified grid cell, or {@code null} if empty.
     *
     * @param col grid column index
     * @param row grid row index
     * @return the placed {@link BaseTank} at {@code (col, row)}, or {@code null}
     */
    public BaseTank getTankAtCell(int col, int row) {
        for (BaseTank tank : tanks) {
            if (tank.getGridCol() == col && tank.getGridRow() == row) {
                return tank;
            }
        }
        return null;
    }

    /**
     * Attempts to purchase and place a tank at its snapped grid cell.
     *
     * @param tank the tank to place
     * @return {@code true} if placement succeeded, {@code false} otherwise
     */
    public synchronized boolean placeTank(BaseTank tank) {
        if (tank == null || !isPlaying() || tanks.size() >= MAX_TANKS
                || money < tank.getPrice()
                || !canPlaceAtCell(tank.getGridCol(), tank.getGridRow())) {
            return false;
        }
        addMoney(-tank.getPrice());
        tanks.add(tank);
        tank.start();
        SoundManager.play("place");
        return true;
    }

    /**
     * Upgrades a placed tank if the match is active, the tank is below max level,
     * and the player has sufficient funds.
     *
     * @param tank placed tank to upgrade
     * @return {@code true} if the upgrade succeeded
     */
    public synchronized boolean upgradeTank(BaseTank tank) {
        if (tank == null || !isPlaying() || !tanks.contains(tank) || !tank.canUpgrade()) {
            return false;
        }
        int cost = tank.getUpgradeCost();
        if (money < cost) {
            return false;
        }
        addMoney(-cost);
        tank.upgrade();
        SoundManager.play("place");
        return true;
    }

    /**
     * Sells a placed tank, stopping its thread, freeing its grid cell, and refunding
     * its sell value to the player's balance.
     *
     * @param tank placed tank to sell
     * @return refunded dollar amount, or {@code 0} if the tank could not be sold
     */
    public synchronized int sellTank(BaseTank tank) {
        if (tank == null || !isPlaying() || !tanks.remove(tank)) {
            return 0;
        }
        tank.stop();
        int refund = tank.getSellValue();
        addMoney(refund);
        SoundManager.play("place");
        return refund;
    }

    /**
     * Checks whether a tank can be placed in the grid cell containing {@code (x, y)}.
     *
     * @param x horizontal pixel coordinate
     * @param y vertical pixel coordinate
     * @return {@code true} if the target cell is buildable and unoccupied
     */
    public boolean canPlace(int x, int y) {
        return canPlaceAtCell(toGridCol(x), toGridRow(y));
    }

    /**
     * Checks whether the specified grid cell is buildable terrain and not occupied.
     *
     * @param col grid column index
     * @param row grid row index
     * @return {@code true} if the cell is valid for building
     */
    public boolean canPlaceAtCell(int col, int row) {
        if (!isInBounds(col, row) || tanks.size() >= MAX_TANKS) {
            return false;
        }
        return grid[row][col].isBuildable() && getTankAtCell(col, row) == null;
    }

    private boolean isClearOfPath(int centerX, int centerY) {
        for (int i = 0; i < PATH.length - 1; i++) {
            double distance = Line2D.ptSegDist(
                    PATH[i][0], PATH[i][1], PATH[i + 1][0], PATH[i + 1][1], centerX, centerY);
            if (distance < PATH_CLEARANCE) {
                return false;
            }
        }
        return true;
    }

    /**
     * Applies damage to an active enemy, removing it and granting its reward if destroyed.
     *
     * @param target enemy to damage
     * @param amount damage value
     */
    public synchronized void damage(BaseEnemy target, double amount) {
        if (!enemies.contains(target)) {
            return;
        }
        target.takeDamage(amount);
        if (target.isDead()) {
            enemies.remove(target);
            int reward = (int) Math.round(target.getReward() * difficulty.getRewardMultiplier());
            addMoney(reward);
        }
    }

    private synchronized void leak(BaseEnemy enemy) {
        if (enemies.remove(enemy)) {
            hqHp -= enemy.getLeakDamage();
            SoundManager.play("leak");
        }
    }

    /**
     * Advances the simulation using real wall-clock delta time scaled by speed multiplier.
     */
    public void update() {
        long now = System.nanoTime();
        double seconds = Math.min((now - lastUpdate) / 1e9, MAX_TICK_SECONDS);
        lastUpdate = now;
        if (paused) {
            return;
        }
        step(seconds * speedMultiplier);
    }

    /**
     * Advances the simulation by a deterministic time delta in seconds.
     *
     * @param seconds elapsed simulation time in seconds
     */
    public void step(double seconds) {
        if (!isPlaying() || paused || seconds <= 0) {
            return;
        }
        elapsed += seconds;
        spawnEnemies(seconds);
        moveEnemies(seconds);
        checkEnd();
    }

    private void spawnEnemies(double seconds) {
        if (elapsed >= DURATION) {
            return;
        }
        spawnTimer -= seconds;
        if (spawnTimer <= 0) {
            enemies.add(randomEnemy());
            double start = difficulty.getSpawnStart();
            double end = difficulty.getSpawnEnd();
            spawnTimer = start + (end - start) * getProgress();
        }
    }

    private BaseEnemy randomEnemy() {
        double progress = getProgress();
        double hpScale = 1.0 + (difficulty.getHpScaleEnd() - 1.0) * progress;
        double tankChance = progress < 0.2 ? 0.0 : 0.05 + 0.2 * progress;
        double strongChance = 0.1 + 0.3 * progress;
        double roll = random.nextDouble();
        if (roll < tankChance) {
            return new TankEnemy(hpScale);
        }
        if (roll < tankChance + strongChance) {
            return new StrongEnemy(hpScale);
        }
        return new NormalEnemy(hpScale);
    }

    private void moveEnemies(double seconds) {
        for (BaseEnemy enemy : enemies) {
            if (enemy.move(seconds)) {
                leak(enemy);
            }
        }
    }

    private void checkEnd() {
        if (hqHp <= 0) {
            hqHp = 0;
            state = State.LOST;
            SoundManager.play("lose");
        } else if (elapsed >= DURATION && enemies.isEmpty()) {
            state = State.WON;
            SoundManager.play("win");
        }
    }

    /**
     * Stops all active tank worker threads cleanly.
     */
    public synchronized void shutdown() {
        for (BaseTank tank : tanks) {
            tank.stop();
        }
    }

    /**
     * Stops all tanks and resets the world using the current difficulty.
     */
    public synchronized void reset() {
        reset(this.difficulty);
    }

    /**
     * Stops all tanks and resets the world to a fresh match on the specified difficulty.
     *
     * @param newDifficulty difficulty preset for the new match
     */
    public synchronized void reset(Difficulty newDifficulty) {
        shutdown();
        this.difficulty = newDifficulty != null ? newDifficulty : Difficulty.NORMAL;
        tanks.clear();
        enemies.clear();
        money = this.difficulty.getStartMoney();
        hqHp = this.difficulty.getHqMaxHp();
        paused = false;
        speedMultiplier = 1;
        elapsed = 0;
        spawnTimer = FIRST_SPAWN_DELAY;
        lastUpdate = System.nanoTime();
        state = State.PLAYING;
    }
}

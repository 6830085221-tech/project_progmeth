# Tower Defense — User Manual & Gameplay Guide

A complete player guide covering game rules, difficulty presets, controls, defense tanks, upgrades, targeting modes, and enemies in **`project_progmeth`**.

---

## 1. Objective & Core Rules

- **Goal:** Defend your **HQ (Headquarters)** on the left side of the map for **3 minutes (`180 seconds`)**, then eliminate any remaining enemies on the field to **Win**.
- **Defeat:** Every enemy that reaches the end of the winding road deals **leak damage** to your HQ. If HQ HP reaches **`0`**, it is **Game Over**.
- **Grid Placement (`16 × 9` Grid, `60×60 px` Tiles):**
  - Tanks snap cleanly to the center of each `60×60` grid cell (`GRID_OFFSET_Y = 20`, right below the top status bars).
  - You cannot place tanks on the **road (`PATH`)**, inside the **HQ zone (`HQ`)**, on **already occupied cells**, or **outside the map**.
- **Deployment Cap (`14` Units Max):**
  - You can field at most **14 tanks at the same time** (`Units X/14` shown under Balance).
  - Once you approach `14/14`, manage your slots by **upgrading** existing tanks or **selling** cheap early tanks (`Bolt`) to replace them with stronger late-game towers (`Beam` / `Boom`).

---

## 2. Difficulty Levels

Choosing a difficulty on startup (or via the **New** button) configures economy, HQ durability, and wave intensity:

| Difficulty | Start Balance | HQ Max HP | Spawn Interval (`0:00 → 3:00`) | Max Enemy HP Scale | Kill Reward Multiplier |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Easy** | `$400` | `25` | `2.20s → 0.65s` | `3.0×` | `120%` |
| **Normal** | `$300` | `20` | `2.00s → 0.45s` | `4.5×` | `100%` |
| **Hard** | `$250` | `15` | `1.80s → 0.35s` | `6.0×` | `85%` |

- First enemy spawns after a **`3.0s` grace period**.
- Spawn rate tightens linearly from `spawnStart` down to `spawnEnd`, and enemy HP scales linearly from `1.0×` up to `hpScaleEnd` over the 180 seconds.

---

## 3. Controls & HUD

| Action | Control |
| :--- | :--- |
| **Buy & Place Tank** | Left-click a tank in the bottom shop bar → hover over a green grid cell → Left-click to place |
| **Cancel Selection / Close Inspector** | Right-click anywhere (or click an empty tile) |
| **Inspect Placed Tank** | Left-click any placed tank on the map to open the **Inspector Bar** (`Upgrade`, `Target`, `Sell`) |
| **Pause / Resume** | Click **Pause / Resume** (freezes both enemy movement/spawning and tank worker threads) |
| **Game Speed** | Click **1× / 2×** (doubles enemy speed, spawn rate, and tank fire/cooldown speed) |
| **Sound Toggle** | Click **SFX ON / Muted** (toggles all 7 bundled WAV sound effects) |
| **Restart / Change Difficulty** | Click **New** to return to the Difficulty Selection screen |

---

## 4. Defense Tanks (`protector` Package)

| Tank | Class | Price | Base Range | Base Damage | Attack Cycle | Base DPS | Default Strategy | Special Role |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :--- | :--- |
| **Bolt** | `SingleTank` | `$100` | `150 px` | `1.0` | `150ms` flight + `1000ms` CD | `0.87` | `First` | Cheap early-game opener |
| **Duo** | `DoubleTank` | `$220` | `150 px` | `2.0` | `150ms` flight + `800ms` CD | `2.11` | `First` | Efficient twin-bolt mid-game DPS |
| **Beam** | `LaserTank` | `$450` | `160 px` | `0.35 / tick` | `100ms` continuous beam | `3.50` | `Strong` | High single-target DPS; shreds armored `TankEnemy` |
| **Boom** | `BombTank` | `$650` | `190 px` | `3.0` AoE | `400ms` arc + `2100ms` CD (`2.5s` total) | `1.20 × targets` | `First` | `70 px` blast radius splash; clears dense late-game swarms |

---

## 5. Upgrades, Selling & Targeting Modes

### Upgrade System (`Lv.1 → Lv.2 → Lv.3`)
Click any placed tank and press **Upgrade** to level it up (shows a gold `Lv2` / `Lv3` badge on the tank). **Lv.2** is a modest stepping-stone (`50%` of base price), while **Lv.3** (`95%` of base price) unlocks each tank's signature **Power Spike**:

| Tank | Lv.2 (Stepping Stone, `50%` cost) | Lv.3 Signature Power Spike (`95%` cost) |
| :--- | :--- | :--- |
| **Bolt** (`SingleTank`) | `+10%` range, `1.30×` dmg, `900ms` CD | **Rapid Sniper:** `+38%` range (`207 px`), **`420ms` CD** (~2.1× faster fire rate!), `1.65×` dmg |
| **Duo** (`DoubleTank`) | `+10%` range, `1.35×` dmg (1 target) | **Dual Target:** Fires at **2 distinct enemies simultaneously** (`1.75×` dmg each) |
| **Beam** (`LaserTank`) | `+10%` range, `1.35×` dmg | **Overcharge:** **`2.60×` damage** (`9.10 DPS` single-target) + thick overcharged beam |
| **Boom** (`BombTank`) | `+10%` range, `1.35×` dmg, `82 px` blast | **Mega Blast:** **`115 px` splash radius** + `2.10×` AoE damage |

### Selling Tanks
- Selling a tank stops its worker thread cleanly, frees its grid tile and deployment slot (`Units X/14`), and refunds **`70%` of total money invested** (base price + any upgrades spent on that tank).

### Targeting Strategies (`TargetingStrategy` — Strategy Pattern)
Click **Target** in the Inspector Bar to cycle how that specific tank picks its next target in range:
1. **`First` (`FirstOnPathStrategy`):** Attacks the enemy furthest along the path (closest to HQ). Best for `Bolt`, `Duo`, and `Boom`.
2. **`Strong` (`StrongestEnemyStrategy`):** Attacks the enemy with the highest current HP. Default for `Beam` (`LaserTank`) to focus down bosses.
3. **`Close` (`ClosestEnemyStrategy`):** Attacks the enemy physically closest to the tank.

---

## 6. Enemies & Wave Composition (`enemy` Package)

All enemies spawn at `(1000, 420)` and follow the 26-waypoint road (`~1,950 px` total length) to HQ at `(90, 260)`:

| Enemy | Class | Base HP | Speed | Time to HQ | Leak Damage | Base Reward | Spawn Chance (`0% → 100%` time) |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| **Normal** | `NormalEnemy` | `3.0` | `60 px/s` | `~32.5s` | `1` | `$25` | Remaining probability (`90% → 35%`) |
| **Strong** | `StrongEnemy` | `6.0` | `45 px/s` | `~43.3s` | `2` | `$65` | `10% → 40%` (`0.10 + 0.30 × progress`) |
| **Tank** | `TankEnemy` | `14.0` | `30 px/s` | `~65.0s` | `4` | `$155` | `0%` before 20% time (`36s`), then `9% → 25%` (`0.05 + 0.20 × progress`) |

*Actual HP = `Base HP × (1 + (hpScaleEnd - 1) × progress)`. Actual Reward = `round(Base Reward × rewardMultiplier)`.*

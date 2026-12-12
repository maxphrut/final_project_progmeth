package logic.game;

import effect.AttackEffect;
import effect.BossBanner;
import effect.EvolveEffect;
import effect.CoinText;
import effect.PopEffect;
import logic.base.Enemy;
import logic.boss.Boss;
import logic.base.Entity;
import logic.pokemon.Pokemon;
import logic.pokemon.PokemonSpecies;
import logic.pokemon.TargetMode;
import logic.pokemon.DefensePokemon;
import logic.pokemon.Role;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * The whole game state and its rules, with no JavaFX inside, so every rule can be unit tested.
 * The screen calls update(dt) every frame and draws what it finds here.
 */
public class GameLogic {

    public static final int START_COINS = 50;
    public static final int START_LIVES = 100;
    /** The game is won once this wave is cleared. */
    public static final int FINAL_WAVE = 20;
    public static final double MIN_DISTANCE_BETWEEN_POKEMON = 40;
    /** A ball this far (pixels along the road) behind a defender is pushing against it. */
    public static final double BLOCK_REACH = 26;
    /** A defender must be placed this close to the middle of the road. */
    public static final double DEFENSE_SNAP = GameMap.TILE * 0.55;
    /** Coins earned every second once the game has started. */
    public static final int COINS_PER_SECOND = 1;
    /** Seconds of rest between two waves once the game has started; then the next wave comes by itself. */
    public static final double WAVE_BREAK = 3.0;
    /** Fastest game speed (x3). */
    public static final int MAX_SPEED = 3;

    private final GameMap map;
    private final List<PokemonSpecies> team;
    private final Wallet wallet = new Wallet(START_COINS);
    private final WaveManager waves;
    private final List<Pokemon> pokemon = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<AttackEffect> effects = new ArrayList<>();
    private int lives = START_LIVES;
    /** Time since the last +1 coin of income. */
    private double incomeTimer;
    /** True once START has been pressed: from then on the waves come by themselves. */
    private boolean autoWaves;
    /** Seconds the map has been clear since the last wave ended. */
    private double breakTimer;
    private int popped;
    private boolean paused;
    /** Game speed: 1, 2 or 3 updates per frame. */
    private int speed = 1;
    /** Seconds left on each Poke Mart item (0 = not on). */
    private final Map<Item, Double> itemTime = new EnumMap<>(Item.class);

    /** A game on map with team = the 3 different species the player picked before the game. */
    public GameLogic(GameMap map, List<PokemonSpecies> team) {
        if (team.size() != PokemonSpecies.TEAM_SIZE || new HashSet<>(team).size() != team.size()) {
            throw new IllegalArgumentException("Pick exactly " + PokemonSpecies.TEAM_SIZE + " different Pokemon");
        }
        this.map = map;
        this.team = List.copyOf(team);
        this.waves = new WaveManager(map.getPath());
    }

    /** One frame of the game. */
    public void update(double dt) {
        if (isGameOver() || paused) {
            return;
        }
        // After START a coin comes in every second.
        if (autoWaves) {
            incomeTimer += dt;
            while (incomeTimer >= 1.0) {
                incomeTimer -= 1.0;
                wallet.earn(COINS_PER_SECOND);
            }
        }
        // After the first START the waves keep coming: a short break once the map is clear, then the next.
        if (autoWaves && !isWaveRunning() && getWave() < FINAL_WAVE) {
            breakTimer += dt;
            if (breakTimer >= WAVE_BREAK) {
                breakTimer = 0;
                launchWave();
            }
        }
        for (Item item : Item.values()) {
            itemTime.put(item, Math.max(0, getItemTime(item) - dt));
        }
        double damage = isItemActive(Item.X_ATTACK) ? Item.BOOST : 1;
        double rate = isItemActive(Item.X_SPEED) ? Item.BOOST : 1;
        for (Pokemon p : pokemon) {
            p.setBoosts(damage, rate);
        }

        for (Enemy e : waves.update(dt)) {
            enemies.add(e);
            if (e instanceof Boss boss) {
                effects.add(new BossBanner(boss.getWave(), boss.getLegendary().getDisplayName(),
                        boss.getLegendary().isTitan()));
            }
        }

        // Defenders block the road: a ball right behind a standing defender stops and pushes against it.
        blockByDefenders(dt);

        // Polymorphism: every Entity updates itself in its own way (enemies move, Pokemon cool down).
        List<Entity> all = new ArrayList<>(pokemon);
        all.addAll(enemies);
        for (Entity e : all) {
            e.update(dt);
        }

        // Polymorphism: each Pokemon attacks with its own move (defenders override tryAttack and never do).
        for (Pokemon p : pokemon) {
            p.tryAttack(enemies, effects);
        }

        effects.forEach(e -> e.update(dt));
        effects.removeIf(AttackEffect::isFinished);
        removeFinishedEnemies();
    }

    /**
     * Each enemy that has reached a standing defender (within {@link #BLOCK_REACH} behind it on the road)
     * stops for this frame and hurts the defender by its contact damage. When the defender faints the
     * balls walk on.
     */
    private void blockByDefenders(double dt) {
        for (Enemy e : enemies) {
            e.setBlocked(false);
            for (Pokemon p : pokemon) {
                if (p instanceof DefensePokemon tank && tank.blocksRoad()) {
                    double gap = tank.getPathDistance() - e.getDistanceTravelled();
                    if (gap >= 0 && gap <= BLOCK_REACH) {
                        e.setBlocked(true);
                        tank.takeHit(e.getContactDps() * dt);
                        break;
                    }
                }
            }
        }
    }

    /** True if at least one defender is on the map. */
    public boolean hasDefenders() {
        return pokemon.stream().anyMatch(p -> p instanceof DefensePokemon);
    }

    /**
     * Where species may go: defenders on the road (close to its middle, inside the map), everyone
     * else on free grass. Two Pokemon can never stand on top of each other.
     */
    public boolean canPlace(PokemonSpecies species, double x, double y) {
        if (species.getRole() != Role.DEFENSE) {
            return canPlaceAt(x, y);
        }
        double margin = GameMap.TILE / 2;
        if (x < margin || y < margin || x > GameMap.WIDTH - margin || y > GameMap.HEIGHT - margin
                || map.getPath().distanceToPath(x, y) > DEFENSE_SNAP) {
            return false;
        }
        Point spot = map.getPath().pointAt(map.getPath().project(x, y));
        for (Pokemon p : pokemon) {
            if (p.distanceTo(spot.x(), spot.y()) < MIN_DISTANCE_BETWEEN_POKEMON) {
                return false;
            }
        }
        return true;
    }

    private List<Enemy> removeFinishedEnemies() {
        List<Enemy> released = new ArrayList<>();
        Iterator<Enemy> it = enemies.iterator();
        while (it.hasNext()) {
            Enemy b = it.next();
            if (!b.isDestroyed()) {
                continue;
            }
            if (b.hasReachedEnd()) {
                // Polymorphism: a ball costs its hit points left, a boss a fixed number of lives.
                lives = Math.max(0, lives - b.getEscapeCost());
            } else {
                // breaking a ball (or beating a boss) pays its coins (polymorphism: each kind says how many)
                popped++;
                wallet.earn(b.getCoin());
                effects.add(new PopEffect(b.getX(), b.getY(), b.getEffectColor()));
                effects.add(new CoinText(b.getX(), b.getY(), b.getCoin()));
                released.addAll(b.breakOpen());
            }
            it.remove();
        }
        enemies.addAll(released);
        return released;
    }

    /**
     * One frame at the chosen game speed: at x2 or x3 the game simply runs two or three normal
     * steps, so nothing moves far enough in one step to skip a hit.
     */
    public void step(double dt) {
        for (int i = 0; i < speed; i++) {
            update(dt);
        }
    }

    /** x1 -> x2 -> x3 -> x1. Returns the new speed. */
    public int cycleSpeed() {
        speed = speed % MAX_SPEED + 1;
        return speed;
    }

    public int getSpeed() {
        return speed;
    }

    /** Buys a Pokemon from the team and puts it on the grass. */
    public boolean placePokemon(PokemonSpecies species, double x, double y) {
        if (!team.contains(species) || !canPlace(species, x, y) || !wallet.spend(species.getCost())) {
            return false;
        }
        Pokemon p;
        if (species.getRole() == Role.DEFENSE) {
            // stand in the middle of the road
            double along = map.getPath().project(x, y);
            Point spot = map.getPath().pointAt(along);
            p = species.create(spot.x(), spot.y());
            ((DefensePokemon) p).setPathDistance(along);
        } else {
            p = species.create(x, y);
        }
        p.addSpent(species.getCost());
        pokemon.add(p);
        return true;
    }

    /**
     * Sells a placed Pokemon: it leaves the map and gives back {@link Pokemon#SELL_PERCENT}% of
     * everything paid for it. Returns the coins given back (0 if p is not on the map).
     */
    public int sellPokemon(Pokemon p) {
        if (p == null || !pokemon.remove(p)) {
            return 0;
        }
        int value = p.getSellValue();
        wallet.earn(value);
        effects.add(new PopEffect(p.getX(), p.getY(), "#ffd54f"));
        effects.add(new CoinText(p.getX(), p.getY(), value));
        return value;
    }

    /** Buys a Poke Mart item: every Pokemon gets its boost for {@link Item#DURATION} more seconds. */
    public boolean buyItem(Item item) {
        if (item.isInstant()) {
            // X HP: heal every defender right now (only worth buying when there is a defender)
            if (isGameOver() || !hasDefenders() || !wallet.spend(item.getCost())) {
                return false;
            }
            for (Pokemon p : pokemon) {
                if (p instanceof DefensePokemon tank) {
                    tank.heal();
                    effects.add(new PopEffect(tank.getX(), tank.getY(), "#66bb6a"));
                }
            }
            return true;
        }
        if (isGameOver() || getItemTime(item) + Item.DURATION > Item.MAX_TIME + 1e-9
                || !wallet.spend(item.getCost())) {
            return false;
        }
        itemTime.put(item, getItemTime(item) + Item.DURATION);
        return true;
    }

    /** Seconds left on an item (0 if it is not on). */
    public double getItemTime(Item item) {
        return itemTime.getOrDefault(item, 0.0);
    }

    public boolean isItemActive(Item item) {
        return getItemTime(item) > 0;
    }

    /** On the grass and not on top of another Pokemon. */
    public boolean canPlaceAt(double x, double y) {
        if (!map.isGrass(x, y)) {
            return false;
        }
        for (Pokemon p : pokemon) {
            if (p.distanceTo(x, y) < MIN_DISTANCE_BETWEEN_POKEMON) {
                return false;
            }
        }
        return true;
    }

    /** Pays for and applies the next evolution. */
    public boolean evolvePokemon(Pokemon p) {
        return evolvePokemon(p, 0);
    }

    /** Evolves p into option number option (for lines that split), if there are enough coins. */
    public boolean evolvePokemon(Pokemon p, int option) {
        if (!pokemon.contains(p) || option < 0 || option >= p.getEvolveOptionNames().size()
                || !wallet.spend(p.getEvolveCost(option))) {
            return false;
        }
        p.addSpent(p.getEvolveCost(option));
        p.evolve(option);
        effects.add(new EvolveEffect(p.getX(), p.getY()));
        return true;
    }

    public void setTargetMode(Pokemon p, TargetMode mode) {
        p.setTargetMode(mode);
    }

    /**
     * START: begins the first wave. From then on the waves come by themselves ({@link #WAVE_BREAK}
     * seconds after the map is clear), so this only works once. Returns false if the game has
     * already started or is over.
     */
    public boolean startNextWave() {
        if (autoWaves || isWaveRunning() || isGameOver() || getWave() >= FINAL_WAVE) {
            return false;
        }
        autoWaves = true;
        launchWave();
        return true;
    }

    /** Sends the next wave. */
    private void launchWave() {
        waves.startNextWave();
    }

    /** Seconds until the next wave comes by itself (0 while a wave is running or before START). */
    public double getBreakTimeLeft() {
        return autoWaves && !isWaveRunning() && !isGameOver() ? Math.max(0, WAVE_BREAK - breakTimer) : 0;
    }

    /** Gives coins straight away. Only the tests in this package use it. */
    void grantCoins(int amount) {
        wallet.earn(amount);
    }

    /** True once START has been pressed (the waves now come by themselves). */
    public boolean hasStarted() {
        return autoWaves;
    }

    /** True while START can still be pressed: only before the first wave. */
    public boolean canStartWave() {
        return !autoWaves && !isWaveRunning() && !isGameOver();
    }

    /** All {@link #FINAL_WAVE} waves are cleared with HP left. */
    public boolean isVictory() {
        return lives > 0 && getWave() >= FINAL_WAVE && !isWaveRunning();
    }

    /** Freezes or unfreezes everything (balls, Pokemon, effects). */
    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public boolean isPaused() {
        return paused;
    }

    public Pokemon pokemonAt(double x, double y, double radius) {
        for (Pokemon p : pokemon) {
            if (p.distanceTo(x, y) <= radius) {
                return p;
            }
        }
        return null;
    }

    /** Adds a ball directly (used by tests). */
    public void addEnemy(Enemy ball) {
        enemies.add(ball);
    }

    /** The game has ended: out of HP, or every wave cleared ({@link #isVictory()}). */
    public boolean isGameOver() {
        return lives <= 0 || isVictory();
    }

    public boolean isWaveRunning() {
        return waves.isSpawning() || !enemies.isEmpty();
    }

    public List<Pokemon> getPokemon() {
        return Collections.unmodifiableList(pokemon);
    }

    public List<Enemy> getEnemies() {
        return Collections.unmodifiableList(enemies);
    }

    /** Adds a picture to show. */
    public void addEffect(AttackEffect effect) {
        effects.add(effect);
    }

    public List<AttackEffect> getEffects() {
        return Collections.unmodifiableList(effects);
    }

    /** How hard the screen shakes this frame: the strongest shake of any effect. */
    public double getShake() {
        double max = 0;
        for (AttackEffect e : effects) {
            max = Math.max(max, e.getShake());
        }
        return max;
    }

    public List<PokemonSpecies> getTeam() {
        return team;
    }

    public GameMap getMap() {
        return map;
    }

    public int getCoins() {
        return wallet.getCoins();
    }

    public int getLives() {
        return lives;
    }

    public int getWave() {
        return waves.getWave();
    }

    public int getPopped() {
        return popped;
    }
}

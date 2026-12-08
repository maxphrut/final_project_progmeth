package logic.game;

import effect.AttackEffect;
import effect.BossBanner;
import effect.EvolveEffect;
import effect.CoinText;
import effect.PopEffect;
import effect.UltimateBanner;
import logic.base.Enemy;
import logic.boss.Boss;
import logic.base.Entity;
import logic.pokemon.Pokemon;
import logic.pokemon.PokemonSpecies;
import logic.pokemon.TargetMode;
import logic.pokemon.TankPokemon;
import logic.pokemon.HealerPokemon;
import logic.pokemon.Role;
import logic.pokemon.WeatherSetter;
import logic.ultimate.Bird;
import logic.ultimate.UltimateSkill;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Set;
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
    /** Damage the team must deal to fill the ultimate gauge once. */
    public static final int ULTIMATE_CHARGE = 200;
    /** A ball this far (pixels along the road) behind a tank is pushing against it. */
    public static final double BLOCK_REACH = 26;
    /** A tank must be placed this close to the middle of the road. */
    public static final double TANK_SNAP = GameMap.TILE * 0.55;
    /** Fastest game speed (x3). */
    public static final int MAX_SPEED = 3;

    private final GameMap map;
    private final List<PokemonSpecies> team;
    private final Wallet wallet = new Wallet(START_COINS);
    private final WaveManager waves;
    private final List<Pokemon> pokemon = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<AttackEffect> effects = new ArrayList<>();
    /** Weather over the map, decided by the Weather Controllers on the field. */
    private Weather weather = Weather.CLEAR;
    /** The weathers brought last frame, to tell which one just arrived. */
    private final Set<Weather> weathersBefore = EnumSet.noneOf(Weather.class);
    /** Type of each Pokemon class, looked up once. */
    private final Map<Class<?>, String> typeOf = new HashMap<>();
    private int lives = START_LIVES;
    /** Coins the last START paid. */
    private int lastReward;
    private int popped;
    private boolean paused;
    /** Game speed: 1, 2 or 3 updates per frame. */
    private int speed = 1;
    /** Seconds left on each Poke Mart item (0 = not on). */
    private final Map<Item, Double> itemTime = new EnumMap<>(Item.class);
    /** The legendary bird's map-wide move and how full its gauge is (damage dealt so far). */
    private final UltimateSkill ultimate;
    private double ultimateCharge;
    /** Fires on the road from Moltres. */
    private final List<FirePatch> fires = new ArrayList<>();

    /** team = the 3 different species the player picked before the game. */
    public GameLogic(GameMap map, List<PokemonSpecies> team) {
        this(map, team, Bird.ARTICUNO);
    }

    /** A game on map with a team of 3 and the legendary bird whose ultimate the player uses. */
    public GameLogic(GameMap map, List<PokemonSpecies> team, Bird bird) {
        if (team.size() != PokemonSpecies.TEAM_SIZE || new HashSet<>(team).size() != team.size()) {
            throw new IllegalArgumentException("Pick exactly " + PokemonSpecies.TEAM_SIZE + " different Pokemon");
        }
        this.map = map;
        this.team = List.copyOf(team);
        this.waves = new WaveManager(map.getPath());
        this.ultimate = bird.create();
    }

    /** One frame of the game. */
    public void update(double dt) {
        if (isGameOver() || paused) {
            return;
        }
        for (Item item : Item.values()) {
            itemTime.put(item, Math.max(0, getItemTime(item) - dt));
        }
        double damage = isItemActive(Item.X_ATTACK) ? Item.BOOST : 1;
        double rate = isItemActive(Item.X_SPEED) ? Item.BOOST : 1;
        updateWeather();
        for (Pokemon p : pokemon) {
            p.setBoosts(damage, rate);
            p.setWeatherBoost(weather.damageFor(typeOf(p)));
        }

        for (Enemy e : waves.update(dt)) {
            enemies.add(e);
            if (e instanceof Boss boss) {
                effects.add(new BossBanner(boss.getWave(), boss.getLegendary().getDisplayName(),
                        boss.getLegendary().isTitan()));
            }
        }

        for (Enemy e : enemies) {
            e.setWeatherSpeed(weather.getEnemySpeed());
        }
        // Tanks block the road: a ball right behind a standing tank stops and pushes against it.
        blockByTanks(dt);

        // Polymorphism: every Entity updates itself in its own way (enemies move, Pokemon cool down).
        List<Entity> all = new ArrayList<>(pokemon);
        all.addAll(enemies);
        for (Entity e : all) {
            e.update(dt);
        }

        // Polymorphism: each Pokemon attacks with its own move.
        List<Enemy> onMap = new ArrayList<>(enemies);
        int hpBefore = totalHp(onMap);
        for (Pokemon p : pokemon) {
            p.tryAttack(enemies, effects);
        }

        effects.forEach(e -> e.update(dt));
        effects.removeIf(AttackEffect::isFinished);
        // What the team just dealt (moves that hit at once and projectiles that landed) fills the
        // ultimate gauge. Fires from Moltres come after this so the move cannot recharge itself.
        chargeUltimate(hpBefore - totalHp(onMap));
        // Healers keep the tanks standing (polymorphism: only HealerPokemon heal).
        for (Pokemon p : pokemon) {
            if (p instanceof HealerPokemon healer) {
                healer.updateHealing(dt, pokemon, effects);
            }
        }
        for (FirePatch f : fires) {
            f.update(dt, enemies);
        }
        fires.removeIf(FirePatch::isOut);
        removeFinishedEnemies();
    }

    /**
     * Works out the weather from the Weather Controllers on the field (interface WeatherSetter).
     * A weather that was not there last frame takes over (the newest arrival wins, like in the games);
     * when its Pokemon leaves, another weather still on the field comes back, or the sky clears.
     */
    private void updateWeather() {
        Set<Weather> now = EnumSet.noneOf(Weather.class);
        for (Pokemon p : pokemon) {
            if (p instanceof WeatherSetter setter && setter.getWeather() != null) {
                now.add(setter.getWeather());
            }
        }
        for (Weather w : now) {
            if (!weathersBefore.contains(w)) {
                weather = w;
            }
        }
        if (!now.contains(weather)) {
            weather = now.isEmpty() ? Weather.CLEAR : now.iterator().next();
        }
        weathersBefore.clear();
        weathersBefore.addAll(now);
    }

    private String typeOf(Pokemon p) {
        return typeOf.computeIfAbsent(p.getClass(), c -> PokemonSpecies.of(p).getTypeName());
    }

    /** Current weather over the map. */
    public Weather getWeather() {
        return weather;
    }

    /**
     * Each enemy that has reached a standing tank (within {@link #BLOCK_REACH} behind it on the road)
     * stops for this frame and hurts the tank by its contact damage. When the tank faints the
     * balls walk on.
     */
    private void blockByTanks(double dt) {
        for (Enemy e : enemies) {
            e.setBlocked(false);
            for (Pokemon p : pokemon) {
                if (p instanceof TankPokemon tank && tank.blocksRoad()) {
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

    /** True if at least one tank is on the map. */
    public boolean hasTanks() {
        return pokemon.stream().anyMatch(p -> p instanceof TankPokemon);
    }

    /**
     * Where species may go: tanks on the road (close to its middle, inside the map), everyone
     * else on free grass. Two Pokemon can never stand on top of each other.
     */
    public boolean canPlace(PokemonSpecies species, double x, double y) {
        if (species.getRole() != Role.TANK) {
            return canPlaceAt(x, y);
        }
        double margin = GameMap.TILE / 2;
        if (x < margin || y < margin || x > GameMap.WIDTH - margin || y > GameMap.HEIGHT - margin
                || map.getPath().distanceToPath(x, y) > TANK_SNAP) {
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

    private static int totalHp(List<Enemy> list) {
        int sum = 0;
        for (Enemy e : list) {
            sum += e.getHp();
        }
        return sum;
    }

    /**
     * Takes broken and escaped enemies off the map right now (coins, lives, pop effects) and returns
     * the balls that came out of the broken ones. Used by ultimates that break many balls at once.
     */
    public List<Enemy> resolveBroken() {
        return removeFinishedEnemies();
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
                // no coins for breaking balls: coins only come when START is pressed
                popped++;
                effects.add(new PopEffect(b.getX(), b.getY(), b.getEffectColor()));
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
        if (species.getRole() == Role.TANK) {
            // stand in the middle of the road
            double along = map.getPath().project(x, y);
            Point spot = map.getPath().pointAt(along);
            p = species.create(spot.x(), spot.y());
            ((TankPokemon) p).setPathDistance(along);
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
            // X HP: heal every tank right now (only worth buying when there is a tank)
            if (isGameOver() || !hasTanks() || !wallet.spend(item.getCost())) {
                return false;
            }
            for (Pokemon p : pokemon) {
                if (p instanceof TankPokemon tank) {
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

    /** The chosen bird's ultimate move. */
    public UltimateSkill getUltimate() {
        return ultimate;
    }

    /** How full the ultimate gauge is, from 0 to 1. */
    public double getUltimateFill() {
        return ultimateCharge / ULTIMATE_CHARGE;
    }

    public boolean isUltimateReady() {
        return ultimateCharge >= ULTIMATE_CHARGE;
    }

    /** Uses the ultimate if the gauge is full (and the game is running); the gauge starts again from 0. */
    public boolean useUltimate() {
        if (!isUltimateReady() || isGameOver() || paused) {
            return false;
        }
        ultimateCharge = 0;
        effects.add(new UltimateBanner(ultimate.getName(), ultimate.getMoveName(), ultimate.getColor()));
        ultimate.activate(this);
        return true;
    }

    /** Fills the gauge by amount points of damage (also used by tests). */
    public void chargeUltimate(double amount) {
        ultimateCharge = Math.min(ULTIMATE_CHARGE, ultimateCharge + Math.max(0, amount));
    }

    /** Starts a fire on the road (Moltres). */
    public void addFire(FirePatch fire) {
        fires.add(fire);
    }

    public List<FirePatch> getFires() {
        return Collections.unmodifiableList(fires);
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
     * Starts the next wave once the map is clear, and pays the coins for it. This is the only way to
     * earn coins: breaking balls and bosses gives nothing, so every wave the player decides how to
     * spend what START gave. After wave {@link #FINAL_WAVE} there is no next wave.
     */
    public boolean startNextWave() {
        if (isWaveRunning() || isGameOver() || getWave() >= FINAL_WAVE) {
            return false;
        }
        int reward = coinsForWave(getWave() + 1);
        waves.startNextWave();
        wallet.earn(reward);
        lastReward = reward;
        return true;
    }

    /**
     * Coins START pays for wave w: 40 + 10w + 4w^2 (54 for wave 1, 540 for wave 10, 1840 for
     * wave 20). It matches what a wave used to bring in through income and broken balls.
     */
    public static int coinsForWave(int w) {
        return 40 + 10 * w + 4 * w * w;
    }

    /** Gives coins straight away. Only the tests in this package use it; in the game START is the only source. */
    void grantCoins(int amount) {
        wallet.earn(amount);
    }

    /** Coins the last START paid (0 before the first). */
    public int getLastReward() {
        return lastReward;
    }

    /** True once the first wave has been started. */
    public boolean hasStarted() {
        return getWave() > 0;
    }

    /** True when the next wave can be started (the map is clear and the game is still on). */
    public boolean canStartWave() {
        return !isWaveRunning() && !isGameOver() && getWave() < FINAL_WAVE;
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

    /** Adds a picture to show (used by the ultimates). */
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

package logic.pokemon;

import effect.AttackEffect;
import effect.DamageText;
import effect.FlameEffect;
import effect.MoveNameText;
import effect.ProjectileEffect;
import effect.SlashEffect;
import effect.WaveEffect;
import logic.ball.Ball;
import logic.ball.BallType;
import logic.game.Path;
import logic.game.Point;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Shared Pokemon rules (range, cooldown, target modes, evolving) and each species' own move. */
class PokemonTest {

    private final Path road = new Path(List.of(new Point(0, 0), new Point(1000, 0)));
    private final List<AttackEffect> effects = new ArrayList<>();

    /** A Beast Ball (15 hp) placed x pixels along the road. */
    private Ball beastAt(double x) {
        return new Ball(BallType.BEAST, road, x);
    }

    private static int damaged(List<Ball> balls) {
        int n = 0;
        for (Ball b : balls) {
            if (b.getHp() < BallType.BEAST.getHp()) {
                n++;
            }
        }
        return n;
    }

    @Test
    void evolvesThroughEveryFormThenStops() {
        Pokemon p = new Charmander(0, 0);
        assertEquals("Charmander", p.getName());
        assertEquals(60, p.getEvolveCost());
        p.evolve();
        assertEquals("Charmeleon", p.getName());
        assertEquals(2, p.getDamage());
        p.evolve();
        p.evolve();
        assertEquals("Mega Charizard X", p.getName());
        assertEquals("Gigantamax Charizard", p.getNextFormName()); // G-Max after either Mega
        assertEquals(500, p.getEvolveCost());
        p.evolve();
        assertEquals("Gigantamax Charizard", p.getName());
        assertFalse(p.canEvolve());
        assertEquals(0, p.getEvolveCost());
        assertNull(p.getNextFormName());
        p.evolve();
        assertEquals("Gigantamax Charizard", p.getName());
    }

    @Test
    void spriteKeyIsTheFormNameInLetters() {
        Pokemon c = new Charmander(0, 0);
        c.evolve();
        c.evolve();
        c.evolve();
        assertEquals("megacharizardx", c.getSpriteKey());
        Pokemon f = new Froakie(0, 0);
        f.evolve();
        f.evolve();
        f.evolve();
        assertEquals("ashgreninja", f.getSpriteKey());
    }

    private long count(Class<? extends AttackEffect> kind) {
        return effects.stream().filter(kind::isInstance).count();
    }

    @Test
    void charmanderHitsOnlyItsTargetWithClawMarksAndADamageNumber() {
        List<Ball> list = List.of(beastAt(40), beastAt(50));
        new Charmander(0, 0).tryAttack(list, effects);
        assertEquals(1, damaged(list));
        assertEquals(1, count(SlashEffect.class));
        assertEquals(1, count(DamageText.class));
    }

    @Test
    void charmanderLungesThenReturnsToItsSpot() {
        Charmander c = new Charmander(0, 0);
        c.tryAttack(List.of(beastAt(50)), effects);
        c.update(Pokemon.LUNGE_TIME / 2);
        assertTrue(c.getDrawOffsetX() > 20);
        assertEquals(0, c.getX(), 1e-9); // only the drawing moves, not the real position
        c.update(Pokemon.LUNGE_TIME);
        assertEquals(0, c.getDrawOffsetX(), 1e-9);
    }

    @Test
    void eachCharmanderFormUsesItsOwnMove() {
        Charmander c = new Charmander(0, 0);
        c.evolve();
        c.evolve(); // Charizard: Flamethrower
        c.tryAttack(List.of(beastAt(50)), effects);
        assertEquals(1, count(FlameEffect.class));
        c.evolve(); // Mega Charizard X: glowing Dragon Claw
        c.update(1);
        c.tryAttack(List.of(beastAt(50)), effects);
        SlashEffect claw = (SlashEffect) effects.stream().filter(SlashEffect.class::isInstance).findFirst().orElseThrow();
        assertTrue(claw.isGlowing());
    }

    @Test
    void ashGreninjaThrowsFiveHugeShuriken() {
        Froakie f = new Froakie(0, 0);
        f.evolve();
        f.evolve();
        f.evolve();
        List<Ball> list = List.of(beastAt(10), beastAt(20), beastAt(30), beastAt(40), beastAt(50), beastAt(60));
        f.tryAttack(list, effects);
        List<ProjectileEffect> stars = effects.stream().filter(ProjectileEffect.class::isInstance)
                .map(ProjectileEffect.class::cast).toList();
        assertEquals(5, stars.size());
        for (ProjectileEffect s : stars) {
            assertEquals(ProjectileEffect.Style.SHURIKEN, s.getStyle());
            assertEquals(22, s.getSize(), 1e-9);
        }
    }

    @Test
    void froakieThrowsMoreShurikenAsItEvolves() {
        Froakie f = new Froakie(0, 0); // range 100, then 110, 120, 130
        List<Ball> list = List.of(beastAt(10), beastAt(20), beastAt(30), beastAt(40), beastAt(50), beastAt(60));
        f.tryAttack(list, effects);
        assertEquals(1, damaged(list));

        List<Ball> list2 = List.of(beastAt(10), beastAt(20), beastAt(30), beastAt(40), beastAt(50), beastAt(60));
        Froakie g = new Froakie(0, 0);
        g.evolve();
        g.evolve(); // Greninja
        g.tryAttack(list2, effects);
        assertEquals(3, damaged(list2));

        List<Ball> list3 = List.of(beastAt(10), beastAt(20), beastAt(30), beastAt(40), beastAt(50), beastAt(60));
        g.evolve(); // Ash-Greninja
        g.update(1);
        g.tryAttack(list3, effects);
        assertEquals(5, damaged(list3));
    }

    @Test
    void everySpeciesCreatesItsOwnClassAndHasAPrice() {
        for (PokemonSpecies s : PokemonSpecies.values()) {
            Pokemon p = s.create(0, 0);
            assertEquals(s.getDisplayName(), p.getName());
            assertTrue(s.getCost() > 0);
        }
        assertTrue(PokemonSpecies.MUNCHLAX.create(0, 0) instanceof Munchlax);
    }

    @Test
    void stepsTowardTargetButStaysOnLeashThenWalksHome() {
        Charmander c = new Charmander(0, 0);
        c.tryAttack(List.of(beastAt(60)), effects);
        c.update(0.5);
        assertEquals(Pokemon.LEASH, c.getWalkOffsetX(), 1e-6);
        assertEquals(0, c.getX(), 1e-9); // the real spot never moves
        assertTrue(c.isFacingRight());
        c.update(1.0);
        assertEquals(0, c.getWalkOffsetX(), 1e-6);
        assertFalse(c.isWalking());
    }

    @Test
    void moveNameCalloutAppearsAtMostOncePerGap() {
        Charmander c = new Charmander(0, 0);
        c.tryAttack(List.of(beastAt(50)), effects);
        c.update(1.0);
        c.tryAttack(List.of(beastAt(50)), effects);
        assertEquals(1, count(MoveNameText.class));
        assertEquals("SCRATCH!", ((MoveNameText) effects.stream()
                .filter(MoveNameText.class::isInstance).findFirst().orElseThrow()).getText());
        c.update(Pokemon.CALLOUT_GAP);
        c.tryAttack(List.of(beastAt(50)), effects);
        assertEquals(2, count(MoveNameText.class));
    }

    @Test
    void speciesOfAPlacedPokemonIsFoundFromItsClass() {
        for (PokemonSpecies s : PokemonSpecies.values()) {
            Pokemon p = s.create(10, 10);
            p.evolve();
            assertSame(s, PokemonSpecies.of(p));
        }
    }

    @Test
    void charizardSplitsIntoMegaXOrMegaYWithDifferentMoves() {
        Charmander c = new Charmander(0, 0);
        c.evolve();
        c.evolve();
        assertEquals(List.of("Mega Charizard X", "Mega Charizard Y"), c.getEvolveOptionNames());
        c.evolve(1);
        assertEquals("Mega Charizard Y", c.getName());
        assertEquals(List.of("Gigantamax Charizard"), c.getEvolveOptionNames());
        assertEquals("Blast Burn", c.getStage().move());

        Charmander x = new Charmander(0, 0);
        x.evolve();
        x.evolve();
        x.evolve(0);
        assertEquals("Dragon Claw", x.getStage().move());
    }

    @Test
    void blastBurnAlsoBurnsBallsAroundTheTarget() {
        Charmander c = new Charmander(0, 0);
        c.evolve();
        c.evolve();
        c.evolve(1);
        List<Ball> list = List.of(beastAt(60), beastAt(30)); // 30 px apart: inside the blast
        c.tryAttack(list, effects);
        assertEquals(2, damaged(list));
    }

    @Test
    void everySplitGivesFormsWithTheirOwnSignatureMove() {
        for (PokemonSpecies s : PokemonSpecies.values()) {
            Pokemon p = s.create(0, 0);
            while (p.getEvolveOptionNames().size() == 1) {
                p.evolve();
            }
            List<String> forms = p.getEvolveOptionNames();
            if (forms.size() > 1) {
                java.util.Set<String> moves = new java.util.HashSet<>();
                for (int i = 0; i < forms.size(); i++) {
                    Pokemon copy = s.create(0, 0);
                    while (copy.getEvolveOptionNames().size() == 1) {
                        copy.evolve();
                    }
                    copy.evolve(i);
                    moves.add(copy.getStage().move());
                }
                assertEquals(forms.size(), moves.size(), s + " forms share a move");
            }
        }
    }

    @Test
    void everyFormAndEveryBossHasASpriteFile() {
        java.util.Set<String> keys = new java.util.TreeSet<>();
        for (PokemonSpecies s : PokemonSpecies.values()) {
            collectSpriteKeys(s, s.create(0, 0), keys, 0);
        }
        for (logic.boss.Legendary l : logic.boss.Legendary.values()) {
            keys.add(l.getSpriteKey());
        }
        for (String key : keys) {
            assertTrue(getClass().getResource("/sprites/" + key + ".gif") != null
                    || getClass().getResource("/sprites/" + key + ".png") != null, "missing sprite " + key);
        }
    }

    /** Walks every evolution path (all branches) and records each form's sprite name. */
    private static void collectSpriteKeys(PokemonSpecies s, Pokemon p, java.util.Set<String> keys, int depth) {
        collectSpriteKeys(s, p, keys, new ArrayList<>());
    }

    /** Follows the exact choices made so far (path), so Gallade's own Mega is visited too. */
    private static void collectSpriteKeys(PokemonSpecies s, Pokemon p, java.util.Set<String> keys, List<Integer> path) {
        keys.add(p.getSpriteKey());
        for (int i = 0; i < p.getEvolveOptionNames().size(); i++) {
            Pokemon copy = s.create(0, 0);
            for (int choice : path) {
                copy.evolve(choice);
            }
            copy.evolve(i);
            List<Integer> next = new ArrayList<>(path);
            next.add(i);
            collectSpriteKeys(s, copy, keys, next);
        }
    }

    @Test
    void garchompMegaEvolvesIntoEarthquakeOrOutrage() {
        Gible g = new Gible(0, 0);
        assertSame(PokemonSpecies.GIBLE, PokemonSpecies.of(g));
        g.evolve();
        g.evolve(); // Garchomp
        assertEquals(List.of("Mega Garchomp", "Mega Garchomp Z"), g.getEvolveOptionNames());

        Gible quake = new Gible(0, 0);
        quake.evolve();
        quake.evolve();
        quake.evolve(0);
        assertEquals("Earthquake", quake.getStage().move());
        List<Ball> crowd = List.of(beastAt(20), beastAt(60), beastAt(100), beastAt(400));
        quake.tryAttack(crowd, effects);
        assertEquals(3, damaged(crowd)); // every ball in range, none outside it

        effects.clear();
        Gible outrage = new Gible(0, 0);
        outrage.evolve();
        outrage.evolve();
        outrage.evolve(1);
        assertEquals("Mega Garchomp Z", outrage.getName());
        List<Ball> line = List.of(beastAt(10), beastAt(30), beastAt(50), beastAt(70), beastAt(90));
        outrage.tryAttack(line, effects);
        assertEquals(Gible.OUTRAGE_TARGETS, damaged(line));
        for (String form : outrage.getAllFormNames()) {
            String key = Pokemon.spriteKeyOf(form);
            assertTrue(getClass().getResource("/sprites/" + key + ".gif") != null
                    || getClass().getResource("/sprites/" + key + ".png") != null, "missing sprite " + key);
        }
    }

    @Test
    void attacksOnlyInsideRangeAndWaitsForTheCooldown() {
        Charmander c = new Charmander(0, 0);
        double range = c.getRange();
        Ball far = beastAt(range + 5);
        assertFalse(c.tryAttack(List.of(far), effects));
        Ball near = beastAt(range - 1);
        assertTrue(c.tryAttack(List.of(near), effects));
        assertTrue(near.getHp() < BallType.BEAST.getHp());
        assertFalse(c.tryAttack(List.of(near), effects)); // still cooling down
        c.update(c.getStage().cooldown());
        assertTrue(c.tryAttack(List.of(near), effects));
    }

    @Test
    void tankLinesNeverAttack() {
        Munchlax m = new Munchlax(0, 0);
        List<Ball> list = List.of(beastAt(10), beastAt(30));
        assertFalse(m.tryAttack(list, effects));
        assertEquals(0, damaged(list));
        assertTrue(effects.isEmpty());
        Onix o = new Onix(0, 0);
        assertFalse(o.tryAttack(list, effects));
        assertEquals(0, damaged(list));
    }
}

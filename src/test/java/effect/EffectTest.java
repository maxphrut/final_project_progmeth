package effect;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Timing and movement of the effects (what they look like is checked by eye in the game). */
class EffectTest {

    @Test
    void progressGoesFromZeroToOneAndThenTheEffectEnds() {
        AttackEffect e = new PopEffect(0, 0, "#e53935"); // 0.3 s
        assertEquals(0, e.getProgress(), 1e-9);
        assertFalse(e.isFinished());
        e.update(0.15);
        assertEquals(0.5, e.getProgress(), 1e-9);
        e.update(0.15);
        assertEquals(1, e.getProgress(), 1e-9);
        assertTrue(e.isFinished());
        e.update(1);
        assertEquals(1, e.getProgress(), 1e-9); // never past the end
    }

    @Test
    void projectileFliesFromPokemonToTarget() {
        ProjectileEffect p = new ProjectileEffect(0, 0, 100, 50, "#7b1fa2", 10, ProjectileEffect.Style.ORB);
        assertEquals(0, p.getX(), 1e-9);
        p.update(0.125); // half of 0.25 s
        assertEquals(50, p.getX(), 1e-9);
        assertEquals(25, p.getY(), 1e-9);
        p.update(0.125);
        assertEquals(100, p.getX(), 1e-9);
        assertEquals(50, p.getY(), 1e-9);
    }

    @Test
    void waveGrowsAndOnlyAShockwaveShakesTheScreen() {
        WaveEffect splash = new WaveEffect(0, 0, "#4fc3f7", 40, 0);
        WaveEffect slam = new WaveEffect(0, 0, "#8d6e63", 90, 6);
        assertEquals(0, splash.getShake(), 1e-9);
        assertEquals(6, slam.getShake(), 1e-9);
        slam.update(0.35);
        assertEquals(90, slam.getRadius(), 1e-9);
        assertEquals(0, slam.getShake(), 1e-9);
    }

    @Test
    void damageNumberFloatsUp() {
        DamageText t = new DamageText(10, 100, 3);
        t.update(0.6);
        assertEquals(78, t.getY(), 1e-9);
        assertEquals(3, t.getAmount());
    }

    @Test
    void everyEffectEndsOnItsOwn() {
        List<AttackEffect> all = List.of(
                new SlashEffect(0, 0, "#ff7043", 3, 22, false),
                new ProjectileEffect(0, 0, 10, 10, "#29b6f6", 10, ProjectileEffect.Style.SHURIKEN),
                new BoltEffect(0, 0, 10, 10, "#fdd835", 1),
                new BeamEffect(0, 0, 10, 10, "#1e88e5", 6),
                new FlameEffect(0, 0, 10, 10, 1),
                new VineEffect(0, 0, 10, 10, "#43a047", 4),
                new WaveEffect(0, 0, "#42a5f5", 26, 0),
                new PopEffect(0, 0, "#e53935"),
                new EvolveEffect(0, 0),
                new DamageText(0, 0, 1));
        for (AttackEffect e : all) {
            e.update(1.0);
            assertTrue(e.isFinished(), e.getClass().getSimpleName());
        }
    }

    @Test
    void eachKindOfAttackPicksItsOwnSoundAndPlaysItOnce() {
        assertEquals("slash", new SlashEffect(0, 0, "#ffffff", 3, 20, false).getSoundKey());
        assertEquals("pop", new PopEffect(0, 0, "#e53935").getSoundKey());
        assertEquals("boom", new WaveEffect(0, 0, "#ffffff", 60, 6).getSoundKey());
        assertEquals("wave", new WaveEffect(0, 0, "#ffffff", 60, 0).getSoundKey());
        assertEquals(null, new DamageText(0, 0, 5).getSoundKey());
        AttackEffect e = new SlashEffect(0, 0, "#ffffff", 3, 20, false);
        assertTrue(e.takeSoundCue());
        assertFalse(e.takeSoundCue());
    }
}

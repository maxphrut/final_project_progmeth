package logic.ball;

import logic.base.Enemy;
import logic.game.Path;
import logic.game.Point;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ball stacks, movement along the road, breaking and what comes out. */
class BallTest {

    private final Path path = new Path(List.of(new Point(0, 0), new Point(100, 0), new Point(100, 100)));

    @Test
    void ballsAreStackedFromPokeBallToMasterBall() {
        assertNull(BallType.POKE.getChild());
        assertEquals(0, BallType.POKE.getChildCount());
        assertEquals(BallType.POKE, BallType.GREAT.getChild());
        assertEquals(BallType.GREAT, BallType.ULTRA.getChild());
        assertEquals(BallType.LUXURY, BallType.MASTER.getChild());
        BallType[] types = BallType.values();
        for (int i = 1; i < types.length; i++) {
            // each kind is at least as tough in total as the one before it
            assertTrue(types[i].getTotalHp() >= types[i - 1].getTotalHp(), types[i].name());
        }
        assertEquals(1, BallType.POKE.getTotalHp());
        assertEquals(6, BallType.ULTRA.getTotalHp()); // 3 + Great (2 + Poke 1)
        assertEquals(30, BallType.LUXURY.getTotalHp()); // 8 + 2 x Dusk 11
        assertEquals(60, BallType.MASTER.getTotalHp());
    }

    @Test
    void quickBallIsTheFastestAndMasterBallTheSlowest() {
        for (BallType t : BallType.values()) {
            assertTrue(BallType.QUICK.getSpeed() >= t.getSpeed());
            assertTrue(BallType.MASTER.getSpeed() <= t.getSpeed());
        }
    }

    @Test
    void breakingGivesTheBallsInsideJustBehindIt() {
        Ball luxury = new Ball(BallType.LUXURY, path, 50);
        List<Enemy> inside = luxury.breakOpen();
        assertEquals(2, inside.size());
        assertEquals(BallType.DUSK, ((Ball) inside.get(0)).getType());
        assertEquals(50, inside.get(0).getDistanceTravelled(), 1e-9);
        assertEquals(50 - Ball.CHILD_GAP, inside.get(1).getDistanceTravelled(), 1e-9);
        assertTrue(new Ball(BallType.POKE, path).breakOpen().isEmpty());
    }

    @Test
    void remainingTotalHpCountsTheBallsInside() {
        Ball ultra = new Ball(BallType.ULTRA, path);
        assertEquals(6, ultra.getRemainingTotalHp());
        ultra.takeDamage(2);
        assertEquals(4, ultra.getRemainingTotalHp());
    }

    @Test
    void movesAlongTheRoadAndRoundCorners() {
        Ball b = new Ball(BallType.POKE, path); // 80 px/s
        b.update(1.5); // 120 px: 100 along, then 20 down
        assertEquals(100, b.getX(), 1e-9);
        assertEquals(20, b.getY(), 1e-9);
        assertEquals(120, b.getDistanceTravelled(), 1e-9);
    }

    @Test
    void reachingTheEndRemovesItWithoutPopping() {
        Ball b = new Ball(BallType.POKE, path);
        b.update(10);
        assertTrue(b.hasReachedEnd());
        assertTrue(b.isDestroyed());
        assertFalse(b.isDead());
    }

    @Test
    void popsWhenHealthReachesZero() {
        Ball b = new Ball(BallType.DUSK, path); // 5 hp
        b.takeDamage(3);
        assertEquals(2, b.getHp());
        assertFalse(b.isDead());
        b.takeDamage(10);
        assertEquals(0, b.getHp());
        assertTrue(b.isDead());
        assertTrue(b.isDestroyed());
    }

    @Test
    void flashesBrieflyWhenHit() {
        Ball b = new Ball(BallType.BEAST, path);
        assertFalse(b.isFlashing());
        b.takeDamage(1);
        assertTrue(b.isFlashing());
        b.update(Ball.HIT_FLASH);
        assertFalse(b.isFlashing());
    }

    @Test
    void zeroOrNegativeDamageDoesNothing() {
        Ball b = new Ball(BallType.GREAT, path);
        b.takeDamage(0);
        b.takeDamage(-3);
        assertEquals(2, b.getHp());
    }
}

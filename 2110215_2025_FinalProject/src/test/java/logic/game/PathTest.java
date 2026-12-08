package logic.game;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Ball movement and placement both depend on the road geometry. */
class PathTest {

    private final Path path = new Path(List.of(new Point(0, 0), new Point(100, 0), new Point(100, 50)));

    @Test
    void totalLengthAddsAllSegments() {
        assertEquals(150, path.totalLength(), 1e-9);
    }

    @Test
    void distanceToPathMeasuresToTheNearestSegment() {
        assertEquals(0, path.distanceToPath(50, 0), 1e-9);
        assertEquals(20, path.distanceToPath(50, 20), 1e-9);
        assertEquals(10, path.distanceToPath(110, 25), 1e-9);
    }

    @Test
    void pathNeedsTwoPoints() {
        assertThrows(IllegalArgumentException.class, () -> new Path(List.of(new Point(0, 0))));
    }
}

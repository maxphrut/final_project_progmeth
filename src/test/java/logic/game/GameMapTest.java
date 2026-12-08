package logic.game;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pokemon may only stand on the grass: never on the road and never off the map. */
class GameMapTest {

    @Test
    void roadIsNotGrass() {
        for (GameMap map : GameMap.values()) {
            Point onRoad = map.getPath().get(1);
            assertFalse(map.isGrass(onRoad.x(), onRoad.y()), map.name());
        }
    }

    @Test
    void outsideTheMapIsNotGrass() {
        assertFalse(GameMap.PALLET_MEADOW.isGrass(-10, 300));
        assertFalse(GameMap.PALLET_MEADOW.isGrass(300, GameMap.HEIGHT + 5));
    }

    @Test
    void openFieldIsGrass() {
        // Pallet Meadow: tile (2, 6) is far from the road
        assertTrue(GameMap.PALLET_MEADOW.isGrass(2 * GameMap.TILE + 24, 6 * GameMap.TILE + 24));
    }

    @Test
    void everyMapHasARoadAcrossTheScreen() {
        for (GameMap map : GameMap.values()) {
            assertTrue(map.getPath().getStart().x() < 0, map.name());
            assertTrue(map.getPath().get(map.getPath().size() - 1).x() > GameMap.WIDTH, map.name());
        }
    }

    @Test
    void sceneryNeverTouchesTheRoadAndStaysOnTheMap() {
        for (GameMap map : GameMap.values()) {
            assertFalse(map.getDecorations().isEmpty(), map.name());
            for (Decoration d : map.getDecorations()) {
                double need = d.isBlocking() ? GameMap.SCENERY_CLEARANCE : GameMap.PLANT_CLEARANCE;
                for (int c = d.col(); c < d.col() + d.w(); c++) {
                    for (int r = d.row(); r < d.row() + d.h(); r++) {
                        assertTrue(c >= 0 && c < GameMap.COLUMNS && r >= 0 && r < GameMap.ROWS, d.toString());
                        assertTrue(map.tileClearance(c, r) >= need, map.name() + " " + d);
                    }
                }
            }
        }
    }

    @Test
    void housesTreesAndWaterBlockPlacingButFlowersDoNot() {
        for (GameMap map : GameMap.values()) {
            for (Decoration d : map.getDecorations()) {
                double x = (d.col() + 0.5) * GameMap.TILE;
                double y = (d.row() + 0.5) * GameMap.TILE;
                if (d.isBlocking()) {
                    assertFalse(map.isGrass(x, y), map.name() + " " + d);
                }
            }
        }
        assertTrue(Decoration.Kind.POND.isBlocking());
        assertFalse(Decoration.Kind.FLOWERS.isBlocking());
        assertFalse(Decoration.Kind.TALL_GRASS.isBlocking());
    }

    @Test
    void eachMapHasATownAndATreeLine() {
        for (GameMap map : GameMap.values()) {
            long houses = map.getDecorations().stream().filter(d -> d.kind().name().startsWith("HOUSE")
                    || d.kind() == Decoration.Kind.POKEMON_CENTER || d.kind() == Decoration.Kind.POKE_MART).count();
            long trees = map.getDecorations().stream().filter(d -> d.kind() == Decoration.Kind.TREE
                    || d.kind() == Decoration.Kind.WATER).count();
            assertTrue(houses >= 1, map.name());
            assertTrue(trees >= 10, map.name());
        }
    }

    @Test
    void eachMapHasAPokemonCenterAndAPokeMartThatBlockPlacing() {
        for (GameMap map : GameMap.values()) {
            for (Decoration.Kind kind : new Decoration.Kind[] {
                    Decoration.Kind.POKEMON_CENTER, Decoration.Kind.POKE_MART}) {
                Decoration shop = map.getDecorations().stream()
                        .filter(d -> d.kind() == kind).findFirst().orElse(null);
                assertTrue(shop != null, map.name() + " has no " + kind);
                assertTrue(shop.isBlocking());
                double cx = (shop.col() + 0.5) * GameMap.TILE;
                double cy = (shop.row() + 0.5) * GameMap.TILE;
                assertFalse(map.isGrass(cx, cy), map.name() + " lets a Pokemon stand on the " + kind);
            }
        }
    }

    @Test
    void thereAreTwoMaps() {
        assertEquals(java.util.List.of(GameMap.PALLET_MEADOW, GameMap.CINNABAR_VOLCANO), java.util.List.of(GameMap.values()));
        assertEquals(Theme.TOWN, GameMap.PALLET_MEADOW.getTheme());
        assertEquals(Theme.VOLCANO, GameMap.CINNABAR_VOLCANO.getTheme());
    }
}

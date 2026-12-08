package logic.pokemon;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The team select guide (what each level does) and the two card orders. */
class FormGuideTest {

    @Test
    void everyFormHasANoteAndEveryLevelIsListed() {
        for (PokemonSpecies s : PokemonSpecies.values()) {
            Pokemon p = s.create(0, 0);
            for (String form : p.getAllFormNames()) {
                assertTrue(FormGuide.hasNote(form), "no guide note for " + form);
            }
            String guide = String.join("\n", FormGuide.describe(s));
            for (int level = 1; level <= p.getStages().size(); level++) {
                assertTrue(guide.contains("Lv" + level + " "), s + " level " + level);
            }
            for (String form : p.getAllFormNames()) {
                assertTrue(guide.contains(form), s + " guide misses " + form);
            }
        }
    }

    @Test
    void tanksAndHealersShowTheirNumbersPerLevel() {
        String snorlax = String.join("\n", FormGuide.describe(PokemonSpecies.MUNCHLAX));
        assertTrue(snorlax.contains("30 HP") && snorlax.contains("80 HP") && snorlax.contains("200 HP"), snorlax);
        String blissey = String.join("\n", FormGuide.describe(PokemonSpecies.HAPPINY));
        assertTrue(blissey.contains("heals 10 HP / 2 s"), blissey);
        assertTrue(FormGuide.describe(PokemonSpecies.CHARMANDER).get(1).startsWith("HOW TO USE:"));
    }

    private static List<Stage> allForms(Pokemon p) {
        List<Stage> all = new java.util.ArrayList<>(p.getStages());
        all.addAll(p.getBranches());
        for (Stage b : p.getBranches()) {
            if (p.getAfterBranch(b.name()) != null) {
                all.add(p.getAfterBranch(b.name()));
            }
        }
        return all;
    }

    @Test
    void cardsSortByPokedexOrByRoleThenPokedex() {
        List<PokemonSpecies> dex = PokemonSpecies.sorted(false);
        assertEquals(PokemonSpecies.CHARMANDER, dex.get(0)); // #4
        assertEquals(PokemonSpecies.CATERPIE, dex.get(1)); // #10
        for (int i = 1; i < dex.size(); i++) {
            assertTrue(dex.get(i - 1).getDexNumber() < dex.get(i).getDexNumber());
        }
        List<PokemonSpecies> byRole = PokemonSpecies.sorted(true);
        assertEquals(List.of(PokemonSpecies.CHARMANDER, PokemonSpecies.FROAKIE, // attackers
                PokemonSpecies.ONIX, PokemonSpecies.MUNCHLAX,                   // tanks
                PokemonSpecies.HAPPINY,                                         // healer
                PokemonSpecies.CATERPIE,                                        // support
                PokemonSpecies.POLIWAG, PokemonSpecies.TORKOAL, PokemonSpecies.SNORUNT), byRole); // weather
    }

    @Test
    void theFinalProjectHasNineLinesOneOrMorePerRole() {
        assertEquals(9, PokemonSpecies.values().length);
        for (Role r : Role.values()) {
            assertTrue(java.util.Arrays.stream(PokemonSpecies.values()).anyMatch(s -> s.getRole() == r), r.name());
        }
        String tank = String.join("\n", FormGuide.describe(PokemonSpecies.ONIX));
        assertTrue(tank.contains("no attack") && tank.contains("180 HP"), tank);
    }
}

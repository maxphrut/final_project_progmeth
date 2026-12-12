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
    void defenseLinesShowTheirHealthPerLevel() {
        String snorlax = String.join("\n", FormGuide.describe(PokemonSpecies.MUNCHLAX));
        assertTrue(snorlax.contains("30 HP") && snorlax.contains("80 HP") && snorlax.contains("200 HP"), snorlax);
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
        assertEquals(PokemonSpecies.ONIX, dex.get(1)); // #95
        for (int i = 1; i < dex.size(); i++) {
            assertTrue(dex.get(i - 1).getDexNumber() < dex.get(i).getDexNumber());
        }
        List<PokemonSpecies> byRole = PokemonSpecies.sorted(true);
        assertEquals(List.of(PokemonSpecies.CHARMANDER, PokemonSpecies.GIBLE, PokemonSpecies.FROAKIE, // attack
                PokemonSpecies.ONIX, PokemonSpecies.MUNCHLAX), byRole);                                // defense
    }

    @Test
    void theFinalProjectHasFiveLinesOneOrMorePerRole() {
        assertEquals(5, PokemonSpecies.values().length);
        assertEquals(2, Role.values().length);
        for (Role r : Role.values()) {
            assertTrue(java.util.Arrays.stream(PokemonSpecies.values()).anyMatch(s -> s.getRole() == r), r.name());
        }
        String tank = String.join("\n", FormGuide.describe(PokemonSpecies.ONIX));
        assertTrue(tank.contains("no attack") && tank.contains("180 HP"), tank);
    }
}

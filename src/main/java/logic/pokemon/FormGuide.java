package logic.pokemon;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Plain-English guide to every line for the team select screen: what each level (form) does,
 * how much it costs to evolve, and how hard and how often it hits. The short notes live in
 * /data/forms.txt ("Form name|note"); the numbers come from the forms themselves.
 */
public final class FormGuide {

    /** Branches per line when a line splits into many forms (Eevee), to keep the guide short. */
    private static final int BRANCHES_PER_LINE = 2;

    private static Map<String, String> notes;

    private FormGuide() {
    }

    /** The note for one form, e.g. "quick claw hits on one ball up close", or "" if none. */
    public static String noteFor(String formName) {
        return notes().getOrDefault(formName, "");
    }

    /** True if the guide has a note for this form. */
    public static boolean hasNote(String formName) {
        return notes().containsKey(formName);
    }

    /**
     * The guide for one line: a title, how to use its role, then one line per level.
     * Forms a line splits into are listed under the same level ("Lv4, choose one").
     */
    public static List<String> describe(PokemonSpecies s) {
        Pokemon p = s.create(0, 0);
        List<String> lines = new ArrayList<>();
        lines.add(s.getLineName().toUpperCase() + "   [" + s.getRole().getLabel().toUpperCase() + "]   "
                + s.getTypeName() + "  -  " + s.getCost() + " coins to place");
        lines.add("HOW TO USE: " + s.getRole().getTip());
        List<Stage> stages = p.getStages();
        for (int i = 0; i < stages.size(); i++) {
            lines.add("Lv" + (i + 1) + " " + formText(stages.get(i), p.describeStage(i)));
        }
        List<Stage> branches = p.getBranches();
        if (!branches.isEmpty()) {
            int level = stages.size() + 1;
            if (branches.size() <= 3) {
                lines.add("Lv" + level + " choose one:");
                Stage shared = null;
                for (Stage b : branches) {
                    lines.add("   " + formText(b, ""));
                    Stage next = p.getAfterBranch(b.name());
                    if (next != null && (shared == null || !shared.equals(next))) {
                        if (branches.stream().allMatch(o -> next.equals(p.getAfterBranch(o.name())))) {
                            shared = next; // the same form follows every branch: list it once below
                        } else {
                            lines.add("      then Lv" + (level + 1) + " " + formText(next, ""));
                        }
                    }
                }
                if (shared != null) { // G-Max Charizard: reached from either Mega
                    lines.add("Lv" + (level + 1) + " from any of them: " + formText(shared, ""));
                }
            } else { // many choices (Eevee): two short ones per line
                lines.add("Lv" + level + " choose one of " + branches.size() + ":");
                for (int i = 0; i < branches.size(); i += BRANCHES_PER_LINE) {
                    StringBuilder row = new StringBuilder("  ");
                    for (int j = i; j < Math.min(branches.size(), i + BRANCHES_PER_LINE); j++) {
                        Stage b = branches.get(j);
                        row.append(String.format(" %-58s", b.name() + " - " + noteFor(b.name())));
                    }
                    lines.add(row.toString().stripTrailing());
                }
            }
        }
        return lines;
    }

    /** "Charmeleon (60 coins) - Slash: faster, harder slashes  [2 dmg every 0.45 s]". */
    private static String formText(Stage st, String extra) {
        String cost = st.evolveCost() > 0 ? " (" + st.evolveCost() + " coins)" : "";
        String attack = st.damage() > 0 ? st.damage() + " dmg every " + trim(st.cooldown()) + " s" : "no attack";
        String stats = attack + (extra.isEmpty() ? "" : ", " + extra);
        return st.name() + cost + " - " + st.move() + ": " + noteFor(st.name()) + "  [" + stats + "]";
    }

    private static String trim(double d) {
        return d == Math.floor(d) ? String.valueOf((int) d) : String.valueOf(d);
    }

    private static synchronized Map<String, String> notes() {
        if (notes == null) {
            notes = new HashMap<>();
            InputStream in = FormGuide.class.getResourceAsStream("/data/forms.txt");
            if (in != null) {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = r.readLine()) != null) {
                        int bar = line.indexOf('|');
                        if (!line.startsWith("#") && bar > 0) {
                            notes.put(line.substring(0, bar).trim(), line.substring(bar + 1).trim());
                        }
                    }
                } catch (IOException e) {
                    notes.clear(); // the guide then shows the numbers only
                }
            }
        }
        return notes;
    }
}

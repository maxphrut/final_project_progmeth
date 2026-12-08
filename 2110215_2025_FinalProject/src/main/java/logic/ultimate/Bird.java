package logic.ultimate;

/** The three legendary birds the player can bring; each gives one {@link UltimateSkill}. */
public enum Bird {
    ARTICUNO,
    ZAPDOS,
    MOLTRES;

    /** A new skill object for this bird. */
    public UltimateSkill create() {
        return switch (this) {
            case ARTICUNO -> new Articuno();
            case ZAPDOS -> new Zapdos();
            case MOLTRES -> new Moltres();
        };
    }
}

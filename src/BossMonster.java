/**
 * Stage 10 boss: combines the earlier mechanics without duplicating their
 * logic. Clue and anagram formatting are reused by composition; the memory
 * mask and sabotage come from the inherited Monstre helpers.
 *
 * Alternating dual phase:
 *   even round -> clue formatting + memory + sabotage
 *   odd  round -> anagram formatting + memory + sabotage
 */
public class BossMonster extends Monstre {

    public static final String CLUE_MODE = "CLUE + MEMORY + SABOTAGE";
    public static final String ANAGRAM_MODE = "ANAGRAM + MEMORY + SABOTAGE";

    private static final String TITLE = "LEVEL 10 — The Ultimate Challenge";
    private static final String SUBTITLE = "Final battle";
    private static final String HINT =
            "This is it! The strongest monster combines every trick you've faced so far. "
                    + "Missing letters, changing words, scrambled letters, and incredibly long challenges await. "
                    + "Use everything you've learned and prepare for the ultimate battle!";

    private final ClueMonster clueHelper = new ClueMonster();
    private final AnagramMonster anagramHelper = new AnagramMonster();

    private int roundCounter = 0;
    private String currentModeLabel = CLUE_MODE;

    public BossMonster() {
        super(10, "OAK Overlord", 30, HINT, 300, 300);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
    }

    @Override
    public boolean usesSabotage() {
        return true;
    }

    @Override
    public boolean usesMemoryMask() {
        return true;
    }

    @Override
    public int getMaskDelayMs() {
        return 3000;
    }

    @Override
    public double getMaskRatio() {
        return 0.35;
    }

    /** Pure formatting: repeated calls never change the boss round or mode. */
    @Override
    public String formatDisplayText(Challenge raw) {
        if (roundCounter % 2 == 0) {
            return clueHelper.formatDisplayText(raw);
        }
        return anagramHelper.formatDisplayText(raw);
    }

    /** Advances the dual phase exactly once per new battle round. */
    public void advanceRound() {
        roundCounter++;
        currentModeLabel = roundCounter % 2 == 0 ? CLUE_MODE : ANAGRAM_MODE;
    }

    public String getCurrentModeLabel() {
        return currentModeLabel;
    }

    public int getRoundCounter() {
        return roundCounter;
    }

    public void resetBoss() {
        roundCounter = 0;
        currentModeLabel = CLUE_MODE;
    }
}

/**
 * Stage 10 boss: long words shown verbatim, with no masking, sabotage,
 * clue blanks or anagram scrambling.
 *
 * The round counter and mode label are retained for BattlePanel compatibility.
 */
public class BossMonster extends Monstre {

    /** Legacy labels retained because BattlePanel still references CLUE_MODE. */
    public static final String CLUE_MODE = "CLUE + MEMORY + SABOTAGE";
    public static final String ANAGRAM_MODE = "ANAGRAM + MEMORY + SABOTAGE";
    public static final String LONG_WORDS_MODE = "LONG WORDS — FINAL BOSS";

    private static final String TITLE = "LEVEL 10 — The Ultimate Challenge";
    private static final String SUBTITLE = "Final battle";
    private static final String HINT =
            "This is it! The strongest monster challenges you with the longest words in the university. "
                    + "Stay focused and type every word accurately before time runs out to win the ultimate battle!";

    private int roundCounter = 0;
    private String currentModeLabel = LONG_WORDS_MODE;

    public BossMonster() {
        super(10, "OAK Overlord", 30, HINT, 300, 300);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
    }

    @Override
    public boolean usesSabotage() {
        return false;
    }

    @Override
    public boolean usesMemoryMask() {
        return false;
    }

    @Override
    public String formatDisplayText(Challenge raw) {
        return raw == null || raw.getDisplayText() == null ? "" : raw.getDisplayText();
    }

    /** Advances the round counter without changing the long-words-only mode. */
    public void advanceRound() {
        roundCounter++;
        currentModeLabel = LONG_WORDS_MODE;
    }

    public String getCurrentModeLabel() {
        return currentModeLabel;
    }

    public int getRoundCounter() {
        return roundCounter;
    }

    public void resetBoss() {
        roundCounter = 0;
        currentModeLabel = LONG_WORDS_MODE;
    }
}

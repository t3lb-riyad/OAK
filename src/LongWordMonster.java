/** Stage 2: longer English words under an 18-second timer. */
public class LongWordMonster extends Monstre {

    private static final String NAME = "Frost Golem";
    private static final String TITLE = "LEVEL 02 — Long Word Rush";
    private static final String SUBTITLE = "Advanced Typing";
    private static final String HINT =
            "Your mission is to type the words as fast as you can before the monster catches you! This time, the words are longer.";

    public LongWordMonster() {
        super(2, NAME, 18, HINT);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
    }

    public LongWordMonster(int displayWidth, int displayHeight) {
        super(2, NAME, 18, HINT, displayWidth, displayHeight);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
    }

    @Override
    public String formatDisplayText(Challenge raw) {
        return raw == null || raw.getDisplayText() == null ? "" : raw.getDisplayText();
    }
}

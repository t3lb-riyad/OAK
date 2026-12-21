/** Stage 4: numbers displayed as digits, typed out as English words. */
public class NumberMonster extends Monstre {

    private static final String NAME = "Number Serpent";
    private static final String TITLE = "LEVEL 04 — Number Challenge";
    private static final String SUBTITLE = "Number Spelling";
    private static final String HINT =
            "Your mission is to turn the numbers given by the monster into words. Type each number in letters before time runs out!!";

    public NumberMonster() {
        super(4, NAME, 20, HINT);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
    }

    public NumberMonster(int displayWidth, int displayHeight) {
        super(4, NAME, 20, HINT, displayWidth, displayHeight);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
    }

    @Override
    public String formatDisplayText(Challenge raw) {
        return raw == null || raw.getDisplayText() == null ? "" : raw.getDisplayText();
    }
}

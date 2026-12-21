/** Stage 1: short English words under a 15-second timer. */
public class ShortWordMonster extends Monstre {

    private static final String NAME = "Campus Minotaur";
    private static final String TITLE = "LEVEL 01 — Word Rush";
    private static final String SUBTITLE = "Speed Typing";
    private static final String HINT =
            "Your mission is to type the words as fast as you can before the monster catches you!!";

    public ShortWordMonster() {
        super(1, NAME, 15, HINT);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
    }

    public ShortWordMonster(int displayWidth, int displayHeight) {
        super(1, NAME, 15, HINT, displayWidth, displayHeight);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
    }

    @Override
    public String formatDisplayText(Challenge raw) {
        return raw == null || raw.getDisplayText() == null ? "" : raw.getDisplayText();
    }
}

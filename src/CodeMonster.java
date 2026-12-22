/** Stage 9: exact programming commands, matched case-insensitively. */
public class CodeMonster extends Monstre {

    private static final String NAME = "Syntax Knight";
    private static final String TITLE = "LEVEL 09 — Code Attack";
    private static final String SUBTITLE = "Programming";
    private static final String HINT =
            "The monster is speaking in code! Your mission is to complete its programming commands by typing them correctly. Watch every character carefully. One mistake can cost you a heart!";

    public CodeMonster() {
        super(9, NAME, 28, HINT);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
        setFlipHorizontal(true);
    }

    public CodeMonster(int displayWidth, int displayHeight) {
        super(9, NAME, 28, HINT, displayWidth, displayHeight);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
        setFlipHorizontal(true);
    }

    @Override
    public String formatDisplayText(Challenge raw) {
        return raw == null || raw.getDisplayText() == null ? "" : raw.getDisplayText();
    }
}

/** Stage 9: exact programming commands, matched case-insensitively. */
public class CodeMonster extends Monstre {

    private static final String NAME = "Syntax Knight";
    private static final String HINT =
            "Stage 9: Type the exact programming command (upper/lowercase does not matter)!";

    public CodeMonster() {
        super(9, NAME, 28, HINT);
    }

    public CodeMonster(int displayWidth, int displayHeight) {
        super(9, NAME, 28, HINT, displayWidth, displayHeight);
    }

    @Override
    public String formatDisplayText(Challenge raw) {
        return raw == null || raw.getDisplayText() == null ? "" : raw.getDisplayText();
    }
}

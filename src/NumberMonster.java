/** Stage 4: numbers displayed as digits, typed out as English words. */
public class NumberMonster extends Monstre {

    private static final String NAME = "Number Serpent";
    private static final String HINT =
            "Stage 4: The monster shows a number — type it out in English words (e.g. 1 -> one)!";

    public NumberMonster() {
        super(4, NAME, 20, HINT);
    }

    public NumberMonster(int displayWidth, int displayHeight) {
        super(4, NAME, 20, HINT, displayWidth, displayHeight);
    }

    @Override
    public String formatDisplayText(Challenge raw) {
        return raw == null || raw.getDisplayText() == null ? "" : raw.getDisplayText();
    }
}

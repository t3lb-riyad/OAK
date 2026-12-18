/** Stage 2: longer English words under an 18-second timer. */
public class LongWordMonster extends Monstre {

    private static final String NAME = "Frost Golem";
    private static final String HINT =
            "Stage 2: Longer English words ahead! Stay focused and type fast!";

    public LongWordMonster() {
        super(2, NAME, 18, HINT);
    }

    public LongWordMonster(int displayWidth, int displayHeight) {
        super(2, NAME, 18, HINT, displayWidth, displayHeight);
    }

    @Override
    public String formatDisplayText(Challenge raw) {
        return raw == null || raw.getDisplayText() == null ? "" : raw.getDisplayText();
    }
}

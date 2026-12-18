/** Stage 1: short English words under a 15-second timer. */
public class ShortWordMonster extends Monstre {

    private static final String NAME = "Campus Minotaur";
    private static final String HINT =
            "Stage 1: Type the short English word accurately before time runs out, then press Enter!";

    public ShortWordMonster() {
        super(1, NAME, 15, HINT);
    }

    public ShortWordMonster(int displayWidth, int displayHeight) {
        super(1, NAME, 15, HINT, displayWidth, displayHeight);
    }

    @Override
    public String formatDisplayText(Challenge raw) {
        return raw == null || raw.getDisplayText() == null ? "" : raw.getDisplayText();
    }
}

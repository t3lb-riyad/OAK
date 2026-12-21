/** Stage 5: alters an early letter late in the round; arrow keys repair it. */
public class SaboteurMonster extends Monstre {

    private static final String NAME = "Trickster Cauldron";
    private static final String TITLE = "LEVEL 05 — Letter Trap";
    private static final String SUBTITLE = "Changing Words";
    private static final String HINT =
            "Beware! The monster will change the letters of a word after you type it. Stay alert and don't let it trick you!!";

    public SaboteurMonster() {
        super(5, NAME, 24, HINT);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
    }

    public SaboteurMonster(int displayWidth, int displayHeight) {
        super(5, NAME, 24, HINT, displayWidth, displayHeight);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
    }

    @Override
    public boolean usesSabotage() {
        return true;
    }

    @Override
    public String formatDisplayText(Challenge raw) {
        return raw == null || raw.getDisplayText() == null ? "" : raw.getDisplayText();
    }
}

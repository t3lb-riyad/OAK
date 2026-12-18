/** Stage 5: alters an early letter late in the round; arrow keys repair it. */
public class SaboteurMonster extends Monstre {

    private static final String NAME = "Trickster Cauldron";
    private static final String HINT =
            "Stage 5: Watch out! When you near the end of the word, the monster alters an early letter. "
                    + "Use Left/Right arrow keys to fix it!";

    public SaboteurMonster() {
        super(5, NAME, 24, HINT);
    }

    public SaboteurMonster(int displayWidth, int displayHeight) {
        super(5, NAME, 24, HINT, displayWidth, displayHeight);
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

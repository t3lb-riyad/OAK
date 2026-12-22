/** Stage 6: the word is shown first, then partially masked after 2.5 seconds. */
public class MemoryHideMonster extends Monstre {

    private static final String NAME = "Shadow Angler";
    private static final String TITLE = "LEVEL 06 — Memory Test";
    private static final String SUBTITLE = "Remember";
    private static final String HINT =
            "Watch closely! The monster will reveal a word, then make some of its letters disappear. Memorize the word and type it correctly before time runs out!";

    public MemoryHideMonster() {
        super(6, NAME, 20, HINT);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
        setFlipHorizontal(true);
    }

    public MemoryHideMonster(int displayWidth, int displayHeight) {
        super(6, NAME, 20, HINT, displayWidth, displayHeight);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
        setFlipHorizontal(true);
    }

    @Override
    public boolean usesMemoryMask() {
        return true;
    }

    @Override
    public int getMaskDelayMs() {
        return 2500;
    }

    @Override
    public String formatDisplayText(Challenge raw) {
        return raw == null || raw.getDisplayText() == null ? "" : raw.getDisplayText();
    }
}

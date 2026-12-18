/** Stage 6: the word is shown first, then partially masked after 2.5 seconds. */
public class MemoryHideMonster extends Monstre {

    private static final String NAME = "Shadow Angler";
    private static final String HINT =
            "Stage 6: Memorize the word quickly! After 2.5 seconds, random letters will be hidden with *!";

    public MemoryHideMonster() {
        super(6, NAME, 20, HINT);
    }

    public MemoryHideMonster(int displayWidth, int displayHeight) {
        super(6, NAME, 20, HINT, displayWidth, displayHeight);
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

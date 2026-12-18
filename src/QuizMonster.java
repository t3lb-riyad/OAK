/** Stage 3: knowledge questions; the answer must be typed in. */
public class QuizMonster extends Monstre {

    private static final String NAME = "Quiz Chimera";
    private static final String HINT =
            "Stage 3: Read the monster's question carefully and type the correct answer!";

    public QuizMonster() {
        super(3, NAME, 22, HINT);
    }

    public QuizMonster(int displayWidth, int displayHeight) {
        super(3, NAME, 22, HINT, displayWidth, displayHeight);
    }

    @Override
    public String formatDisplayText(Challenge raw) {
        return raw == null || raw.getDisplayText() == null ? "" : raw.getDisplayText();
    }
}

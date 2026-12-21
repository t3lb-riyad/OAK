/** Stage 3: knowledge questions; the answer must be typed in. */
public class QuizMonster extends Monstre {

    private static final String NAME = "Quiz Chimera";
    private static final String TITLE = "LEVEL 03 — Monster's Quiz";
    private static final String SUBTITLE = "Quick Answers";
    private static final String HINT =
            "Your mission is to answer the monster's questions by typing one word for each answer. Think fast!!";

    public QuizMonster() {
        super(3, NAME, 22, HINT);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
    }

    public QuizMonster(int displayWidth, int displayHeight) {
        super(3, NAME, 22, HINT, displayWidth, displayHeight);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
    }

    @Override
    public String formatDisplayText(Challenge raw) {
        return raw == null || raw.getDisplayText() == null ? "" : raw.getDisplayText();
    }
}

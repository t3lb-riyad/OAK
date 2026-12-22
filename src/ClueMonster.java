/** Stage 7: only the first, last and every third letter remain visible. */
public class ClueMonster extends Monstre {

    private static final String NAME = "Azure Specter";
    private static final String TITLE = "LEVEL 07 — Hidden Words";
    private static final String SUBTITLE = "Predict";
    private static final String HINT =
            "The monster will give you only a few letters! Use them to figure out the complete word and type your answer before time runs out. Think carefully!";

    public ClueMonster() {
        super(7, NAME, 22, HINT);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
        setFlipHorizontal(true);
    }

    public ClueMonster(int displayWidth, int displayHeight) {
        super(7, NAME, 22, HINT, displayWidth, displayHeight);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
        setFlipHorizontal(true);
    }

    @Override
    public String formatDisplayText(Challenge raw) {
        if (raw == null || raw.getDisplayText() == null || raw.getDisplayText().isEmpty()) {
            return "";
        }
        String text = raw.getDisplayText();
        StringBuilder result = new StringBuilder();
        int i = 0;
        boolean firstWord = true;
        while (i < text.length()) {
            if (Character.isWhitespace(text.charAt(i))) {
                while (i < text.length() && Character.isWhitespace(text.charAt(i))) {
                    i++;
                }
                if (i < text.length()) {
                    result.append(' ');
                }
                continue;
            }
            int start = i;
            while (i < text.length() && !Character.isWhitespace(text.charAt(i))) {
                i++;
            }
            if (!firstWord) {
                result.append(' ');
            }
            firstWord = false;
            appendClueWord(result, text.substring(start, i));
        }
        return result.toString();
    }

    private void appendClueWord(StringBuilder result, String word) {
        int wordLen = word.length();
        for (int index = 0; index < wordLen; index++) {
            if (index > 0) {
                result.append(' ');
            }
            char ch = word.charAt(index);
            boolean visible = wordLen == 1
                    || (wordLen == 2 && index == 0)
                    || (wordLen >= 3 && (index == 0 || index == wordLen - 1 || index % 3 == 0));
            result.append(visible || !Character.isLetter(ch) ? ch : '_');
        }
    }
}

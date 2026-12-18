/**
 * A single typing challenge: the text shown to the player and the exact text
 * they must type. The sabotaged flag is reserved for the special mechanics of
 * later stages (Stage 5/10) and is copied defensively everywhere.
 */
public class Challenge {

    private String displayText;
    private String answer;
    private boolean sabotaged;

    public Challenge(String displayText, String answer) {
        this(displayText, answer, false);
    }

    public Challenge(String displayText, String answer, boolean sabotaged) {
        this.displayText = displayText == null ? "" : displayText;
        this.answer = answer == null ? "" : answer;
        this.sabotaged = sabotaged;
    }

    public Challenge(Challenge other) {
        if (other == null) {
            this.displayText = "";
            this.answer = "";
            this.sabotaged = false;
        } else {
            this.displayText = other.displayText;
            this.answer = other.answer;
            this.sabotaged = other.sabotaged;
        }
    }

    public String getDisplayText() {
        return displayText;
    }

    public void setDisplayText(String displayText) {
        this.displayText = displayText == null ? "" : displayText;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer == null ? "" : answer;
    }

    public boolean isSabotaged() {
        return sabotaged;
    }

    public void setSabotaged(boolean sabotaged) {
        this.sabotaged = sabotaged;
    }
}

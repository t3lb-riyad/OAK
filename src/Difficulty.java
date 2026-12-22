/** Difficulty presets with round-time penalties and score multipliers. */
public enum Difficulty {

    EASY("Easy", 0, 1.0),
    NORMAL("Normal", 5, 1.25),
    HARD("Hard", 12, 1.5);

    private final String label;
    private final int timePenaltySeconds;
    private final double scoreMultiplier;

    Difficulty(String label, int timePenaltySeconds, double scoreMultiplier) {
        this.label = label;
        this.timePenaltySeconds = timePenaltySeconds;
        this.scoreMultiplier = scoreMultiplier;
    }

    public String getLabel() {
        return label;
    }

    public int getTimePenaltySeconds() {
        return timePenaltySeconds;
    }

    public double getScoreMultiplier() {
        return scoreMultiplier;
    }

    /** Null-safe, trimmed, case-insensitive lookup that defaults to EASY. */
    public static Difficulty fromString(String value) {
        if (value == null) {
            return EASY;
        }
        String cleaned = value.trim();
        if (cleaned.isEmpty()) {
            return EASY;
        }
        for (Difficulty candidate : values()) {
            if (candidate.name().equalsIgnoreCase(cleaned)
                    || candidate.label.equalsIgnoreCase(cleaned)) {
                return candidate;
            }
        }
        return EASY;
    }

    /** Applies this preset's penalty with a safe lower bound. */
    public int applyToTime(int easySeconds) {
        return Math.max(3, easySeconds - timePenaltySeconds);
    }
}

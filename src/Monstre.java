import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Abstract base class for every stage monster.
 * Owns stage identity, artwork paths, timing and the shared answer-validation
 * and special-mechanic helpers used by concrete monsters.
 */
public abstract class Monstre {

    private int stageNumber;
    private String name;
    private String imageFile;
    private String backgroundFile;
    private int baseTimeSeconds;
    private String professorHint;
    private String levelTitle = "";
    private String levelSubtitle = "";
    private int displayWidth = 260;
    private int displayHeight = 260;

    private String imagePrefix = "monster1";
    private String projectileFile = "monster1_item.png";
    private EtatPersonnage state = EtatPersonnage.IDLE;
    private boolean flipHorizontal = false;

    private final Random random = new Random();

    public Monstre(int stageNumber, String name, int baseTimeSeconds, String professorHint) {
        this(stageNumber, name, baseTimeSeconds, professorHint, 260, 260);
    }

    public Monstre(int stageNumber, String name, int baseTimeSeconds, String professorHint,
                   int displayWidth, int displayHeight) {
        setStageNumber(stageNumber);
        setName(name);
        setBaseTimeSeconds(baseTimeSeconds);
        setProfessorHint(professorHint);
        this.imageFile = this.imagePrefix + "_idle_1.png";
        this.backgroundFile = "bg_stage_" + this.stageNumber + ".jpg";
        setDisplayWidth(displayWidth);
        setDisplayHeight(displayHeight);
    }

    /** Turns a raw challenge into the text this monster shows on screen. */
    public abstract String formatDisplayText(Challenge raw);

    public int getStageNumber() {
        return stageNumber;
    }

    /** Changing the stage also refreshes the derived artwork file names. */
    public void setStageNumber(int stageNumber) {
        this.stageNumber = stageNumber;
        this.imagePrefix = "monster" + stageNumber;
        this.projectileFile = this.imagePrefix + "_item.png";
        this.imageFile = this.imagePrefix + "_idle_1.png";
        this.backgroundFile = "bg_stage_" + this.stageNumber + ".jpg";
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name == null ? "" : name;
    }

    public String getImageFile() {
        return imageFile;
    }

    public void setImageFile(String imageFile) {
        this.imageFile = imageFile == null ? "" : imageFile;
    }

    public String getImagePrefix() {
        return imagePrefix;
    }

    public void setImagePrefix(String imagePrefix) {
        this.imagePrefix = imagePrefix == null ? "" : imagePrefix;
    }

    public String getProjectileFile() {
        return projectileFile;
    }

    public void setProjectileFile(String projectileFile) {
        this.projectileFile = projectileFile == null ? "" : projectileFile;
    }

    public EtatPersonnage getState() {
        return state;
    }

    public void setState(EtatPersonnage state) {
        this.state = state == null ? EtatPersonnage.IDLE : state;
    }

    public boolean isFlipHorizontal() {
        return flipHorizontal;
    }

    public void setFlipHorizontal(boolean flipHorizontal) {
        this.flipHorizontal = flipHorizontal;
    }

    public void resetState() {
        this.state = EtatPersonnage.IDLE;
    }

    /** Legacy single-sprite filename, kept only as a graceful transition fallback. */
    public String getLegacyImageFile() {
        return "monster_" + stageNumber + ".png";
    }

    /** Resolves the sprite filename for the current state and frame indices. */
    public String getFrameFilename(int idleFrame, int attackFrame) {
        switch (this.state) {
            case ATTACK:
                return this.imagePrefix + "_attack_"
                        + (Math.abs(attackFrame % 2) == 0 ? 1 : 2) + ".png";
            case HURT:
                return this.imagePrefix + "_hurt.png";
            case DEFEAT:
                return this.imagePrefix + "_defeat.png";
            case IDLE:
            default:
                return this.imagePrefix + "_idle_"
                        + (Math.abs(idleFrame % 2) == 0 ? 1 : 2) + ".png";
        }
    }

    public String getBackgroundFile() {
        return backgroundFile;
    }

    public void setBackgroundFile(String backgroundFile) {
        this.backgroundFile = backgroundFile == null ? "" : backgroundFile;
    }

    public int getBaseTimeSeconds() {
        return baseTimeSeconds;
    }

    public void setBaseTimeSeconds(int baseTimeSeconds) {
        this.baseTimeSeconds = baseTimeSeconds;
    }

    public String getProfessorHint() {
        return professorHint;
    }

    public void setProfessorHint(String professorHint) {
        this.professorHint = professorHint == null ? "" : professorHint;
    }

    public String getLevelTitle() {
        return levelTitle;
    }

    public void setLevelTitle(String levelTitle) {
        this.levelTitle = levelTitle == null ? "" : levelTitle;
    }

    public String getLevelSubtitle() {
        return levelSubtitle;
    }

    public void setLevelSubtitle(String levelSubtitle) {
        this.levelSubtitle = levelSubtitle == null ? "" : levelSubtitle;
    }

    public int getDisplayWidth() {
        return displayWidth;
    }

    public void setDisplayWidth(int displayWidth) {
        this.displayWidth = displayWidth;
    }

    public int getDisplayHeight() {
        return displayHeight;
    }

    public void setDisplayHeight(int displayHeight) {
        this.displayHeight = displayHeight;
    }

    /** Case-insensitive comparison after trimming both sides. */
    public boolean validateAnswer(String userInput, Challenge raw) {
        if (userInput == null || raw == null || raw.getAnswer() == null) {
            return false;
        }
        return userInput.trim().equalsIgnoreCase(raw.getAnswer().trim());
    }

    public boolean usesMemoryMask() {
        return false;
    }

    public int getMaskDelayMs() {
        return 2500;
    }

    public double getMaskRatio() {
        return 0.45;
    }

    public boolean usesSabotage() {
        return false;
    }

    public double getSabotageTriggerRatio() {
        return 0.60;
    }

    /** Masks a portion of the non-whitespace characters, keeping spaces visible. */
    public String applyMemoryMask(String original) {
        if (original == null) {
            return "";
        }
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < original.length(); i++) {
            if (!Character.isWhitespace(original.charAt(i))) {
                indices.add(i);
            }
        }
        if (indices.size() < 2) {
            return original;
        }

        Collections.shuffle(indices, random);
        int maskCount = Math.max(1, (int) Math.round(indices.size() * getMaskRatio()));
        if (maskCount > indices.size() - 1) {
            maskCount = indices.size() - 1;
        }

        char[] characters = original.toCharArray();
        for (int i = 0; i < maskCount; i++) {
            characters[indices.get(i)] = '*';
        }
        return new String(characters);
    }

    /** Changes exactly one letter, preferably in the first half of the target. */
    public String applySabotage(String currentTarget) {
        if (currentTarget == null || currentTarget.isEmpty()) {
            return "";
        }

        List<Integer> candidates = new ArrayList<>();
        int halfEnd = Math.max(1, currentTarget.length() / 2);
        for (int i = 0; i < halfEnd; i++) {
            if (Character.isLetter(currentTarget.charAt(i))) {
                candidates.add(i);
            }
        }
        if (candidates.isEmpty()) {
            for (int i = 0; i < currentTarget.length(); i++) {
                if (Character.isLetter(currentTarget.charAt(i))) {
                    candidates.add(i);
                }
            }
        }
        if (candidates.isEmpty()) {
            return currentTarget;
        }

        int index = candidates.get(random.nextInt(candidates.size()));
        char oldChar = currentTarget.charAt(index);
        char lowerOld = Character.toLowerCase(oldChar);
        char replacement;
        do {
            replacement = (char) ('a' + random.nextInt(26));
        } while (replacement == lowerOld);
        if (Character.isUpperCase(oldChar)) {
            replacement = Character.toUpperCase(replacement);
        }

        char[] characters = currentTarget.toCharArray();
        characters[index] = replacement;
        return new String(characters);
    }
}

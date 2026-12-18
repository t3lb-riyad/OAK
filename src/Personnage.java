/**
 * Abstract base class for every playable hero.
 * Encapsulates identity, assets, health, per-round bonus time and combat state;
 * concrete subclasses only specialise their skill behaviour.
 */
public abstract class Personnage {

    private String fullName;
    private String shortName;
    private int age;
    private String skillDescription;
    private String portraitFile;
    private String imagePrefix;
    private String weaponFile;
    private String cheatCode;
    private int maxHpSegments = 5;
    private int currentHpSegments = maxHpSegments;
    private int bonusNextRoundTime = 0;
    private EtatPersonnage state = EtatPersonnage.IDLE;

    public Personnage(String fullName, String shortName, int age, String skillDescription,
                      String portraitFile, String imagePrefix, String weaponFile, String cheatCode) {
        this(fullName, shortName, age, skillDescription, portraitFile, imagePrefix,
                weaponFile, cheatCode, 5);
    }

    public Personnage(String fullName, String shortName, int age, String skillDescription,
                      String portraitFile, String imagePrefix, String weaponFile, String cheatCode,
                      int maxHpSegments) {
        setFullName(fullName);
        setShortName(shortName);
        setAge(age);
        setSkillDescription(skillDescription);
        setPortraitFile(portraitFile);
        setImagePrefix(imagePrefix);
        setWeaponFile(weaponFile);
        setCheatCode(cheatCode);
        setMaxHpSegments(maxHpSegments);
        this.currentHpSegments = this.maxHpSegments;
        this.bonusNextRoundTime = 0;
        this.state = EtatPersonnage.IDLE;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName == null ? "" : fullName;
    }

    public String getShortName() {
        return shortName;
    }

    public void setShortName(String shortName) {
        this.shortName = shortName == null ? "" : shortName;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = Math.max(0, age);
    }

    public String getSkillDescription() {
        return skillDescription;
    }

    public void setSkillDescription(String skillDescription) {
        this.skillDescription = skillDescription == null ? "" : skillDescription;
    }

    public String getPortraitFile() {
        return portraitFile;
    }

    public void setPortraitFile(String portraitFile) {
        this.portraitFile = portraitFile == null ? "" : portraitFile;
    }

    public String getImagePrefix() {
        return imagePrefix;
    }

    public void setImagePrefix(String imagePrefix) {
        this.imagePrefix = imagePrefix == null ? "" : imagePrefix;
    }

    public String getWeaponFile() {
        return weaponFile;
    }

    public void setWeaponFile(String weaponFile) {
        this.weaponFile = weaponFile == null ? "" : weaponFile;
    }

    public String getCheatCode() {
        return cheatCode;
    }

    public void setCheatCode(String cheatCode) {
        this.cheatCode = cheatCode == null ? "" : cheatCode;
    }

    public int getMaxHpSegments() {
        return maxHpSegments;
    }

    public void setMaxHpSegments(int maxHpSegments) {
        this.maxHpSegments = Math.max(1, maxHpSegments);
        if (this.currentHpSegments > this.maxHpSegments) {
            this.currentHpSegments = this.maxHpSegments;
        }
    }

    public int getCurrentHpSegments() {
        return currentHpSegments;
    }

    public void setCurrentHpSegments(int currentHpSegments) {
        this.currentHpSegments = Math.max(0, Math.min(this.maxHpSegments, currentHpSegments));
    }

    public int getBonusNextRoundTime() {
        return bonusNextRoundTime;
    }

    public void setBonusNextRoundTime(int bonusNextRoundTime) {
        this.bonusNextRoundTime = Math.max(0, bonusNextRoundTime);
    }

    public EtatPersonnage getState() {
        return state;
    }

    public void setState(EtatPersonnage state) {
        this.state = state == null ? EtatPersonnage.IDLE : state;
    }

    public void takeDamage(int segments) {
        int damage = Math.max(0, segments);
        this.currentHpSegments = Math.max(0, this.currentHpSegments - damage);
        this.state = this.currentHpSegments == 0 ? EtatPersonnage.DEFEAT : EtatPersonnage.HURT;
    }

    public void heal(int segments) {
        int amount = Math.max(0, segments);
        this.currentHpSegments = Math.min(this.maxHpSegments, this.currentHpSegments + amount);
    }

    public void resetForStage() {
        this.currentHpSegments = this.maxHpSegments;
        this.bonusNextRoundTime = 0;
        this.state = EtatPersonnage.IDLE;
    }

    public boolean isDefeated() {
        return this.currentHpSegments <= 0;
    }

    /** Resolves the correct sprite name for the current state and frame index. */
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

    /** Display name of the hero's weapon; implemented by each concrete hero. */
    public abstract String getWeaponName();

    /** Extra base seconds at the beginning of a round. */
    public int getBaseTimeBonus() {
        return 0;
    }

    /** Number of rounds required to clear a stage. */
    public int getRequiredRounds() {
        return 10;
    }

    /** Hook called after a correct answer; default behaviour is no bonus. */
    public void onCorrectAnswer() {
        // Base heroes have no special reaction; subclasses override this hook.
    }

    /** Takes the accumulated bonus and resets it for the next round. */
    public int consumeNextRoundBonusTime() {
        int captured = this.bonusNextRoundTime;
        this.bonusNextRoundTime = 0;
        return captured;
    }

    public boolean matchesCheatCode(String input) {
        if (input == null || this.cheatCode.trim().isEmpty()) {
            return false;
        }
        return input.trim().equalsIgnoreCase(this.cheatCode.trim());
    }

    @Override
    public String toString() {
        return this.shortName + " (" + this.fullName + "), " + this.maxHpSegments + " HP, "
                + this.state;
    }
}

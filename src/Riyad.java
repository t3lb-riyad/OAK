/** Riyad: gains +3 seconds on the next round for every correct answer. */
public class Riyad extends Personnage {

    private static final String FULL_NAME = "Mallek Mohammed Riyad";
    private static final String SHORT_NAME = "Riyad";
    private static final String SKILL = "Adds +3 seconds to the next round after each correct answer.";
    private static final String PORTRAIT = "char_riyad.png";
    private static final String PREFIX = "char_riyad";
    private static final String WEAPON_IMAGE = "weapon_riyad.png";
    private static final String CHEAT = "rtb";

    public Riyad() {
        super(FULL_NAME, SHORT_NAME, 19, SKILL, PORTRAIT, PREFIX, WEAPON_IMAGE, CHEAT);
    }

    public Riyad(int maxHpSegments) {
        super(FULL_NAME, SHORT_NAME, 19, SKILL, PORTRAIT, PREFIX, WEAPON_IMAGE, CHEAT, maxHpSegments);
    }

    @Override
    public String getWeaponName() {
        return "Red Brick";
    }

    @Override
    public void onCorrectAnswer() {
        setBonusNextRoundTime(3);
    }
}

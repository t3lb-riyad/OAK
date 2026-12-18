/** Meriem: clears a stage in 9 rounds instead of 10. */
public class Meriem extends Personnage {

    private static final String FULL_NAME = "Hadjij Meriem";
    private static final String SHORT_NAME = "Meriem";
    private static final String SKILL = "Skips 1 round per stage (9 rounds instead of 10).";
    private static final String PORTRAIT = "char_meriem.png";
    private static final String PREFIX = "char_meriem";
    // weapon_meriem.png is the tennis ball launched by Meriem's tennis racket.
    private static final String WEAPON_IMAGE = "weapon_meriem.png";
    private static final String CHEAT = "mrm";

    public Meriem() {
        super(FULL_NAME, SHORT_NAME, 19, SKILL, PORTRAIT, PREFIX, WEAPON_IMAGE, CHEAT);
    }

    public Meriem(int maxHpSegments) {
        super(FULL_NAME, SHORT_NAME, 19, SKILL, PORTRAIT, PREFIX, WEAPON_IMAGE, CHEAT, maxHpSegments);
    }

    @Override
    public String getWeaponName() {
        return "Tennis Racket & Ball";
    }

    @Override
    public int getRequiredRounds() {
        return 9;
    }
}

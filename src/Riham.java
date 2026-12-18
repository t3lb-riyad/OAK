/** Riham: starts every round with 5 extra base seconds. */
public class Riham extends Personnage {

    private static final String FULL_NAME = "Krim Riham";
    private static final String SHORT_NAME = "Riham";
    private static final String SKILL = "Starts every round with +5 seconds more base time.";
    private static final String PORTRAIT = "char_riham.png";
    private static final String PREFIX = "char_riham";
    private static final String WEAPON_IMAGE = "weapon_riham.png";
    private static final String CHEAT = "rhm";

    public Riham() {
        super(FULL_NAME, SHORT_NAME, 18, SKILL, PORTRAIT, PREFIX, WEAPON_IMAGE, CHEAT);
    }

    public Riham(int maxHpSegments) {
        super(FULL_NAME, SHORT_NAME, 18, SKILL, PORTRAIT, PREFIX, WEAPON_IMAGE, CHEAT, maxHpSegments);
    }

    @Override
    public String getWeaponName() {
        return "Sword";
    }

    @Override
    public int getBaseTimeBonus() {
        return 5;
    }
}

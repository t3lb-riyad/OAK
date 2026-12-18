/** Utility factory that creates the concrete monster for a requested stage. */
public final class MonsterFactory {

    public static final int TOTAL_STAGES = 10;

    private MonsterFactory() {
        // Utility class: no instances.
    }

    public static Monstre createMonster(int stageNumber) {
        switch (stageNumber) {
            case 1:
                return new ShortWordMonster();
            case 2:
                return new LongWordMonster();
            case 3:
                return new QuizMonster();
            case 4:
                return new NumberMonster();
            case 5:
                return new SaboteurMonster();
            case 6:
                return new MemoryHideMonster();
            case 7:
                return new ClueMonster();
            case 8:
                return new AnagramMonster();
            case 9:
                return new CodeMonster();
            case 10:
                return new BossMonster();
            default:
                throw new IllegalArgumentException("Invalid stage number: " + stageNumber);
        }
    }
}

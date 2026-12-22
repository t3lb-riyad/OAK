import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Stage 8: each word's letters are scrambled while spaces and punctuation stay put. */
public class AnagramMonster extends Monstre {

    private static final int MAX_SHUFFLE_ATTEMPTS = 25;
    private static final String NAME = "Jester Chaos";
    private static final String TITLE = "LEVEL 08 — Letter Chaos";
    private static final String SUBTITLE = "Rearrange";
    private static final String HINT =
            "The monster has scrambled the letters of real words! Rearrange them into the correct order and type the word before time runs out. Can you solve the chaos?";

    private final Random random = new Random();

    public AnagramMonster() {
        super(8, NAME, 22, HINT);
        setLevelTitle(TITLE);
        setLevelSubtitle(SUBTITLE);
        setFlipHorizontal(true);
    }

    public AnagramMonster(int displayWidth, int displayHeight) {
        super(8, NAME, 22, HINT, displayWidth, displayHeight);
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
        while (i < text.length()) {
            if (Character.isWhitespace(text.charAt(i))) {
                result.append(text.charAt(i));
                i++;
                continue;
            }
            int start = i;
            while (i < text.length() && !Character.isWhitespace(text.charAt(i))) {
                i++;
            }
            result.append(scrambleToken(text.substring(start, i)));
        }
        return result.toString();
    }

    /** Scrambles only the letter positions of a token, leaving punctuation in place. */
    private String scrambleToken(String token) {
        List<Integer> letterIndices = new ArrayList<>();
        StringBuilder letters = new StringBuilder();
        for (int i = 0; i < token.length(); i++) {
            if (Character.isLetter(token.charAt(i))) {
                letterIndices.add(i);
                letters.append(token.charAt(i));
            }
        }
        if (letterIndices.size() < 2) {
            return token;
        }
        String scrambled = scrambleWord(letters.toString());
        char[] characters = token.toCharArray();
        for (int i = 0; i < letterIndices.size(); i++) {
            characters[letterIndices.get(i)] = scrambled.charAt(i);
        }
        return new String(characters);
    }

    /** Returns a rearranged word that is never equal (ignoring case) to the input. */
    private String scrambleWord(String word) {
        if (word == null || word.length() < 2) {
            return word == null ? "" : word;
        }
        Set<Character> distinct = new HashSet<>();
        for (int i = 0; i < word.length(); i++) {
            distinct.add(Character.toLowerCase(word.charAt(i)));
        }
        if (distinct.size() < 2) {
            return word;
        }

        char[] characters = word.toCharArray();
        for (int attempt = 0; attempt < MAX_SHUFFLE_ATTEMPTS; attempt++) {
            for (int i = characters.length - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                char temp = characters[i];
                characters[i] = characters[j];
                characters[j] = temp;
            }
            String candidate = new String(characters);
            if (!candidate.equalsIgnoreCase(word)) {
                return candidate;
            }
        }
        return swapFirstDifferingPair(word);
    }

    /** Deterministic fallback: swaps the first two letters that differ case-insensitively. */
    private String swapFirstDifferingPair(String word) {
        char[] characters = word.toCharArray();
        for (int i = 0; i < characters.length; i++) {
            for (int j = i + 1; j < characters.length; j++) {
                if (Character.toLowerCase(characters[i]) != Character.toLowerCase(characters[j])) {
                    char temp = characters[i];
                    characters[i] = characters[j];
                    characters[j] = temp;
                    return new String(characters);
                }
            }
        }
        return word;
    }
}

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads typing challenges from assets/data/stage_N.txt (UTF-8).
 * Stages 3 and 4 use "display|answer"; all other stages are one challenge
 * per line. Stage 9 code syntax (including '=' characters) is kept intact:
 * no stage other than 3 and 4 is ever split on a separator.
 */
public class DataManager {

    private static final String DATA_DIR = "assets/data";
    private static final int STAGE_COUNT = 10;
    private static final int FALLBACK_SIZE = 15;

    private final Map<Integer, List<Challenge>> stageCache = new HashMap<>();

    /** Returns up to count deep-copied challenges, shuffled, with no duplicates. */
    public List<Challenge> getRandomChallenges(int stageNumber, int count) {
        List<Challenge> result = new ArrayList<>();
        if (count <= 0 || stageNumber < 1 || stageNumber > STAGE_COUNT) {
            return result;
        }
        List<Challenge> source = getStageChallenges(stageNumber);
        if (source.isEmpty()) {
            return result;
        }
        List<Challenge> shuffled = new ArrayList<>(source);
        Collections.shuffle(shuffled);
        int limit = Math.min(count, shuffled.size());
        for (int i = 0; i < limit; i++) {
            result.add(new Challenge(shuffled.get(i)));
        }
        return result;
    }

    public int getChallengeCount(int stageNumber) {
        if (stageNumber < 1 || stageNumber > STAGE_COUNT) {
            return 0;
        }
        return getStageChallenges(stageNumber).size();
    }

    public void clearCache() {
        stageCache.clear();
    }

    private List<Challenge> getStageChallenges(int stageNumber) {
        List<Challenge> cached = stageCache.get(stageNumber);
        if (cached != null) {
            return cached;
        }
        List<Challenge> challenges = loadStageFile(stageNumber);
        if (challenges.isEmpty()) {
            challenges = buildFallback(stageNumber);
        }
        stageCache.put(stageNumber, challenges);
        return challenges;
    }

    private List<Challenge> loadStageFile(int stageNumber) {
        List<Challenge> challenges = new ArrayList<>();
        File file = new File(DATA_DIR, "stage_" + stageNumber + ".txt");
        if (!file.isFile()) {
            return challenges;
        }
        try (BufferedReader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                if (firstLine) {
                    firstLine = false;
                    if (!line.isEmpty() && line.charAt(0) == '\uFEFF') {
                        line = line.substring(1);
                    }
                }
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                Challenge challenge = parseLine(trimmed, stageNumber);
                if (challenge != null) {
                    challenges.add(challenge);
                }
            }
        } catch (IOException | RuntimeException e) {
            challenges.clear();
        }
        return challenges;
    }

    private Challenge parseLine(String trimmedLine, int stageNumber) {
        if (stageNumber == 3 || stageNumber == 4) {
            int separator = trimmedLine.indexOf('|');
            if (separator < 0) {
                return new Challenge(trimmedLine, trimmedLine);
            }
            String display = trimmedLine.substring(0, separator).trim();
            String answer = trimmedLine.substring(separator + 1).trim();
            if (display.isEmpty()) {
                display = answer;
            }
            if (answer.isEmpty()) {
                answer = display;
            }
            return new Challenge(display, answer);
        }
        return new Challenge(trimmedLine, trimmedLine);
    }

    private List<Challenge> buildFallback(int stageNumber) {
        String[] raw;
        switch (stageNumber) {
            case 1:
                raw = new String[] {
                    "rar", "exe", "pdf", "zip", "doc", "txt", "java", "png",
                    "jpg", "mp3", "css", "html", "xml", "sql", "csv"
                };
                break;
            case 2:
                raw = new String[] {
                    "matrix", "vscode", "laptop", "kernel", "server", "browser", "python",
                    "android", "wifi", "router", "cloud", "binary", "pixel", "socket", "compiler"
                };
                break;
            case 3:
                raw = new String[] {
                    "Capital of Japan?|TOKYO",
                    "Gas plants absorb?|CARBON",
                    "Hardest natural substance?|DIAMOND",
                    "Largest planet?|JUPITER",
                    "How many hearts does a human have?|ONE",
                    "Color of a clear sky?|BLUE",
                    "Opposite of cold?|HOT",
                    "Days in a week?|SEVEN",
                    "First letter of the alphabet?|A",
                    "Main markup language of the web?|HTML",
                    "Man's best friend?|DOG",
                    "Ocean east of the USA?|ATLANTIC",
                    "Natural satellite of Earth?|MOON",
                    "How many continents?|SEVEN",
                    "Company that created Java?|SUN"
                };
                break;
            case 4:
                raw = new String[] {
                    "1|one", "2|two", "3|three", "4|four", "5|five",
                    "6|six", "7|seven", "8|eight", "9|nine", "10|ten",
                    "11|eleven", "12|twelve", "13|thirteen", "14|fourteen", "15|fifteen"
                };
                break;
            case 5:
                raw = new String[] {
                    "ADVENTURE", "BACKPACK", "SUNSHINE", "KEYBOARD", "MONSTER",
                    "VILLAGE", "FRIENDSHIP", "COURAGE", "MYSTERY", "TEMPLE",
                    "FOREST", "RIVER", "CASTLE", "DRAGON", "WARRIOR"
                };
                break;
            case 6:
                raw = new String[] {
                    "LADDER", "MUSEUM", "MAGNET", "GALLERY", "PICTURE",
                    "PENCIL", "WINDOW", "GARDEN", "STATUE", "BRIDGE",
                    "ISLAND", "CANDLE", "MARKET", "STATION", "PALACE"
                };
                break;
            case 7:
                raw = new String[] {
                    "WALLET", "KANGAROO", "SCISSORS", "UMBRELLA", "ELEPHANT",
                    "BICYCLE", "CAMERA", "GUITAR", "PIZZA", "SOCCER",
                    "RAINBOW", "SANDWICH", "TELESCOPE", "NOTEBOOK", "HARMONY"
                };
                break;
            case 8:
                raw = new String[] {
                    "DRAGON", "GARDEN", "CASTLE", "RAIN", "STORM",
                    "BLAZE", "FLAME", "STONE", "SHIELD", "SWORD",
                    "PHOENIX", "GOBLIN", "KNIGHT", "POTION", "RUINS"
                };
                break;
            case 9:
                raw = new String[] {
                    "printf(\"Hello world\");",
                    "System.out.println(\"OAK\");",
                    "int score = 100;",
                    "for (int i = 0; i < 10; i++)",
                    "if (answer.equals(key))",
                    "while (health > 0)",
                    "String name = \"Riyad\";",
                    "return displayText;",
                    "public class Challenge",
                    "private int totalScore;",
                    "new Challenge(text, answer)",
                    "Math.min(10, stage + 1)",
                    "list.add(challenge);",
                    "System.err.println(error);",
                    "Collections.shuffle(list);"
                };
                break;
            case 10:
                raw = new String[] {
                    "internationalization", "compartmentalization", "telecommunications",
                    "misunderstandings", "characteristically", "unquestionably",
                    "indistinguishable", "incomprehensible", "administratively",
                    "revolutionary", "extraordinary", "establishment",
                    "congratulations", "responsibility", "psychological"
                };
                break;
            default:
                raw = new String[0];
                break;
        }

        List<Challenge> fallback = new ArrayList<>();
        for (String line : raw) {
            Challenge challenge = parseLine(line, stageNumber);
            if (challenge != null) {
                fallback.add(challenge);
            }
        }
        while (fallback.size() < FALLBACK_SIZE) {
            fallback.add(new Challenge("OAK", "OAK"));
        }
        return fallback;
    }
}

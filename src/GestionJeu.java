import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Management system for the "Programme de gestion" requirement.
 * Holds the active player, per-stage best scores and a persistent leaderboard.
 *
 * <p>Save format (UTF-8, project root file {@code new File("scores.txt")}):
 * one entry per line as {@code name|totalScore|unlockedStage|lastHero}.
 * A corrupted line is skipped, reported on stderr and the original file is
 * copied to {@code scores.txt.bak} before any later save overwrites it.
 * The public total is always the sum of {@code bestStageScores.values()};
 * key 0 is reserved for a total imported from an older scores.txt file.</p>
 */
public class GestionJeu {

    /** One persisted player entry; natural order is descending by score. */
    public static class PlayerRecord implements Comparable<PlayerRecord> {

        private String name;
        private int totalScore;
        private int unlockedStage;
        private String lastHero;

        public PlayerRecord() {
            this("Player", 0, 1, "Riyad");
        }

        public PlayerRecord(String name, int totalScore, int unlockedStage, String lastHero) {
            setName(name);
            setTotalScore(totalScore);
            setUnlockedStage(unlockedStage);
            setLastHero(lastHero);
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = sanitizeName(name);
        }

        public int getTotalScore() {
            return totalScore;
        }

        public void setTotalScore(int totalScore) {
            this.totalScore = Math.max(0, totalScore);
        }

        public int getUnlockedStage() {
            return unlockedStage;
        }

        public void setUnlockedStage(int unlockedStage) {
            this.unlockedStage = Math.max(1, Math.min(10, unlockedStage));
        }

        public String getLastHero() {
            return lastHero;
        }

        public void setLastHero(String lastHero) {
            this.lastHero = sanitizeText(lastHero, "");
        }

        @Override
        public int compareTo(PlayerRecord other) {
            if (other == null) {
                return -1;
            }
            int byScore = Integer.compare(other.totalScore, this.totalScore);
            if (byScore != 0) {
                return byScore;
            }
            String a = this.name == null ? "" : this.name;
            String b = other.name == null ? "" : other.name;
            return a.compareToIgnoreCase(b);
        }
    }

    private String playerName = "Player";
    private int unlockedStage = 1;
    private String selectedHeroName = "Riyad";
    private final Map<Integer, Integer> bestStageScores = new HashMap<>();
    private final List<PlayerRecord> leaderboard = new ArrayList<>();
    private final File saveFile = new File("scores.txt");

    public GestionJeu() {
        loadRecords();
    }

    /** Reads scores.txt; corrupted lines are reported and the original is backed up. */
    public void loadRecords() {
        leaderboard.clear();
        if (!saveFile.isFile()) {
            return;
        }
        boolean corrupted = false;
        try (BufferedReader reader = Files.newBufferedReader(saveFile.toPath(), StandardCharsets.UTF_8)) {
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
                String[] parts = trimmed.split("\\|", -1);
                if (parts.length < 3) {
                    corrupted = true;
                    continue;
                }
                String name = sanitizeName(parts[0]);
                if ("Player".equals(name) && sanitizeText(parts[0], "").isEmpty()) {
                    corrupted = true;
                    continue;
                }
                int score;
                int stage;
                try {
                    score = Integer.parseInt(parts[1].trim());
                    stage = Integer.parseInt(parts[2].trim());
                } catch (NumberFormatException e) {
                    corrupted = true;
                    continue;
                }
                if (score < 0 || stage < 1 || stage > 10) {
                    corrupted = true;
                    continue;
                }
                String hero = parts.length >= 4 ? sanitizeText(parts[3], "Riyad") : "Riyad";
                if (hero.isEmpty()) {
                    hero = "Riyad";
                }
                leaderboard.add(new PlayerRecord(name, score, stage, hero));
            }
        } catch (IOException | RuntimeException e) {
            corrupted = true;
            System.err.println("GestionJeu: could not read scores.txt (" + e.getMessage() + ").");
            leaderboard.clear();
        }
        if (corrupted) {
            System.err.println("GestionJeu: scores.txt contains corrupted lines; "
                    + "they were skipped and the original was copied to scores.txt.bak.");
            backupCorruptedFile();
        }
    }

    private void backupCorruptedFile() {
        try {
            File backup = new File("scores.txt.bak");
            Files.copy(saveFile.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            System.err.println("GestionJeu: could not back up scores.txt (" + e.getMessage() + ").");
        }
    }

    /** Persists all records, merging duplicates case-insensitively. */
    public void saveRecords() {
        Map<String, PlayerRecord> merged = new LinkedHashMap<>();
        for (PlayerRecord record : leaderboard) {
            if (record != null) {
                mergeRecord(merged, record);
            }
        }
        mergeRecord(merged, new PlayerRecord(playerName, getTotalScore(), unlockedStage, selectedHeroName));

        leaderboard.clear();
        leaderboard.addAll(merged.values());

        try (BufferedWriter writer = Files.newBufferedWriter(saveFile.toPath(), StandardCharsets.UTF_8)) {
            for (PlayerRecord record : leaderboard) {
                writer.write(record.getName());
                writer.write('|');
                writer.write(String.valueOf(record.getTotalScore()));
                writer.write('|');
                writer.write(String.valueOf(record.getUnlockedStage()));
                writer.write('|');
                writer.write(record.getLastHero());
                writer.newLine();
            }
        } catch (IOException | RuntimeException e) {
            // Saving is optional; the game must keep running.
        }
    }

    /** Stores the new stage best; the public total is derived from those bests. */
    public void recordStageClear(int stageNumber, int earnedScore) {
        int stage = Math.max(1, Math.min(10, stageNumber));
        int score = Math.max(0, earnedScore);

        int previousBest = bestStageScores.getOrDefault(stage, 0);
        bestStageScores.put(stage, Math.max(previousBest, score));

        if (stage >= unlockedStage) {
            unlockedStage = Math.min(10, stage + 1);
        }
        saveRecords();
    }

    /** Cheat clears unlock the next stage but never add score or leaderboard points. */
    public void recordCheatStageClear(int stageNumber) {
        int stage = Math.max(1, Math.min(10, stageNumber));
        unlockedStage = Math.max(unlockedStage, Math.min(10, stage + 1));
        saveRecords();
    }

    /** Defensive, deep-copied, score-descending snapshot. */
    public List<PlayerRecord> getLeaderboard() {
        List<PlayerRecord> snapshot = new ArrayList<>();
        for (PlayerRecord record : leaderboard) {
            snapshot.add(new PlayerRecord(record.getName(), record.getTotalScore(),
                    record.getUnlockedStage(), record.getLastHero()));
        }
        Collections.sort(snapshot);
        return snapshot;
    }

    /** Selects an existing player, or starts a fresh one named "Player" when empty. */
    public void selectOrCreatePlayer(String name) {
        playerName = sanitizeName(name);
        bestStageScores.clear();

        PlayerRecord found = null;
        for (PlayerRecord record : leaderboard) {
            if (record != null && record.getName().equalsIgnoreCase(playerName)) {
                found = record;
                break;
            }
        }
        if (found == null) {
            unlockedStage = 1;
            return;
        }
        setTotalScore(found.getTotalScore());
        unlockedStage = found.getUnlockedStage();
        if (!found.getLastHero().isEmpty()) {
            selectedHeroName = found.getLastHero();
        }
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = sanitizeName(playerName);
    }

    public int getUnlockedStage() {
        return unlockedStage;
    }

    public void setUnlockedStage(int unlockedStage) {
        this.unlockedStage = Math.max(1, Math.min(10, unlockedStage));
    }

    /** Public total is always the sum of the stored per-stage bests. */
    public int getTotalScore() {
        int sum = 0;
        for (int score : bestStageScores.values()) {
            sum += Math.max(0, score);
        }
        return sum;
    }

    /** Imports a legacy scores.txt total as stage 0 so the sum contract holds. */
    public void setTotalScore(int totalScore) {
        bestStageScores.put(0, Math.max(0, totalScore));
    }

    public String getSelectedHeroName() {
        return selectedHeroName;
    }

    public void setSelectedHeroName(String selectedHeroName) {
        this.selectedHeroName = sanitizeText(selectedHeroName, "Riyad");
    }

    public Map<Integer, Integer> getBestStageScores() {
        return new HashMap<>(bestStageScores);
    }

    public void setBestStageScores(Map<Integer, Integer> bestStageScores) {
        this.bestStageScores.clear();
        if (bestStageScores == null) {
            return;
        }
        for (Map.Entry<Integer, Integer> entry : bestStageScores.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }
            int stage = Math.max(0, Math.min(10, entry.getKey()));
            int score = entry.getValue() == null ? 0 : Math.max(0, entry.getValue());
            this.bestStageScores.put(stage, score);
        }
    }

    public File getSaveFile() {
        return saveFile;
    }

    private static String sanitizeName(String raw) {
        return sanitizeText(raw, "Player");
    }

    private static String sanitizeText(String raw, String fallback) {
        if (raw == null) {
            return fallback;
        }
        String cleaned = raw.replace("|", "")
                .replace("\r", "")
                .replace("\n", "")
                .trim()
                .replaceAll("\\s+", " ");
        return cleaned.isEmpty() ? fallback : cleaned;
    }

    private void mergeRecord(Map<String, PlayerRecord> merged, PlayerRecord incoming) {
        String key = incoming.getName().toLowerCase(Locale.ROOT);
        PlayerRecord existing = merged.get(key);
        if (existing == null) {
            merged.put(key, new PlayerRecord(incoming.getName(), incoming.getTotalScore(),
                    incoming.getUnlockedStage(), incoming.getLastHero()));
            return;
        }
        String hero = incoming.getLastHero().isEmpty() ? existing.getLastHero() : incoming.getLastHero();
        merged.put(key, new PlayerRecord(existing.getName(),
                Math.max(existing.getTotalScore(), incoming.getTotalScore()),
                Math.max(existing.getUnlockedStage(), incoming.getUnlockedStage()),
                hero));
    }
}

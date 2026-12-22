import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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
 * The public total is the sum of {@code bestStageScores.values()}; key 0 is
 * reserved for an aggregate imported from an older scores.txt file. Migration
 * rule: if {@code bestStageScores} contains real stage keys 1..10, remove key 0
 * so {@code totalScore = sum of bestStageScores.values()} strictly; if a player
 * only has legacy key 0 and no stage clears yet, preserve it as their floor
 * until they beat it or clear stages, never double-counting on reselect.</p>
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
    public static final int MAX_NAME_LENGTH = 24;

    private final Map<Integer, Integer> bestStageScores = new HashMap<>();
    private final Map<String, Map<Integer, Integer>> stageScoresByPlayer = new HashMap<>();
    private String activePlayerKey = null;
    private final List<PlayerRecord> leaderboard = new ArrayList<>();
    private final File saveFile = new File("scores.txt");
    private final File settingsFile = new File("settings.txt");
    private Difficulty difficulty = Difficulty.EASY;
    private float musicVolume = 0.5f;
    private float sfxVolume = 0.7f;

    public GestionJeu() {
        loadRecords();
        loadSettings();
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
                    + "they were skipped.");
            backupCorruptedFile();
        }
    }

    /** Writes a backup at most once per corrupted load, preserving any older .bak. */
    private void backupCorruptedFile() {
        File backup = new File("scores.txt.bak");
        if (backup.exists()) {
            System.err.println("GestionJeu: keeping existing scores.txt.bak.");
            return;
        }
        try {
            Files.copy(saveFile.toPath(), backup.toPath());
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
        // An explicitly selected player's authoritative total replaces any stale
        // legacy row, so clearing stages cannot be inflated by the old aggregate.
        if (activePlayerKey != null || !bestStageScores.isEmpty()) {
            merged.remove(playerName.toLowerCase(Locale.ROOT));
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
            System.err.println("GestionJeu: could not write scores.txt (" + e.getMessage() + ").");
        }
    }

    /** Stores the new stage best; the public total is derived from those bests. */
    public void recordStageClear(int stageNumber, int earnedScore) {
        int stage = Math.max(1, Math.min(10, stageNumber));
        int score = Math.max(0, earnedScore);

        // Real stage bests supersede the legacy aggregate rather than adding to it.
        bestStageScores.remove(0);
        int previousBest = bestStageScores.getOrDefault(stage, 0);
        bestStageScores.put(stage, Math.max(previousBest, score));
        rememberStageScoresForActivePlayer();

        if (stage >= unlockedStage) {
            unlockedStage = Math.min(10, stage + 1);
        }
        saveRecords();
    }

    /** Cheat clears unlock the next stage but never add score or leaderboard points. */
    public void recordCheatStageClear(int stageNumber) {
        int stage = Math.max(1, Math.min(10, stageNumber));
        dropLegacyAggregateIfStagesExist();
        rememberStageScoresForActivePlayer();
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
        playerName = sanitizePlayerName(name);
        String key = playerName.toLowerCase(Locale.ROOT);

        if (key.equals(activePlayerKey)) {
            // Repeated reselects (including case/whitespace variants) never re-import
            // the persisted total on top of the stage bests already loaded.
            dropLegacyAggregateIfStagesExist();
            applyPlayerRecord(findPlayerRecord(key), true);
            return;
        }

        activePlayerKey = key;
        bestStageScores.clear();

        PlayerRecord found = findPlayerRecord(key);
        Map<Integer, Integer> remembered = stageScoresByPlayer.get(key);
        if (remembered != null) {
            setBestStageScores(remembered);
            dropLegacyAggregateIfStagesExist();
        } else if (found != null) {
            setTotalScore(found.getTotalScore());
        }
        applyPlayerRecord(found, false);
    }

    private PlayerRecord findPlayerRecord(String key) {
        for (PlayerRecord record : leaderboard) {
            if (record != null && record.getName().toLowerCase(Locale.ROOT).equals(key)) {
                return record;
            }
        }
        return null;
    }

    private void applyPlayerRecord(PlayerRecord found, boolean keepProgress) {
        if (found == null) {
            unlockedStage = 1;
            return;
        }
        unlockedStage = keepProgress
                ? Math.max(unlockedStage, found.getUnlockedStage()) : found.getUnlockedStage();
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
        dropLegacyAggregateIfStagesExist();
        int sum = 0;
        for (int score : bestStageScores.values()) {
            sum += Math.max(0, score);
        }
        return sum;
    }

    /**
     * Imports a legacy scores.txt total as key 0 only when no real stage bests
     * exist; otherwise key 0 is dropped so it can never inflate the sum.
     */
    public void setTotalScore(int totalScore) {
        if (hasRealStageScores()) {
            dropLegacyAggregateIfStagesExist();
            return;
        }
        bestStageScores.clear();
        bestStageScores.put(0, Math.max(0, totalScore));
    }

    public String getSelectedHeroName() {
        return selectedHeroName;
    }

    public void setSelectedHeroName(String selectedHeroName) {
        this.selectedHeroName = sanitizeText(selectedHeroName, "Riyad");
    }

    public Map<Integer, Integer> getBestStageScores() {
        dropLegacyAggregateIfStagesExist();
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
        dropLegacyAggregateIfStagesExist();
        rememberStageScoresForActivePlayer();
    }

    private boolean hasRealStageScores() {
        for (Integer stage : bestStageScores.keySet()) {
            if (stage != null && stage >= 1 && stage <= 10) {
                return true;
            }
        }
        return false;
    }

    private void dropLegacyAggregateIfStagesExist() {
        if (hasRealStageScores()) {
            bestStageScores.remove(0);
        }
    }

    /** Keeps real per-stage bests for the active player across case/whitespace reselects. */
    private void rememberStageScoresForActivePlayer() {
        if (activePlayerKey == null) {
            return;
        }
        Map<Integer, Integer> realScores = new HashMap<>();
        for (Map.Entry<Integer, Integer> entry : bestStageScores.entrySet()) {
            Integer stage = entry.getKey();
            if (stage != null && stage >= 1 && stage <= 10 && entry.getValue() != null) {
                realScores.put(stage, Math.max(0, entry.getValue()));
            }
        }
        stageScoresByPlayer.put(activePlayerKey, realScores);
    }

    public File getSaveFile() {
        return saveFile;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty == null ? Difficulty.EASY : difficulty;
        saveSettings();
    }

    public float getMusicVolume() {
        return musicVolume;
    }

    public void setMusicVolume(float musicVolume) {
        this.musicVolume = clampVolume(musicVolume);
        saveSettings();
    }

    public float getSfxVolume() {
        return sfxVolume;
    }

    public void setSfxVolume(float sfxVolume) {
        this.sfxVolume = clampVolume(sfxVolume);
        saveSettings();
    }

    /**
     * Loads settings.txt with backward compatibility:
     * legacy single-line EASY/NORMAL/HARD is accepted; missing/malformed values
     * fall back safely.
     */
    private void loadSettings() {
        if (!settingsFile.isFile()) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(
                settingsFile.toPath(), StandardCharsets.UTF_8)) {
            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                if (firstLine) {
                    firstLine = false;
                    if (!line.isEmpty() && line.charAt(0) == '\uFEFF') {
                        line = line.substring(1);
                    }
                }
                String trimmed = line == null ? "" : line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                int separator = trimmed.indexOf('=');
                if (separator < 0) {
                    // Legacy format: a single difficulty name line.
                    difficulty = Difficulty.fromString(trimmed);
                    continue;
                }
                String key = trimmed.substring(0, separator).trim().toLowerCase(Locale.ROOT);
                String value = trimmed.substring(separator + 1).trim();
                if ("difficulty".equals(key)) {
                    difficulty = Difficulty.fromString(value);
                } else if ("musicvolume".equals(key)) {
                    musicVolume = parseVolume(value, musicVolume);
                } else if ("sfxvolume".equals(key)) {
                    sfxVolume = parseVolume(value, sfxVolume);
                }
            }
        } catch (IOException | RuntimeException e) {
            difficulty = Difficulty.EASY;
            musicVolume = 0.5f;
            sfxVolume = 0.7f;
        }
    }

    /** Persists difficulty and volume settings; scores.txt keeps its own format. */
    private void saveSettings() {
        try (BufferedWriter writer = Files.newBufferedWriter(
                settingsFile.toPath(), StandardCharsets.UTF_8)) {
            writer.write("difficulty=" + difficulty.name());
            writer.newLine();
            writer.write("musicVolume=" + formatVolume(musicVolume));
            writer.newLine();
            writer.write("sfxVolume=" + formatVolume(sfxVolume));
            writer.newLine();
        } catch (IOException | RuntimeException e) {
            System.err.println("GestionJeu: could not write settings.txt (" + e.getMessage() + ").");
        }
    }

    private static float parseVolume(String raw, float fallback) {
        if (raw == null || raw.trim().isEmpty()) {
            return fallback;
        }
        try {
            return clampVolume(Float.parseFloat(raw.trim()));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String formatVolume(float volume) {
        float clamped = clampVolume(volume);
        if (Math.abs(clamped - Math.round(clamped)) < 0.0001f) {
            return String.valueOf(Math.round(clamped));
        }
        return String.format(Locale.ROOT, "%.2f", clamped);
    }

    private static float clampVolume(float value) {
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    /** Sanitizes a player name and enforces the saved-name length limit. */
    public static String sanitizePlayerName(String raw) {
        String cleaned = sanitizeText(raw, "Player");
        if (cleaned.length() <= MAX_NAME_LENGTH) {
            return cleaned;
        }
        String truncated = cleaned.substring(0, MAX_NAME_LENGTH).trim();
        return truncated.isEmpty() ? "Player" : truncated;
    }

    private static String sanitizeName(String raw) {
        return sanitizePlayerName(raw);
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

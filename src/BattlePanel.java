import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextPane;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/** Real-time typing combat for stages 1-10. */
public class BattlePanel extends JPanel {

    private static final int CANVAS_WIDTH = 1280;
    private static final int CANVAS_HEIGHT = 720;
    private static final int GROUND_Y = 660;
    private static final int HERO_CENTER_X = 130;
    private static final int MONSTER_CENTER_X = 1080;
    private static final int HUD_HEIGHT = 126;
    private static final int INPUT_X = 380;
    private static final int INPUT_Y = 136;
    private static final int INPUT_W = 520;
    private static final int INPUT_H = 52;
    private static final int ALERT_Y = 190;
    private static final int CHALLENGE_X = 350;
    private static final int CHALLENGE_Y = 610;
    private static final int CHALLENGE_MAX_W = 560;
    private static final int CHALLENGE_MIN_H = 78;
    private static final int CHALLENGE_MAX_H = 94;
    private static final int CARD_X = 400;
    private static final int CARD_Y = 210;
    private static final int CARD_W = 480;
    private static final int CARD_H = 300;
    private static final int POWER_ICON_SIZE = 40;
    private static final int TICK_MS = 30;

    private static final Color MATCH_COLOR = new Color(255, 220, 40);
    private static final Color MISS_COLOR = new Color(255, 75, 75);
    private static final Color SOLVED_COLOR = new Color(80, 240, 120);

    private enum Overlay { NONE, PAUSE, GAME_OVER, STAGE_CLEAR }

    private final GameWindow gameWindow;
    private final Random random = new Random();
    private final Timer tickTimer;
    private final Map<BufferedImage, Integer> footPaddingCache = new WeakHashMap<>();

    private Personnage hero;
    private Monstre monster;
    private int stageNumber = 1;

    private List<Challenge> challengePool = new ArrayList<>();
    private int poolIndex = 0;
    private Challenge currentChallenge;
    private String formattedDisplay = "";
    private String activeAnswer = "";
    private boolean sabotageTriggered;
    private boolean maskApplied;
    private boolean roundActive;
    private boolean paused;
    private boolean animationLocked;
    private boolean stageEnded;

    private int wins = 0;
    private int requiredWins = 10;
    private int stageScore = 0;
    private boolean scoreSaved = false;
    private boolean usedCheat = false;

    private int remainingMs = 0;
    private int roundMaxMs = 1;
    private int maskRemainingMs = 0;
    private int freezeRemainingMs = 0;
    private boolean submittedCorrect = false;

    private final List<Projectile> projectiles = new ArrayList<>();
    private String combatPhase = "IDLE";
    private int phaseElapsed = 0;
    private int idleElapsed = 0;
    private int idleFrame = 0;
    private int attackFrame = 0;
    private boolean impactApplied = false;

    private Overlay overlay = Overlay.NONE;
    private final OverlayCard overlayPanel = new OverlayCard();
    private final JLabel overlayTitle = new JLabel("", SwingConstants.CENTER);
    private final JLabel overlaySummary = new JLabel("", SwingConstants.CENTER);
    private final JButton[] overlayButtons = new JButton[3];
    private final StoneButton pauseButton;
    private final JTextPane inputPane = new JTextPane();
    private final PowerButton[] powerButtons = new PowerButton[3];
    private final boolean[] powerUsed = new boolean[3];
    private boolean usedPowerThisRound = false;
    private boolean stylingInProgress = false;
    private String alertText = "";

    private BufferedImage heroAttackImage;
    private BufferedImage monsterProjectileImage;

    public BattlePanel(GameWindow gameWindow) {
        this.gameWindow = gameWindow;
        setLayout(null);
        setPreferredSize(new java.awt.Dimension(CANVAS_WIDTH, CANVAS_HEIGHT));
        setBackground(new Color(18, 22, 28));
        pauseButton = new StoneButton("II");

        buildInputPane();
        buildPauseButton();
        buildPowerButtons();
        buildOverlayPanel();

        tickTimer = new Timer(TICK_MS, e -> onTick());
        bindEscape();
    }

    public void startStage(int stageNumber) {
        stopTimers();
        if (stageNumber < 1 || stageNumber > MonsterFactory.TOTAL_STAGES) {
            return;
        }
        this.stageNumber = stageNumber;
        gameWindow.setCurrentStage(stageNumber);

        hero = gameWindow.getSelectedHero() == null ? new Riyad() : gameWindow.getSelectedHero();
        hero.resetForStage();
        monster = MonsterFactory.createMonster(stageNumber);
        if (monster instanceof BossMonster) {
            ((BossMonster) monster).resetBoss();
        }

        challengePool = new ArrayList<>(gameWindow.getDataManager()
                .getRandomChallenges(stageNumber, 30));
        if (challengePool.isEmpty()) {
            challengePool.addAll(gameWindow.getDataManager().getRandomChallenges(stageNumber, 1));
        }
        poolIndex = 0;
        wins = 0;
        stageScore = 0;
        scoreSaved = false;
        usedCheat = false;
        requiredWins = hero.getRequiredRounds();
        freezeRemainingMs = 0;
        stageEnded = false;
        paused = false;
        overlay = Overlay.NONE;
        overlayPanel.setVisible(false);
        updatePauseButton();
        for (int i = 0; i < powerUsed.length; i++) {
            powerUsed[i] = false;
        }
        usedPowerThisRound = false;
        updatePowerButtons();
        projectiles.clear();
        heroAttackImage = gameWindow.getAssetManager().getScaledImageFit(hero.getWeaponFile(), 64, 64);
        monsterProjectileImage = gameWindow.getAssetManager().getScaledImageFit("monster_projectile.png", 64, 64);

        combatPhase = "IDLE";
        phaseElapsed = 0;
        startNextRound();
        tickTimer.start();
        requestFocusInWindow();
    }

    public void stopTimers() {
        tickTimer.stop();
    }

    private void startNextRound() {
        if (challengePool.isEmpty()) {
            return;
        }
        if (poolIndex >= challengePool.size()) {
            poolIndex = 0;
            Collections.shuffle(challengePool, random);
        }
        currentChallenge = challengePool.get(poolIndex++);
        activeAnswer = currentChallenge.getAnswer() == null ? "" : currentChallenge.getAnswer();
        if (monster instanceof BossMonster) {
            ((BossMonster) monster).advanceRound();
        }
        formattedDisplay = monster.formatDisplayText(currentChallenge);
        sabotageTriggered = false;
        maskApplied = false;
        usedPowerThisRound = false;
        updatePowerButtons();
        submittedCorrect = false;
        maskRemainingMs = monster.getMaskDelayMs();
        freezeRemainingMs = 0;
        remainingMs = (monster.getBaseTimeSeconds() + hero.getBaseTimeBonus()
                + hero.consumeNextRoundBonusTime()) * 1000;
        roundMaxMs = Math.max(1, remainingMs);
        roundActive = true;
        animationLocked = false;
        combatPhase = "IDLE";
        hero.setState(EtatPersonnage.IDLE);
        alertText = "";
        inputPane.setText("");
        recolorInput();
        inputPane.requestFocusInWindow();
        repaint();
    }

    private void buildInputPane() {
        inputPane.setBounds(INPUT_X, INPUT_Y, INPUT_W, INPUT_H);
        inputPane.setFont(new Font("Monospaced", Font.BOLD, 22));
        inputPane.setForeground(MATCH_COLOR);
        inputPane.setCaretColor(Color.CYAN);
        inputPane.setMargin(new Insets(8, 14, 8, 14));
        inputPane.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        inputPane.setOpaque(true);
        inputPane.setBackground(new Color(10, 14, 20, 225));
        add(inputPane);

        StyledDocument document = inputPane.getStyledDocument();
        centerInputParagraph(document);
        ((AbstractDocument) document).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String text, AttributeSet attrs)
                    throws BadLocationException {
                if (text != null) {
                    super.insertString(fb, offset, text.replace("\n", "").replace("\r", ""), attrs);
                }
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                if (text != null) {
                    super.replace(fb, offset, length, text.replace("\n", "").replace("\r", ""), attrs);
                }
            }
        });
        document.addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                recolorInput();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                recolorInput();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                recolorInput();
            }
        });

        InputMap inputMap = inputPane.getInputMap(JComponent.WHEN_FOCUSED);
        ActionMap actionMap = inputPane.getActionMap();
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "oak-submit");
        actionMap.put("oak-submit", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                submitAnswer();
            }
        });
    }

    private void buildPauseButton() {
        pauseButton.setFont(new Font("SansSerif", Font.BOLD, 16));
        pauseButton.setBounds(1222, 18, 44, 44);
        pauseButton.addActionListener(e -> togglePause());
        add(pauseButton);
    }

    private void buildPowerButtons() {
        String[] files = { "power_time.png", "power_heal.png", "power_freeze.png" };
        String[] labels = { "Time +5s", "Heal +1", "Freeze 5s" };
        int[] xs = { 30, 120, 210 };
        for (int i = 0; i < 3; i++) {
            final int index = i;
            BufferedImage icon = gameWindow.getAssetManager()
                    .getScaledImageFit(files[i], POWER_ICON_SIZE, POWER_ICON_SIZE);
            PowerButton button = new PowerButton(labels[i], icon);
            button.setBounds(xs[i], 72, 90, 52);
            button.addActionListener(e -> usePower(index));
            powerButtons[i] = button;
            add(button);
        }
        updatePowerButtons();
    }

    private void updatePowerButtons() {
        for (int i = 0; i < powerButtons.length; i++) {
            if (powerButtons[i] != null) {
                powerButtons[i].setDimmed(powerUsed[i] || usedPowerThisRound);
            }
        }
    }

    private void buildOverlayPanel() {
        overlayPanel.setBounds(CARD_X, CARD_Y, CARD_W, CARD_H);
        overlayPanel.setVisible(false);
        overlayTitle.setBounds(20, 18, CARD_W - 40, 52);
        overlayTitle.setFont(new Font("SansSerif", Font.BOLD, 32));
        overlayTitle.setForeground(new Color(255, 215, 0));
        overlayTitle.setOpaque(false);
        overlayPanel.add(overlayTitle);

        overlaySummary.setBounds(40, 78, CARD_W - 80, 132);
        overlaySummary.setFont(new Font("SansSerif", Font.PLAIN, 17));
        overlaySummary.setForeground(Color.WHITE);
        overlaySummary.setOpaque(false);
        overlayPanel.add(overlaySummary);

        for (int i = 0; i < overlayButtons.length; i++) {
            StoneButton button = new StoneButton();
            button.setFont(new Font("SansSerif", Font.BOLD, 14));
            button.setVisible(false);
            overlayButtons[i] = button;
            overlayPanel.add(button);
        }
        layoutOverlayButtons();
        add(overlayPanel);
    }

    /** Centers the visible overlay buttons with equal gaps in the card's bottom area. */
    private void layoutOverlayButtons() {
        int visible = 0;
        int totalWidth = 0;
        for (JButton button : overlayButtons) {
            if (button != null && button.isVisible()) {
                visible++;
                totalWidth += buttonWidth(button);
            }
        }
        if (visible == 0) {
            return;
        }
        int gap = visible > 2 ? 14 : 22;
        totalWidth += gap * (visible - 1);
        int x = (CARD_W - totalWidth) / 2;
        int y = CARD_H - 68;
        for (JButton button : overlayButtons) {
            if (button != null && button.isVisible()) {
                int width = buttonWidth(button);
                button.setBounds(x, y, width, 46);
                x += width + gap;
            }
        }
    }

    private int buttonWidth(JButton button) {
        FontMetrics metrics = button.getFontMetrics(button.getFont());
        int width = metrics.stringWidth(button.getText()) + 42;
        return Math.max(130, Math.min(220, width));
    }

    private void bindEscape() {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "oak-pause");
        getActionMap().put("oak-pause", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                togglePause();
            }
        });
    }

    private void togglePause() {
        if (stageEnded) {
            return;
        }
        if (overlay == Overlay.PAUSE) {
            overlay = Overlay.NONE;
            overlayPanel.setVisible(false);
            paused = false;
            pauseButton.setText("");
            inputPane.requestFocusInWindow();
        } else if (overlay == Overlay.NONE) {
            paused = true;
            showOverlay(Overlay.PAUSE);
        }
        repaint();
    }

    private void usePower(int index) {
        if (powerUsed[index] || usedPowerThisRound || !roundActive || paused
                || animationLocked || stageEnded) {
            return;
        }
        if (index == 1 && hero.getCurrentHpSegments() >= hero.getMaxHpSegments()) {
            alertText = "HP is already full!";
            repaint();
            return;
        }
        if (index == 0) {
            remainingMs += 5000;
            roundMaxMs = Math.max(roundMaxMs, remainingMs);
            alertText = "+5 seconds!";
        } else if (index == 1) {
            hero.heal(1);
            alertText = "+1 HP!";
        } else {
            freezeRemainingMs = 5000;
            alertText = "Time frozen for 5s!";
        }
        powerUsed[index] = true;
        usedPowerThisRound = true;
        updatePowerButtons();
        inputPane.requestFocusInWindow();
        repaint();
    }

    private void submitAnswer() {
        if (!roundActive || paused || animationLocked || stageEnded) {
            return;
        }
        String typed = inputPane.getText().trim();
        if (typed.isEmpty()) {
            return;
        }
        if (hero.matchesCheatCode(typed)) {
            submittedCorrect = true;
            recolorInput();
            alertText = "Secret Code Activated!";
            gameWindow.getSoundManager().playSfx("sfx_win.wav");
            usedCheat = true;
            stageScore = 0;
            wins = requiredWins;
            roundActive = false;
            animationLocked = true;
            beginMonsterDefeat();
            return;
        }
        if (monster.validateAnswer(typed, currentChallenge)) {
            onCorrectAnswer();
        } else {
            onWrongAnswer();
        }
    }

    private void onCorrectAnswer() {
        submittedCorrect = true;
        recolorInput();
        alertText = "Correct!";
        gameWindow.getSoundManager().playSfx("sfx_hit.wav");
        roundActive = false;
        animationLocked = true;
        stageScore += 100 + Math.max(0, remainingMs / 1000) * 10;
        hero.onCorrectAnswer();
        hero.setState(EtatPersonnage.ATTACK);
        combatPhase = "HERO_ATTACK";
        phaseElapsed = 0;
        impactApplied = false;
        attackFrame = 0;
        projectiles.add(new Projectile(true, 290, GROUND_Y - 150, 36));
    }

    private void onWrongAnswer() {
        onAttackMiss();
    }

    private void onTimeout() {
        if (!roundActive || animationLocked || stageEnded) {
            return;
        }
        alertText = "Time out!";
        onAttackMiss();
    }

    private void onAttackMiss() {
        gameWindow.getSoundManager().playSfx("sfx_damage.wav");
        roundActive = false;
        animationLocked = true;
        // The monster has no persistent state field; combatPhase tracks its attack.
        combatPhase = "MONSTER_ATTACK";
        phaseElapsed = 0;
        impactApplied = false;
        projectiles.add(new Projectile(false, MONSTER_CENTER_X - 80, GROUND_Y - 150, -36));
    }

    private void beginMonsterDefeat() {
        combatPhase = "MONSTER_DEFEAT";
        phaseElapsed = 0;
    }

    private void onTick() {
        if (stageEnded || overlay == Overlay.PAUSE) {
            repaint();
            return;
        }

        if (freezeRemainingMs > 0) {
            freezeRemainingMs = Math.max(0, freezeRemainingMs - TICK_MS);
        }
        if (monster.usesMemoryMask() && !maskApplied && maskRemainingMs > 0
                && freezeRemainingMs <= 0) {
            maskRemainingMs -= TICK_MS;
        }
        if (roundActive && !animationLocked && freezeRemainingMs <= 0) {
            remainingMs -= TICK_MS;
            if (remainingMs <= 0) {
                remainingMs = 0;
                onTimeout();
            }
        }
        if (monster.usesMemoryMask() && maskRemainingMs <= 0 && !maskApplied
                && roundActive && !animationLocked) {
            applyMemoryMask();
        }
        if (monster.usesSabotage() && !sabotageTriggered && roundActive && !animationLocked
                && activeAnswer.length() >= 2
                && inputPane.getText().length() >= Math.ceil(
                        activeAnswer.length() * monster.getSabotageTriggerRatio())) {
            applySabotage();
        }

        advanceCombat();
        advanceProjectiles();
        repaint();
    }

    private void applySabotage() {
        String originalAnswer = activeAnswer;
        String altered = monster.applySabotage(activeAnswer);
        if (altered.equals(originalAnswer)) {
            sabotageTriggered = true;
            return;
        }
        int changedIndex = firstDifference(originalAnswer, altered);
        char oldChar = changedIndex >= 0 ? originalAnswer.charAt(changedIndex) : '?';
        char newChar = changedIndex >= 0 ? altered.charAt(changedIndex) : '?';

        activeAnswer = altered;
        currentChallenge.setAnswer(altered);
        currentChallenge.setSabotaged(true);
        sabotageTriggered = true;
        alertText = "Sabotage! Letter #" + (changedIndex + 1) + " changed to '" + newChar
                + "' — fix with Arrow Keys!";
        formattedDisplay = reflectSabotageInDisplay(formattedDisplay, oldChar, newChar, changedIndex);
        recolorInput();
    }

    private static int firstDifference(String before, String after) {
        int limit = Math.min(before.length(), after.length());
        for (int i = 0; i < limit; i++) {
            if (before.charAt(i) != after.charAt(i)) {
                return i;
            }
        }
        return limit < Math.max(before.length(), after.length()) ? limit : -1;
    }

    /** Mirrors the sabotaged letter into the visible clue/anagram/plain prompt. */
    private String reflectSabotageInDisplay(String display, char oldChar, char newChar, int answerIndex) {
        if (display == null || display.isEmpty()) {
            return display;
        }
        if (monster instanceof BossMonster) {
            BossMonster boss = (BossMonster) monster;
            if (BossMonster.CLUE_MODE.equals(boss.getCurrentModeLabel())) {
                int spacedIndex = spacedDisplayIndex(activeAnswer, display, answerIndex);
                return spacedIndex < 0 ? display : replaceAt(display, spacedIndex, newChar);
            }
            for (int i = 0; i < display.length(); i++) {
                if (Character.toLowerCase(display.charAt(i)) == Character.toLowerCase(oldChar)) {
                    return replaceAt(display, i, newChar);
                }
            }
            return display;
        }
        if (answerIndex >= 0 && answerIndex < display.length()
                && !(maskApplied && display.charAt(answerIndex) == '*')) {
            return replaceAt(display, answerIndex, newChar);
        }
        return display;
    }

    /** Maps an answer index to the matching spaced-clue slot (underscores included). */
    private static int spacedDisplayIndex(String answer, String display, int answerIndex) {
        int ordinal = 0;
        for (int i = 0; i < answerIndex && i < answer.length(); i++) {
            if (!Character.isWhitespace(answer.charAt(i))) {
                ordinal++;
            }
        }
        int seen = 0;
        for (int i = 0; i < display.length(); i++) {
            char ch = display.charAt(i);
            if (Character.isWhitespace(ch)) {
                continue;
            }
            if (seen == ordinal) {
                return i;
            }
            seen++;
        }
        return -1;
    }

    private static String replaceAt(String text, int index, char replacement) {
        if (index < 0 || index >= text.length()) {
            return text;
        }
        char[] characters = text.toCharArray();
        characters[index] = replacement;
        return new String(characters);
    }

    private void applyMemoryMask() {
        maskApplied = true;
        if (formattedDisplay.indexOf('_') >= 0) {
            formattedDisplay = maskClueText(formattedDisplay, monster.getMaskRatio());
        } else {
            formattedDisplay = monster.applyMemoryMask(formattedDisplay);
        }
        repaint();
    }

    private String maskClueText(String text, double ratio) {
        List<Integer> visible = new ArrayList<>();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch != '_' && Character.isLetterOrDigit(ch)) {
                visible.add(i);
            }
        }
        if (visible.size() <= 2) {
            return text;
        }
        Collections.shuffle(visible, random);
        int count = (int) Math.round(visible.size() * ratio);
        count = Math.max(1, Math.min(count, visible.size() - 2));
        char[] characters = text.toCharArray();
        for (int i = 0; i < count; i++) {
            characters[visible.get(i)] = '*';
        }
        return new String(characters);
    }

    private void advanceCombat() {
        if ("IDLE".equals(combatPhase)) {
            idleElapsed += TICK_MS;
            boolean attacking = hero.getState() == EtatPersonnage.ATTACK;
            if (idleElapsed >= 300 && !attacking) {
                idleFrame ^= 1;
                idleElapsed = 0;
            }
            return;
        }
        phaseElapsed += TICK_MS;
        if ("HERO_ATTACK".equals(combatPhase)) {
            attackFrame = phaseElapsed < 250 ? 0 : 1;
            if (!impactApplied && (projectileArrived(true) || phaseElapsed >= 500)) {
                impactApplied = true;
                combatPhase = "MONSTER_HURT";
                phaseElapsed = 0;
            }
        } else if ("MONSTER_HURT".equals(combatPhase)) {
            if (phaseElapsed >= 400) {
                wins++;
                if (wins >= requiredWins) {
                    beginMonsterDefeat();
                } else {
                    hero.setState(EtatPersonnage.IDLE);
                    animationLocked = false;
                    combatPhase = "IDLE";
                    startNextRound();
                }
            }
        } else if ("MONSTER_ATTACK".equals(combatPhase)) {
            if (!impactApplied && (projectileArrived(false) || phaseElapsed >= 500)) {
                impactApplied = true;
                hero.setState(EtatPersonnage.HURT);
                hero.takeDamage(1);
                combatPhase = "HERO_HURT";
                phaseElapsed = 0;
            }
        } else if ("HERO_HURT".equals(combatPhase)) {
            if (phaseElapsed >= 500) {
                if (hero.isDefeated()) {
                    hero.setState(EtatPersonnage.DEFEAT);
                    combatPhase = "HERO_DEFEAT";
                    phaseElapsed = 0;
                } else {
                    hero.setState(EtatPersonnage.IDLE);
                    animationLocked = false;
                    combatPhase = "IDLE";
                    startNextRound();
                }
            }
        } else if ("HERO_DEFEAT".equals(combatPhase)) {
            if (phaseElapsed >= 500) {
                stageEnded = true;
                showOverlay(Overlay.GAME_OVER);
            }
        } else if ("MONSTER_DEFEAT".equals(combatPhase)) {
            if (phaseElapsed >= 700) {
                stageEnded = true;
                showOverlay(Overlay.STAGE_CLEAR);
            }
        }
    }

    private boolean projectileArrived(boolean fromHero) {
        for (Projectile projectile : projectiles) {
            if (projectile.fromHero == fromHero) {
                return fromHero ? projectile.x >= MONSTER_CENTER_X - 140
                        : projectile.x <= HERO_CENTER_X + 80;
            }
        }
        return false;
    }

    private void advanceProjectiles() {
        for (int i = projectiles.size() - 1; i >= 0; i--) {
            Projectile projectile = projectiles.get(i);
            projectile.x += projectile.vx;
            projectile.spin += 0.14;
            if (projectile.x < -80 || projectile.x > CANVAS_WIDTH + 80) {
                projectiles.remove(i);
            }
        }
    }

    private void showOverlay(Overlay type) {
        overlay = type;
        overlayPanel.setVisible(true);
        overlayTitle.setText(type == Overlay.PAUSE ? "PAUSED"
                : type == Overlay.GAME_OVER ? "GAME OVER" : "STAGE CLEAR!");
        for (JButton button : overlayButtons) {
            button.setVisible(false);
        }

        if (type == Overlay.PAUSE) {
            overlaySummary.setText("<html>Take a breath.<br/>The university is waiting.</html>");
            setupOverlayButton(0, "Resume", e -> togglePause());
            setupOverlayButton(1, "Restart", e -> startStage(stageNumber));
            setupOverlayButton(2, "Map", e -> gameWindow.showMap());
        } else if (type == Overlay.GAME_OVER) {
            overlaySummary.setText("<html>Wins reached: " + wins + " / " + requiredWins
                    + "<br/>Stage score: " + stageScore + "</html>");
            setupOverlayButton(0, "Retry", e -> startStage(stageNumber));
            setupOverlayButton(1, "Map", e -> gameWindow.showMap());
        } else {
            if (!scoreSaved) {
                scoreSaved = true;
                if (usedCheat) {
                    gameWindow.getGestionJeu().recordCheatStageClear(stageNumber);
                } else {
                    gameWindow.getGestionJeu().recordStageClear(stageNumber, stageScore);
                }
                gameWindow.getSoundManager().playSfx("sfx_win.wav");
            }
            int unlocked = gameWindow.getGestionJeu().getUnlockedStage();
            overlaySummary.setText("<html>Stage score: " + stageScore
                    + "<br/>Total score: " + gameWindow.getGestionJeu().getTotalScore()
                    + "<br/>Unlocked stage: " + unlocked + " / 10</html>");
            if (stageNumber < 10) {
                setupOverlayButton(0, "Next Stage", e -> gameWindow.startStageLoading(stageNumber + 1));
            } else {
                setupOverlayButton(0, "Victory Celebration!", e -> gameWindow.showVictory());
            }
            setupOverlayButton(1, "Map", e -> gameWindow.showMap());
        }
        repaint();
    }

    private void setupOverlayButton(int index, String text,
                                    java.awt.event.ActionListener listener) {
        JButton button = overlayButtons[index];
        button.setText(text);
        for (java.awt.event.ActionListener old : button.getActionListeners()) {
            button.removeActionListener(old);
        }
        button.addActionListener(listener);
        button.setVisible(true);
        layoutOverlayButtons();
    }

    private void updatePauseButton() {
        pauseButton.setText(paused ? ">" : "");
    }

    private void recolorInput() {
        if (stylingInProgress) {
            return;
        }
        stylingInProgress = true;
        SwingUtilities.invokeLater(() -> {
            try {
                StyledDocument document = inputPane.getStyledDocument();
                String typed = inputPane.getText();
                fitInputFont(typed);
                centerInputParagraph(document);
                SimpleAttributeSet match = new SimpleAttributeSet();
                StyleConstants.setForeground(match, MATCH_COLOR);
                StyleConstants.setBold(match, true);
                SimpleAttributeSet miss = new SimpleAttributeSet();
                StyleConstants.setForeground(miss, MISS_COLOR);
                StyleConstants.setBold(miss, true);
                StyleConstants.setUnderline(miss, true);
                SimpleAttributeSet solved = new SimpleAttributeSet();
                StyleConstants.setForeground(solved, SOLVED_COLOR);
                StyleConstants.setBold(solved, true);
                for (int i = 0; i < typed.length(); i++) {
                    AttributeSet attributes;
                    if (submittedCorrect) {
                        attributes = solved;
                    } else if (i >= activeAnswer.length()) {
                        attributes = miss;
                    } else {
                        char expected = activeAnswer.charAt(i);
                        char actual = typed.charAt(i);
                        attributes = Character.toLowerCase(expected) == Character.toLowerCase(actual)
                                ? match : miss;
                    }
                    document.setCharacterAttributes(i, 1, attributes, true);
                }
            } finally {
                stylingInProgress = false;
            }
        });
    }

    private void centerInputParagraph(StyledDocument document) {
        SimpleAttributeSet centered = new SimpleAttributeSet();
        StyleConstants.setAlignment(centered, StyleConstants.ALIGN_CENTER);
        document.setParagraphAttributes(0, document.getLength(), centered, false);
    }

    /** Keeps even the longest Stage 9 command visible without wrapping. */
    private void fitInputFont(String typed) {
        if (typed == null || typed.isEmpty()) {
            inputPane.setFont(new Font("Monospaced", Font.BOLD, 22));
            return;
        }
        int available = INPUT_W - 36;
        for (int size = 22; size >= 13; size--) {
            Font font = new Font("Monospaced", Font.BOLD, size);
            if (inputPane.getFontMetrics(font).stringWidth(typed) <= available) {
                if (!font.equals(inputPane.getFont())) {
                    inputPane.setFont(font);
                }
                return;
            }
        }
        inputPane.setFont(new Font("Monospaced", Font.BOLD, 13));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawBackground(g2);
            drawFighters(g2);
            drawProjectiles(g2);
            drawHud(g2);
            drawAlert(g2);
            drawChallenge(g2);
            if (overlay != Overlay.NONE) {
                g2.setColor(new Color(0, 0, 0, 165));
                g2.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);
            }
        } finally {
            g2.dispose();
        }
    }

    private void drawBackground(Graphics2D g2) {
        BufferedImage background = monster == null ? null : gameWindow.getAssetManager()
                .getScaledImage(monster.getBackgroundFile(), CANVAS_WIDTH, CANVAS_HEIGHT);
        if (background != null) {
            g2.drawImage(background, 0, 0, null);
        } else {
            g2.setColor(new Color(30, 38, 48));
            g2.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);
        }
        g2.setColor(new Color(0, 0, 0, 45));
        g2.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);
    }

    private void drawFighters(Graphics2D g2) {
        if (hero == null || monster == null) {
            return;
        }
        EtatPersonnage heroState = hero.getState();
        String heroFile = hero.getFrameFilename(idleFrame, attackFrame);
        BufferedImage heroImage = gameWindow.getAssetManager()
                .getScaledImageFit(heroFile, 260, 280);
        int heroShake = heroState == EtatPersonnage.HURT
                ? (int) (Math.sin(phaseElapsed * 0.15) * 8) : 0;
        float heroAlpha = heroState == EtatPersonnage.DEFEAT ? 0.9f : 1f;
        float heroShadow = heroState == EtatPersonnage.DEFEAT ? 0.5f : 1f;
        drawGroundedFighter(g2, heroImage, HERO_CENTER_X + heroShake, heroAlpha, heroShadow, 1f);
        if (heroImage == null) {
            drawFallbackFighter(g2, HERO_CENTER_X + heroShake, new Color(120, 190, 240));
        }

        String monsterState = "MONSTER_HURT".equals(combatPhase) ? "HURT"
                : "MONSTER_DEFEAT".equals(combatPhase) ? "DEFEAT" : "IDLE";
        BufferedImage monsterImage = gameWindow.getAssetManager()
                .getScaledImageFit(monster.getImageFile(),
                        monster.getDisplayWidth(), monster.getDisplayHeight());
        int monsterShake = "MONSTER_HURT".equals(combatPhase)
                ? (int) (Math.sin(phaseElapsed * 0.15) * 8) : 0;
        float monsterAlpha = 1f;
        float monsterShadow = 1f;
        float shadowScale = 1f;
        if ("MONSTER_DEFEAT".equals(combatPhase)) {
            float progress = Math.min(1f, phaseElapsed / 700f);
            monsterAlpha = Math.max(0f, 1f - progress);
            monsterShadow = monsterAlpha;
            shadowScale = Math.max(0.35f, 1f - progress * 0.5f);
        }
        drawGroundedFighter(g2, monsterImage, MONSTER_CENTER_X + monsterShake,
                monsterAlpha, monsterShadow, shadowScale);
        if (monsterImage == null) {
            drawFallbackFighter(g2, MONSTER_CENTER_X + monsterShake, new Color(220, 110, 100));
        }
        if ("MONSTER_HURT".equals(combatPhase)) {
            g2.setColor(new Color(255, 40, 40, 70));
            g2.fillOval(MONSTER_CENTER_X - 130, GROUND_Y - monster.getDisplayHeight(),
                    260, monster.getDisplayHeight());
        }
    }

    private void drawGroundedFighter(Graphics2D g2, BufferedImage image, int centerX,
                                     float alpha, float shadowAlpha, float shadowScale) {
        if (image == null) {
            return;
        }
        drawContactShadow(g2, centerX, image.getWidth(), shadowAlpha, shadowScale);
        int drawY = GROUND_Y - image.getHeight() + 1 + visibleBottomPadding(image);
        g2.setComposite(java.awt.AlphaComposite.getInstance(
                java.awt.AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
        g2.drawImage(image, centerX - image.getWidth() / 2, drawY, null);
        g2.setComposite(java.awt.AlphaComposite.getInstance(
                java.awt.AlphaComposite.SRC_OVER, 1f));
    }

    private void drawFallbackFighter(Graphics2D g2, int centerX, Color color) {
        g2.setColor(color);
        g2.fillRoundRect(centerX - 45, GROUND_Y - 170, 90, 100, 20, 20);
        g2.fillRoundRect(centerX - 55, GROUND_Y - 80, 110, 80, 20, 20);
    }

    /** Cached count of fully transparent rows below a sprite's visible feet. */
    private int visibleBottomPadding(BufferedImage image) {
        Integer cached = footPaddingCache.get(image);
        if (cached != null) {
            return cached;
        }
        int padding = 0;
        for (int y = image.getHeight() - 1; y >= 0; y--) {
            boolean visible = false;
            for (int x = 0; x < image.getWidth(); x++) {
                if (((image.getRGB(x, y) >>> 24) & 0xFF) > 15) {
                    visible = true;
                    break;
                }
            }
            if (visible) {
                break;
            }
            padding++;
        }
        footPaddingCache.put(image, padding);
        return padding;
    }

    private void drawContactShadow(Graphics2D g2, int centerX, int imageWidth,
                                   float shadowAlpha, float scale) {
        int alpha = (int) (60 * Math.max(0f, Math.min(1f, shadowAlpha)));
        if (alpha <= 0) {
            return;
        }
        int w = Math.max(50, (int) (imageWidth * Math.max(0.2f, scale)));
        g2.setColor(new Color(0, 0, 0, alpha));
        g2.fillOval(centerX - w / 2, GROUND_Y - 9, w, 16);
        g2.setColor(new Color(0, 0, 0, Math.max(0, alpha - 20)));
        g2.fillOval(centerX - w / 3, GROUND_Y - 6, (w * 2) / 3, 10);
    }

    private void drawProjectiles(Graphics2D g2) {
        for (Projectile projectile : projectiles) {
            BufferedImage image = projectile.fromHero ? heroAttackImage : monsterProjectileImage;
            Graphics2D projectileGraphics = (Graphics2D) g2.create();
            try {
                projectileGraphics.translate(projectile.x, projectile.y);
                projectileGraphics.rotate(projectile.spin);
                if (image != null) {
                    projectileGraphics.drawImage(image, -32, -32, null);
                } else {
                    projectileGraphics.setColor(projectile.fromHero
                            ? new Color(180, 90, 60) : new Color(255, 120, 40));
                    projectileGraphics.fillOval(-24, -24, 48, 48);
                }
            } finally {
                projectileGraphics.dispose();
            }
        }
    }

    private void drawHud(Graphics2D g2) {
        g2.setColor(new Color(8, 12, 18, 232));
        g2.fillRect(0, 0, CANVAS_WIDTH, HUD_HEIGHT);
        g2.setColor(new Color(255, 215, 0, 160));
        g2.fillRect(0, HUD_HEIGHT - 2, CANVAS_WIDTH, 2);

        g2.setFont(new Font("SansSerif", Font.BOLD, 17));
        g2.setColor(Color.WHITE);
        g2.drawString(hero.getShortName(), 22, 32);
        drawSegmentedHealth(g2, 22, 44, 300, 24);

        String title = "Stage " + stageNumber + " — " + monster.getName();
        g2.setFont(new Font("SansSerif", Font.BOLD, 19));
        g2.setColor(new Color(255, 220, 80));
        drawCentered(g2, title, CANVAS_WIDTH / 2, 32);
        g2.setFont(new Font("SansSerif", Font.BOLD, 15));
        g2.setColor(Color.WHITE);
        drawCentered(g2, "Wins: " + wins + " / " + requiredWins, CANVAS_WIDTH / 2, 56);
        if (monster instanceof BossMonster) {
            g2.setColor(new Color(255, 150, 90));
            drawCentered(g2, "BOSS: " + ((BossMonster) monster).getCurrentModeLabel(),
                    CANVAS_WIDTH / 2, 77);
        }

        int barX = CANVAS_WIDTH / 2 - 150;
        int barY = 90;
        g2.setColor(new Color(40, 46, 54));
        g2.fillRoundRect(barX, barY, 300, 14, 6, 6);
        double ratio = Math.max(0.0, Math.min(1.0, (double) remainingMs / roundMaxMs));
        g2.setColor(freezeRemainingMs > 0 ? new Color(110, 230, 255) : new Color(255, 205, 60));
        g2.fillRoundRect(barX, barY, (int) Math.round(300 * ratio), 14, 6, 6);
        String timeText = freezeRemainingMs > 0
                ? "FROZEN (" + Math.max(0, freezeRemainingMs / 1000) + "s)"
                : Math.max(0, remainingMs / 1000) + "s";
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        g2.setColor(Color.WHITE);
        g2.drawString(timeText, barX + 306, barY + 12);

        int rightX = 960;
        g2.setFont(new Font("SansSerif", Font.BOLD, 15));
        g2.setColor(Color.WHITE);
        g2.drawString(monster.getName(), rightX, 32);
        double remainingRatio = Math.max(0.0, (double) (requiredWins - wins) / requiredWins);
        int hpPercent = (int) Math.round(remainingRatio * 100.0);
        g2.setColor(new Color(40, 46, 54));
        g2.fillRoundRect(rightX, 44, 250, 20, 6, 6);
        int fillWidth = (int) Math.round(250 * Math.min(1.0, remainingRatio));
        if (fillWidth > 0) {
            g2.setPaint(new GradientPaint(rightX, 44, new Color(255, 130, 50),
                    rightX + 250, 64, new Color(190, 35, 50)));
            g2.fillRoundRect(rightX, 44, fillWidth, 20, 6, 6);
            g2.setPaint(null);
        }
        g2.setColor(Color.WHITE);
        g2.drawString(hpPercent + "% HP", rightX + 90, 59);
    }

    private void drawCentered(Graphics2D g2, String text, int centerX, int y) {
        FontMetrics metrics = g2.getFontMetrics();
        g2.drawString(text, centerX - metrics.stringWidth(text) / 2, y);
    }

    private void drawSegmentedHealth(Graphics2D g2, int x, int y, int width, int height) {
        int segments = Math.max(1, hero.getMaxHpSegments());
        int gap = 4;
        int segmentWidth = (width - gap * (segments - 1)) / segments;
        int current = hero.getCurrentHpSegments();
        for (int i = 0; i < segments; i++) {
            Color color = i < current
                    ? (current <= 1 ? new Color(235, 70, 70)
                            : current <= 2 ? new Color(240, 170, 60) : new Color(100, 220, 110))
                    : new Color(45, 50, 56);
            g2.setColor(color);
            g2.fillRoundRect(x + i * (segmentWidth + gap), y, segmentWidth, height, 5, 5);
            g2.setColor(new Color(200, 205, 210));
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(x + i * (segmentWidth + gap), y, segmentWidth, height, 5, 5);
        }
    }

    private void drawChallenge(Graphics2D g2) {
        String text = formattedDisplay == null ? "" : formattedDisplay;
        int fontSize = 22;
        List<String> lines;
        FontMetrics fm;
        int lineHeight;
        int contentHeight;
        while (true) {
            g2.setFont(new Font("SansSerif", Font.BOLD, fontSize));
            fm = g2.getFontMetrics();
            lines = wrap(g2, text, CHALLENGE_MAX_W - 48);
            lineHeight = fm.getHeight() + 2;
            contentHeight = lines.size() * lineHeight - 2;
            if ((lines.size() <= 3 && contentHeight <= CHALLENGE_MAX_H - 24)
                    || fontSize <= 14) {
                break;
            }
            fontSize--;
        }

        int h = Math.max(CHALLENGE_MIN_H,
                Math.min(CHALLENGE_MAX_H, contentHeight + 24));
        int y = CHALLENGE_Y + (CHALLENGE_MAX_H - h) / 2;
        g2.setColor(new Color(10, 14, 20, 230));
        g2.fillRoundRect(CHALLENGE_X, y, CHALLENGE_MAX_W, h, 18, 18);
        g2.setColor(new Color(255, 215, 0, 200));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(CHALLENGE_X, y, CHALLENGE_MAX_W, h, 18, 18);

        g2.setColor(Color.WHITE);
        int baseline = y + (h - contentHeight) / 2 + fm.getAscent();
        for (String line : lines) {
            g2.drawString(line,
                    CHALLENGE_X + (CHALLENGE_MAX_W - fm.stringWidth(line)) / 2, baseline);
            baseline += lineHeight;
        }
    }

    private void drawAlert(Graphics2D g2) {
        if (alertText == null || alertText.isEmpty()) {
            return;
        }
        int y = ALERT_Y;
        g2.setColor(new Color(10, 14, 20, 205));
        g2.fillRoundRect(INPUT_X, y, INPUT_W, 22, 8, 8);
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        FontMetrics fm = g2.getFontMetrics();
        String text = alertText;
        while (fm.stringWidth(text) > INPUT_W - 20 && text.length() > 4) {
            text = text.substring(0, text.length() - 2);
        }
        g2.setColor(new Color(255, 205, 110));
        g2.drawString(text, INPUT_X + (INPUT_W - fm.stringWidth(text)) / 2, y + 16);
    }

    private List<String> wrap(Graphics2D g2, String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        FontMetrics fm = g2.getFontMetrics();
        StringBuilder current = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = current.length() == 0 ? word : current + " " + word;
            if (fm.stringWidth(candidate) > maxWidth && current.length() > 0) {
                lines.add(current.toString());
                current = new StringBuilder(word);
            } else {
                current = new StringBuilder(candidate);
            }
        }
        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }

    /** Silver/stone beveled button used on every overlay and for Pause. */
    private static class StoneButton extends JButton {

        private boolean hovering;
        private boolean pressed;

        StoneButton() {
            this("");
        }

        StoneButton(String text) {
            super(text);
            setForeground(new Color(40, 44, 48));
            setBorderPainted(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setOpaque(false);
            setFocusable(false);
            setBorder(null);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    hovering = true;
                    repaint();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    hovering = false;
                    pressed = false;
                    repaint();
                }

                @Override
                public void mousePressed(java.awt.event.MouseEvent e) {
                    pressed = true;
                    repaint();
                }

                @Override
                public void mouseReleased(java.awt.event.MouseEvent e) {
                    pressed = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                int y = pressed ? 1 : 0;
                if (hovering && isEnabled()) {
                    g2.setColor(new Color(255, 210, 70, 70));
                    g2.fillRoundRect(-2, -2 + y, getWidth() + 4, getHeight() + 4, 14, 14);
                }
                g2.setColor(new Color(46, 51, 56));
                g2.fillRoundRect(0, y, getWidth(), getHeight() - 1, 10, 10);
                g2.setColor(new Color(188, 194, 200));
                g2.fillRoundRect(2, y + 2, getWidth() - 4, getHeight() - 5, 8, 8);

                boolean warm = hovering && isEnabled();
                Color top = warm ? new Color(255, 238, 178) : new Color(230, 235, 240);
                Color bottom = warm ? new Color(226, 184, 92) : new Color(160, 168, 176);
                g2.setPaint(new GradientPaint(0, y + 2, top, 0, getHeight(), bottom));
                g2.fillRoundRect(5, y + 5, getWidth() - 10, getHeight() - 11, 6, 6);
                g2.setPaint(null);

                g2.setColor(new Color(230, 235, 240));
                g2.drawLine(6, y + 6, getWidth() - 7, y + 6);
                g2.drawLine(6, y + 6, 6, getHeight() - 8);
                g2.setColor(new Color(109, 116, 122));
                g2.drawLine(6, getHeight() - 8, getWidth() - 7, getHeight() - 8);
                g2.drawLine(getWidth() - 7, y + 6, getWidth() - 7, getHeight() - 8);
            } finally {
                g2.dispose();
            }
            if (pressed) {
                g.translate(0, 1);
            }
            super.paintComponent(g);
            if (pressed) {
                g.translate(0, -1);
            }
        }
    }

    /** Borderless power icon above a centered, shadowed label. */
    private static class PowerButton extends JButton {

        private final String label;
        private final ImageIcon icon;
        private boolean dimmed;
        private boolean hovering;

        PowerButton(String label, BufferedImage image) {
            super();
            this.label = label;
            this.icon = image == null ? null : new ImageIcon(image);
            setFont(new Font("SansSerif", Font.BOLD, 11));
            setBorderPainted(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setOpaque(false);
            setFocusable(false);
            setBorder(null);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    hovering = true;
                    repaint();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    hovering = false;
                    repaint();
                }
            });
        }

        void setDimmed(boolean dimmed) {
            this.dimmed = dimmed;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                if (hovering && !dimmed) {
                    g2.setColor(new Color(255, 220, 70, 55));
                    g2.fillRoundRect(1, 1, getWidth() - 2, 44, 12, 12);
                }
                g2.setComposite(java.awt.AlphaComposite.getInstance(
                        java.awt.AlphaComposite.SRC_OVER, dimmed ? 0.4f : 1f));
                if (icon != null) {
                    icon.paintIcon(this, g2, (getWidth() - icon.getIconWidth()) / 2, 2);
                }
                FontMetrics fm = g2.getFontMetrics(getFont());
                int textWidth = fm.stringWidth(label);
                int x = (getWidth() - textWidth) / 2;
                int baseline = 40 + fm.getAscent();
                g2.setColor(new Color(0, 0, 0, 170));
                g2.drawString(label, x + 1, baseline + 1);
                g2.setColor(Color.WHITE);
                g2.drawString(label, x, baseline);
            } finally {
                g2.dispose();
            }
        }
    }

    /** Earthy brown card framed by a crisp silver bevel. */
    private static class OverlayCard extends JPanel {

        OverlayCard() {
            setLayout(null);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setColor(new Color(0, 0, 0, 80));
                g2.fillRoundRect(4, 6, getWidth() - 8, getHeight() - 8, 12, 12);
                g2.setColor(new Color(46, 51, 56));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(new Color(188, 194, 200));
                g2.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 10, 10);
                g2.setColor(new Color(230, 235, 240));
                g2.drawLine(6, 4, getWidth() - 7, 4);
                g2.drawLine(4, 6, 4, getHeight() - 7);
                g2.setColor(new Color(109, 116, 122));
                g2.drawLine(6, getHeight() - 5, getWidth() - 7, getHeight() - 5);
                g2.drawLine(getWidth() - 5, 6, getWidth() - 5, getHeight() - 7);
                g2.setPaint(new GradientPaint(0, 7, new Color(90, 61, 43),
                        0, getHeight() - 7, new Color(67, 44, 30)));
                g2.fillRoundRect(7, 7, getWidth() - 14, getHeight() - 14, 8, 8);
                g2.setPaint(null);
                g2.setColor(new Color(255, 255, 255, 16));
                g2.fillRoundRect(8, 8, getWidth() - 16, 18, 8, 8);
            } finally {
                g2.dispose();
            }
        }
    }

    private static class Projectile {
        private double x;
        private final double y;
        private final double vx;
        private final boolean fromHero;
        private double spin = 0;

        Projectile(boolean fromHero, double x, double y, double vx) {
            this.fromHero = fromHero;
            this.x = x;
            this.y = y;
            this.vx = vx;
        }
    }
}

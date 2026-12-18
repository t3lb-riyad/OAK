import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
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
    private static final int HERO_BASE_Y = 560;
    private static final int MONSTER_BASE_Y = 560;
    private static final int TICK_MS = 30;

    private static final Color MATCH_COLOR = new Color(255, 220, 40);
    private static final Color MISS_COLOR = new Color(255, 75, 75);
    private static final Color SOLVED_COLOR = new Color(80, 240, 120);

    private enum Overlay { NONE, PAUSE, GAME_OVER, STAGE_CLEAR }

    private final GameWindow gameWindow;
    private final Random random = new Random();
    private final Timer tickTimer;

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
    private final JPanel overlayPanel = new JPanel(null);
    private final JLabel overlayTitle = new JLabel("", SwingConstants.CENTER);
    private final JLabel overlaySummary = new JLabel("", SwingConstants.CENTER);
    private final JButton[] overlayButtons = { new JButton(), new JButton(), new JButton() };
    private final JButton pauseButton = new JButton();
    private final JTextPane inputPane = new JTextPane();
    private final JButton[] powerButtons = new JButton[3];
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
        requiredWins = hero.getRequiredRounds();
        freezeRemainingMs = 0;
        stageEnded = false;
        paused = false;
        overlay = Overlay.NONE;
        overlayPanel.setVisible(false);
        updatePauseButton();
        for (int i = 0; i < powerUsed.length; i++) {
            powerUsed[i] = false;
            powerButtons[i].setEnabled(true);
        }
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
        formattedDisplay = monster.formatDisplayText(currentChallenge);
        sabotageTriggered = false;
        maskApplied = false;
        usedPowerThisRound = false;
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
        inputPane.setBounds(290, 620, 620, 60);
        inputPane.setFont(new Font("Monospaced", Font.BOLD, 26));
        inputPane.setForeground(MATCH_COLOR);
        inputPane.setCaretColor(Color.CYAN);
        inputPane.setBorder(BorderFactory.createLineBorder(new Color(255, 215, 0), 2, true));
        inputPane.setOpaque(true);
        inputPane.setBackground(new Color(10, 14, 20, 225));
        add(inputPane);

        StyledDocument document = inputPane.getStyledDocument();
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
        BufferedImage icon = gameWindow.getAssetManager().getScaledImageFit("pause.png", 44, 44);
        if (icon != null) {
            pauseButton.setIcon(new ImageIcon(icon));
        } else {
            pauseButton.setText("II");
        }
        pauseButton.setBounds(1222, 18, 44, 44);
        pauseButton.setContentAreaFilled(false);
        pauseButton.setBorderPainted(false);
        pauseButton.setFocusable(false);
        pauseButton.setFocusPainted(false);
        pauseButton.addActionListener(e -> togglePause());
        add(pauseButton);
    }

    private void buildPowerButtons() {
        String[] files = { "power_time.png", "power_heal.png", "power_freeze.png" };
        String[] labels = { "TIME +5s", "HEAL +1", "FREEZE 5s" };
        int[] xs = { 930, 1046, 1162 };
        for (int i = 0; i < 3; i++) {
            final int index = i;
            BufferedImage icon = gameWindow.getAssetManager().getScaledImageFit(files[i], 44, 44);
            JButton button = new JButton(labels[i]);
            button.setFont(new Font("SansSerif", Font.BOLD, 10));
            button.setForeground(new Color(255, 230, 140));
            button.setHorizontalTextPosition(SwingConstants.CENTER);
            button.setVerticalTextPosition(SwingConstants.BOTTOM);
            if (icon != null) {
                button.setIcon(new ImageIcon(icon));
            }
            button.setFocusable(false);
            button.setFocusPainted(false);
            button.setBounds(xs[i], 624, 106, 64);
            button.addActionListener(e -> usePower(index));
            powerButtons[i] = button;
            add(button);
        }
    }

    private void buildOverlayPanel() {
        overlayPanel.setBounds(350, 200, 580, 300);
        overlayPanel.setOpaque(false);
        overlayPanel.setVisible(false);
        overlayTitle.setBounds(20, 20, 540, 56);
        overlayTitle.setFont(new Font("SansSerif", Font.BOLD, 38));
        overlayTitle.setForeground(new Color(255, 215, 0));
        overlayPanel.add(overlayTitle);

        overlaySummary.setBounds(40, 86, 500, 108);
        overlaySummary.setFont(new Font("SansSerif", Font.PLAIN, 17));
        overlaySummary.setForeground(Color.WHITE);
        overlayPanel.add(overlaySummary);

        int[] xs = { 30, 200, 370 };
        for (int i = 0; i < overlayButtons.length; i++) {
            JButton button = overlayButtons[i];
            button.setFont(new Font("SansSerif", Font.BOLD, 15));
            button.setFocusPainted(false);
            button.setBounds(xs[i], 220, 180, 48);
            button.setVisible(false);
            overlayPanel.add(button);
        }
        add(overlayPanel);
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
        powerButtons[index].setEnabled(false);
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
        projectiles.add(new Projectile(true, 290, HERO_BASE_Y - 150, 36));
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
        projectiles.add(new Projectile(false, 920, MONSTER_BASE_Y - 150, -36));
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
        if (monster.usesMemoryMask() && !maskApplied && maskRemainingMs > 0) {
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
        String originalDisplay = formattedDisplay;
        String altered = monster.applySabotage(activeAnswer);
        if (altered.equals(originalAnswer)) {
            sabotageTriggered = true;
            return;
        }
        activeAnswer = altered;
        currentChallenge.setAnswer(altered);
        currentChallenge.setSabotaged(true);
        sabotageTriggered = true;
        alertText = "The monster altered an early letter! Fix it with Arrow Keys!";
        if (currentChallenge.getDisplayText().equalsIgnoreCase(originalDisplay)) {
            formattedDisplay = maskApplied ? monster.applyMemoryMask(altered) : altered;
        }
        recolorInput();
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
                return fromHero ? projectile.x >= 900 : projectile.x <= 320;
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
                gameWindow.getGestionJeu().recordStageClear(stageNumber, stageScore);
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
                SimpleAttributeSet match = new SimpleAttributeSet();
                StyleConstants.setForeground(match, MATCH_COLOR);
                StyleConstants.setBold(match, true);
                SimpleAttributeSet miss = new SimpleAttributeSet();
                StyleConstants.setForeground(miss, MISS_COLOR);
                StyleConstants.setBold(miss, true);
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
        g2.setColor(new Color(0, 0, 0, 55));
        g2.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);
        g2.setColor(new Color(90, 80, 60, 180));
        g2.fillRect(0, HERO_BASE_Y, CANVAS_WIDTH, 6);
        g2.setColor(new Color(60, 52, 42, 180));
        g2.fillRect(0, HERO_BASE_Y + 6, CANVAS_WIDTH, CANVAS_HEIGHT - HERO_BASE_Y - 6);
    }

    private void drawFighters(Graphics2D g2) {
        if (hero == null || monster == null) {
            return;
        }
        EtatPersonnage heroState = hero.getState();
        String heroFile = hero.getFrameFilename(idleFrame, attackFrame);
        BufferedImage heroImage = gameWindow.getAssetManager()
                .getScaledImageFit(heroFile, 260, 280);
        int shake = heroState == EtatPersonnage.HURT
                ? (int) (Math.sin(phaseElapsed * 0.15) * 8) : 0;
        float heroAlpha = heroState == EtatPersonnage.DEFEAT ? 0.9f : 1f;
        drawAnchored(g2, heroImage, 130 + shake, HERO_BASE_Y, heroAlpha, 0);
        if (heroImage == null) {
            drawFallbackFighter(g2, 180 + shake, HERO_BASE_Y, new Color(120, 190, 240));
        }

        String monsterState = "MONSTER_HURT".equals(combatPhase) ? "HURT"
                : "MONSTER_DEFEAT".equals(combatPhase) ? "DEFEAT" : "IDLE";
        BufferedImage monsterImage = gameWindow.getAssetManager()
                .getScaledImageFit(monster.getImageFile(),
                        monster.getDisplayWidth(), monster.getDisplayHeight());
        float monsterFloat = "IDLE".equals(monsterState)
                ? (float) (Math.sin(System.currentTimeMillis() / 420.0) * 6) : 0f;
        int monsterShake = "MONSTER_HURT".equals(combatPhase)
                ? (int) (Math.sin(phaseElapsed * 0.15) * 8) : 0;
        int sink = "MONSTER_DEFEAT".equals(combatPhase)
                ? Math.min(90, phaseElapsed / 8) : 0;
        float monsterAlpha = "MONSTER_DEFEAT".equals(combatPhase)
                ? Math.max(0f, 1f - phaseElapsed / 700f) : 1f;
        drawAnchored(g2, monsterImage, 920 + monsterShake, MONSTER_BASE_Y + sink + (int) monsterFloat,
                monsterAlpha, 0);
        if (monsterImage == null) {
            drawFallbackFighter(g2, 930, MONSTER_BASE_Y + sink, new Color(220, 110, 100));
        }
        if ("MONSTER_HURT".equals(combatPhase)) {
            g2.setColor(new Color(255, 40, 40, 70));
            g2.fillOval(900, MONSTER_BASE_Y - monster.getDisplayHeight(), 280,
                    monster.getDisplayHeight());
        }
    }

    private void drawAnchored(Graphics2D g2, BufferedImage image, int centerX, int baseY,
                              float alpha, int rotation) {
        if (image == null) {
            return;
        }
        g2.setComposite(java.awt.AlphaComposite.getInstance(
                java.awt.AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
        g2.drawImage(image, centerX - image.getWidth() / 2, baseY - image.getHeight(), null);
        g2.setComposite(java.awt.AlphaComposite.getInstance(
                java.awt.AlphaComposite.SRC_OVER, 1f));
    }

    private void drawFallbackFighter(Graphics2D g2, int x, int baseY, Color color) {
        g2.setColor(color);
        g2.fillRoundRect(x - 45, baseY - 170, 90, 100, 20, 20);
        g2.fillRoundRect(x - 55, baseY - 80, 110, 80, 20, 20);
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
        g2.setColor(new Color(8, 12, 18, 225));
        g2.fillRect(0, 0, CANVAS_WIDTH, 116);
        g2.setColor(new Color(255, 215, 0, 160));
        g2.fillRect(0, 114, CANVAS_WIDTH, 2);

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
        int monsterRatio = requiredWins == 0 ? 100 : (int) (100.0 * wins / requiredWins);
        g2.setColor(new Color(40, 46, 54));
        g2.fillRoundRect(rightX, 44, 250, 20, 6, 6);
        g2.setColor(new Color(220, 80, 80));
        g2.fillRoundRect(rightX, 44, (int) Math.round(250 * (1.0 - monsterRatio / 100.0)), 20, 6, 6);
        g2.setColor(Color.WHITE);
        g2.drawString(monsterRatio + "% HP", rightX + 90, 59);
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
        int x = 190;
        int y = 128;
        int w = 900;
        int h = 118;
        g2.setColor(new Color(10, 14, 20, 225));
        g2.fillRoundRect(x, y, w, h, 18, 18);
        g2.setColor(new Color(255, 215, 0, 200));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(x, y, w, h, 18, 18);

        String text = formattedDisplay == null ? "" : formattedDisplay;
        int fontSize = 26;
        List<String> lines;
        while (true) {
            g2.setFont(new Font("SansSerif", Font.BOLD, fontSize));
            lines = wrap(g2, text, w - 50);
            if (lines.size() <= 3 || fontSize <= 13) {
                break;
            }
            fontSize--;
        }
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(Color.WHITE);
        int lineY = y + 32;
        for (String line : lines) {
            g2.drawString(line, x + 25, lineY);
            lineY += fm.getHeight() + 3;
        }

        g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g2.setColor(new Color(255, 180, 120));
        g2.drawString(alertText, x + 25, y + h - 10);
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

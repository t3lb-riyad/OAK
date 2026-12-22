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
import java.awt.KeyboardFocusManager;
import java.awt.KeyEventDispatcher;
import java.awt.Window;
import java.awt.Dialog;
import java.awt.event.HierarchyEvent;
import java.awt.event.HierarchyListener;

/** Real-time typing combat for stages 1-10. */
public class BattlePanel extends ScaledGamePanel {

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
    private Timer tickTimer;
    private final Map<BufferedImage, Integer> footPaddingCache = new WeakHashMap<>();
    private final Map<BufferedImage, BufferedImage> hurtTintCache = new WeakHashMap<>();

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
    private boolean resultSaved = false;
    private boolean usedCheat = false;
    private int stageSessionToken = 0;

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
    private int monsterIdleElapsed = 0;
    private int monsterIdleFrame = 0;
    private int monsterAttackFrame = 0;
    private boolean monsterProjectileLaunched = false;
    private boolean impactApplied = false;

    private Overlay overlay = Overlay.NONE;
    private final OverlayCard overlayPanel = new OverlayCard();
    private final JLabel overlayTitle = new JLabel("", SwingConstants.CENTER);
    private final JLabel overlaySummary = new JLabel("", SwingConstants.CENTER);
    private final JButton[] overlayButtons = new JButton[3];
    private final JButton pauseButton;
    private final JTextPane inputPane = new JTextPane();
    private final PowerButton[] powerButtons = new PowerButton[3];
    private final boolean[] powerUsed = new boolean[3];
    private boolean usedPowerThisRound = false;
    private boolean stylingInProgress = false;
    private String alertText = "";
    private int displayedHpSegments = -1;
    private long hpAnimStartNanos = 0L;
    private boolean hpAnimHeal = false;

    private BufferedImage heroAttackImage;
    private BufferedImage monsterProjectileImage;

    private final KeyEventDispatcher typingDispatcher;
    private final HierarchyListener focusOnShowListener;
    private boolean dispatcherInstalled = false;

    public BattlePanel(GameWindow gameWindow) {
        super(gameWindow);
        this.gameWindow = gameWindow;
        setOpaque(false);
        pauseButton = createPauseButton();

        buildInputPane();
        buildPauseButton();
        buildPowerButtons();
        buildOverlayPanel();

        tickTimer = new Timer(TICK_MS, e -> onTick(-1));
        bindEscape();

        typingDispatcher = this::dispatchTypingKey;
        focusOnShowListener = e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                requestTypingFocus();
            }
        };
        addHierarchyListener(focusOnShowListener);
        inputPane.addHierarchyListener(focusOnShowListener);
        onScaleChanged();
    }

    public void startStage(int stageNumber) {
        stageSessionToken++;
        stopTimers();
        if (stageNumber < 1 || stageNumber > MonsterFactory.TOTAL_STAGES) {
            return;
        }
        this.stageNumber = stageNumber;
        gameWindow.setCurrentStage(stageNumber);

        hero = gameWindow.getSelectedHero() == null ? new Riyad() : gameWindow.getSelectedHero();
        hero.resetForStage();
        displayedHpSegments = -1;
        hpAnimStartNanos = 0L;
        hpAnimHeal = false;
        monster = MonsterFactory.createMonster(stageNumber);
        if (monster instanceof BossMonster) {
            ((BossMonster) monster).resetBoss();
        }
        monster.resetState();
        monsterIdleElapsed = 0;
        monsterIdleFrame = 0;
        monsterAttackFrame = 0;
        monsterProjectileLaunched = false;

        challengePool = new ArrayList<>(gameWindow.getDataManager()
                .getRandomChallenges(stageNumber, 30));
        if (challengePool.isEmpty()) {
            challengePool.addAll(gameWindow.getDataManager().getRandomChallenges(stageNumber, 1));
        }
        poolIndex = 0;
        wins = 0;
        stageScore = 0;
        resultSaved = false;
        usedCheat = false;
        requiredWins = hero.getRequiredRounds();
        freezeRemainingMs = 0;
        stageEnded = false;
        paused = false;
        overlay = Overlay.NONE;
        clearOverlayButtons();
        overlayPanel.setVisible(false);
        updatePauseButton();
        for (int i = 0; i < powerUsed.length; i++) {
            powerUsed[i] = false;
        }
        usedPowerThisRound = false;
        updatePowerButtons();
        projectiles.clear();
        heroAttackImage = gameWindow.getAssetManager().getScaledImageFit(hero.getWeaponFile(), 64, 64);
        monsterProjectileImage = gameWindow.getAssetManager()
                .getScaledImageFit(monster.getProjectileFile(), 64, 64);
        if (monsterProjectileImage == null) {
            monsterProjectileImage = gameWindow.getAssetManager()
                    .getScaledImageFit("monster_projectile.png", 64, 64);
        }

        combatPhase = "IDLE";
        phaseElapsed = 0;
        final int sessionToken = stageSessionToken;
        tickTimer = new Timer(TICK_MS, e -> onTick(sessionToken));
        startNextRound();
        tickTimer.start();
        installTypingDispatcher();
        requestTypingFocus();
    }

    public void stopTimers() {
        stageSessionToken++;
        tickTimer.stop();
        uninstallTypingDispatcher();
    }

    /** Re-installs the typing dispatcher after a Borderless Fullscreen frame swap. */
    public void onFullscreenToggled() {
        installTypingDispatcher();
        int token = stageSessionToken;
        SwingUtilities.invokeLater(() -> {
            if (token == stageSessionToken && isShowing()) {
                requestTypingFocus();
            }
        });
    }

    private void startNextRound() {
        animationLocked = false;
        roundActive = false;
        if (challengePool.isEmpty()) {
            return;
        }
        if (poolIndex >= challengePool.size()) {
            poolIndex = 0;
            Collections.shuffle(challengePool, random);
        }
        currentChallenge = new Challenge(challengePool.get(poolIndex++));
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
        Difficulty difficulty = gameWindow.getGestionJeu().getDifficulty();
        int rawRoundTime = monster.getBaseTimeSeconds()
                - difficulty.getTimePenaltySeconds()
                + hero.getBaseTimeBonus()
                + hero.consumeNextRoundBonusTime();
        int roundTimeSeconds = Math.max(3, rawRoundTime);
        remainingMs = roundTimeSeconds * 1000;
        roundMaxMs = Math.max(1, remainingMs);
        roundActive = true;
        animationLocked = false;
        combatPhase = "IDLE";
        hero.setState(EtatPersonnage.IDLE);
        if (monster != null) {
            monster.resetState();
            monsterIdleElapsed = 0;
            monsterIdleFrame = 0;
            monsterAttackFrame = 0;
            monsterProjectileLaunched = false;
        }
        alertText = "";
        inputPane.setText("");
        recolorInput();
        requestTypingFocus();
        repaint();
    }

    private void buildInputPane() {
        inputPane.setForeground(MATCH_COLOR);
        inputPane.setCaretColor(Color.CYAN);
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
                    super.insertString(fb, offset, sanitizeTypedText(text), attrs);
                }
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                if (text != null) {
                    super.replace(fb, offset, length, sanitizeTypedText(text), attrs);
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
        bindPowerShortcut(inputMap, actionMap, KeyEvent.VK_C, "oak-power-freeze", 2);
        bindPowerShortcut(inputMap, actionMap, KeyEvent.VK_V, "oak-power-time", 0);
        bindPowerShortcut(inputMap, actionMap, KeyEvent.VK_A, "oak-power-heal", 1);
    }

    private void bindPowerShortcut(InputMap inputMap, ActionMap actionMap,
                                   int keyCode, String actionName, final int powerIndex) {
        inputMap.put(KeyStroke.getKeyStroke(keyCode, KeyEvent.CTRL_DOWN_MASK), actionName);
        actionMap.put(actionName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!isShowing() || !roundActive || paused || animationLocked
                        || stageEnded || overlay != Overlay.NONE) {
                    return;
                }
                usePower(powerIndex);
            }
        });
    }

    private static String sanitizeTypedText(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        StringBuilder clean = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '\n' || ch == '\r') {
                continue;
            }
            if (ch < 0x20 || ch == 0x7F) {
                continue;
            }
            clean.append(ch);
        }
        return clean.toString();
    }

    private static int powerIndexForShortcut(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_C:
                return 2;
            case KeyEvent.VK_V:
                return 0;
            case KeyEvent.VK_A:
                return 1;
            default:
                return -1;
        }
    }

    private void buildPauseButton() {
        setScaledBounds(pauseButton, 1222, 18, 44, 44);
        pauseButton.addActionListener(e -> togglePause());
        add(pauseButton);
    }

    private JButton createPauseButton() {
        final boolean[] hover = { false };
        JButton button = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    int w = getWidth();
                    int h = getHeight();
                    if (hover[0]) {
                        g2.setColor(new Color(255, 255, 255, 45));
                        g2.fillRoundRect(2, 2, w - 4, h - 4, 10, 10);
                        g2.setColor(new Color(255, 220, 120, 160));
                        g2.setStroke(new BasicStroke(1.5f));
                        g2.drawRoundRect(2, 2, w - 4, h - 4, 10, 10);
                    }
                    BufferedImage icon = gameWindow.getAssetManager().getScaledImageFit("pause.png", 32, 32);
                    if (icon != null) {
                        int ix = (w - icon.getWidth()) / 2;
                        int iy = (h - icon.getHeight()) / 2;
                        g2.drawImage(icon, ix, iy, null);
                    } else {
                        g2.setColor(new Color(245, 245, 245));
                        int barW = 5;
                        int barH = 18;
                        int gap = 5;
                        int x0 = (w - (barW * 2 + gap)) / 2;
                        int y0 = (h - barH) / 2;
                        g2.fillRoundRect(x0, y0, barW, barH, 2, 2);
                        g2.fillRoundRect(x0 + barW + gap, y0, barW, barH, 2, 2);
                    }
                } finally {
                    g2.dispose();
                }
            }
        };
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setFocusable(false);
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setToolTipText("Pause (Esc)");
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                hover[0] = true;
                button.repaint();
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                hover[0] = false;
                button.repaint();
            }
        });
        return button;
    }

    private void buildPowerButtons() {
        String[] labels = { "Time +5s", "Heal +1", "Freeze 5s" };
        String[] shortcuts = { "Ctrl+V", "Ctrl+A", "Ctrl+C" };
        int[] xs = { 30, 120, 210 };
        for (int i = 0; i < 3; i++) {
            final int index = i;
            PowerButton button = new PowerButton(labels[i], shortcuts[i], null);
            setScaledBounds(button, xs[i], 72, 90, 68);
            button.addActionListener(e -> usePower(index));
            powerButtons[i] = button;
            add(button);
        }
        refreshPowerIcons();
        updatePowerButtons();
    }

    private void refreshPowerIcons() {
        String[] files = { "power_time.png", "power_heal.png", "power_freeze.png" };
        int iconSize = Math.max(16, sx(POWER_ICON_SIZE));
        for (int i = 0; i < powerButtons.length; i++) {
            if (powerButtons[i] != null) {
                BufferedImage icon = gameWindow.getAssetManager().getScaledImageFit(files[i], iconSize, iconSize);
                powerButtons[i].setIconImage(icon);
            }
        }
    }

    private void updatePowerButtons() {
        for (int i = 0; i < powerButtons.length; i++) {
            if (powerButtons[i] != null) {
                powerButtons[i].setDimmed(powerUsed[i] || usedPowerThisRound);
            }
        }
    }

    private void buildOverlayPanel() {
        setScaledBounds(overlayPanel, CARD_X, CARD_Y, CARD_W, CARD_H);
        overlayPanel.setVisible(false);
        overlayTitle.setBounds(sx(20), sx(18), sx(CARD_W - 40), sx(52));
        overlayTitle.setFont(scaledFont("SansSerif", Font.BOLD, 32));
        overlayTitle.setForeground(new Color(255, 215, 0));
        overlayTitle.setOpaque(false);
        overlayPanel.add(overlayTitle);

        overlaySummary.setBounds(sx(40), sx(78), sx(CARD_W - 80), sx(132));
        overlaySummary.setFont(scaledFont("SansSerif", Font.PLAIN, 17));
        overlaySummary.setForeground(Color.WHITE);
        overlaySummary.setOpaque(false);
        overlayPanel.add(overlaySummary);

        for (int i = 0; i < overlayButtons.length; i++) {
            StoneButton button = new StoneButton();
            button.setFont(scaledFont("SansSerif", Font.BOLD, 14));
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
        int gap = sx(visible > 2 ? 14 : 22);
        totalWidth += gap * (visible - 1);
        int x = (sx(CARD_W) - totalWidth) / 2;
        int y = sx(CARD_H - 68);
        for (JButton button : overlayButtons) {
            if (button != null && button.isVisible()) {
                int width = buttonWidth(button);
                button.setBounds(x, y, width, sx(46));
                x += width + gap;
            }
        }
    }

    private int buttonWidth(JButton button) {
        FontMetrics metrics = button.getFontMetrics(button.getFont());
        int textWidth = metrics.stringWidth(button.getText());
        int width = textWidth + sx(42);
        return Math.max(sx(130), Math.min(sx(220), width));
    }

    @Override
    protected void onScaleChanged() {
        setScaledBounds(inputPane, INPUT_X, INPUT_Y, INPUT_W, INPUT_H);
        setScaledBounds(pauseButton, 1222, 18, 44, 44);
        pauseButton.setFont(scaledFont("SansSerif", Font.BOLD, 16));
        int[] xs = { 30, 120, 210 };
        for (int i = 0; i < powerButtons.length; i++) {
            if (powerButtons[i] != null) {
                setScaledBounds(powerButtons[i], xs[i], 72, 90, 52);
                powerButtons[i].setFont(scaledFont("SansSerif", Font.BOLD, 11));
            }
        }
        setScaledBounds(overlayPanel, CARD_X, CARD_Y, CARD_W, CARD_H);
        overlayTitle.setBounds(sx(20), sx(18), sx(CARD_W - 40), sx(52));
        overlayTitle.setFont(scaledFont("SansSerif", Font.BOLD, 32));
        overlaySummary.setBounds(sx(40), sx(78), sx(CARD_W - 80), sx(132));
        overlaySummary.setFont(scaledFont("SansSerif", Font.PLAIN, 17));
        for (JButton button : overlayButtons) {
            if (button != null) {
                button.setFont(scaledFont("SansSerif", Font.BOLD, 14));
            }
        }
        refreshPowerIcons();
        layoutOverlayButtons();
        fitInputFont(inputPane.getText());
    }

    public void requestTypingFocus() {
        if (!roundActive || paused || animationLocked || stageEnded || overlay != Overlay.NONE) {
            return;
        }
        if (inputPane.isFocusOwner()) {
            return;
        }
        if (SwingUtilities.isEventDispatchThread()) {
            if (isShowing()) {
                inputPane.requestFocusInWindow();
            }
        } else {
            int token = stageSessionToken;
            SwingUtilities.invokeLater(() -> {
                if (token == stageSessionToken) {
                    requestTypingFocus();
                }
            });
        }
    }

    private void installTypingDispatcher() {
        if (!dispatcherInstalled) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(typingDispatcher);
            dispatcherInstalled = true;
        }
        installPowerShortcuts();
    }

    private void uninstallTypingDispatcher() {
        if (dispatcherInstalled) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(typingDispatcher);
            dispatcherInstalled = false;
        }
        uninstallPowerShortcuts();
    }

    private boolean dispatchTypingKey(KeyEvent e) {
        if (!isShowing() || !roundActive || paused || animationLocked || stageEnded || overlay != Overlay.NONE) {
            return false;
        }
        if (inputPane.isFocusOwner()) {
            return false;
        }
        Window active = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
        if (active instanceof Dialog && ((Dialog) active).isModal()) {
            return false;
        }
        if (active != null && active != SwingUtilities.getWindowAncestor(this)) {
            return false;
        }
        int id = e.getID();
        int code = e.getKeyCode();
        boolean pressed = id == KeyEvent.KEY_PRESSED;
        boolean isTyped = id == KeyEvent.KEY_TYPED;
        if (pressed && e.isControlDown() && !e.isAltDown() && !e.isMetaDown()) {
            int powerIndex = powerIndexForShortcut(code);
            if (powerIndex >= 0) {
                usePower(powerIndex);
                return true;
            }
        }
        boolean isBackspace = pressed && code == KeyEvent.VK_BACK_SPACE;
        boolean isDelete = pressed && code == KeyEvent.VK_DELETE;
        boolean isEnter = pressed && code == KeyEvent.VK_ENTER;
        boolean isNav = pressed && (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_RIGHT
                || code == KeyEvent.VK_HOME || code == KeyEvent.VK_END);
        if (!isTyped && !isBackspace && !isDelete && !isEnter && !isNav) {
            return false;
        }
        if (isTyped) {
            char c = e.getKeyChar();
            if (c == KeyEvent.CHAR_UNDEFINED || Character.isISOControl(c)) {
                return false;
            }
            inputPane.requestFocusInWindow();
            try {
                StyledDocument doc = inputPane.getStyledDocument();
                doc.insertString(inputPane.getCaretPosition(), String.valueOf(c), null);
            } catch (BadLocationException ex) {
                // ignore
            }
            return true;
        }
        inputPane.requestFocusInWindow();
        if (isEnter) {
            submitAnswer();
            return true;
        }
        if (isBackspace || isDelete) {
            try {
                StyledDocument doc = inputPane.getStyledDocument();
                int pos = inputPane.getCaretPosition();
                if (isBackspace && pos > 0 && doc.getLength() > 0) {
                    doc.remove(pos - 1, 1);
                } else if (isDelete && pos < doc.getLength()) {
                    doc.remove(pos, 1);
                }
            } catch (BadLocationException ex) {
                // ignore
            }
            return true;
        }
        if (isNav) {
            int length = inputPane.getStyledDocument().getLength();
            int pos = inputPane.getCaretPosition();
            if (code == KeyEvent.VK_HOME) {
                inputPane.setCaretPosition(0);
            } else if (code == KeyEvent.VK_END) {
                inputPane.setCaretPosition(length);
            } else if (code == KeyEvent.VK_LEFT) {
                inputPane.setCaretPosition(Math.max(0, pos - 1));
            } else {
                inputPane.setCaretPosition(Math.min(length, pos + 1));
            }
            return true;
        }
        return false;
    }

    @Override
    public void removeNotify() {
        uninstallTypingDispatcher();
        super.removeNotify();
    }

    private void bindEscape() {
        InputMap inputMap = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "oak-pause");
        actionMap.put("oak-pause", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                togglePause();
            }
        });
    }

    private void installPowerShortcuts() {
        InputMap inputMap = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();
        bindPowerShortcut(inputMap, actionMap, KeyEvent.VK_C, "oak-power-freeze", 2);
        bindPowerShortcut(inputMap, actionMap, KeyEvent.VK_V, "oak-power-time", 0);
        bindPowerShortcut(inputMap, actionMap, KeyEvent.VK_A, "oak-power-heal", 1);
    }

    private void uninstallPowerShortcuts() {
        InputMap inputMap = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();
        unbindPowerShortcut(inputMap, actionMap, KeyEvent.VK_C, "oak-power-freeze");
        unbindPowerShortcut(inputMap, actionMap, KeyEvent.VK_V, "oak-power-time");
        unbindPowerShortcut(inputMap, actionMap, KeyEvent.VK_A, "oak-power-heal");
    }

    private void unbindPowerShortcut(InputMap inputMap, ActionMap actionMap,
                                     int keyCode, String actionName) {
        inputMap.remove(KeyStroke.getKeyStroke(keyCode, KeyEvent.CTRL_DOWN_MASK));
        actionMap.remove(actionName);
    }

    private void togglePause() {
        if (stageEnded) {
            return;
        }
        if (overlay == Overlay.PAUSE) {
            hideOverlay();
            paused = false;
            pauseButton.setText("");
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
        requestTypingFocus();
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
            gameWindow.getSoundManager().playSfx("right_answer.wav");
            usedCheat = true;
            stageScore = 0;
            wins = requiredWins;
            roundActive = false;
            animationLocked = true;
            commitStageResult();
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
        gameWindow.getSoundManager().playSfx("right_answer.wav");
        roundActive = false;
        animationLocked = true;
        Difficulty difficulty = gameWindow.getGestionJeu().getDifficulty();
        int roundPoints = (int) Math.round(
                (100 + Math.max(0, remainingMs / 1000) * 10) * difficulty.getScoreMultiplier());
        stageScore += roundPoints;
        hero.onCorrectAnswer();
        hero.setState(EtatPersonnage.ATTACK);
        combatPhase = "HERO_ATTACK";
        phaseElapsed = 0;
        impactApplied = false;
        attackFrame = 0;
        projectiles.add(new Projectile(true, 290, GROUND_Y - 150, 36));
        if (wins + 1 >= requiredWins) {
            commitStageResult();
        }
    }

    /** Saves the stage outcome strictly once, immediately upon resolving the win. */
    private void commitStageResult() {
        if (resultSaved) {
            return;
        }
        resultSaved = true;
        if (usedCheat) {
            gameWindow.getGestionJeu().recordCheatStageClear(stageNumber);
        } else {
            gameWindow.getGestionJeu().recordStageClear(stageNumber, stageScore);
        }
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
        gameWindow.getSoundManager().playSfx("hurt_pl.wav");
        roundActive = false;
        animationLocked = true;
        combatPhase = "MONSTER_ATTACK";
        if (monster != null) {
            monster.setState(EtatPersonnage.ATTACK);
        }
        monsterAttackFrame = 0;
        monsterProjectileLaunched = false;
        phaseElapsed = 0;
        impactApplied = false;
        // The projectile is launched when the wind-up frame switches to attack_2.
    }

    private void beginMonsterDefeat() {
        combatPhase = "MONSTER_DEFEAT";
        if (monster != null) {
            monster.setState(EtatPersonnage.DEFEAT);
        }
        phaseElapsed = 0;
    }

    private void onTick(int sessionToken) {
        if (sessionToken != stageSessionToken) {
            return;
        }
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
                + "' — use arrows & type '" + newChar + "'!";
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
        syncMonsterState();
        if ("IDLE".equals(combatPhase)) {
            idleElapsed += TICK_MS;
            boolean attacking = hero.getState() == EtatPersonnage.ATTACK;
            if (idleElapsed >= 300 && !attacking) {
                idleFrame ^= 1;
                idleElapsed = 0;
            }
            monsterIdleElapsed += TICK_MS;
            if (monsterIdleElapsed >= 300) {
                monsterIdleFrame ^= 1;
                monsterIdleElapsed = 0;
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
            if (phaseElapsed >= 460) {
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
            monsterAttackFrame = phaseElapsed < 180 ? 0 : 1;
            if (!monsterProjectileLaunched && phaseElapsed >= 180) {
                monsterProjectileLaunched = true;
                projectiles.add(new Projectile(false, MONSTER_CENTER_X - 80, GROUND_Y - 150, -36));
            }
            if (!impactApplied && (projectileArrived(false) || phaseElapsed >= 500)) {
                impactApplied = true;
                hero.setState(EtatPersonnage.HURT);
                hero.takeDamage(1);
                monster.setState(EtatPersonnage.IDLE);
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
            if (phaseElapsed >= 750) {
                stageEnded = true;
                if (stageNumber >= 10) {
                    // Result was already committed when the win was resolved.
                    stopTimers();
                    gameWindow.showVictory();
                } else {
                    showOverlay(Overlay.STAGE_CLEAR);
                }
            }
        }
    }

    /** Keeps the monster's EtatPersonnage aligned with the combat phase. */
    private void syncMonsterState() {
        if (monster == null) {
            return;
        }
        EtatPersonnage target;
        if ("MONSTER_ATTACK".equals(combatPhase)) {
            target = EtatPersonnage.ATTACK;
        } else if ("MONSTER_HURT".equals(combatPhase)) {
            target = EtatPersonnage.HURT;
        } else if ("MONSTER_DEFEAT".equals(combatPhase)) {
            target = EtatPersonnage.DEFEAT;
        } else {
            target = EtatPersonnage.IDLE;
        }
        monster.setState(target);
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
        if (type == Overlay.GAME_OVER || type == Overlay.STAGE_CLEAR) {
            tickTimer.stop();
        }
        overlay = type;
        clearOverlayButtons();
        overlayPanel.setVisible(true);
        overlayTitle.setText(type == Overlay.PAUSE ? "PAUSED"
                : type == Overlay.GAME_OVER ? "GAME OVER" : "STAGE CLEAR!");

        if (type == Overlay.GAME_OVER) {
            gameWindow.getSoundManager().pauseMusic();
            gameWindow.getSoundManager().playSfx("game_over_pl.wav");
        } else if (type == Overlay.STAGE_CLEAR && stageNumber < 10) {
            gameWindow.getSoundManager().playSfx("level_up.wav");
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
        focusPrimaryOverlayButton();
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
        button.setFocusable(true);
        layoutOverlayButtons();
    }

    private void clearOverlayButtons() {
        for (JButton button : overlayButtons) {
            if (button != null) {
                button.setVisible(false);
                button.setFocusable(false);
            }
        }
    }

    private void hideOverlay() {
        overlay = Overlay.NONE;
        clearOverlayButtons();
        overlayPanel.setVisible(false);
        requestTypingFocus();
    }

    private void focusPrimaryOverlayButton() {
        JButton primary = null;
        for (JButton button : overlayButtons) {
            if (button != null && button.isVisible()) {
                primary = button;
                break;
            }
        }
        final JButton target = primary;
        int token = stageSessionToken;
        SwingUtilities.invokeLater(() -> {
            if (token == stageSessionToken && overlay != Overlay.NONE
                    && target != null && target.isShowing()) {
                target.requestFocusInWindow();
            }
        });
    }

    private void updatePauseButton() {
        pauseButton.setText(paused ? ">" : "");
    }

    private void recolorInput() {
        if (stylingInProgress) {
            return;
        }
        stylingInProgress = true;
        int token = stageSessionToken;
        SwingUtilities.invokeLater(() -> {
            if (token != stageSessionToken) {
                stylingInProgress = false;
                return;
            }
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
        int marginV = Math.max(2, sx(8));
        int marginH = Math.max(4, sx(14));
        inputPane.setMargin(new Insets(marginV, marginH, marginV, marginH));
        inputPane.setBorder(BorderFactory.createEmptyBorder(marginV, marginH, marginV, marginH));
        if (typed == null || typed.isEmpty()) {
            inputPane.setFont(scaledFont("Monospaced", Font.BOLD, 22));
            return;
        }
        int available = Math.max(20, sx(INPUT_W) - marginH * 2 - sx(8));
        for (int size = 22; size >= 13; size--) {
            Font font = scaledFont("Monospaced", Font.BOLD, size);
            if (inputPane.getFontMetrics(font).stringWidth(typed) <= available) {
                if (!font.equals(inputPane.getFont())) {
                    inputPane.setFont(font);
                }
                return;
            }
        }
        inputPane.setFont(scaledFont("Monospaced", Font.BOLD, 13));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            applyLogicalTransform(g2);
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

        // Real per-monster frame animation. No vertical float: feet stay anchored to GROUND_Y.
        BufferedImage monsterImage = loadMonsterSprite(monster, monsterIdleFrame, monsterAttackFrame);
        int monsterShake = 0;
        float monsterAlpha = 1f;
        if ("MONSTER_HURT".equals(combatPhase)) {
            float decay = Math.max(0f, 1f - phaseElapsed / 460f);
            monsterShake = (int) (Math.sin(phaseElapsed * 0.15) * 8) + (int) (6 * decay);
        } else if ("MONSTER_ATTACK".equals(combatPhase)) {
            monsterShake = phaseElapsed < 180 ? 0 : -Math.min(12, (phaseElapsed - 180) / 30);
        } else if ("MONSTER_DEFEAT".equals(combatPhase) && phaseElapsed > 500) {
            float fade = Math.min(1f, (phaseElapsed - 500) / 250f);
            monsterAlpha = Math.max(0.45f, 1f - fade * 0.55f);
        }
        drawGroundedFighter(g2, monsterImage, MONSTER_CENTER_X + monsterShake,
                monsterAlpha, 1f, 1f);
        if (monsterImage == null) {
            drawFallbackFighter(g2, MONSTER_CENTER_X + monsterShake, new Color(220, 110, 100));
        }
        if ("MONSTER_HURT".equals(combatPhase) && monsterImage != null) {
            float flash = 0.6f * Math.max(0f, 1f - phaseElapsed / 300f);
            if (flash > 0f) {
                BufferedImage tinted = getHurtTint(monsterImage);
                int drawY = GROUND_Y - monsterImage.getHeight() + 1
                        + visibleBottomPadding(monsterImage);
                g2.setComposite(java.awt.AlphaComposite.getInstance(
                        java.awt.AlphaComposite.SRC_OVER, flash));
                g2.drawImage(tinted, MONSTER_CENTER_X + monsterShake - tinted.getWidth() / 2,
                        drawY, null);
                g2.setComposite(java.awt.AlphaComposite.getInstance(
                        java.awt.AlphaComposite.SRC_OVER, 1f));
            }
        }
    }

    /** Resolves the current monster frame with a graceful per-frame legacy fallback. */
    private BufferedImage loadMonsterSprite(Monstre m, int idleFrameValue, int attackFrameValue) {
        if (m == null) {
            return null;
        }
        boolean flip = m.isFlipHorizontal();
        BufferedImage image = gameWindow.getAssetManager().getScaledImageFitFlipped(
                m.getFrameFilename(idleFrameValue, attackFrameValue),
                m.getDisplayWidth(), m.getDisplayHeight(), flip);
        if (image == null) {
            image = gameWindow.getAssetManager().getScaledImageFitFlipped(
                    m.getLegacyImageFile(), m.getDisplayWidth(), m.getDisplayHeight(), flip);
        }
        return image;
    }

    /** Red flash clipped to the sprite alpha channel; transparent corners stay transparent. */
    private BufferedImage getHurtTint(BufferedImage source) {
        BufferedImage cached = hurtTintCache.get(source);
        if (cached != null) {
            return cached;
        }
        BufferedImage tinted = new BufferedImage(source.getWidth(), source.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D tg = tinted.createGraphics();
        try {
            tg.setColor(new Color(255, 55, 70));
            tg.fillRect(0, 0, tinted.getWidth(), tinted.getHeight());
            tg.setComposite(java.awt.AlphaComposite.DstIn);
            tg.drawImage(source, 0, 0, null);
        } finally {
            tg.dispose();
        }
        hurtTintCache.put(source, tinted);
        return tinted;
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
                    projectileGraphics.drawImage(image, -image.getWidth() / 2,
                            -image.getHeight() / 2, null);
                } else {
                    drawGlowProjectile(projectileGraphics, projectile.fromHero);
                }
            } finally {
                projectileGraphics.dispose();
            }
        }
    }

    /** Crisp glowing fireball vector fallback when no projectile image is available. */
    private void drawGlowProjectile(Graphics2D g2, boolean fromHero) {
        int radius = 24;
        Color core = fromHero ? new Color(255, 235, 170) : new Color(255, 225, 140);
        Color mid = fromHero ? new Color(235, 150, 70) : new Color(255, 120, 40);
        Color edge = fromHero ? new Color(150, 60, 30, 0) : new Color(120, 20, 20, 0);
        g2.setPaint(new java.awt.RadialGradientPaint(0f, 0f, radius,
                new float[] { 0f, 0.5f, 1f }, new Color[] { core, mid, edge }));
        g2.fillOval(-radius, -radius, radius * 2, radius * 2);
        g2.setPaint(null);
        g2.setColor(new Color(255, 255, 255, 190));
        g2.fillOval(-radius / 3, -radius / 3, radius / 2, radius / 2);
    }

    private void drawHud(Graphics2D g2) {
        g2.setColor(new Color(8, 12, 18, 232));
        g2.fillRect(0, 0, CANVAS_WIDTH, HUD_HEIGHT);
        g2.setColor(new Color(255, 215, 0, 160));
        g2.fillRect(0, HUD_HEIGHT - 2, CANVAS_WIDTH, 2);

        g2.setFont(new Font("SansSerif", Font.BOLD, 17));
        g2.setColor(Color.WHITE);
        g2.drawString(clampText(g2.getFontMetrics(), hero.getShortName(), 50), 22, 32);
        drawHeartsHealth(g2, 78, 42, hero.getCurrentHpSegments(), hero.getMaxHpSegments());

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
        g2.drawString(clampText(g2.getFontMetrics(), timeText, 120), barX + 306, barY + 12);

        Difficulty hudDifficulty = gameWindow.getGestionJeu().getDifficulty();
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        if (hudDifficulty == Difficulty.HARD) {
            g2.setColor(new Color(255, 120, 120));
        } else if (hudDifficulty == Difficulty.NORMAL) {
            g2.setColor(new Color(255, 215, 0));
        } else {
            g2.setColor(new Color(150, 230, 170));
        }
        drawCentered(g2, "Difficulty: " + hudDifficulty.getLabel(), CANVAS_WIDTH / 2, 118);

        int rightX = 960;
        g2.setFont(new Font("SansSerif", Font.BOLD, 15));
        g2.setColor(Color.WHITE);
        g2.drawString(clampText(g2.getFontMetrics(), monster.getName(),
                CANVAS_WIDTH - rightX - 20), rightX, 32);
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
        g2.drawString(clampText(g2.getFontMetrics(), hpPercent + "% HP", 100), rightX + 90, 59);
    }

    private void drawCentered(Graphics2D g2, String text, int centerX, int y) {
        FontMetrics metrics = g2.getFontMetrics();
        String clamped = clampText(metrics, text, CANVAS_WIDTH - 40);
        g2.drawString(clamped, centerX - metrics.stringWidth(clamped) / 2, y);
    }

    private void drawHeartsHealth(Graphics2D g2, int x, int y, int current, int max) {
        int total = Math.max(1, max);
        int heartW = 30;
        int heartH = 26;
        int gap = 6;

        if (displayedHpSegments == -1) {
            displayedHpSegments = current;
        }
        if (current != displayedHpSegments) {
            hpAnimHeal = current > displayedHpSegments;
            hpAnimStartNanos = System.nanoTime();
            displayedHpSegments = current;
        }

        float anim = 0f;
        if (hpAnimStartNanos > 0L) {
            long elapsedMs = (System.nanoTime() - hpAnimStartNanos) / 1_000_000L;
            if (elapsedMs < 260) {
                anim = 1f - (elapsedMs / 260f);
            } else {
                hpAnimStartNanos = 0L;
            }
        }

        for (int i = 0; i < total; i++) {
            int hx = x + i * (heartW + gap);
            int hy = y;
            boolean filled = i < current;
            boolean changedHeart = (hpAnimStartNanos > 0L)
                    && ((hpAnimHeal && i == current - 1) || (!hpAnimHeal && i == current));

            double scale = 1.0;
            int alphaBoost = 0;
            if (changedHeart && anim > 0f) {
                scale = 1.0 + (hpAnimHeal ? 0.18 : 0.12) * anim;
                alphaBoost = Math.round(70 * anim);
            }
            if (changedHeart && !hpAnimHeal && anim > 0f) {
                // brief flicker on the heart that was just lost
                if (((System.nanoTime() / 50_000_000L) % 2L) == 0L) {
                    alphaBoost = 120;
                }
            }

            java.awt.geom.AffineTransform oldTx = g2.getTransform();
            if (scale != 1.0) {
                double cx = hx + heartW / 2.0;
                double cy = hy + heartH / 2.0;
                g2.translate(cx, cy);
                g2.scale(scale, scale);
                g2.translate(-cx, -cy);
            }

            drawPixelHeart(g2, hx, hy, heartW, heartH, filled, alphaBoost);

            g2.setTransform(oldTx);
        }
    }

    private void drawPixelHeart(Graphics2D g2, int x, int y, int w, int h, boolean filled, int alphaBoost) {
        // Retro pixel-art heart built from blocks (crisp at any scale).
        int cols = 13;
        int rows = 11;
        int px = Math.max(2, w / cols);
        int py = Math.max(2, h / rows);
        int gridW = px * cols;
        int gridH = py * rows;
        int ox = x + (w - gridW) / 2;
        int oy = y + (h - gridH) / 2;

        // 1 = outline, 2 = body, 3 = dark shade, 4 = highlight, 0 = empty
        int[][] shape = {
                {0,0,1,1,1,0,0,0,1,1,1,0,0},
                {0,1,2,2,2,1,0,1,2,2,2,1,0},
                {1,2,4,4,2,2,1,2,2,2,2,2,1},
                {1,2,4,2,2,2,2,2,2,2,2,2,1},
                {1,2,2,2,2,2,2,2,2,2,2,2,1},
                {1,2,2,2,2,2,2,2,2,2,2,3,1},
                {0,1,2,2,2,2,2,2,2,2,3,1,0},
                {0,0,1,2,2,2,2,2,2,3,1,0,0},
                {0,0,0,1,2,2,2,2,3,1,0,0,0},
                {0,0,0,0,1,2,2,3,1,0,0,0,0},
                {0,0,0,0,0,1,1,1,0,0,0,0,0}
        };

        Color outline = filled ? new Color(43, 14, 20) : new Color(78, 84, 92);
        Color body = filled ? new Color(229, 40, 62) : new Color(31, 36, 43);
        Color shade = filled ? new Color(166, 24, 42) : new Color(24, 28, 34);
        Color hi = filled ? new Color(255, 168, 180) : new Color(52, 58, 66);
        Color hi2 = filled ? Color.WHITE : new Color(70, 76, 84);

        if (alphaBoost > 0 && filled) {
            body = brighten(body, alphaBoost);
            shade = brighten(shade, alphaBoost / 2);
            hi = brighten(hi, alphaBoost / 3);
        }

        Object oldHint = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int v = shape[row][col];
                if (v == 0) {
                    continue;
                }
                Color c;
                if (v == 1) c = outline;
                else if (v == 2) c = body;
                else if (v == 3) c = shade;
                else c = (row <= 2 && col <= 3) ? hi2 : hi;
                g2.setColor(c);
                g2.fillRect(ox + col * px, oy + row * py, px, py);
            }
        }
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldHint);
    }

    private static Color brighten(Color c, int amount) {
        int a = Math.max(0, Math.min(255, amount));
        return new Color(
                Math.min(255, c.getRed() + a),
                Math.min(255, c.getGreen() + a),
                Math.min(255, c.getBlue() + a),
                c.getAlpha());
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

    /** Borderless power icon above centered, shadowed labels. */
    private static class PowerButton extends JButton {

        private final String label;
        private final String shortcut;
        private ImageIcon icon;
        private boolean dimmed;
        private boolean hovering;

        PowerButton(String label, String shortcut, BufferedImage image) {
            super();
            this.label = label;
            this.shortcut = shortcut;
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

        void setIconImage(BufferedImage image) {
            this.icon = image == null ? null : new ImageIcon(image);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                if (hovering && !dimmed) {
                    g2.setColor(new Color(255, 220, 70, 55));
                    g2.fillRoundRect(1, 1, getWidth() - 2, Math.max(44, getHeight() - 10), 12, 12);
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

                Font shortcutFont = getFont().deriveFont(Font.PLAIN, Math.max(9f, getFont().getSize2D() - 1f));
                g2.setFont(shortcutFont);
                FontMetrics sfm = g2.getFontMetrics();
                String shortcutText = "[" + shortcut + "]";
                int sx = (getWidth() - sfm.stringWidth(shortcutText)) / 2;
                int sBaseline = baseline + sfm.getAscent() + 2;
                g2.setColor(new Color(0, 0, 0, 160));
                g2.drawString(shortcutText, sx + 1, sBaseline + 1);
                g2.setColor(new Color(255, 230, 140));
                g2.drawString(shortcutText, sx, sBaseline);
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

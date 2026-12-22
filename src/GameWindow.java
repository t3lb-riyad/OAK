import java.awt.Color;
import java.awt.Dimension;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/** Main application frame: owns shared managers and switches UI cards. */
public class GameWindow extends JFrame {

    public static final int CANVAS_WIDTH = 1280;
    public static final int CANVAS_HEIGHT = 720;

    public static final String CARD_CUTSCENE = "CUTSCENE";
    public static final String CARD_MENU = "MENU";
    public static final String CARD_SELECT = "SELECT";
    public static final String CARD_MAP = "MAP";
    public static final String CARD_LOADING = "LOADING";
    public static final String CARD_BATTLE = "BATTLE";
    public static final String CARD_VICTORY = "VICTORY";

    private AssetManager assetManager = new AssetManager();
    private SoundManager soundManager = new SoundManager();
    private DataManager dataManager = new DataManager();
    private GestionJeu gestionJeu = new GestionJeu();
    private Personnage selectedHero = new Riyad();
    private int currentStage = 1;

    private final JPanel viewport = new JPanel(null) {
        @Override
        public void doLayout() {
            layoutActiveCard();
        }
    };
    private final CutscenePanel cutscenePanel;
    private final MainMenuPanel mainMenuPanel;
    private final CharacterSelectPanel characterSelectPanel;
    private final MapPanel mapPanel;
    private final StageLoadingPanel stageLoadingPanel;
    private final BattlePanel battlePanel;
    private final VictoryPanel victoryPanel;

    private ScaledGamePanel activePanel;
    private double uiScale = 1.0;
    private int uiOffsetX = 0;
    private int uiOffsetY = 0;
    private boolean fullscreen = false;
    private Rectangle savedWindowBounds;

    public GameWindow() {
        super("OAK");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                stopAnimatedTimers();
            }
        });
        setResizable(false);

        viewport.setBackground(Color.BLACK);
        viewport.setPreferredSize(new Dimension(CANVAS_WIDTH, CANVAS_HEIGHT));

        cutscenePanel = new CutscenePanel(this);
        mainMenuPanel = new MainMenuPanel(this);
        characterSelectPanel = new CharacterSelectPanel(this);
        mapPanel = new MapPanel(this);
        stageLoadingPanel = new StageLoadingPanel(this);
        battlePanel = new BattlePanel(this);
        victoryPanel = new VictoryPanel(this);

        addCard(cutscenePanel);
        addCard(mainMenuPanel);
        addCard(characterSelectPanel);
        addCard(mapPanel);
        addCard(stageLoadingPanel);
        addCard(battlePanel);
        addCard(victoryPanel);

        setContentPane(viewport);
        bindGlobalKeys();
        pack();
        setLocationRelativeTo(null);

        soundManager.setMusicVolume(gestionJeu.getMusicVolume());
        soundManager.setSfxVolume(gestionJeu.getSfxVolume());
        soundManager.playMusic("theme_song.wav");
        showCutscene();
    }

    public void showCutscene() {
        stopAnimatedTimers();
        cutscenePanel.onShow();
        showCard(cutscenePanel);
    }

    public void showMenu() {
        stopAnimatedTimers();
        soundManager.stopSfx("winning.wav");
        soundManager.stopSfx("game_over_pl.wav");
        soundManager.resumeMusic();
        mainMenuPanel.onShow();
        showCard(mainMenuPanel);
    }

    public void showCharacterSelect() {
        stopAnimatedTimers();
        soundManager.stopSfx("winning.wav");
        soundManager.stopSfx("game_over_pl.wav");
        soundManager.resumeMusic();
        characterSelectPanel.onShow();
        showCard(characterSelectPanel);
    }

    public void showMap() {
        stopAnimatedTimers();
        soundManager.stopSfx("winning.wav");
        soundManager.stopSfx("game_over_pl.wav");
        soundManager.resumeMusic();
        mapPanel.refresh();
        showCard(mapPanel);
    }

    public void startStageLoading(int stage) {
        if (!isValidStage(stage)) {
            return;
        }
        stopAnimatedTimers();
        soundManager.stopSfx("game_over_pl.wav");
        soundManager.resumeMusic();
        currentStage = stage;
        Monstre monster = MonsterFactory.createMonster(stage);
        stageLoadingPanel.prepareStage(monster);
        showCard(stageLoadingPanel);
    }

    public void startBattle(int stage) {
        if (!isValidStage(stage)) {
            return;
        }
        stopAnimatedTimers();
        soundManager.stopSfx("game_over_pl.wav");
        soundManager.resumeMusic();
        currentStage = stage;
        battlePanel.startStage(stage);
        showCard(battlePanel);
    }

    public void showVictory() {
        stopAnimatedTimers();
        soundManager.stopSfx("game_over_pl.wav");
        soundManager.stopAllSfx();
        soundManager.pauseMusic();
        victoryPanel.onShow();
        showCard(victoryPanel);
    }

    public void openSettings() {
        SettingsDialog dialog = new SettingsDialog(this);
        dialog.setVisible(true);
    }

    public void toggleFullscreen() {
        ScaledGamePanel panelBefore = activePanel;
        if (!fullscreen) {
            savedWindowBounds = getBounds();
            Rectangle screenBounds = getCurrentScreenBounds();
            dispose();
            setUndecorated(true);
            setResizable(false);
            setBounds(screenBounds);
            fullscreen = true;
            setVisible(true);
            toFront();
        } else {
            Rectangle restore = savedWindowBounds;
            dispose();
            setUndecorated(false);
            setResizable(false);
            fullscreen = false;
            if (restore != null && restore.width > 0 && restore.height > 0) {
                setBounds(restore);
            } else {
                viewport.setPreferredSize(new Dimension(CANVAS_WIDTH, CANVAS_HEIGHT));
                pack();
                setLocationRelativeTo(null);
            }
            setVisible(true);
            toFront();
        }
        showCard(panelBefore);
        viewport.revalidate();
        viewport.repaint();
        if (activePanel == battlePanel) {
            battlePanel.onFullscreenToggled();
        }
        restoreFocusForActivePanel();
    }

    public boolean isFullscreen() {
        return fullscreen;
    }

    public double getUiScale() {
        return uiScale;
    }

    public int getUiOffsetX() {
        return uiOffsetX;
    }

    public int getUiOffsetY() {
        return uiOffsetY;
    }

    public void refreshLayout() {
        layoutActiveCard();
        viewport.revalidate();
        viewport.repaint();
    }

    public AssetManager getAssetManager() {
        return assetManager;
    }

    public void setAssetManager(AssetManager assetManager) {
        this.assetManager = assetManager;
    }

    public SoundManager getSoundManager() {
        return soundManager;
    }

    public void setSoundManager(SoundManager soundManager) {
        this.soundManager = soundManager;
    }

    public DataManager getDataManager() {
        return dataManager;
    }

    public void setDataManager(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    public GestionJeu getGestionJeu() {
        return gestionJeu;
    }

    public void setGestionJeu(GestionJeu gestionJeu) {
        this.gestionJeu = gestionJeu;
    }

    public Personnage getSelectedHero() {
        return selectedHero;
    }

    public void setSelectedHero(Personnage selectedHero) {
        this.selectedHero = selectedHero;
    }

    public int getCurrentStage() {
        return currentStage;
    }

    public void setCurrentStage(int currentStage) {
        this.currentStage = currentStage;
    }

    private void addCard(ScaledGamePanel panel) {
        panel.setVisible(false);
        viewport.add(panel);
    }

    private void showCard(ScaledGamePanel panel) {
        if (panel == null) {
            panel = mainMenuPanel;
        }
        for (java.awt.Component component : viewport.getComponents()) {
            component.setVisible(component == panel);
        }
        activePanel = panel;
        layoutActiveCard();
        viewport.repaint();
        restoreFocusForActivePanel();
    }

    private void layoutActiveCard() {
        int width = Math.max(1, viewport.getWidth());
        int height = Math.max(1, viewport.getHeight());
        uiScale = Math.min(width / (double) CANVAS_WIDTH, height / (double) CANVAS_HEIGHT);
        if (uiScale <= 0) {
            uiScale = 1.0;
        }
        int scaledWidth = (int) Math.round(CANVAS_WIDTH * uiScale);
        int scaledHeight = (int) Math.round(CANVAS_HEIGHT * uiScale);
        uiOffsetX = (width - scaledWidth) / 2;
        uiOffsetY = (height - scaledHeight) / 2;
        if (activePanel != null) {
            activePanel.setBounds(uiOffsetX, uiOffsetY, scaledWidth, scaledHeight);
            activePanel.doLayout();
        }
    }

    private void restoreFocusForActivePanel() {
        ScaledGamePanel requested = activePanel;
        SwingUtilities.invokeLater(() -> {
            if (activePanel != requested || requested == null) {
                return;
            }
            if (requested == battlePanel) {
                battlePanel.requestTypingFocus();
            } else {
                requested.requestFocusInWindow();
            }
        });
    }

    private void bindGlobalKeys() {
        InputMap inputMap = viewport.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = viewport.getActionMap();
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), "oak-toggle-fullscreen");
        actionMap.put("oak-toggle-fullscreen", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleFullscreen();
            }
        });
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), "oak-toggle-fullscreen");
        getRootPane().getActionMap().put("oak-toggle-fullscreen", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleFullscreen();
            }
        });
    }

    private Rectangle getCurrentScreenBounds() {
        GraphicsDevice device = getGraphicsConfiguration() == null
                ? GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
                : getGraphicsConfiguration().getDevice();
        if (device == null) {
            device = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        }
        if (device != null && device.getDefaultConfiguration() != null) {
            return device.getDefaultConfiguration().getBounds();
        }
        return new Rectangle(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);
    }

    private void stopAnimatedTimers() {
        cutscenePanel.stopTimers();
        mainMenuPanel.stopTimers();
        stageLoadingPanel.stopTimers();
        battlePanel.stopTimers();
        victoryPanel.stopTimers();
    }

    private static boolean isValidStage(int stage) {
        return stage >= 1 && stage <= MonsterFactory.TOTAL_STAGES;
    }
}

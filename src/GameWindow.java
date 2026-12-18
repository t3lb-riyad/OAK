import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import javax.swing.JFrame;
import javax.swing.JPanel;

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

    private final JPanel cards = new JPanel(new CardLayout());
    private final CutscenePanel cutscenePanel;
    private final MainMenuPanel mainMenuPanel;
    private final CharacterSelectPanel characterSelectPanel;
    private final MapPanel mapPanel;
    private final StageLoadingPanel stageLoadingPanel;
    private final BattlePanel battlePanel;
    private final VictoryPanel victoryPanel;

    public GameWindow() {
        super("OAK");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        // Fixed canvas: pack() sizes the frame around this exact client area,
        // so the OS title bar never shrinks the 1280x720 game surface.
        cards.setPreferredSize(new Dimension(CANVAS_WIDTH, CANVAS_HEIGHT));

        cutscenePanel = new CutscenePanel(this);
        mainMenuPanel = new MainMenuPanel(this);
        characterSelectPanel = new CharacterSelectPanel(this);
        mapPanel = new MapPanel(this);
        stageLoadingPanel = new StageLoadingPanel(this);

        battlePanel = new BattlePanel(this);
        victoryPanel = new VictoryPanel(this);

        cards.add(cutscenePanel, CARD_CUTSCENE);
        cards.add(mainMenuPanel, CARD_MENU);
        cards.add(characterSelectPanel, CARD_SELECT);
        cards.add(mapPanel, CARD_MAP);
        cards.add(stageLoadingPanel, CARD_LOADING);
        cards.add(battlePanel, CARD_BATTLE);
        cards.add(victoryPanel, CARD_VICTORY);

        add(cards, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(null);

        soundManager.playMusic("bg_music.wav");
        showCutscene();
    }

    public void showCutscene() {
        stopAnimatedTimers();
        cutscenePanel.onShow();
        showCard(CARD_CUTSCENE);
    }

    public void showMenu() {
        stopAnimatedTimers();
        mainMenuPanel.onShow();
        showCard(CARD_MENU);
    }

    public void showCharacterSelect() {
        stopAnimatedTimers();
        characterSelectPanel.onShow();
        showCard(CARD_SELECT);
    }

    public void showMap() {
        stopAnimatedTimers();
        mapPanel.refresh();
        showCard(CARD_MAP);
    }

    public void startStageLoading(int stage) {
        if (!isValidStage(stage)) {
            return;
        }
        stopAnimatedTimers();
        currentStage = stage;
        Monstre monster = MonsterFactory.createMonster(stage);
        stageLoadingPanel.prepareStage(monster);
        showCard(CARD_LOADING);
    }

    public void startBattle(int stage) {
        if (!isValidStage(stage)) {
            return;
        }
        stopAnimatedTimers();
        currentStage = stage;
        battlePanel.startStage(stage);
        showCard(CARD_BATTLE);
    }

    public void showVictory() {
        stopAnimatedTimers();
        victoryPanel.onShow();
        showCard(CARD_VICTORY);
    }

    public void openSettings() {
        SettingsDialog dialog = new SettingsDialog(this);
        dialog.setVisible(true);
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

    private void showCard(String name) {
        CardLayout layout = (CardLayout) cards.getLayout();
        layout.show(cards, name);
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

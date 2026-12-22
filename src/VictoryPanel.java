import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;

/** Final celebration screen with grounded heroes, confetti, and run summary. */
public class VictoryPanel extends ScaledGamePanel {

    private static final int CANVAS_WIDTH = 1280;
    private static final int CANVAS_HEIGHT = 720;
    private static final int GROUND_Y = 670; // same walkway baseline as CutscenePanel
    private static final int TICK_MS = 30;
    private static final Color GOLD = new Color(255, 220, 40);

    private static final int BTN_Y = 16;
    private static final int BTN_H = 44;
    private static final int BTN_W = 280;
    private static final int BTN_GAP = 50;
    private static final int BTN_LEFT = (CANVAS_WIDTH - (BTN_W * 3 + BTN_GAP * 2)) / 2; // 170

    private static final int BANNER_X = 290;
    private static final int BANNER_Y = 72;
    private static final int BANNER_W = 700;
    private static final int BANNER_H = 72;

    private static final int REPORT_X = 330;
    private static final int REPORT_Y = 156;
    private static final int REPORT_W = 620;
    private static final int REPORT_H = 148;

    private static class Confetti {
        private double x;
        private double y;
        private final double vx;
        private final double vy;
        private final int size;
        private final Color color;
        private double spin;

        Confetti(double x, double y, double vx, double vy, int size, Color color) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.size = size;
            this.color = color;
            this.spin = 0;
        }
    }

    private final GameWindow game;
    private final Timer animationTimer;
    private final Random random = new Random();
    private final List<Confetti> confetti = new ArrayList<>();
    private final JButton leaderboardButton;
    private final JButton playAgainButton;
    private final JButton menuButton;

    private final BufferedImage background;
    private final BufferedImage professorImage;
    private final BufferedImage[] heroImages = new BufferedImage[3];

    // Character layout (box sizes chosen so visible tops stay well below FINAL REPORT).
    private static final int PROF_W = 230;
    private static final int PROF_H = 275;
    private static final int HERO_W = 200;
    private static final int HERO_H = 255;
    private static final int[] CHAR_CENTERS_X = { 260, 500, 760, 1000 };

    private int tickCount = 0;

    public VictoryPanel(GameWindow game) {
        super(game);
        this.game = game;
        setOpaque(false);

        background = game.getAssetManager().getScaledImage("bg_cutscene.jpg", CANVAS_WIDTH, CANVAS_HEIGHT);
        professorImage = game.getAssetManager().getScaledImageFit("char_professor.png", PROF_W, PROF_H);
        String[] files = { "char_riyad.png", "char_riham.png", "char_meriem.png" };
        for (int i = 0; i < files.length; i++) {
            heroImages[i] = game.getAssetManager().getScaledImageFit(files[i], HERO_W, HERO_H);
        }

        leaderboardButton = createButton("Leaderboard", e -> openLeaderboard());
        playAgainButton = createButton("Play Again (Map)", e -> game.showMap());
        menuButton = createButton("Main Menu", e -> game.showMenu());
        add(leaderboardButton);
        add(playAgainButton);
        add(menuButton);

        animationTimer = new Timer(TICK_MS, e -> advanceAnimation());
        bindEscape();
        seedConfetti();
        onScaleChanged();
    }

    public void onShow() {
        stopTimers();
        tickCount = 0;
        confetti.clear();
        seedConfetti();
        // Fresh data is read from GestionJeu/selectedHero during paint (no cached summary fields).
        game.getSoundManager().playSfx("winning.wav");
        animationTimer.start();
        repaint();
    }

    public void stopTimers() {
        animationTimer.stop();
    }

    @Override
    protected void onScaleChanged() {
        setScaledBounds(leaderboardButton, BTN_LEFT, BTN_Y, BTN_W, BTN_H);
        setScaledBounds(playAgainButton, BTN_LEFT + BTN_W + BTN_GAP, BTN_Y, BTN_W, BTN_H);
        setScaledBounds(menuButton, BTN_LEFT + (BTN_W + BTN_GAP) * 2, BTN_Y, BTN_W, BTN_H);
        styleButton(leaderboardButton);
        styleButton(playAgainButton);
        styleButton(menuButton);
    }

    private void seedConfetti() {
        Color[] colors = {
            new Color(255, 80, 90), new Color(80, 200, 255), new Color(255, 220, 40),
            new Color(120, 240, 140), new Color(220, 140, 255)
        };
        for (int i = 0; i < 90; i++) {
            confetti.add(new Confetti(random.nextInt(CANVAS_WIDTH), -random.nextInt(CANVAS_HEIGHT),
                    0.4 + random.nextDouble() * 1.4, 0.9 + random.nextDouble() * 1.6,
                    5 + random.nextInt(7), colors[random.nextInt(colors.length)]));
        }
    }

    private void advanceAnimation() {
        tickCount++;
        for (Confetti piece : confetti) {
            piece.x += piece.vx + Math.sin((tickCount + piece.y) / 30.0) * 0.5;
            piece.y += piece.vy;
            piece.spin += 0.08;
            if (piece.y > CANVAS_HEIGHT + 20) {
                piece.y = -20;
                piece.x = random.nextInt(CANVAS_WIDTH);
            }
        }
        repaint();
    }

    private JButton createButton(String text, java.awt.event.ActionListener listener) {
        JButton button = new JButton(text);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(listener);
        return button;
    }

    private void styleButton(JButton button) {
        button.setFont(scaledFont("SansSerif", Font.BOLD, 16));
        button.setForeground(new Color(30, 30, 20));
        button.setBackground(GOLD);
        button.setBorder(BorderFactory.createLineBorder(new Color(120, 90, 20), Math.max(1, sx(2)), true));
        button.setOpaque(true);
    }

    private void bindEscape() {
        InputMap inputMap = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();
        inputMap.put(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0), "oak-victory-menu");
        actionMap.put("oak-victory-menu", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                game.showMenu();
            }
        });
    }

    private void openLeaderboard() {
        JDialog dialog = new JDialog(game, "Leaderboard", true);
        dialog.setSize(620, 380);
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(game);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(new Color(28, 34, 42));
        root.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        List<GestionJeu.PlayerRecord> records = game.getGestionJeu().getLeaderboard();
        if (records.isEmpty()) {
            JLabel empty = new JLabel("No records yet - clear a stage to appear here!",
                    SwingConstants.CENTER);
            empty.setForeground(new Color(220, 224, 230));
            root.add(empty, BorderLayout.CENTER);
        } else {
            String[] columns = { "Rank", "Player", "Score", "Unlocked Stage", "Hero" };
            DefaultTableModel model = new DefaultTableModel(columns, 0);
            int rank = 1;
            for (GestionJeu.PlayerRecord record : records) {
                model.addRow(new Object[] { rank++, record.getName(), record.getTotalScore(),
                        record.getUnlockedStage(), record.getLastHero() });
            }
            JTable table = new JTable(model);
            table.setRowHeight(24);
            table.setSelectionBackground(new Color(255, 215, 0, 60));
            root.add(new JScrollPane(table), BorderLayout.CENTER);
        }

        JButton close = new JButton("Close");
        close.setFocusPainted(false);
        close.addActionListener(e -> dialog.dispose());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setOpaque(false);
        bottom.add(close);
        root.add(bottom, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            applyLogicalTransform(g2);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            if (background != null) {
                g2.drawImage(background, 0, 0, null);
            } else {
                g2.setColor(new Color(24, 32, 52));
                g2.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);
            }
            g2.setColor(new Color(0, 0, 0, 70));
            g2.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);

            // Confetti is drawn strictly behind characters (and behind UI).
            drawConfetti(g2);

            // Characters stand still on the walkway (no bounce/float). Nothing is drawn after them.
            drawCelebrants(g2);

            // UI is laid out above the tallest character's head with clear breathing room.
            drawBanner(g2);
            drawSummaryCard(g2);
        } finally {
            g2.dispose();
        }
    }

    private void drawConfetti(Graphics2D g2) {
        for (Confetti piece : confetti) {
            Graphics2D local = (Graphics2D) g2.create();
            try {
                local.translate(piece.x, piece.y);
                local.rotate(piece.spin);
                local.setColor(piece.color);
                local.fillRect(-piece.size / 2, -piece.size / 2, piece.size, piece.size / 2);
            } finally {
                local.dispose();
            }
        }
    }

    private void drawCelebrants(Graphics2D g2) {
        // Order: professor, Riyad, Riham, Meriem (all grounded, static).
        BufferedImage[] cast = new BufferedImage[] { professorImage, heroImages[0], heroImages[1], heroImages[2] };
        int[] widths = { PROF_W, HERO_W, HERO_W, HERO_W };
        int[] heights = { PROF_H, HERO_H, HERO_H, HERO_H };

        for (int i = 0; i < cast.length; i++) {
            BufferedImage image = cast[i];
            int centerX = CHAR_CENTERS_X[i];
            int drawW = image != null ? image.getWidth() : widths[i];
            int drawH = image != null ? image.getHeight() : heights[i];
            int bottomPad = visibleBottomPadding(image);
            int drawX = centerX - drawW / 2;
            int drawY = GROUND_Y - drawH + 1 + bottomPad; // visible foot edge aligned to GROUND_Y

            drawGroundShadow(g2, centerX, GROUND_Y, Math.max(90, (int) (drawW * 0.58)), 16);

            if (image != null) {
                g2.drawImage(image, drawX, drawY, null);
            } else {
                g2.setColor(i == 0 ? new Color(230, 230, 220) : GOLD);
                g2.fillRoundRect(drawX, drawY, drawW, drawH, 20, 20);
            }
        }
    }

    private int visibleBottomPadding(BufferedImage image) {
        if (image == null) {
            return 0;
        }
        for (int y = image.getHeight() - 1; y >= 0; y--) {
            for (int x = 0; x < image.getWidth(); x++) {
                int alpha = (image.getRGB(x, y) >>> 24) & 0xFF;
                if (alpha > 15) {
                    return (image.getHeight() - 1) - y;
                }
            }
        }
        return 0;
    }

    private void drawGroundShadow(Graphics2D g2, int centerX, int groundY, int w, int h) {
        g2.setColor(new Color(0, 0, 0, 55));
        g2.fillOval(centerX - w / 2, groundY - (h / 2), w, h);
        g2.setColor(new Color(0, 0, 0, 35));
        g2.fillOval(centerX - (w * 2) / 6, groundY - (h / 3), (w * 2) / 3, (h * 2) / 3);
    }

    private void drawBanner(Graphics2D g2) {
        g2.setColor(new Color(10, 14, 22, 210));
        g2.fillRoundRect(BANNER_X, BANNER_Y, BANNER_W, BANNER_H, 20, 20);
        g2.setColor(new Color(255, 215, 0, 180));
        g2.drawRoundRect(BANNER_X, BANNER_Y, BANNER_W, BANNER_H, 20, 20);

        g2.setColor(GOLD);
        g2.setFont(new Font("SansSerif", Font.BOLD, 40));
        drawCentered(g2, "OAK - VICTORY!", CANVAS_WIDTH / 2, BANNER_Y + 34);
        g2.setColor(new Color(235, 240, 250));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 17));
        drawCentered(g2, "You united and saved the university!", CANVAS_WIDTH / 2, BANNER_Y + 60);
    }

    private void drawSummaryCard(Graphics2D g2) {
        g2.setColor(new Color(12, 18, 26, 220));
        g2.fillRoundRect(REPORT_X, REPORT_Y, REPORT_W, REPORT_H, 20, 20);
        g2.setColor(new Color(255, 215, 0, 180));
        g2.drawRoundRect(REPORT_X, REPORT_Y, REPORT_W, REPORT_H, 20, 20);

        g2.setColor(new Color(255, 220, 70));
        g2.setFont(new Font("SansSerif", Font.BOLD, 18));
        drawCentered(g2, "FINAL REPORT", REPORT_X + REPORT_W / 2, REPORT_Y + 28);

        GestionJeu gestion = game.getGestionJeu();
        Personnage hero = game.getSelectedHero() == null ? new Riyad() : game.getSelectedHero();
        String heroName = gestion.getSelectedHeroName().isEmpty()
                ? hero.getShortName() : gestion.getSelectedHeroName();

        String[] left = {
            "Player Name: " + gestion.getPlayerName(),
            "Hero used: " + heroName,
            "Total Score: " + gestion.getTotalScore()
        };
        String[] right = {
            "Unlocked Stage: " + gestion.getUnlockedStage() + " / 10",
            "Progress saved to scores.txt",
            "University status: SAVED"
        };

        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g2.setColor(new Color(235, 240, 250));
        FontMetrics metrics = g2.getFontMetrics();
        int leftX = REPORT_X + 36;
        int rightX = REPORT_X + REPORT_W / 2 + 20;
        int leftMax = rightX - leftX - 12;
        int rightMax = REPORT_X + REPORT_W - 16 - rightX;
        int lineY = REPORT_Y + 62;
        for (int i = 0; i < left.length; i++) {
            g2.drawString(clampText(metrics, left[i], leftMax), leftX, lineY);
            g2.drawString(clampText(metrics, right[i], rightMax), rightX, lineY);
            lineY += 28;
        }
    }

    private void drawCentered(Graphics2D g2, String text, int centerX, int y) {
        FontMetrics metrics = g2.getFontMetrics();
        g2.drawString(text, centerX - metrics.stringWidth(text) / 2, y);
    }
}

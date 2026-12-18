import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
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
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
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

/** Final celebration screen with bouncing heroes, confetti and run summary. */
public class VictoryPanel extends JPanel {

    private static final int CANVAS_WIDTH = 1280;
    private static final int CANVAS_HEIGHT = 720;
    private static final int TICK_MS = 30;
    private static final Color GOLD = new Color(255, 220, 40);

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

    private final BufferedImage background;
    private final BufferedImage professorImage;
    private final BufferedImage[] heroImages = new BufferedImage[3];

    private int tickCount = 0;

    public VictoryPanel(GameWindow game) {
        this.game = game;
        setLayout(null);
        setPreferredSize(new Dimension(CANVAS_WIDTH, CANVAS_HEIGHT));
        setBackground(new Color(20, 26, 36));

        background = game.getAssetManager().getScaledImage("bg_cutscene.jpg", CANVAS_WIDTH, CANVAS_HEIGHT);
        professorImage = game.getAssetManager().getScaledImageFit("char_professor.png", 240, 280);
        String[] files = { "char_riyad.png", "char_riham.png", "char_meriem.png" };
        for (int i = 0; i < files.length; i++) {
            heroImages[i] = game.getAssetManager().getScaledImageFit(files[i], 210, 250);
        }

        add(createButton("Leaderboard", 150, e -> openLeaderboard()));
        add(createButton("Play Again (Map)", 470, e -> game.showMap()));
        add(createButton("Main Menu", 830, e -> game.showMenu()));

        animationTimer = new Timer(TICK_MS, e -> advanceAnimation());
        bindEscape();
        seedConfetti();
    }

    public void onShow() {
        stopTimers();
        tickCount = 0;
        confetti.clear();
        seedConfetti();
        animationTimer.start();
        repaint();
    }

    public void stopTimers() {
        animationTimer.stop();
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

    private JButton createButton(String text, int x, java.awt.event.ActionListener listener) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 16));
        button.setForeground(new Color(30, 30, 20));
        button.setBackground(GOLD);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createLineBorder(new Color(120, 90, 20), 2, true));
        button.setBounds(x, 626, 300, 48);
        button.addActionListener(listener);
        return button;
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
            JLabel empty = new JLabel("No records yet — clear a stage to appear here!",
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
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (background != null) {
                g2.drawImage(background, 0, 0, null);
            } else {
                g2.setColor(new Color(24, 32, 52));
                g2.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);
            }
            g2.setColor(new Color(0, 0, 0, 80));
            g2.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);

            drawConfetti(g2);
            drawCelebrants(g2);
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
        int groundY = 600;
        BufferedImage[] cast = new BufferedImage[] { professorImage,
                heroImages[0], heroImages[1], heroImages[2] };
        int[] centers = { 210, 500, 780, 1060 };
        int[] heights = { 280, 250, 250, 250 };
        for (int i = 0; i < cast.length; i++) {
            double bounce = Math.abs(Math.sin((tickCount + i * 9) / 12.0)) * 22;
            BufferedImage image = cast[i];
            if (image != null) {
                g2.drawImage(image, centers[i] - image.getWidth() / 2,
                        groundY - image.getHeight() - (int) bounce, null);
            } else {
                g2.setColor(i == 0 ? new Color(230, 230, 220) : GOLD);
                g2.fillRoundRect(centers[i] - 45, groundY - 150 - (int) bounce, 90, 150, 20, 20);
            }
            g2.setColor(new Color(255, 215, 0, 90));
            g2.fillOval(centers[i] - 70, groundY + 4, 140, 12);
        }
    }

    private void drawBanner(Graphics2D g2) {
        g2.setColor(new Color(10, 14, 22, 210));
        g2.fillRoundRect(240, 26, 800, 110, 24, 24);
        g2.setColor(GOLD);
        g2.setFont(new Font("SansSerif", Font.BOLD, 48));
        drawCentered(g2, "OAK — VICTORY!", CANVAS_WIDTH / 2, 82);
        g2.setColor(new Color(235, 240, 250));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 21));
        drawCentered(g2, "You united and saved the university!", CANVAS_WIDTH / 2, 116);
    }

    private void drawSummaryCard(Graphics2D g2) {
        int x = 340;
        int y = 168;
        int width = 600;
        int height = 226;
        g2.setColor(new Color(12, 18, 26, 220));
        g2.fillRoundRect(x, y, width, height, 20, 20);
        g2.setColor(new Color(255, 215, 0, 200));
        g2.setFont(new Font("SansSerif", Font.BOLD, 20));
        drawCentered(g2, "FINAL REPORT", x + width / 2, y + 32);

        GestionJeu gestion = game.getGestionJeu();
        Personnage hero = game.getSelectedHero() == null ? new Riyad() : game.getSelectedHero();
        String heroName = gestion.getSelectedHeroName().isEmpty()
                ? hero.getShortName() : gestion.getSelectedHeroName();
        String[] rows = {
            "Player Name: " + gestion.getPlayerName(),
            "Hero used: " + heroName,
            "Total Score: " + gestion.getTotalScore(),
            "Unlocked Stage: " + gestion.getUnlockedStage() + " / 10",
            "Progress saved to scores.txt"
        };
        g2.setFont(new Font("SansSerif", Font.PLAIN, 17));
        g2.setColor(new Color(235, 240, 250));
        int lineY = y + 68;
        for (String row : rows) {
            drawCentered(g2, row, x + width / 2, lineY);
            lineY += 28;
        }
    }

    private void drawCentered(Graphics2D g2, String text, int centerX, int y) {
        FontMetrics metrics = g2.getFontMetrics();
        g2.drawString(text, centerX - metrics.stringWidth(text) / 2, y);
    }
}

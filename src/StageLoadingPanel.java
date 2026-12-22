import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JProgressBar;
import javax.swing.Timer;

/** Pre-battle briefing: professor hint, monster preview and a timed loading bar. */
public class StageLoadingPanel extends ScaledGamePanel {

    private static final int LOAD_DURATION_MS = 2200;
    private static final int TICK_MS = 30;
    private static final int BUBBLE_X = 410;
    private static final int BUBBLE_Y = 205;
    private static final int BUBBLE_W = 610;
    private static final int BUBBLE_MIN_H = 240;
    private static final int BUBBLE_MAX_BOTTOM = 570;

    private final GameWindow game;
    private final Timer loadTimer;
    private final JProgressBar progressBar;
    private final JLabel titleLabel;
    private final JLabel subtitleLabel;
    private final JLabel readyLabel;
    private final JButton startButton;
    private final JButton backButton;

    private Monstre monster;
    private double progress = 0;

    public StageLoadingPanel(GameWindow game) {
        super(game);
        this.game = game;
        setOpaque(false);

        backButton = new JButton("Back");
        backButton.setForeground(Color.WHITE);
        backButton.setBackground(new Color(96, 102, 110));
        backButton.setFocusPainted(false);
        backButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        backButton.addActionListener(e -> {
            stopTimers();
            game.showMap();
        });
        add(backButton);

        titleLabel = new JLabel("", javax.swing.SwingConstants.CENTER);
        titleLabel.setForeground(new Color(255, 215, 0));
        add(titleLabel);

        subtitleLabel = new JLabel("", javax.swing.SwingConstants.CENTER);
        subtitleLabel.setForeground(new Color(255, 205, 95));
        subtitleLabel.setOpaque(false);
        add(subtitleLabel);

        progressBar = new JProgressBar(0, 100);
        progressBar.setForeground(new Color(120, 220, 120));
        progressBar.setBackground(new Color(40, 46, 54));
        progressBar.setStringPainted(true);
        add(progressBar);

        readyLabel = new JLabel("Ready!", javax.swing.SwingConstants.CENTER);
        readyLabel.setForeground(new Color(255, 225, 90));
        readyLabel.setVisible(false);
        add(readyLabel);

        startButton = createStartButton();
        startButton.setVisible(false);
        add(startButton);

        loadTimer = new Timer(TICK_MS, e -> advanceLoading());
        onScaleChanged();
    }

    public void prepareStage(Monstre monster) {
        stopTimers();
        this.monster = monster;
        String title = monster.getLevelTitle();
        if (title == null || title.trim().isEmpty()) {
            title = "Stage " + monster.getStageNumber() + " — " + monster.getName();
        }
        titleLabel.setText(title);
        String subtitle = monster.getLevelSubtitle();
        subtitleLabel.setText(subtitle == null ? "" : subtitle);
        subtitleLabel.setVisible(subtitle != null && !subtitle.isEmpty());
        progress = 0;
        progressBar.setValue(0);
        readyLabel.setVisible(false);
        startButton.setVisible(false);
        loadTimer.start();
        repaint();
    }

    public void stopTimers() {
        loadTimer.stop();
    }

    @Override
    protected void onScaleChanged() {
        setScaledBounds(backButton, 24, 20, 100, 38);
        backButton.setFont(scaledFont("SansSerif", Font.BOLD, 14));
        setScaledBounds(titleLabel, 280, 26, 720, 44);
        titleLabel.setFont(scaledFont("SansSerif", Font.BOLD, 28));
        setScaledBounds(subtitleLabel, 430, 72, 420, 36);
        subtitleLabel.setFont(scaledFont("SansSerif", Font.BOLD, 16));
        subtitleLabel.setBorder(BorderFactory.createLineBorder(
                new Color(255, 205, 95, 170), Math.max(1, sx(1)), true));
        setScaledBounds(progressBar, 340, 606, 600, 26);
        progressBar.setFont(scaledFont("SansSerif", Font.BOLD, 12));
        progressBar.setBorder(BorderFactory.createLineBorder(new Color(255, 215, 0),
                Math.max(1, sx(2)), true));
        setScaledBounds(readyLabel, 540, 560, 200, 34);
        readyLabel.setFont(scaledFont("SansSerif", Font.BOLD, 20));
        setScaledBounds(startButton, 530, 640, 220, 74);
        startButton.setFont(scaledFont("SansSerif", Font.BOLD, 18));
        updateStartIcon();
    }

    private void updateStartIcon() {
        BufferedImage normal = game.getAssetManager().getScaledImageFit("start.png", sx(220), sx(74));
        if (normal != null) {
            startButton.setIcon(new ImageIcon(normal));
            startButton.setText("");
            startButton.setContentAreaFilled(false);
            startButton.setBorderPainted(false);
        } else {
            startButton.setIcon(null);
            startButton.setText("START BATTLE");
            startButton.setContentAreaFilled(true);
            startButton.setBorder(BorderFactory.createLineBorder(new Color(210, 214, 220), Math.max(1, sx(3)), true));
        }
    }

    private void advanceLoading() {
        progress += 100.0 * TICK_MS / LOAD_DURATION_MS;
        if (progress >= 100.0) {
            progress = 100.0;
            loadTimer.stop();
            readyLabel.setVisible(true);
            startButton.setVisible(true);
        }
        progressBar.setValue((int) Math.round(progress));
        repaint();
    }

    private JButton createStartButton() {
        JButton button = new JButton();
        button.setForeground(Color.WHITE);
        button.setBackground(new Color(96, 102, 110));
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> {
            if (monster != null) {
                game.startBattle(monster.getStageNumber());
            }
        });
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (button.getIcon() == null) {
                    button.setBorder(BorderFactory.createLineBorder(new Color(255, 220, 40), Math.max(1, sx(4)), true));
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (button.getIcon() == null) {
                    button.setBorder(BorderFactory.createLineBorder(new Color(210, 214, 220), Math.max(1, sx(3)), true));
                }
            }
        });
        return button;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            applyLogicalTransform(g2);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawBackdrop(g2);
            if (monster == null) {
                return;
            }
            drawProfessor(g2);
            drawBubble(g2);
            drawMonsterPreview(g2);
        } finally {
            g2.dispose();
        }
    }

    private void drawBackdrop(Graphics2D g2) {
        BufferedImage background = null;
        if (monster != null) {
            background = game.getAssetManager().getScaledImage(
                    monster.getBackgroundFile(), GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT);
        }
        if (background != null) {
            g2.drawImage(background, 0, 0, null);
        } else {
            g2.setColor(new Color(28, 34, 44));
            g2.fillRect(0, 0, GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT);
        }
        g2.setColor(new Color(0, 0, 0, 165));
        g2.fillRect(0, 0, GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT);
    }

    private void drawProfessor(Graphics2D g2) {
        BufferedImage professor = game.getAssetManager()
                .getScaledImageFit("char_professor.png", 220, 250);
        if (professor != null) {
            g2.drawImage(professor, 175, 250, null);
        } else {
            g2.setColor(new Color(84, 92, 100));
            g2.fillRoundRect(175, 250, 220, 250, 24, 24);
        }
    }

    private void drawBubble(Graphics2D g2) {
        int bx = BUBBLE_X;
        int by = BUBBLE_Y;
        int bw = BUBBLE_W;
        Font hintFont = new Font("SansSerif", Font.PLAIN, 18);
        g2.setFont(hintFont);
        FontMetrics fm = g2.getFontMetrics();
        List<String> lines = wrap(g2, monster.getProfessorHint(), bw - 48);
        int lineHeight = fm.getHeight() + 6;
        int neededHeight = 70 + Math.max(0, lines.size() - 1) * lineHeight
                + fm.getDescent() + 24;
        int maxHeight = BUBBLE_MAX_BOTTOM - by;
        int bh = Math.max(BUBBLE_MIN_H, Math.min(maxHeight, neededHeight));

        g2.setColor(new Color(255, 255, 255, 242));
        g2.fillRoundRect(bx, by, bw, bh, 26, 26);
        g2.fillPolygon(new int[] { bx, bx - 8, bx + 4 },
                new int[] { by + 80, by + 100, by + 122 }, 3);
        g2.setStroke(new BasicStroke(3f));
        g2.setColor(new Color(255, 215, 0));
        g2.drawRoundRect(bx, by, bw, bh, 26, 26);
        g2.setStroke(new BasicStroke(1f));

        g2.setFont(new Font("SansSerif", Font.BOLD, 17));
        g2.setColor(new Color(150, 90, 40));
        g2.drawString("Professor's Warning", bx + 24, by + 34);

        g2.setFont(hintFont);
        g2.setColor(new Color(36, 40, 46));
        int maxLines = Math.max(1, (int) Math.floor(
                (bh - 70 - fm.getDescent() - 24) / (double) lineHeight) + 1);
        List<String> drawLines;
        if (lines.size() > maxLines) {
            drawLines = new ArrayList<>(lines.subList(0, maxLines - 1));
            drawLines.add(ellipsize(fm, lines.get(maxLines - 1), bw - 48));
        } else {
            drawLines = lines;
        }
        int y = by + 70;
        for (String line : drawLines) {
            g2.drawString(line, bx + 24, y);
            y += lineHeight;
        }
    }

    private void drawMonsterPreview(Graphics2D g2) {
        boolean flip = monster.isFlipHorizontal();
        BufferedImage preview = game.getAssetManager()
                .getScaledImageFitFlipped(monster.getImageFile(), 160, 160, flip);
        if (preview == null) {
            preview = game.getAssetManager()
                    .getScaledImageFitFlipped(monster.getLegacyImageFile(), 160, 160, flip);
        }
        int x = 1060;
        int y = 380;
        g2.setColor(new Color(12, 16, 22, 220));
        g2.fillRoundRect(x - 12, y - 12, 184, 200, 18, 18);
        g2.setColor(new Color(255, 215, 0));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(x - 12, y - 12, 184, 200, 18, 18);
        g2.setStroke(new BasicStroke(1f));
        if (preview != null) {
            g2.drawImage(preview, x + (160 - preview.getWidth()) / 2,
                    y + (160 - preview.getHeight()) / 2, null);
        } else {
            g2.setColor(new Color(100, 108, 116));
            g2.fillOval(x + 30, y + 30, 100, 100);
        }
        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        String name = monster.getName();
        g2.drawString(name, x + (160 - fm.stringWidth(name)) / 2, y + 180);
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
}

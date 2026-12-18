import java.awt.BasicStroke;
import java.awt.Color;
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
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.Timer;

/** Pre-battle briefing: professor hint, monster preview and a timed loading bar. */
public class StageLoadingPanel extends JPanel {

    private static final int LOAD_DURATION_MS = 2200;
    private static final int TICK_MS = 30;

    private final GameWindow game;
    private final Timer loadTimer;
    private final JProgressBar progressBar;
    private final JLabel titleLabel;
    private final JLabel readyLabel;
    private final JButton startButton;

    private Monstre monster;
    private double progress = 0;

    public StageLoadingPanel(GameWindow game) {
        this.game = game;
        setLayout(null);
        setPreferredSize(new java.awt.Dimension(GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT));

        JButton back = new JButton("Back");
        back.setFont(new Font("SansSerif", Font.BOLD, 14));
        back.setForeground(Color.WHITE);
        back.setBackground(new Color(96, 102, 110));
        back.setFocusPainted(false);
        back.setBounds(24, 20, 100, 38);
        back.addActionListener(e -> {
            stopTimers();
            game.showMap();
        });
        add(back);

        titleLabel = new JLabel("", javax.swing.SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        titleLabel.setForeground(new Color(255, 215, 0));
        titleLabel.setBounds(280, 28, 720, 46);
        add(titleLabel);

        progressBar = new JProgressBar(0, 100);
        progressBar.setBounds(340, 606, 600, 26);
        progressBar.setForeground(new Color(120, 220, 120));
        progressBar.setBackground(new Color(40, 46, 54));
        progressBar.setBorder(BorderFactory.createLineBorder(new Color(255, 215, 0), 2, true));
        progressBar.setStringPainted(true);
        add(progressBar);

        readyLabel = new JLabel("Ready!", javax.swing.SwingConstants.CENTER);
        readyLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        readyLabel.setForeground(new Color(255, 225, 90));
        readyLabel.setBounds(540, 560, 200, 34);
        readyLabel.setVisible(false);
        add(readyLabel);

        startButton = createStartButton();
        startButton.setVisible(false);
        add(startButton);

        loadTimer = new Timer(TICK_MS, e -> advanceLoading());
    }

    public void prepareStage(Monstre monster) {
        stopTimers();
        this.monster = monster;
        titleLabel.setText("Stage " + monster.getStageNumber() + " — " + monster.getName());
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
        BufferedImage normal = game.getAssetManager().getScaledImageFit("start.png", 220, 74);
        JButton button = new JButton();
        if (normal != null) {
            button.setIcon(new ImageIcon(normal));
        } else {
            button.setText("START BATTLE");
        }
        button.setFont(new Font("SansSerif", Font.BOLD, 18));
        button.setForeground(Color.WHITE);
        button.setBackground(new Color(96, 102, 110));
        button.setBorder(BorderFactory.createLineBorder(new Color(210, 214, 220), 3, true));
        button.setFocusPainted(false);
        button.setContentAreaFilled(normal == null);
        button.setBounds(530, 640, 220, 74);
        button.addActionListener(e -> {
            if (monster != null) {
                game.startBattle(monster.getStageNumber());
            }
        });
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setBorder(BorderFactory.createLineBorder(new Color(255, 220, 40), 4, true));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                button.setBorder(BorderFactory.createLineBorder(new Color(210, 214, 220), 3, true));
            }
        });
        return button;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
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
        int bx = 410;
        int by = 220;
        int bw = 560;
        int bh = 280;
        g2.setColor(new Color(255, 255, 255, 242));
        g2.fillRoundRect(bx, by, bw, bh, 26, 26);
        g2.fillPolygon(new int[] { bx, bx - 26, bx + 4 },
                new int[] { by + 80, by + 100, by + 122 }, 3);
        g2.setStroke(new BasicStroke(3f));
        g2.setColor(new Color(255, 215, 0));
        g2.drawRoundRect(bx, by, bw, bh, 26, 26);
        g2.setStroke(new BasicStroke(1f));

        g2.setFont(new Font("SansSerif", Font.BOLD, 17));
        g2.setColor(new Color(150, 90, 40));
        g2.drawString("Professor's Warning", bx + 24, by + 34);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 18));
        g2.setColor(new Color(36, 40, 46));
        FontMetrics fm = g2.getFontMetrics();
        List<String> lines = wrap(g2, monster.getProfessorHint(), bw - 48);
        int y = by + 70;
        for (String line : lines) {
            g2.drawString(line, bx + 24, y);
            y += fm.getHeight() + 6;
        }
    }

    private void drawMonsterPreview(Graphics2D g2) {
        BufferedImage preview = game.getAssetManager()
                .getScaledImageFit(monster.getImageFile(), 160, 160);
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

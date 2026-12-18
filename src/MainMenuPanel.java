import java.awt.AlphaComposite;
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
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.border.LineBorder;

/** Main menu: player card, professor dialogue, hero reveal and navigation. */
public class MainMenuPanel extends JPanel {

    private static final String PROFESSOR_LINE =
            "I have brought you here to unite in order to save the university.";

    private final GameWindow game;
    private final JTextField nameField;
    private final JLabel statsLabel;
    private final JButton playButton;
    private final JButton settingsButton;
    private final Timer typeTimer;

    private boolean hasShownOnce = false;
    private int charIndex = 0;
    private float reveal = 0f;
    private String typedText = "";

    public MainMenuPanel(GameWindow game) {
        this.game = game;
        setLayout(null);
        setPreferredSize(new java.awt.Dimension(GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT));

        nameField = new JTextField("Player", 12);
        nameField.setBounds(42, 112, 190, 30);
        nameField.setFont(new Font("SansSerif", Font.PLAIN, 15));
        add(nameField);

        JButton saveButton = new JButton("Save");
        saveButton.setBounds(42, 150, 96, 30);
        saveButton.setFocusPainted(false);
        saveButton.addActionListener(e -> {
            game.getGestionJeu().selectOrCreatePlayer(nameField.getText());
            refreshStats();
        });
        add(saveButton);

        statsLabel = new JLabel();
        statsLabel.setBounds(42, 190, 220, 24);
        statsLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        statsLabel.setForeground(new Color(255, 220, 90));
        add(statsLabel);

        playButton = createImageButton("play.png", 240, 80, 520, 596);
        playButton.addActionListener(e -> game.showCharacterSelect());
        add(playButton);

        settingsButton = createGearButton();
        settingsButton.addActionListener(e -> game.openSettings());
        add(settingsButton);

        typeTimer = new Timer(25, e -> advanceAnimation());
    }

    public void onShow() {
        stopTimers();
        refreshStats();
        if (hasShownOnce) {
            typedText = PROFESSOR_LINE;
            charIndex = PROFESSOR_LINE.length();
            reveal = 1f;
        } else {
            typedText = "";
            charIndex = 0;
            reveal = 0f;
            typeTimer.start();
        }
        hasShownOnce = true;
        repaint();
    }

    public void stopTimers() {
        typeTimer.stop();
    }

    private void refreshStats() {
        GestionJeu gestion = game.getGestionJeu();
        if (!nameField.getText().trim().isEmpty()) {
            nameField.setText(gestion.getPlayerName());
        }
        statsLabel.setText("Stage " + gestion.getUnlockedStage() + "/10 | Score: " + gestion.getTotalScore());
    }

    private void advanceAnimation() {
        if (charIndex < PROFESSOR_LINE.length()) {
            charIndex++;
            typedText = PROFESSOR_LINE.substring(0, charIndex);
        } else if (reveal < 1f) {
            reveal = Math.min(1f, reveal + 0.07f);
            if (reveal >= 1f) {
                typeTimer.stop();
            }
        } else {
            typeTimer.stop();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawBackground(g2);
            drawTitleBadge(g2);
            drawPlayerCard(g2);
            drawProfessorAndBubble(g2);
            drawHeroes(g2);
        } finally {
            g2.dispose();
        }
    }

    private void drawBackground(Graphics2D g2) {
        BufferedImage background = game.getAssetManager().getScaledImage(
                "bg_university_front.jpg", GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT);
        if (background != null) {
            g2.drawImage(background, 0, 0, null);
        } else {
            g2.setColor(new Color(28, 34, 44));
            g2.fillRect(0, 0, GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT);
        }
        g2.setColor(new Color(0, 0, 0, 60));
        g2.fillRect(0, 0, GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT);
    }

    private void drawTitleBadge(Graphics2D g2) {
        g2.setColor(new Color(12, 16, 22, 220));
        g2.fillRoundRect(525, 20, 230, 72, 20, 20);
        g2.setStroke(new BasicStroke(3f));
        g2.setColor(new Color(255, 215, 0));
        g2.drawRoundRect(525, 20, 230, 72, 20, 20);
        g2.setFont(new Font("SansSerif", Font.BOLD, 44));
        g2.setColor(new Color(255, 222, 60));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString("OAK", 525 + (230 - fm.stringWidth("OAK")) / 2, 70);
    }

    private void drawPlayerCard(Graphics2D g2) {
        g2.setColor(new Color(16, 20, 26, 225));
        g2.fillRoundRect(20, 70, 240, 160, 16, 16);
        g2.setColor(new Color(120, 130, 140));
        g2.drawRoundRect(20, 70, 240, 160, 16, 16);
        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        g2.setColor(Color.WHITE);
        g2.drawString("Player Profile", 42, 98);
    }

    private void drawProfessorAndBubble(Graphics2D g2) {
        BufferedImage professor = game.getAssetManager()
                .getScaledImageFit("char_professor.png", 240, 270);
        if (professor != null) {
            g2.drawImage(professor, 1010, 300, null);
        } else {
            g2.setColor(new Color(80, 88, 96));
            g2.fillRoundRect(1010, 300, 240, 270, 24, 24);
        }

        int bx = 650;
        int by = 190;
        int bw = 320;
        int bh = 190;
        g2.setColor(new Color(255, 255, 255, 238));
        g2.fillRoundRect(bx, by, bw, bh, 22, 22);
        g2.fillPolygon(new int[] { bx + bw, bx + bw + 26, bx + bw + 4 },
                new int[] { by + 70, by + 88, by + 108 }, 3);
        g2.setColor(new Color(180, 150, 60));
        g2.drawRoundRect(bx, by, bw, bh, 22, 22);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 17));
        g2.setColor(new Color(38, 42, 48));
        FontMetrics fm = g2.getFontMetrics();
        List<String> lines = wrapText(g2, typedText, bw - 36);
        int y = by + 36;
        for (String line : lines) {
            g2.drawString(line, bx + 18, y);
            y += fm.getHeight() + 4;
        }
    }

    private void drawHeroes(Graphics2D g2) {
        int[] xs = { 110, 330, 550 };
        String[] files = { "char_riyad.png", "char_riham.png", "char_meriem.png" };
        for (int i = 0; i < files.length; i++) {
            int offset = (int) Math.round((1f - reveal) * 90);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0.05f, reveal)));
            int x = xs[i] - offset;
            int y = 320;
            BufferedImage hero = game.getAssetManager().getScaledImageFit(files[i], 180, 220);
            if (hero != null) {
                g2.drawImage(hero, x + (180 - hero.getWidth()) / 2,
                        y + (220 - hero.getHeight()) / 2, null);
            } else {
                g2.setColor(new Color(90, 96, 104));
                g2.fillRoundRect(x + 40, y + 30, 100, 150, 18, 18);
            }
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
        }
    }

    private List<String> wrapText(Graphics2D g2, String text, int maxWidth) {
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

    private JButton createImageButton(String file, int w, int h, int x, int y) {
        BufferedImage normal = game.getAssetManager().getScaledImageFit(file, w, h);
        BufferedImage hover = game.getAssetManager().createTintedImage(
                file, w, h, new Color(255, 220, 40), 0.55f);
        JButton button = new JButton();
        styleStone(button);
        if (normal != null) {
            button.setIcon(new ImageIcon(normal));
        } else {
            button.setText("PLAY");
        }
        final ImageIcon normalIcon = normal == null ? null : new ImageIcon(normal);
        final ImageIcon hoverIcon = hover == null ? null : new ImageIcon(hover);
        button.setBounds(x, y, w, h);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (hoverIcon != null) {
                    button.setIcon(hoverIcon);
                }
                button.setBorder(new LineBorder(new Color(255, 220, 40), 3, true));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (normalIcon != null) {
                    button.setIcon(normalIcon);
                }
                button.setBorder(BorderFactory.createLineBorder(new Color(200, 205, 210), 2, true));
            }
        });
        return button;
    }

    private JButton createGearButton() {
        BufferedImage normal = game.getAssetManager().getScaledImageFit("icon_settings.png", 60, 60);
        BufferedImage hover = game.getAssetManager().getScaledImageFit("icon_settings.png", 68, 68);
        JButton button = new JButton();
        if (normal != null) {
            button.setIcon(new ImageIcon(normal));
        } else {
            button.setText("SETTINGS");
        }
        button.setBounds(1180, 620, 68, 68);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setOpaque(false);
        final ImageIcon normalIcon = normal == null ? null : new ImageIcon(normal);
        final ImageIcon hoverIcon = hover == null ? null : new ImageIcon(hover);
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (hoverIcon != null) {
                    button.setIcon(hoverIcon);
                }
                button.setBorderPainted(true);
                button.setBorder(new LineBorder(new Color(255, 215, 0), 2, true));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (normalIcon != null) {
                    button.setIcon(normalIcon);
                }
                button.setBorderPainted(false);
            }
        });
        return button;
    }

    private void styleStone(JButton button) {
        button.setFont(new Font("SansSerif", Font.BOLD, 15));
        button.setForeground(Color.WHITE);
        button.setBackground(new Color(96, 102, 110));
        button.setBorder(BorderFactory.createLineBorder(new Color(200, 205, 210), 2, true));
    }
}

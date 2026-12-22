import java.awt.AlphaComposite;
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
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.border.LineBorder;

/** Main menu: player card, professor dialogue, hero reveal and navigation. */
public class MainMenuPanel extends ScaledGamePanel {

    private static final String PROFESSOR_LINE =
            "I have brought you here to unite in order to save the university.";

    private static final Color GOLD_FALLBACK = new Color(224, 194, 72);
    private static final int GROUND_Y = 655;
    private static final int TITLE_BASELINE_Y = 78;
    private static final int PLAY_X = 520;
    private static final int PLAY_Y = 116;
    private static final int PLAY_W = 240;
    private static final int PLAY_H = 80;
    private static final int BUBBLE_X = 740;
    private static final int BUBBLE_Y = 400;
    private static final int BUBBLE_W = 300;

    private final GameWindow game;
    private final Color titleGold;
    private final JTextField nameField;
    private final JLabel statsLabel;
    private final JButton playButton;
    private final JButton settingsButton;
    private final JButton fullscreenButton;
    private final JButton saveButton;
    private final Timer typeTimer;

    private boolean hasShownOnce = false;
    private int charIndex = 0;
    private float reveal = 0f;
    private String typedText = "";

    public MainMenuPanel(GameWindow game) {
        super(game);
        this.game = game;
        this.titleGold = sampleGateGold();
        setOpaque(false);

        nameField = new JTextField("Player", 12);
        add(nameField);

        saveButton = new JButton("Save");
        saveButton.setFocusPainted(false);
        saveButton.addActionListener(e -> {
            game.getGestionJeu().selectOrCreatePlayer(nameField.getText());
            refreshStats();
        });
        add(saveButton);

        statsLabel = new JLabel();
        statsLabel.setForeground(new Color(255, 220, 90));
        add(statsLabel);

        playButton = createImageButton("play.png", PLAY_W, PLAY_H);
        playButton.addActionListener(e -> game.showCharacterSelect());
        add(playButton);

        settingsButton = createGearButton();
        settingsButton.addActionListener(e -> game.openSettings());
        add(settingsButton);

        fullscreenButton = createFullscreenButton();
        fullscreenButton.addActionListener(e -> game.toggleFullscreen());
        add(fullscreenButton);

        typeTimer = new Timer(25, e -> advanceAnimation());
        onScaleChanged();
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
        String stats = "Stage " + gestion.getUnlockedStage() + "/10 | Score: " + gestion.getTotalScore();
        int available = Math.max(20, statsLabel.getWidth() - sx(6));
        statsLabel.setText(clampText(
                statsLabel.getFontMetrics(statsLabel.getFont()), stats, available));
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
    protected void onScaleChanged() {
        setScaledBounds(nameField, 42, 112, 190, 30);
        nameField.setFont(scaledFont("SansSerif", Font.PLAIN, 15));
        setScaledBounds(saveButton, 42, 150, 96, 30);
        saveButton.setFont(scaledFont("SansSerif", Font.BOLD, 13));
        setScaledBounds(statsLabel, 42, 190, 220, 24);
        statsLabel.setFont(scaledFont("SansSerif", Font.BOLD, 13));
        setScaledBounds(playButton, PLAY_X, PLAY_Y, PLAY_W, PLAY_H);
        setScaledBounds(settingsButton, 1180, 620, 68, 68);
        setScaledBounds(fullscreenButton, 1102, 626, 62, 56);
        fullscreenButton.setFont(scaledFont("SansSerif", Font.BOLD, 18));
        fullscreenButton.setToolTipText("Toggle Fullscreen (F11)");
        updateButtonIcons();
        refreshStats();
    }

    private void updateButtonIcons() {
        int pw = Math.max(1, sx(PLAY_W));
        int ph = Math.max(1, sx(PLAY_H));
        if (playButton instanceof GlowImageButton) {
            BufferedImage raw = game.getAssetManager().getScaledImageFit("play.png", pw, ph);
            BufferedImage tinted = game.getAssetManager().createTintedImage("play.png", pw, ph,
                    new Color(255, 220, 40), 0.55f);
            ((GlowImageButton) playButton).setIcons(raw == null ? null : new ImageIcon(raw),
                    tinted == null ? null : new ImageIcon(tinted));
        }
        int gear = Math.max(1, sx(60));
        int gearHover = Math.max(1, sx(68));
        BufferedImage normal = game.getAssetManager().getScaledImageFit("icon_settings.png", gear, gear);
        BufferedImage hover = game.getAssetManager().getScaledImageFit("icon_settings.png", gearHover, gearHover);
        if (normal != null) {
            settingsButton.setIcon(new ImageIcon(normal));
        }
        settingsButton.putClientProperty("normalIcon", normal == null ? null : new ImageIcon(normal));
        settingsButton.putClientProperty("hoverIcon", hover == null ? null : new ImageIcon(hover));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            applyLogicalTransform(g2);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawBackground(g2);
            drawTitle(g2);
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

    private Color sampleGateGold() {
        BufferedImage background = game.getAssetManager().getImage("bg_university_front.jpg");
        if (background == null) {
            return GOLD_FALLBACK;
        }
        int x0 = 520;
        int x1 = Math.min(760, background.getWidth() - 1);
        int y0 = 280;
        int y1 = Math.min(380, background.getHeight() - 1);
        long red = 0;
        long green = 0;
        long blue = 0;
        int count = 0;
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                int rgb = background.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int gv = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                if (r >= 210 && gv >= 150 && b <= 140 && r - b >= 70 && gv - b >= 40) {
                    red += r;
                    green += gv;
                    blue += b;
                    count++;
                }
            }
        }
        if (count == 0) {
            return GOLD_FALLBACK;
        }
        return new Color((int) (red / count), (int) (green / count), (int) (blue / count));
    }

    private void drawTitle(Graphics2D g2) {
        Object previous = g2.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        Font font = new Font("Monospaced", Font.BOLD, 54);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        int x = GameWindow.CANVAS_WIDTH / 2 - fm.stringWidth("OAK") / 2;
        int y = TITLE_BASELINE_Y;

        g2.setColor(new Color(18, 14, 8));
        g2.drawString("OAK", x + 4, y + 4);
        g2.setColor(new Color(46, 36, 16));
        g2.drawString("OAK", x + 3, y + 3);
        g2.setColor(titleGold.darker());
        g2.drawString("OAK", x + 2, y + 2);
        g2.setColor(titleGold);
        g2.drawString("OAK", x, y);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, previous);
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
        drawGroundedCharacter(g2, "char_professor.png", 1130, 240, 270, 1f);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        FontMetrics fm = g2.getFontMetrics();
        List<String> lines = wrapText(g2, typedText, BUBBLE_W - 30);
        int lineHeight = fm.getHeight() + 3;
        int padding = 13;
        int bubbleHeight = Math.max(58, padding * 2 + Math.max(1, lines.size()) * lineHeight - 3);
        int bx = BUBBLE_X;
        int by = BUBBLE_Y;
        int pointerY = by + bubbleHeight / 2;

        g2.setColor(new Color(255, 255, 255, 238));
        g2.fillPolygon(new int[] { bx + BUBBLE_W - 2, bx + BUBBLE_W + 24, bx + BUBBLE_W - 2 },
                new int[] { pointerY - 18, pointerY, pointerY + 18 }, 3);
        g2.fillRoundRect(bx, by, BUBBLE_W, bubbleHeight, 18, 18);
        g2.setColor(new Color(180, 150, 60));
        g2.drawRoundRect(bx, by, BUBBLE_W, bubbleHeight, 18, 18);

        g2.setColor(new Color(38, 42, 48));
        int textY = by + padding + fm.getAscent();
        for (String line : lines) {
            g2.drawString(line, bx + 15, textY);
            textY += lineHeight;
        }
    }

    private void drawHeroes(Graphics2D g2) {
        int[] centers = { 200, 420, 640 };
        String[] files = { "char_riyad.png", "char_riham.png", "char_meriem.png" };
        int offset = Math.round((1f - reveal) * 80);
        float alpha = Math.max(0.05f, reveal);
        for (int i = 0; i < files.length; i++) {
            drawGroundedCharacter(g2, files[i], centers[i] - offset, 180, 220, alpha);
        }
    }

    private void drawGroundedCharacter(Graphics2D g2, String file, int centerX,
                                       int boxW, int boxH, float alpha) {
        BufferedImage image = game.getAssetManager().getScaledImageFit(file, boxW, boxH);
        int width = image == null ? boxW : image.getWidth();
        drawContactShadow(g2, centerX, width, alpha);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, alpha)));
        if (image != null) {
            int drawY = GROUND_Y - image.getHeight() + 1 + visibleBottomPadding(image);
            g2.drawImage(image, centerX - image.getWidth() / 2, drawY, null);
        } else {
            int x = centerX - boxW / 2;
            int y = GROUND_Y - boxH;
            g2.setColor(new Color(90, 96, 104));
            g2.fillRoundRect(x + boxW / 4, y + boxH / 5, boxW / 2, boxH / 2, 18, 18);
            g2.fillRoundRect(x + boxW / 5, y + boxH / 2, boxW * 3 / 5, boxH / 2, 18, 18);
        }
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
    }

    private int visibleBottomPadding(BufferedImage image) {
        for (int y = image.getHeight() - 1; y >= 0; y--) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (((image.getRGB(x, y) >>> 24) & 0xFF) > 15) {
                    return image.getHeight() - 1 - y;
                }
            }
        }
        return 0;
    }

    private void drawContactShadow(Graphics2D g2, int centerX, int width, float alpha) {
        int shadowAlpha = (int) (55 * Math.max(0f, Math.min(1f, alpha)));
        int w = Math.max(60, width);
        g2.setColor(new Color(0, 0, 0, shadowAlpha));
        g2.fillOval(centerX - w / 2, GROUND_Y - 9, w, 16);
        g2.setColor(new Color(0, 0, 0, Math.max(0, shadowAlpha - 18)));
        g2.fillOval(centerX - w / 3, GROUND_Y - 6, (w * 2) / 3, 10);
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

    private JButton createImageButton(String file, int w, int h) {
        GlowImageButton button = new GlowImageButton(null, null);
        button.setText("");
        return button;
    }

    private JButton createGearButton() {
        JButton button = new JButton();
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                ImageIcon hover = (ImageIcon) button.getClientProperty("hoverIcon");
                if (hover != null) {
                    button.setIcon(hover);
                }
                button.setBorderPainted(true);
                button.setBorder(new LineBorder(new Color(255, 215, 0), 2, true));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                ImageIcon normal = (ImageIcon) button.getClientProperty("normalIcon");
                if (normal != null) {
                    button.setIcon(normal);
                }
                button.setBorderPainted(false);
            }
        });
        return button;
    }

    private JButton createFullscreenButton() {
        JButton button = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (getModel().isRollover()) {
                        g2.setColor(new Color(255, 215, 0, 45));
                        g2.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 12, 12);
                        g2.setColor(new Color(255, 225, 90));
                    } else {
                        g2.setColor(new Color(220, 220, 220));
                    }
                    int m = 14;
                    int s = 10;
                    int w = getWidth();
                    int h = getHeight();
                    g2.setStroke(new BasicStroke(2f));
                    // corner brackets
                    g2.drawLine(m, m + s, m, m);
                    g2.drawLine(m, m, m + s, m);
                    g2.drawLine(w - m - s, m, w - m, m);
                    g2.drawLine(w - m, m, w - m, m + s);
                    g2.drawLine(m, h - m - s, m, h - m);
                    g2.drawLine(m, h - m, m + s, h - m);
                    g2.drawLine(w - m - s, h - m, w - m, h - m);
                    g2.drawLine(w - m, h - m - s, w - m, h - m);
                } finally {
                    g2.dispose();
                }
            }
        };
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setRolloverEnabled(true);
        button.setFocusable(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setToolTipText("Toggle Fullscreen (F11)");
        return button;
    }

    private static class GlowImageButton extends JButton {

        private ImageIcon normalIcon;
        private ImageIcon hoverIcon;
        private boolean hovering;

        GlowImageButton(ImageIcon normalIcon, ImageIcon hoverIcon) {
            this.normalIcon = normalIcon;
            this.hoverIcon = hoverIcon;
            if (normalIcon != null) {
                setIcon(normalIcon);
            }
            setBorderPainted(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setOpaque(false);
            setFocusable(false);
            setBorder(null);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovering = true;
                    if (hoverIcon != null) {
                        setIcon(hoverIcon);
                    }
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovering = false;
                    if (normalIcon != null) {
                        setIcon(normalIcon);
                    }
                    repaint();
                }
            });
        }

        void setIcons(ImageIcon normal, ImageIcon hover) {
            this.normalIcon = normal;
            this.hoverIcon = hover;
            setIcon(hovering && hover != null ? hover : normal);
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (hovering) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setColor(new Color(255, 215, 70, 30));
                    g2.fillRoundRect(2, 4, getWidth() - 4, getHeight() - 8, 26, 26);
                    g2.setColor(new Color(255, 230, 120, 45));
                    g2.fillRoundRect(7, 9, getWidth() - 14, getHeight() - 18, 20, 20);
                } finally {
                    g2.dispose();
                }
            }
            super.paintComponent(g);
        }
    }
}

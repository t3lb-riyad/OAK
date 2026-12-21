import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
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
import javax.swing.Timer;

/** Intro cutscene: animated characters and a word-wrapped typewriter dialogue. */
public class CutscenePanel extends ScaledGamePanel {

    private static final int GROUND_Y = 670;
    private static final int DIALOGUE_X = 50;
    private static final int DIALOGUE_Y = 66;
    private static final int DIALOGUE_W = 1180;
    private static final int DIALOGUE_H = 150;
    private static final int BUTTON_Y = DIALOGUE_Y + DIALOGUE_H - 62;
    private static final int CONTINUE_X = DIALOGUE_X + DIALOGUE_W - 170;
    private static final int START_X = CONTINUE_X - 170;

    private static final String[][] LINES = {
        { "Professor", "Thank you all for coming. I called you here because our university is in danger!" },
        { "Riyad", "What's happening, Professor?" },
        { "Professor", "Monsters have invaded the university, and I need your help to stop them!" },
        { "Riham", "So, you gathered us to save the university?" },
        { "Professor", "Exactly! You're our only hope." },
        { "Meriem", "Then let's get to work!" },
        { "Professor", "Good luck, heroes. The university is counting on you!" }
    };

    private final GameWindow game;
    private final Timer typeTimer;
    private final JButton continueButton;
    private final JButton startButton;
    private final JButton skipButton;

    private int lineIndex = 0;
    private int charIndex = 0;
    private String typedText = "";
    private boolean lineComplete = false;

    public CutscenePanel(GameWindow game) {
        super(game);
        this.game = game;
        setOpaque(false);

        continueButton = createImageButton("continue.png", "CONTINUE");
        continueButton.addActionListener(e -> advanceOrFinish());
        add(continueButton);

        startButton = createImageButton("start.png", "START");
        startButton.addActionListener(e -> game.showMenu());
        startButton.setVisible(false);
        add(startButton);

        skipButton = createStoneButton("Skip");
        skipButton.addActionListener(e -> game.showMenu());
        add(skipButton);

        typeTimer = new Timer(25, e -> advanceTyping());
        onScaleChanged();
    }

    public void onShow() {
        stopTimers();
        lineIndex = 0;
        charIndex = 0;
        typedText = "";
        lineComplete = false;
        startButton.setVisible(false);
        typeTimer.start();
        repaint();
    }

    public void stopTimers() {
        typeTimer.stop();
    }

    @Override
    protected void onScaleChanged() {
        setScaledBounds(continueButton, CONTINUE_X, BUTTON_Y, 150, 50);
        setScaledBounds(startButton, START_X, BUTTON_Y, 150, 50);
        setScaledBounds(skipButton, 1130, 18, 110, 34);
        updateButtonIcons();
    }

    private void updateButtonIcons() {
        applyImageIcon(continueButton, "continue.png", 150, 50, "CONTINUE");
        applyImageIcon(startButton, "start.png", 150, 50, "START");
        styleStone(skipButton);
    }

    private void advanceTyping() {
        String full = LINES[lineIndex][1];
        if (charIndex >= full.length()) {
            typeTimer.stop();
            return;
        }
        charIndex++;
        typedText = full.substring(0, charIndex);
        if (charIndex == full.length()) {
            lineComplete = true;
            typeTimer.stop();
            if (lineIndex == LINES.length - 1) {
                startButton.setVisible(true);
            }
        }
        repaint();
    }

    private void advanceOrFinish() {
        String full = LINES[lineIndex][1];
        if (!lineComplete) {
            charIndex = full.length();
            typedText = full;
            lineComplete = true;
            typeTimer.stop();
            if (lineIndex == LINES.length - 1) {
                startButton.setVisible(true);
            }
        } else if (lineIndex < LINES.length - 1) {
            lineIndex++;
            charIndex = 0;
            typedText = "";
            lineComplete = false;
            typeTimer.start();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            applyLogicalTransform(g2);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawBackground(g2);
            drawCast(g2);
            drawDialogue(g2);
        } finally {
            g2.dispose();
        }
    }

    private void drawBackground(Graphics2D g2) {
        BufferedImage background = game.getAssetManager()
                .getScaledImage("bg_cutscene.jpg", GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT);
        if (background != null) {
            g2.drawImage(background, 0, 0, null);
        } else {
            g2.setPaint(new GradientPaint(0, 0, new Color(40, 30, 26),
                    0, GameWindow.CANVAS_HEIGHT, new Color(18, 20, 28)));
            g2.fillRect(0, 0, GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT);
        }
        g2.setColor(new Color(0, 0, 0, 70));
        g2.fillRect(0, 0, GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT);
    }

    private void drawCast(Graphics2D g2) {
        drawGroundedCharacter(g2, "char_riyad.png", 90, 190, 215, "Riyad");
        drawGroundedCharacter(g2, "char_riham.png", 300, 190, 215, "Riham");
        drawGroundedCharacter(g2, "char_meriem.png", 510, 190, 215, "Meriem");
        drawGroundedCharacter(g2, "char_professor.png", 915, 230, 250, "Professor");
    }

    private void drawGroundedCharacter(Graphics2D g2, String file, int boxX, int boxW, int boxH,
                                       String speaker) {
        BufferedImage image = game.getAssetManager().getScaledImageFit(file, boxW, boxH);
        int centerX = boxX + boxW / 2;
        drawContactShadow(g2, centerX, image == null ? boxW : image.getWidth());

        float alpha = speaker.equals(LINES[lineIndex][0]) ? 1.0f : 0.82f;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        if (image != null) {
            int drawY = GROUND_Y - image.getHeight() + 1 + visibleBottomPadding(image);
            g2.drawImage(image, centerX - image.getWidth() / 2, drawY, null);
        } else {
            drawFallbackFigure(g2, centerX, boxW, boxH);
        }
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
    }

    private int visibleBottomPadding(BufferedImage image) {
        for (int y = image.getHeight() - 1; y >= 0; y--) {
            for (int x = 0; x < image.getWidth(); x++) {
                int alpha = (image.getRGB(x, y) >>> 24) & 0xFF;
                if (alpha > 15) {
                    return image.getHeight() - 1 - y;
                }
            }
        }
        return 0;
    }

    private void drawContactShadow(Graphics2D g2, int centerX, int width) {
        int w = Math.max(60, width);
        g2.setColor(new Color(0, 0, 0, 45));
        g2.fillOval(centerX - w / 2, GROUND_Y - 10, w, 18);
        g2.setColor(new Color(0, 0, 0, 35));
        g2.fillOval(centerX - w / 3, GROUND_Y - 6, (w * 2) / 3, 12);
    }

    private void drawFallbackFigure(Graphics2D g2, int centerX, int w, int h) {
        int y = GROUND_Y - h;
        g2.setColor(new Color(90, 96, 104));
        g2.fillRoundRect(centerX - w / 4, y + h / 5, w / 2, h / 2, 24, 24);
        g2.fillRoundRect(centerX - w * 3 / 10, y + h / 2, w * 3 / 5, h / 2, 24, 24);
    }

    private void drawDialogue(Graphics2D g2) {
        int x = DIALOGUE_X;
        int y = DIALOGUE_Y;
        int w = DIALOGUE_W;
        int h = DIALOGUE_H;
        g2.setColor(new Color(12, 16, 22, 225));
        g2.fillRoundRect(x, y, w, h, 22, 22);
        g2.setColor(new Color(255, 215, 0));
        g2.setStroke(new java.awt.BasicStroke(2f));
        g2.drawRoundRect(x, y, w, h, 22, 22);

        String speaker = LINES[lineIndex][0];
        g2.setFont(new Font("SansSerif", Font.BOLD, 22));
        g2.setColor(new Color(255, 220, 70));
        g2.drawString("◆ " + speaker, x + 26, y + 38);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 20));
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        List<String> wrapped = wrapText(g2, typedText, w - 390);
        int lineY = y + 74;
        for (String line : wrapped) {
            g2.drawString(line, x + 28, lineY);
            lineY += fm.getHeight() + 4;
        }
        if (lineComplete) {
            g2.setColor(new Color(180, 190, 200));
            g2.setFont(new Font("SansSerif", Font.ITALIC, 14));
            g2.drawString(lineIndex == LINES.length - 1
                    ? "Press START to continue" : "Press CONTINUE to continue", x + 28, y + h - 16);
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

    private JButton createImageButton(String file, String fallback) {
        JButton button = new JButton();
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setText(fallback);
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setForeground(new Color(255, 220, 40));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                button.setForeground(Color.WHITE);
            }
        });
        return button;
    }

    private void applyImageIcon(JButton button, String file, int w, int h, String fallback) {
        BufferedImage normal = game.getAssetManager().getScaledImageFit(file, sx(w), sx(h));
        if (normal != null) {
            button.setIcon(new ImageIcon(normal));
            button.setText("");
            button.setContentAreaFilled(false);
            button.setBorderPainted(false);
        } else {
            button.setIcon(null);
            button.setText(fallback);
            styleStone(button);
        }
    }

    private JButton createStoneButton(String text) {
        JButton button = new JButton(text);
        styleStone(button);
        return button;
    }

    private void styleStone(JButton button) {
        button.setFont(scaledFont("SansSerif", Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setBackground(new Color(96, 102, 110));
        button.setBorder(javax.swing.BorderFactory.createLineBorder(new Color(200, 205, 210), 2, true));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }
}

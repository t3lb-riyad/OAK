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
import javax.swing.JButton;

/** Stage map with a winding dashed path, unlockable nodes and hover details. */
public class MapPanel extends ScaledGamePanel {

    // Exact centers/radii detected from bg_university_map.jpg scaled to 1280x720.
    // Badges 1-10 are all baked into the map art (badge 10 is baked in near the top; no extra node needed).
    // Mapping (stage -> center,radius) verified from baked-in digit shapes/positions:
    // 1=(414,509,r23), 2=(436,574,r23), 3=(512,253,r23), 4=(448,637,r23), 5=(852,625,r23),
    // 6=(667,620,r23), 7=(884,308,r23), 8=(934,403,r23), 9=(858,238,r23), 10=(604,43,r24).
    private static final int[] NODE_X = { 414, 436, 512, 448, 852, 667, 884, 934, 858, 604 };
    private static final int[] NODE_Y = { 509, 574, 253, 637, 625, 620, 308, 403, 238, 43 };
    private static final int[] NODE_R = { 23, 23, 23, 23, 23, 23, 23, 23, 23, 24 };

    private static final int BANNER_X = 730;
    private static final int BANNER_Y = 14;
    private static final int BANNER_W = 500;
    private static final int BANNER_H = 72;
    private static final int INFO_X = 340;
    private static final int INFO_Y = 676;
    private static final int INFO_W = 600;
    private static final int INFO_H = 38;

    private final GameWindow game;
    private final String[] monsterNames = new String[MonsterFactory.TOTAL_STAGES];
    private final JButton backButton;

    private int hoveredStage = -1;
    private int unlockedStage = 1;

    public MapPanel(GameWindow game) {
        super(game);
        this.game = game;
        setOpaque(false);

        backButton = new JButton("Back");
        backButton.setForeground(Color.WHITE);
        backButton.setBackground(new Color(96, 102, 110));
        backButton.setFocusPainted(false);
        backButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        backButton.addActionListener(e -> game.showCharacterSelect());
        add(backButton);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int found = findNodeAt(logicalMouseX(e.getX()), logicalMouseY(e.getY()));
                if (found != hoveredStage) {
                    hoveredStage = found;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoveredStage = -1;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int stage = findNodeAt(logicalMouseX(e.getX()), logicalMouseY(e.getY()));
                if (stage > 0 && stage <= unlockedStage) {
                    game.startStageLoading(stage);
                }
            }
        };
        addMouseMotionListener(mouse);
        addMouseListener(mouse);

        refresh();
        onScaleChanged();
    }

    public void refresh() {
        if (monsterNames[0] == null) {
            for (int i = 0; i < MonsterFactory.TOTAL_STAGES; i++) {
                monsterNames[i] = MonsterFactory.createMonster(i + 1).getName();
            }
        }
        unlockedStage = game.getGestionJeu().getUnlockedStage();
        hoveredStage = -1;
        repaint();
    }

    @Override
    protected void onScaleChanged() {
        setScaledBounds(backButton, 24, 20, 100, 38);
        backButton.setFont(scaledFont("SansSerif", Font.BOLD, 14));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            applyLogicalTransform(g2);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawBackground(g2);
            drawBanner(g2);
            for (int stage = 1; stage <= MonsterFactory.TOTAL_STAGES; stage++) {
                drawNode(g2, stage);
            }
            drawInfoBar(g2);
        } finally {
            g2.dispose();
        }
    }

    private void drawBackground(Graphics2D g2) {
        BufferedImage background = game.getAssetManager().getScaledImage(
                "bg_university_map.jpg", GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT);
        if (background != null) {
            g2.drawImage(background, 0, 0, null);
        } else {
            g2.setColor(new Color(30, 38, 48));
            g2.fillRect(0, 0, GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT);
        }
        g2.setColor(new Color(0, 0, 0, 95));
        g2.fillRect(0, 0, GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT);
    }

    private void drawBanner(Graphics2D g2) {
        g2.setColor(new Color(12, 16, 22, 210));
        g2.fillRoundRect(BANNER_X, BANNER_Y, BANNER_W, BANNER_H, 18, 18);
        g2.setColor(new Color(255, 215, 0));
        g2.drawRoundRect(BANNER_X, BANNER_Y, BANNER_W, BANNER_H, 18, 18);
        g2.setFont(new Font("SansSerif", Font.BOLD, 24));
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        String title = "Select a Stage";
        int cx = BANNER_X + BANNER_W / 2;
        g2.drawString(title, cx - fm.stringWidth(title) / 2, BANNER_Y + 30);

        String heroName = game.getSelectedHero() == null ? "Riyad" : game.getSelectedHero().getShortName();
        String detail = heroName + "   |   Unlocked: " + unlockedStage + " / 10";
        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g2.setColor(new Color(235, 220, 150));
        fm = g2.getFontMetrics();
        g2.drawString(detail, cx - fm.stringWidth(detail) / 2, BANNER_Y + 56);
    }


    private void drawNode(Graphics2D g2, int stage) {
        int index = stage - 1;
        int x = NODE_X[index];
        int y = NODE_Y[index];
        int radius = NODE_R[index];
        boolean unlocked = stage <= unlockedStage;
        boolean cleared = stage < unlockedStage;
        boolean hovered = stage == hoveredStage;

        if (unlocked) {
            // Keep the baked-in red/white badge visible: draw only a ring/glow overlay.
            if (hovered) {
                g2.setColor(new Color(255, 235, 120, 90));
                g2.fillOval(x - radius - 10, y - radius - 10, (radius + 10) * 2, (radius + 10) * 2);
                g2.setColor(new Color(255, 245, 170, 70));
                g2.setStroke(new BasicStroke(5f));
                g2.drawOval(x - radius - 4, y - radius - 4, (radius + 4) * 2, (radius + 4) * 2);
            }
            Color ring = cleared ? new Color(90, 220, 130) : new Color(255, 215, 70);
            g2.setColor(new Color(0, 0, 0, 90));
            g2.setStroke(new BasicStroke(5f));
            g2.drawOval(x - radius - 1, y - radius - 1, (radius + 1) * 2, (radius + 1) * 2);
            g2.setColor(ring);
            g2.setStroke(new BasicStroke(3.5f));
            g2.drawOval(x - radius - 1, y - radius - 1, (radius + 1) * 2, (radius + 1) * 2);
            if (hovered) {
                g2.setColor(new Color(255, 255, 220, 180));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawOval(x - radius - 3, y - radius - 3, (radius + 3) * 2, (radius + 3) * 2);
            }
            g2.setStroke(new BasicStroke(1f));
        } else {
            // Locked: mask the baked-in number with a dark badge and padlock.
            g2.setColor(new Color(35, 40, 48, 215));
            g2.fillOval(x - radius, y - radius, radius * 2, radius * 2);
            g2.setColor(new Color(140, 148, 158));
            g2.setStroke(new BasicStroke(3f));
            g2.drawOval(x - radius, y - radius, radius * 2, radius * 2);
            g2.setStroke(new BasicStroke(1f));
            drawPadlock(g2, x, y);
        }
    }

    private void drawPadlock(Graphics2D g2, int x, int y) {
        g2.setStroke(new BasicStroke(3f));
        g2.setColor(new Color(160, 168, 178));
        g2.drawArc(x - 9, y - 14, 18, 20, 0, 180);
        g2.fillRoundRect(x - 12, y - 4, 24, 18, 4, 4);
        g2.setStroke(new BasicStroke(1f));
    }

    private void drawInfoBar(Graphics2D g2) {
        g2.setColor(new Color(10, 14, 20, 220));
        g2.fillRoundRect(INFO_X, INFO_Y, INFO_W, INFO_H, 14, 14);
        g2.setColor(new Color(255, 215, 0));
        g2.drawRoundRect(INFO_X, INFO_Y, INFO_W, INFO_H, 14, 14);

        String text;
        if (hoveredStage < 1) {
            text = "Hover a stage node for details — click an unlocked node to begin.";
        } else {
            text = "Stage " + hoveredStage + " — " + monsterNames[hoveredStage - 1]
                    + (hoveredStage <= unlockedStage ? " [Unlocked]" : " [Locked]");
        }
        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, INFO_X + (INFO_W - fm.stringWidth(text)) / 2, INFO_Y + 24);
    }

    private int findNodeAt(int mouseX, int mouseY) {
        for (int i = 0; i < NODE_X.length; i++) {
            int radius = NODE_R[i];
            int dx = mouseX - NODE_X[i];
            int dy = mouseY - NODE_Y[i];
            if (dx * dx + dy * dy <= (radius + 8) * (radius + 8)) {
                return i + 1;
            }
        }
        return -1;
    }
}

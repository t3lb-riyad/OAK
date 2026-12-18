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
import javax.swing.JButton;
import javax.swing.JPanel;

/** Stage map with a winding dashed path, unlockable nodes and hover details. */
public class MapPanel extends JPanel {

    private static final int[] NODE_X = { 140, 250, 360, 470, 580, 690, 800, 910, 1020, 1140 };
    private static final int[] NODE_Y = { 560, 600, 500, 560, 430, 480, 350, 400, 260, 190 };
    private static final int NODE_RADIUS = 33;
    private static final int BOSS_RADIUS = 42;

    private final GameWindow game;
    private final String[] monsterNames = new String[MonsterFactory.TOTAL_STAGES];

    private int hoveredStage = -1;
    private int unlockedStage = 1;

    public MapPanel(GameWindow game) {
        this.game = game;
        setLayout(null);
        setPreferredSize(new java.awt.Dimension(GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT));

        JButton back = new JButton("Back");
        back.setFont(new Font("SansSerif", Font.BOLD, 14));
        back.setForeground(Color.WHITE);
        back.setBackground(new Color(96, 102, 110));
        back.setFocusPainted(false);
        back.setBounds(24, 20, 100, 38);
        back.addActionListener(e -> game.showCharacterSelect());
        add(back);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int found = findNodeAt(e.getX(), e.getY());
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
                int stage = findNodeAt(e.getX(), e.getY());
                if (stage > 0 && stage <= unlockedStage) {
                    game.startStageLoading(stage);
                }
            }
        };
        addMouseMotionListener(mouse);
        addMouseListener(mouse);

        refresh();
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
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawBackground(g2);
            drawBanner(g2);
            drawPath(g2);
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
        g2.setColor(new Color(12, 16, 22, 225));
        g2.fillRoundRect(380, 18, 520, 76, 18, 18);
        g2.setColor(new Color(255, 215, 0));
        g2.drawRoundRect(380, 18, 520, 76, 18, 18);
        g2.setFont(new Font("SansSerif", Font.BOLD, 24));
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        String title = "Select a Stage";
        g2.drawString(title, 640 - fm.stringWidth(title) / 2, 50);

        String heroName = game.getSelectedHero() == null ? "Riyad" : game.getSelectedHero().getShortName();
        String detail = heroName + "   |   Unlocked: " + unlockedStage + " / 10";
        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g2.setColor(new Color(235, 220, 150));
        fm = g2.getFontMetrics();
        g2.drawString(detail, 640 - fm.stringWidth(detail) / 2, 76);
    }

    private void drawPath(Graphics2D g2) {
        g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                0f, new float[] { 12f, 10f }, 0f));
        g2.setColor(new Color(255, 220, 110, 190));
        for (int i = 0; i < NODE_X.length - 1; i++) {
            g2.drawLine(NODE_X[i], NODE_Y[i], NODE_X[i + 1], NODE_Y[i + 1]);
        }
        g2.setStroke(new BasicStroke(1f));
    }

    private void drawNode(Graphics2D g2, int stage) {
        int index = stage - 1;
        int x = NODE_X[index];
        int y = NODE_Y[index];
        int radius = stage == MonsterFactory.TOTAL_STAGES ? BOSS_RADIUS : NODE_RADIUS;
        boolean unlocked = stage <= unlockedStage;
        boolean hovered = stage == hoveredStage;

        if (hovered && unlocked) {
            g2.setColor(new Color(255, 230, 120, 70));
            g2.fillOval(x - radius - 10, y - radius - 10, (radius + 10) * 2, (radius + 10) * 2);
        }

        g2.setColor(unlocked ? new Color(30, 52, 42) : new Color(38, 44, 52));
        g2.fillOval(x - radius, y - radius, radius * 2, radius * 2);
        g2.setStroke(new BasicStroke(stage == MonsterFactory.TOTAL_STAGES ? 5f : 4f));
        if (!unlocked) {
            g2.setColor(new Color(118, 126, 136));
        } else if (stage == MonsterFactory.TOTAL_STAGES) {
            g2.setColor(new Color(190, 60, 60));
        } else {
            g2.setColor(new Color(255, 205, 60));
        }
        g2.drawOval(x - radius, y - radius, radius * 2, radius * 2);

        if (stage == MonsterFactory.TOTAL_STAGES && unlocked) {
            g2.setStroke(new BasicStroke(2f));
            g2.setColor(new Color(255, 220, 90));
            g2.drawOval(x - radius - 6, y - radius - 6, (radius + 6) * 2, (radius + 6) * 2);
        }
        g2.setStroke(new BasicStroke(1f));

        if (!unlocked) {
            drawPadlock(g2, x, y);
        } else {
            g2.setFont(new Font("SansSerif", Font.BOLD, stage == 10 ? 26 : 22));
            g2.setColor(Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();
            String label = String.valueOf(stage);
            g2.drawString(label, x - fm.stringWidth(label) / 2, y + fm.getAscent() / 2);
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
        g2.setColor(new Color(10, 14, 20, 230));
        g2.fillRoundRect(340, 654, 600, 48, 14, 14);
        g2.setColor(new Color(255, 215, 0));
        g2.drawRoundRect(340, 654, 600, 48, 14, 14);

        String text;
        if (hoveredStage < 1) {
            text = "Hover a stage node for details — click an unlocked node to begin.";
        } else {
            text = "Stage " + hoveredStage + " — " + monsterNames[hoveredStage - 1]
                    + (hoveredStage <= unlockedStage ? " [Unlocked]" : " [Locked]");
        }
        g2.setFont(new Font("SansSerif", Font.PLAIN, 17));
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, 640 - fm.stringWidth(text) / 2, 684);
    }

    private int findNodeAt(int mouseX, int mouseY) {
        for (int i = 0; i < NODE_X.length; i++) {
            int radius = i == MonsterFactory.TOTAL_STAGES - 1 ? BOSS_RADIUS : NODE_RADIUS;
            int dx = mouseX - NODE_X[i];
            int dy = mouseY - NODE_Y[i];
            if (dx * dx + dy * dy <= (radius + 8) * (radius + 8)) {
                return i + 1;
            }
        }
        return -1;
    }
}

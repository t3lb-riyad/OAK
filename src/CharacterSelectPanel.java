import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JPanel;

/** Hero selection screen with three polymorphic Personnage cards. */
public class CharacterSelectPanel extends JPanel {

    private final GameWindow game;
    private final Personnage[] heroes = { new Riyad(), new Riham(), new Meriem() };
    private final HeroCard[] cards = new HeroCard[3];
    private final JButton chooseButton;
    private int selectedIndex = 0;

    public CharacterSelectPanel(GameWindow game) {
        this.game = game;
        setLayout(null);
        setPreferredSize(new java.awt.Dimension(GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT));

        JButton back = new JButton("Back");
        back.setFont(new Font("SansSerif", Font.BOLD, 14));
        back.setForeground(Color.WHITE);
        back.setBackground(new Color(96, 102, 110));
        back.setFocusPainted(false);
        back.setBounds(24, 20, 100, 38);
        back.addActionListener(e -> game.showMenu());
        add(back);

        int[] xs = { 90, 470, 850 };
        for (int i = 0; i < heroes.length; i++) {
            cards[i] = new HeroCard(heroes[i], i);
            cards[i].setBounds(xs[i], 160, 340, 440);
            add(cards[i]);
        }

        chooseButton = new JButton("Choose");
        chooseButton.setFont(new Font("SansSerif", Font.BOLD, 20));
        chooseButton.setForeground(Color.WHITE);
        chooseButton.setBackground(new Color(96, 102, 110));
        chooseButton.setBorder(javax.swing.BorderFactory.createLineBorder(new Color(210, 214, 220), 3, true));
        chooseButton.setFocusPainted(false);
        chooseButton.setBounds(540, 632, 200, 58);
        chooseButton.addActionListener(e -> confirmSelection());
        add(chooseButton);
    }

    public void onShow() {
        String current = game.getSelectedHero() == null ? "" : game.getSelectedHero().getShortName();
        for (int i = 0; i < heroes.length; i++) {
            if (heroes[i].getShortName().equalsIgnoreCase(current)) {
                selectedIndex = i;
                break;
            }
        }
        repaint();
    }

    private void confirmSelection() {
        Personnage hero = heroes[selectedIndex];
        hero.resetForStage();
        game.setSelectedHero(hero);
        game.getGestionJeu().setSelectedHeroName(hero.getShortName());
        game.showMap();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = GameWindow.CANVAS_WIDTH;
            int h = GameWindow.CANVAS_HEIGHT;
            g2.setPaint(new GradientPaint(0, 0, new Color(36, 44, 54), 0, h, new Color(14, 18, 24)));
            g2.fillRect(0, 0, w, h);
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(w / 2f, h / 2f), 760f,
                    new float[] { 0.25f, 1f },
                    new Color[] { new Color(0, 0, 0, 0), new Color(0, 0, 0, 170) }));
            g2.fillRect(0, 0, w, h);

            g2.setFont(new Font("SansSerif", Font.BOLD, 34));
            g2.setColor(new Color(255, 215, 0));
            FontMetrics fm = g2.getFontMetrics();
            String title = "Choose a Character";
            g2.drawString(title, (w - fm.stringWidth(title)) / 2, 82);
        } finally {
            g2.dispose();
        }
    }

    private class HeroCard extends JPanel {

        private final Personnage hero;
        private final int index;

        HeroCard(Personnage hero, int index) {
            this.hero = hero;
            this.index = index;
            setOpaque(false);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    selectedIndex = HeroCard.this.index;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean active = index == selectedIndex;
                g2.setColor(active ? new Color(70, 62, 30, 235) : new Color(22, 28, 36, 230));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
                g2.setStroke(new BasicStroke(active ? 4f : 2f));
                g2.setColor(active ? new Color(255, 215, 0) : new Color(110, 120, 132));
                g2.drawRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 22, 22);

                // Soft light frame keeps the current opaque-background Meriem art tidy.
                g2.setColor(new Color(236, 239, 244));
                g2.fillRoundRect(70, 16, 200, 226, 18, 18);
                BufferedImage portrait = game.getAssetManager()
                        .getScaledImageFit(hero.getPortraitFile(), 200, 220);
                if (portrait != null) {
                    g2.drawImage(portrait, 70 + (200 - portrait.getWidth()) / 2,
                            16 + (226 - portrait.getHeight()) / 2, null);
                } else {
                    g2.setColor(new Color(120, 128, 136));
                    g2.fillRoundRect(110, 60, 120, 140, 16, 16);
                }

                int textX = 20;
                int y = 264;
                g2.setColor(new Color(255, 220, 80));
                g2.setFont(new Font("SansSerif", Font.BOLD, 18));
                g2.drawString(hero.getFullName(), textX, y);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
                y += 24;
                g2.drawString("Age: " + hero.getAge(), textX, y);
                y += 22;
                g2.drawString("Weapon: " + hero.getWeaponName(), textX, y);
                y += 22;
                g2.drawString("Rounds: " + hero.getRequiredRounds(), textX, y);
                y += 24;
                g2.setColor(new Color(205, 212, 220));
                g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
                for (String line : wrap(g2, hero.getSkillDescription(), getWidth() - 40)) {
                    g2.drawString(line, textX, y);
                    y += 17;
                }

                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                        active ? 0.10f : 0f));
                g2.setColor(Color.YELLOW);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
            } finally {
                g2.dispose();
            }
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
}

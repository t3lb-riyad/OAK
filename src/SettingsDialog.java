import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

/** Modal settings window: live volume sliders, difficulty, hint, credits and leaderboard. */
public class SettingsDialog extends JDialog {

    private final GameWindow game;
    private final JLabel musicLabel;
    private final JLabel sfxLabel;
    private JLabel difficultyCaption;
    private DifficultyButton[] difficultyButtons;

    public SettingsDialog(GameWindow owner) {
        super(owner, "OAK Settings", true);
        this.game = owner;
        setSize(520, 540);
        setResizable(false);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(new Color(28, 34, 42));
        root.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("OAK", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 30));
        title.setForeground(new Color(255, 215, 0));
        title.setAlignmentX(CENTER_ALIGNMENT);
        JLabel heading = new JLabel("Settings", SwingConstants.CENTER);
        heading.setFont(new Font("SansSerif", Font.PLAIN, 17));
        heading.setForeground(Color.WHITE);
        heading.setAlignmentX(CENTER_ALIGNMENT);
        header.add(title);
        header.add(heading);
        root.add(header, BorderLayout.NORTH);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JSlider music = new JSlider(0, 100,
                Math.round(game.getSoundManager().getMusicVolume() * 100f));
        music.setBackground(new Color(28, 34, 42));
        musicLabel = new JLabel(formatVolumeLabel(music.getValue()));
        musicLabel.setForeground(Color.WHITE);
        music.addChangeListener(e -> {
            int value = music.getValue();
            float volume = value / 100f;
            game.getSoundManager().setMusicVolume(volume);
            game.getGestionJeu().setMusicVolume(volume);
            musicLabel.setText(formatVolumeLabel(value));
        });
        center.add(createSliderRow("Music Volume", music, musicLabel));

        JSlider sfx = new JSlider(0, 100,
                Math.round(game.getSoundManager().getSfxVolume() * 100f));
        sfx.setBackground(new Color(28, 34, 42));
        sfxLabel = new JLabel(formatVolumeLabel(sfx.getValue()));
        sfxLabel.setForeground(Color.WHITE);
        sfx.addChangeListener(e -> {
            int value = sfx.getValue();
            float volume = value / 100f;
            game.getSoundManager().setSfxVolume(volume);
            game.getGestionJeu().setSfxVolume(volume);
            sfxLabel.setText(formatVolumeLabel(value));
        });
        JPanel sfxRow = createSliderRow("SFX Volume", sfx, sfxLabel);
        center.add(sfxRow);
        JButton testSfx = new JButton("Test SFX");
        testSfx.setFocusPainted(false);
        testSfx.setFont(new Font("SansSerif", Font.PLAIN, 11));
        testSfx.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        testSfx.addActionListener(e -> game.getSoundManager().playSfx("right_answer.wav"));
        JPanel testRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        testRow.setOpaque(false);
        testRow.setMaximumSize(new Dimension(460, 28));
        testRow.add(testSfx);
        center.add(testRow);
        center.add(javax.swing.Box.createVerticalStrut(6));
        center.add(createDifficultySection());
        center.add(javax.swing.Box.createVerticalStrut(8));

        JPanel hint = new JPanel();
        hint.setBackground(new Color(48, 56, 66));
        hint.setBorder(BorderFactory.createLineBorder(new Color(255, 215, 0), 1, true));
        JLabel hintText = new JLabel(
                "<html><div width='380'>Hint: Each hero knows a secret 3-letter code "
                        + "you can type during battle.</div></html>");
        hintText.setForeground(new Color(240, 230, 180));
        hintText.setFont(new Font("SansSerif", Font.ITALIC, 13));
        hint.add(hintText);
        center.add(hint);

        JCheckBox fullscreenToggle = new JCheckBox("Fullscreen (F11)");
        fullscreenToggle.setOpaque(false);
        fullscreenToggle.setForeground(Color.WHITE);
        fullscreenToggle.setFont(new Font("SansSerif", Font.BOLD, 13));
        fullscreenToggle.setFocusPainted(false);
        fullscreenToggle.setAlignmentX(CENTER_ALIGNMENT);
        fullscreenToggle.setSelected(game.isFullscreen());
        fullscreenToggle.addActionListener(e -> {
            boolean target = !game.isFullscreen();
            dispose();
            if (game.isFullscreen() != target) {
                game.toggleFullscreen();
            }
            SettingsDialog reopened = new SettingsDialog(game);
            reopened.setVisible(true);
        });
        JPanel fullscreenRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        fullscreenRow.setOpaque(false);
        fullscreenRow.add(fullscreenToggle);
        fullscreenRow.setMaximumSize(new Dimension(460, 40));
        center.add(javax.swing.Box.createVerticalStrut(8));
        center.add(fullscreenRow);
        root.add(center, BorderLayout.CENTER);

        JPanel bottomSection = new JPanel();
        bottomSection.setOpaque(false);
        bottomSection.setLayout(new BoxLayout(bottomSection, BoxLayout.Y_AXIS));

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 4));
        bottom.setOpaque(false);
        bottom.setAlignmentX(CENTER_ALIGNMENT);
        JButton leaderboard = new JButton("Leaderboard");
        leaderboard.setFocusPainted(false);
        leaderboard.addActionListener(e -> openLeaderboard());
        JButton close = new JButton("Close");
        close.setFocusPainted(false);
        close.addActionListener(e -> dispose());
        bottom.add(leaderboard);
        bottom.add(close);
        bottomSection.add(bottom);
        bottomSection.add(javax.swing.Box.createVerticalStrut(2));

        JLabel copyright = new JLabel(
                "© 2026 OAK — Mallek Mohammed Riyad, Krim Riham & Hadjij Meriem",
                SwingConstants.CENTER);
        copyright.setFont(new Font("SansSerif", Font.PLAIN, 10));
        copyright.setForeground(new Color(170, 178, 188));
        copyright.setAlignmentX(CENTER_ALIGNMENT);
        bottomSection.add(copyright);
        root.add(bottomSection, BorderLayout.SOUTH);

        setContentPane(root);
        refreshDifficultyButtons();
    }

    private JPanel createDifficultySection() {
        JPanel section = new JPanel();
        section.setOpaque(false);
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setAlignmentX(CENTER_ALIGNMENT);
        section.setMaximumSize(new Dimension(460, 86));

        JLabel label = new JLabel("Difficulty");
        label.setForeground(Color.WHITE);
        label.setFont(new Font("SansSerif", Font.BOLD, 14));
        label.setAlignmentX(LEFT_ALIGNMENT);
        section.add(label);
        section.add(javax.swing.Box.createVerticalStrut(5));

        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(460, 38));
        difficultyButtons = new DifficultyButton[] {
            new DifficultyButton(Difficulty.EASY),
            new DifficultyButton(Difficulty.NORMAL),
            new DifficultyButton(Difficulty.HARD)
        };
        for (DifficultyButton button : difficultyButtons) {
            button.setToolTipText(captionFor(button.getDifficulty()));
            button.addActionListener(e -> {
                game.getGestionJeu().setDifficulty(button.getDifficulty());
                refreshDifficultyButtons();
            });
            row.add(button);
        }
        section.add(row);
        section.add(javax.swing.Box.createVerticalStrut(2));

        difficultyCaption = new JLabel("", SwingConstants.CENTER);
        difficultyCaption.setForeground(new Color(240, 230, 180));
        difficultyCaption.setFont(new Font("SansSerif", Font.ITALIC, 12));
        difficultyCaption.setAlignmentX(CENTER_ALIGNMENT);
        section.add(difficultyCaption);
        return section;
    }

    private void refreshDifficultyButtons() {
        Difficulty selected = game.getGestionJeu().getDifficulty();
        if (selected == null) {
            selected = Difficulty.EASY;
        }
        for (DifficultyButton button : difficultyButtons) {
            button.setActive(button.getDifficulty() == selected);
        }
        difficultyCaption.setText(captionFor(selected));
    }

    private static String captionFor(Difficulty difficulty) {
        switch (difficulty) {
            case NORMAL:
                return "Normal: -5 seconds less than Easy";
            case HARD:
                return "Hard: -12 seconds less than Easy";
            case EASY:
            default:
                return "Easy: Standard time per word";
        }
    }

    private JPanel createSliderRow(String label, JSlider slider, JLabel percentage) {
        JPanel row = new JPanel(new BorderLayout(8, 2));
        row.setOpaque(false);
        JLabel name = new JLabel(label);
        name.setForeground(Color.WHITE);
        percentage.setHorizontalAlignment(SwingConstants.RIGHT);
        percentage.setPreferredSize(new Dimension(72, 20));
        row.add(name, BorderLayout.WEST);
        row.add(slider, BorderLayout.CENTER);
        row.add(percentage, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(460, 60));
        return row;
    }

    private static String formatVolumeLabel(int value) {
        if (value <= 0) {
            return "0% (Muted)";
        }
        return value + "%";
    }

    private void openLeaderboard() {
        JDialog dialog = new JDialog(this, "Leaderboard", true);
        dialog.setSize(620, 380);
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);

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

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setOpaque(false);
        JButton close = new JButton("Close");
        close.setFocusPainted(false);
        close.addActionListener(e -> dialog.dispose());
        bottom.add(close);
        root.add(bottom, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    /** Custom-styled difficulty toggle: no default Swing radio/button chrome. */
    private static final class DifficultyButton extends JButton {

        private final Difficulty difficulty;
        private boolean active;

        DifficultyButton(Difficulty difficulty) {
            super(difficulty.getLabel());
            this.difficulty = difficulty;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setFocusable(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setPreferredSize(new Dimension(116, 36));
            setMinimumSize(new Dimension(116, 36));
            setMaximumSize(new Dimension(116, 36));
        }

        Difficulty getDifficulty() {
            return difficulty;
        }

        void setActive(boolean active) {
            this.active = active;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill = active ? activeFill(difficulty) : new Color(42, 50, 60);
                if (!active && getModel().isRollover()) {
                    fill = new Color(58, 68, 80);
                }
                Color border = active ? activeBorder(difficulty) : new Color(110, 120, 132);
                int w = getWidth();
                int h = getHeight();
                g2.setColor(fill);
                g2.fillRoundRect(1, 1, w - 2, h - 2, 10, 10);
                g2.setColor(border);
                g2.setStroke(new BasicStroke(active ? 2f : 1f));
                g2.drawRoundRect(1, 1, w - 2, h - 2, 10, 10);
                g2.setStroke(new BasicStroke(1f));
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(active ? Color.WHITE : new Color(220, 225, 232));
                g2.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                        (h - fm.getHeight()) / 2 + fm.getAscent());
            } finally {
                g2.dispose();
            }
        }

        private static Color activeFill(Difficulty difficulty) {
            switch (difficulty) {
                case NORMAL:
                    return new Color(104, 80, 28);
                case HARD:
                    return new Color(112, 42, 48);
                case EASY:
                default:
                    return new Color(46, 92, 66);
            }
        }

        private static Color activeBorder(Difficulty difficulty) {
            switch (difficulty) {
                case NORMAL:
                    return new Color(255, 215, 0);
                case HARD:
                    return new Color(255, 90, 90);
                case EASY:
                default:
                    return new Color(110, 220, 150);
            }
        }
    }
}

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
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
import java.util.List;

/** Modal settings window: live volume sliders, hint, credits and leaderboard. */
public class SettingsDialog extends JDialog {

    private final GameWindow game;
    private final JLabel musicLabel;
    private final JLabel sfxLabel;

    public SettingsDialog(GameWindow owner) {
        super(owner, "OAK Settings", true);
        this.game = owner;
        setSize(520, 440);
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
        musicLabel = new JLabel(music.getValue() + "%");
        musicLabel.setForeground(Color.WHITE);
        music.addChangeListener(e -> {
            int value = music.getValue();
            game.getSoundManager().setMusicVolume(value / 100f);
            musicLabel.setText(value + "%");
        });
        center.add(createSliderRow("Music Volume", music, musicLabel));

        JSlider sfx = new JSlider(0, 100,
                Math.round(game.getSoundManager().getSfxVolume() * 100f));
        sfx.setBackground(new Color(28, 34, 42));
        sfxLabel = new JLabel(sfx.getValue() + "%");
        sfxLabel.setForeground(Color.WHITE);
        sfx.addChangeListener(e -> {
            int value = sfx.getValue();
            game.getSoundManager().setSfxVolume(value / 100f);
            sfxLabel.setText(value + "%");
        });
        center.add(createSliderRow("SFX Volume", sfx, sfxLabel));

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

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 4));
        bottom.setOpaque(false);
        JButton leaderboard = new JButton("Leaderboard");
        leaderboard.setFocusPainted(false);
        leaderboard.addActionListener(e -> openLeaderboard());
        JButton close = new JButton("Close");
        close.setFocusPainted(false);
        close.addActionListener(e -> dispose());
        bottom.add(leaderboard);
        bottom.add(close);
        root.add(bottom, BorderLayout.SOUTH);

        JLabel copyright = new JLabel(
                "© 2026 OAK — Mallek Mohammed Riyad, Krim Riham & Hadjij Meriem",
                SwingConstants.CENTER);
        copyright.setFont(new Font("SansSerif", Font.PLAIN, 10));
        copyright.setForeground(new Color(170, 178, 188));
        root.add(copyright, BorderLayout.PAGE_END);

        setContentPane(root);
    }

    private JPanel createSliderRow(String label, JSlider slider, JLabel percentage) {
        JPanel row = new JPanel(new BorderLayout(8, 2));
        row.setOpaque(false);
        JLabel name = new JLabel(label);
        name.setForeground(Color.WHITE);
        percentage.setHorizontalAlignment(SwingConstants.RIGHT);
        row.add(name, BorderLayout.WEST);
        row.add(slider, BorderLayout.CENTER);
        row.add(percentage, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(460, 60));
        return row;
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
}

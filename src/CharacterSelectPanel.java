import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

/** Retro arcade single-spotlight character selection carousel. */
public class CharacterSelectPanel extends ScaledGamePanel {

    private static final Color BG = new Color(0x05, 0x05, 0x07);
    private static final Color TITLE_FACE = new Color(0xFF, 0xD0, 0x38);
    private static final Color TITLE_SHADOW = new Color(0xB8, 0x6B, 0x00);
    private static final Color FRAME_OUTER = new Color(0x4A, 0x2C, 0x12);
    private static final Color FRAME_MID = new Color(0xC9, 0x8C, 0x34);
    private static final Color FRAME_INNER = new Color(0xFF, 0xE6, 0x99);
    private static final Color FRAME_RIM = new Color(0xFF, 0xF6, 0xDC);
    private static final Color ARROW_NORMAL = new Color(0xC9, 0x96, 0x52);
    private static final Color ARROW_HOVER = new Color(0xFF, 0xE0, 0x48);
    private static final Color DETAIL_BG = new Color(0x14, 0x14, 0x1A);
    private static final Color DETAIL_BORDER = new Color(0xC9, 0x8C, 0x34);

    private static final int CARD_X = 640 - 145;
    private static final int CARD_Y = 128;
    private static final int CARD_W = 290;
    private static final int CARD_H = 362;
    private static final int ARROW_L_X = 390;
    private static final int ARROW_R_X = 780;
    private static final int ARROW_Y = 248;
    private static final int ARROW_W = 110;
    private static final int ARROW_H = 120;
    private static final int SIDE_W = 170;
    private static final int SIDE_H = 215;
    private static final int SIDE_L_X = 275 - SIDE_W / 2;
    private static final int SIDE_R_X = 1005 - SIDE_W / 2;
    private static final int SIDE_Y = 205;
    private static final int DETAIL_X = 290;
    private static final int DETAIL_Y = 512;
    private static final int DETAIL_W = 700;
    private static final int DETAIL_H = 104;
    private static final int CHOOSE_X = 520;
    private static final int CHOOSE_Y = 638;
    private static final int CHOOSE_W = 240;
    private static final int CHOOSE_H = 56;
    private static final int BACK_X = 24;
    private static final int BACK_Y = 20;
    private static final int BACK_W = 110;
    private static final int BACK_H = 40;

    private final GameWindow game;
    private final Personnage[] heroes = { new Riyad(), new Riham(), new Meriem() };
    private int selectedIndex = 0;

    private boolean hoverLeft;
    private boolean hoverRight;
    private boolean hoverChoose;
    private boolean hoverBack;
    private boolean hoverSideLeft;
    private boolean hoverSideRight;

    public CharacterSelectPanel(GameWindow game) {
        super(game);
        this.game = game;
        setOpaque(true);
        setBackground(BG);
        setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(logicalMouseX(e.getX()), logicalMouseY(e.getY()));
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                updateHover(logicalMouseX(e.getX()), logicalMouseY(e.getY()));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                clearHover();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                handleClick(logicalMouseX(e.getX()), logicalMouseY(e.getY()));
            }
        };
        addMouseMotionListener(mouse);
        addMouseListener(mouse);

        bindKeys();
        onScaleChanged();
    }

    public void onShow() {
        String current = game.getSelectedHero() == null ? "" : game.getSelectedHero().getShortName();
        selectedIndex = 0;
        for (int i = 0; i < heroes.length; i++) {
            if (heroes[i].getShortName().equalsIgnoreCase(current)) {
                selectedIndex = i;
                break;
            }
        }
        clearHover();
        requestFocusInWindow();
        repaint();
    }

    @Override
    protected void onScaleChanged() {
        repaint();
    }

    private void bindKeys() {
        InputMap im = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();
        bind(im, am, "left", () -> moveSelection(-1), KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), KeyStroke.getKeyStroke(KeyEvent.VK_A, 0));
        bind(im, am, "right", () -> moveSelection(1), KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), KeyStroke.getKeyStroke(KeyEvent.VK_D, 0));
        bind(im, am, "confirm", this::confirmSelection, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0));
        bind(im, am, "back", () -> game.showMenu(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
    }

    private void bind(InputMap im, ActionMap am, String name, Runnable action, KeyStroke... keys) {
        for (KeyStroke key : keys) {
            im.put(key, name);
        }
        am.put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    private void moveSelection(int delta) {
        int n = heroes.length;
        selectedIndex = (selectedIndex + delta % n + n) % n;
        repaint();
    }

    private void confirmSelection() {
        Personnage hero = heroes[selectedIndex];
        hero.resetForStage();
        game.setSelectedHero(hero);
        game.getGestionJeu().setSelectedHeroName(hero.getShortName());
        game.showMap();
    }

    private void updateHover(int x, int y) {
        boolean nl = inArrowLeft(x, y);
        boolean nr = inArrowRight(x, y);
        boolean nc = inChoose(x, y);
        boolean nb = inBack(x, y);
        boolean nsl = inSideLeft(x, y);
        boolean nsr = inSideRight(x, y);
        if (nl != hoverLeft || nr != hoverRight || nc != hoverChoose || nb != hoverBack
                || nsl != hoverSideLeft || nsr != hoverSideRight) {
            hoverLeft = nl;
            hoverRight = nr;
            hoverChoose = nc;
            hoverBack = nb;
            hoverSideLeft = nsl;
            hoverSideRight = nsr;
            setCursor((hoverLeft || hoverRight || hoverChoose || hoverBack || hoverSideLeft || hoverSideRight)
                    ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                    : Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
            repaint();
        }
    }

    private void clearHover() {
        if (hoverLeft || hoverRight || hoverChoose || hoverBack || hoverSideLeft || hoverSideRight) {
            hoverLeft = hoverRight = hoverChoose = hoverBack = hoverSideLeft = hoverSideRight = false;
            setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
            repaint();
        }
    }

    private void handleClick(int x, int y) {
        if (inBack(x, y)) {
            game.showMenu();
            return;
        }
        if (inArrowLeft(x, y)) {
            moveSelection(-1);
            return;
        }
        if (inArrowRight(x, y)) {
            moveSelection(1);
            return;
        }
        if (inSideLeft(x, y)) {
            selectedIndex = (selectedIndex + heroes.length - 1) % heroes.length;
            repaint();
            return;
        }
        if (inSideRight(x, y)) {
            selectedIndex = (selectedIndex + 1) % heroes.length;
            repaint();
            return;
        }
        if (inChoose(x, y)) {
            confirmSelection();
        }
    }

    private boolean inArrowLeft(int x, int y) { return x >= ARROW_L_X && x <= ARROW_L_X + ARROW_W && y >= ARROW_Y && y <= ARROW_Y + ARROW_H; }
    private boolean inArrowRight(int x, int y) { return x >= ARROW_R_X && x <= ARROW_R_X + ARROW_W && y >= ARROW_Y && y <= ARROW_Y + ARROW_H; }
    private boolean inChoose(int x, int y) { return x >= CHOOSE_X && x <= CHOOSE_X + CHOOSE_W && y >= CHOOSE_Y && y <= CHOOSE_Y + CHOOSE_H; }
    private boolean inBack(int x, int y) { return x >= BACK_X && x <= BACK_X + BACK_W && y >= BACK_Y && y <= BACK_Y + BACK_H; }
    private boolean inSideLeft(int x, int y) { return x >= SIDE_L_X && x <= SIDE_L_X + SIDE_W && y >= SIDE_Y && y <= SIDE_Y + SIDE_H; }
    private boolean inSideRight(int x, int y) { return x >= SIDE_R_X && x <= SIDE_R_X + SIDE_W && y >= SIDE_Y && y <= SIDE_Y + SIDE_H; }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            applyLogicalTransform(g2);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

            drawBackground(g2);
            drawTitle(g2);
            drawBackButton(g2);
            drawSidePreview(g2, prevHero(), SIDE_L_X, SIDE_Y, hoverSideLeft);
            drawSidePreview(g2, nextHero(), SIDE_R_X, SIDE_Y, hoverSideRight);
            drawArrow(g2, ARROW_L_X + ARROW_W / 2, ARROW_Y + ARROW_H / 2, false, hoverLeft);
            drawArrow(g2, ARROW_R_X + ARROW_W / 2, ARROW_Y + ARROW_H / 2, true, hoverRight);
            drawCenterCard(g2);
            drawDetails(g2);
            drawChoose(g2);
        } finally {
            g2.dispose();
        }
    }

    private Personnage currentHero() { return heroes[selectedIndex]; }
    private Personnage prevHero() { return heroes[(selectedIndex + heroes.length - 1) % heroes.length]; }
    private Personnage nextHero() { return heroes[(selectedIndex + 1) % heroes.length]; }

    private void drawBackground(Graphics2D g2) {
        g2.setColor(BG);
        g2.fillRect(0, 0, GameWindow.CANVAS_WIDTH, GameWindow.CANVAS_HEIGHT);
        // subtle vignette
        for (int i = 0; i < 6; i++) {
            int alpha = 18 - i * 2;
            if (alpha <= 0) break;
            g2.setColor(new Color(0, 0, 0, alpha));
            g2.drawRect(i * 18, i * 18, GameWindow.CANVAS_WIDTH - 1 - i * 36, GameWindow.CANVAS_HEIGHT - 1 - i * 36);
        }
    }

    private void drawTitle(Graphics2D g2) {
        String title = "Character Select";
        Font font = new Font("Monospaced", Font.BOLD, 46);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        int x = (GameWindow.CANVAS_WIDTH - fm.stringWidth(title)) / 2;
        int y = 72;
        // stepped amber-brown shadow
        g2.setColor(TITLE_SHADOW);
        g2.drawString(title, x + 3, y + 4);
        g2.drawString(title, x + 2, y + 3);
        g2.setColor(new Color(0x8A, 0x4A, 0x00));
        g2.drawString(title, x + 1, y + 2);
        g2.setColor(TITLE_FACE);
        g2.drawString(title, x, y);
    }

    private void drawBackButton(Graphics2D g2) {
        Color fill = hoverBack ? new Color(70, 60, 52) : new Color(40, 36, 34);
        Color border = hoverBack ? ARROW_HOVER : new Color(170, 170, 170);
        drawPixelFrame(g2, BACK_X, BACK_Y, BACK_W, BACK_H, fill, border, new Color(90, 80, 70));
        g2.setFont(new Font("Monospaced", Font.BOLD, 16));
        g2.setColor(hoverBack ? ARROW_HOVER : new Color(220, 220, 220));
        FontMetrics fm = g2.getFontMetrics();
        String text = "< BACK";
        g2.drawString(text, BACK_X + (BACK_W - fm.stringWidth(text)) / 2, BACK_Y + 25);
    }

    private void drawPixelFrame(Graphics2D g2, int x, int y, int w, int h, Color fill, Color border, Color inner) {
        g2.setColor(fill);
        g2.fillRect(x + 4, y + 4, w - 8, h - 8);
        g2.setColor(border);
        g2.drawRect(x + 2, y + 2, w - 5, h - 5);
        g2.setColor(inner);
        g2.drawRect(x + 4, y + 4, w - 9, h - 9);
        // corner notches
        g2.setColor(BG);
        g2.fillRect(x, y, 4, 4);
        g2.fillRect(x + w - 4, y, 4, 4);
        g2.fillRect(x, y + h - 4, 4, 4);
        g2.fillRect(x + w - 4, y + h - 4, 4, 4);
    }

    private void drawCenterCard(Graphics2D g2) {
        Personnage hero = currentHero();
        Color fill = heroFill(hero);
        // outer dark brown border
        drawSteppedBevel(g2, CARD_X, CARD_Y, CARD_W, CARD_H, fill);

        // Name
        String name = hero.getShortName().toUpperCase();
        Font nameFont = new Font("Monospaced", Font.BOLD, 24);
        g2.setFont(nameFont);
        FontMetrics nfm = g2.getFontMetrics();
        int nx = CARD_X + (CARD_W - nfm.stringWidth(name)) / 2;
        int ny = CARD_Y + 38;
        g2.setColor(new Color(0, 0, 0, 180));
        g2.drawString(name, nx + 2, ny + 2);
        g2.setColor(Color.WHITE);
        g2.drawString(name, nx, ny);

        // Portrait
        BufferedImage portrait = game.getAssetManager().getScaledImageFit(hero.getPortraitFile(), 230, 270);
        int portraitAreaTop = CARD_Y + 56;
        int portraitAreaBottom = CARD_Y + CARD_H - 16;
        int portraitAreaH = portraitAreaBottom - portraitAreaTop;
        if (portrait != null) {
            int px = CARD_X + (CARD_W - portrait.getWidth()) / 2;
            int py = portraitAreaTop + (portraitAreaH - portrait.getHeight());
            if (py < portraitAreaTop) py = portraitAreaTop;
            g2.drawImage(portrait, px, py, null);
        } else {
            g2.setColor(new Color(0, 0, 0, 60));
            g2.fillRect(CARD_X + 30, portraitAreaTop, CARD_W - 60, portraitAreaH);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 18));
            drawCentered(g2, hero.getShortName(), CARD_X + CARD_W / 2, CARD_Y + CARD_H / 2 + 20);
        }
    }

    private void drawSteppedBevel(Graphics2D g2, int x, int y, int w, int h, Color fill) {
        // fill
        g2.setColor(fill);
        g2.fillRect(x + 10, y + 10, w - 20, h - 20);
        // extend fill to notched edges
        g2.fillRect(x + 10, y + 4, w - 20, 8);
        g2.fillRect(x + 10, y + h - 12, w - 20, 8);
        g2.fillRect(x + 4, y + 10, 8, h - 20);
        g2.fillRect(x + w - 12, y + 10, 8, h - 20);

        // outer dark-brown outline (2-step notch)
        g2.setColor(FRAME_OUTER);
        drawSteppedOutline(g2, x, y, w, h, 10, 2);
        // warm medium-gold border
        g2.setColor(FRAME_MID);
        drawSteppedOutline(g2, x + 2, y + 2, w - 4, h - 4, 9, 2);
        // light cream-gold inner highlight
        g2.setColor(FRAME_INNER);
        drawSteppedOutline(g2, x + 4, y + 4, w - 8, h - 8, 8, 2);
        // crisp inner white-cream rim
        g2.setColor(FRAME_RIM);
        drawSteppedOutline(g2, x + 6, y + 6, w - 12, h - 12, 7, 2);

        // subtle inner shading on right/bottom for depth
        g2.setColor(new Color(0, 0, 0, 35));
        g2.fillRect(x + w - 16, y + 12, 6, h - 24);
        g2.fillRect(x + 12, y + h - 16, w - 24, 6);
    }

    private void drawSteppedOutline(Graphics2D g2, int x, int y, int w, int h, int notch, int thickness) {
        // top
        g2.fillRect(x + notch, y, w - notch * 2, thickness);
        // bottom
        g2.fillRect(x + notch, y + h - thickness, w - notch * 2, thickness);
        // left
        g2.fillRect(x, y + notch, thickness, h - notch * 2);
        // right
        g2.fillRect(x + w - thickness, y + notch, thickness, h - notch * 2);
        // stepped corners (2 steps)
        int s = notch / 2;
        // top-left
        g2.fillRect(x + s, y + s, notch - s, thickness);
        g2.fillRect(x + s, y + s, thickness, notch - s);
        // top-right
        g2.fillRect(x + w - notch, y + s, notch - s, thickness);
        g2.fillRect(x + w - s - thickness, y + s, thickness, notch - s);
        // bottom-left
        g2.fillRect(x + s, y + h - s - thickness, notch - s, thickness);
        g2.fillRect(x + s, y + h - notch, thickness, notch - s);
        // bottom-right
        g2.fillRect(x + w - notch, y + h - s - thickness, notch - s, thickness);
        g2.fillRect(x + w - s - thickness, y + h - notch, thickness, notch - s);
    }

    private void drawArrow(Graphics2D g2, int cx, int cy, boolean right, boolean hover) {
        Color color = hover ? ARROW_HOVER : ARROW_NORMAL;
        g2.setColor(color);
        int dir = right ? 1 : -1;
        // chunky stepped pixel triangle
        int[] rowHalfHeights = { 4, 10, 16, 22, 28, 22, 16, 10, 4 };
        int step = 6;
        int startX = cx - (rowHalfHeights.length * step) / 2;
        for (int i = 0; i < rowHalfHeights.length; i++) {
            int col = right ? i : (rowHalfHeights.length - 1 - i);
            int hh = rowHalfHeights[col];
            int rx = startX + i * step;
            g2.fillRect(rx, cy - hh, step - 1, hh * 2);
        }
        // outline/shadow for crispness
        g2.setColor(new Color(0, 0, 0, 120));
        g2.setStroke(new BasicStroke(2f));
        // simple border hint
        g2.drawRect(startX - 2, cy - 30, rowHalfHeights.length * step + 3, 60);
        g2.setStroke(new BasicStroke(1f));
        // inner highlight
        g2.setColor(new Color(255, 255, 255, hover ? 70 : 30));
        g2.fillRect(startX + 2, cy - 4, rowHalfHeights.length * step - 6, 4);
    }

    private void drawSidePreview(Graphics2D g2, Personnage hero, int x, int y, boolean hover) {
        BufferedImage portrait = game.getAssetManager().getScaledImageFit(hero.getPortraitFile(), SIDE_W, SIDE_H);
        float alpha = hover ? 0.62f : 0.42f;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        if (portrait != null) {
            int px = x + (SIDE_W - portrait.getWidth()) / 2;
            int py = y + (SIDE_H - portrait.getHeight());
            g2.drawImage(portrait, px, py, null);
        } else {
            g2.setColor(new Color(120, 120, 120));
            g2.fillRect(x + 10, y + 10, SIDE_W - 20, SIDE_H - 20);
        }
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
        if (hover) {
            g2.setColor(new Color(255, 224, 72, 60));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRect(x, y, SIDE_W, SIDE_H);
            g2.setStroke(new BasicStroke(1f));
        }
    }

    private void drawDetails(Graphics2D g2) {
        Personnage hero = currentHero();
        // panel
        g2.setColor(DETAIL_BG);
        g2.fillRect(DETAIL_X, DETAIL_Y, DETAIL_W, DETAIL_H);
        g2.setColor(DETAIL_BORDER);
        g2.setStroke(new BasicStroke(2f));
        g2.drawRect(DETAIL_X, DETAIL_Y, DETAIL_W, DETAIL_H);
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(255, 230, 153, 70));
        g2.drawRect(DETAIL_X + 2, DETAIL_Y + 2, DETAIL_W - 4, DETAIL_H - 4);

        // line 1: full name + chips
        String name = hero.getFullName();
        g2.setFont(new Font("SansSerif", Font.BOLD, 20));
        FontMetrics nfm = g2.getFontMetrics();
        g2.setColor(TITLE_FACE);
        int nameX = DETAIL_X + 20;
        int nameY = DETAIL_Y + 30;
        g2.drawString(name, nameX, nameY);

        int chipX = nameX + nfm.stringWidth(name) + 16;
        chipX = drawChip(g2, "Age: " + hero.getAge(), chipX, DETAIL_Y + 10);
        chipX = drawChip(g2, "Weapon: " + hero.getWeaponName(), chipX + 8, DETAIL_Y + 10);
        drawChip(g2, "Rounds: " + hero.getRequiredRounds(), chipX + 8, DETAIL_Y + 10);

        // line 2: skill description
        g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g2.setColor(new Color(240, 236, 225));
        List<String> lines = wrap(g2, hero.getSkillDescription(), DETAIL_W - 40);
        int y = DETAIL_Y + 60;
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            String line = lines.get(i);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(line, DETAIL_X + (DETAIL_W - fm.stringWidth(line)) / 2, y);
            y += 20;
        }
    }

    private int drawChip(Graphics2D g2, String text, int x, int y) {
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(text) + 16;
        int h = 22;
        g2.setColor(new Color(55, 48, 30));
        g2.fillRoundRect(x, y, w, h, 8, 8);
        g2.setColor(DETAIL_BORDER);
        g2.drawRoundRect(x, y, w, h, 8, 8);
        g2.setColor(new Color(255, 245, 210));
        g2.drawString(text, x + 8, y + 15);
        return x + w;
    }

    private void drawChoose(Graphics2D g2) {
        // button background
        Color bg = hoverChoose ? new Color(45, 38, 18) : new Color(20, 20, 22);
        g2.setColor(bg);
        g2.fillRect(CHOOSE_X + 4, CHOOSE_Y + 4, CHOOSE_W - 8, CHOOSE_H - 8);
        Color border = hoverChoose ? ARROW_HOVER : TITLE_FACE;
        g2.setColor(border);
        g2.setStroke(new BasicStroke(2f));
        g2.drawRect(CHOOSE_X + 2, CHOOSE_Y + 2, CHOOSE_W - 4, CHOOSE_H - 4);
        g2.setStroke(new BasicStroke(1f));
        if (hoverChoose) {
            g2.setColor(new Color(255, 215, 0, 40));
            g2.fillRect(CHOOSE_X, CHOOSE_Y, CHOOSE_W, CHOOSE_H);
        }

        String text = "CHOOSE";
        g2.setFont(new Font("Monospaced", Font.BOLD, 30));
        FontMetrics fm = g2.getFontMetrics();
        int tx = CHOOSE_X + (CHOOSE_W - fm.stringWidth(text)) / 2;
        int ty = CHOOSE_Y + 37;
        // shadow
        g2.setColor(TITLE_SHADOW);
        g2.drawString(text, tx + 2, ty + 2);
        g2.setColor(hoverChoose ? new Color(255, 240, 140) : TITLE_FACE);
        g2.drawString(text, tx, ty);

        if (hoverChoose) {
            g2.setColor(ARROW_HOVER);
            g2.setFont(new Font("Monospaced", Font.BOLD, 28));
            g2.drawString(">", CHOOSE_X + 18, ty);
            g2.drawString("<", CHOOSE_X + CHOOSE_W - 36, ty);
        }
    }

    private void drawCentered(Graphics2D g2, String text, int centerX, int y) {
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, centerX - fm.stringWidth(text) / 2, y);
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

    private Color heroFill(Personnage hero) {
        String name = hero.getShortName().toLowerCase();
        if (name.contains("riyad")) return new Color(0xF2, 0x6B, 0x6B);
        if (name.contains("riham")) return new Color(0x3C, 0x9E, 0xB8);
        return new Color(0x8B, 0x5F, 0xBF);
    }
}

import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/** Base panel for the fixed 1280x720 logical canvas with uniform scaling. */
public abstract class ScaledGamePanel extends JPanel {

    protected static final int DESIGN_WIDTH = GameWindow.CANVAS_WIDTH;
    protected static final int DESIGN_HEIGHT = GameWindow.CANVAS_HEIGHT;

    protected final GameWindow gameWindow;

    protected ScaledGamePanel(GameWindow gameWindow) {
        this.gameWindow = gameWindow;
        setLayout(null);
        setOpaque(false);
    }

    protected double uiScale() {
        return gameWindow == null ? 1.0 : gameWindow.getUiScale();
    }

    protected int sx(int logical) {
        return (int) Math.round(logical * uiScale());
    }

    protected double sd(double logical) {
        return logical * uiScale();
    }

    protected void setScaledBounds(Component component, int x, int y, int width, int height) {
        if (component != null) {
            component.setBounds(sx(x), sx(y), sx(width), sx(height));
        }
    }

    protected Font scaledFont(String name, int style, int logicalSize) {
        int size = Math.max(1, (int) Math.round(logicalSize * uiScale()));
        return new Font(name, style, size);
    }

    protected Font scaledFont(Font base, int logicalSize) {
        if (base == null) {
            return scaledFont("SansSerif", Font.PLAIN, logicalSize);
        }
        return base.deriveFont((float) Math.max(1, (int) Math.round(logicalSize * uiScale())));
    }

    protected int logicalMouseX(int physicalX) {
        double scale = uiScale();
        return scale <= 0 ? physicalX : (int) Math.round(physicalX / scale);
    }

    protected int logicalMouseY(int physicalY) {
        double scale = uiScale();
        return scale <= 0 ? physicalY : (int) Math.round(physicalY / scale);
    }

    protected void applyLogicalTransform(Graphics2D g2) {
        double scale = uiScale();
        g2.scale(scale, scale);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING,
                RenderingHints.VALUE_RENDER_QUALITY);
    }

    /** Called after scale/layout changes so subclasses can rescale components/fonts. */
    protected void onScaleChanged() {
    }

    @Override
    public void doLayout() {
        super.doLayout();
        onScaleChanged();
    }

    @Override
    public final void paint(Graphics g) {
        // Paint in physical space but give subclasses a logical transform for custom drawing.
        // Swing children (buttons/text) are positioned/sized physically and paint themselves.
        super.paint(g);
    }
}

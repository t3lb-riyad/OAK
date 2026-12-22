import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;

/**
 * Loads, caches and derives images from assets/images.
 * {@code getImage}, {@code getScaledImage}, {@code getScaledImageFit},
 * {@code getScaledImageFitFlipped} and {@code createTintedImage} all memoize
 * their results (including misses), so repeated calls never re-read or
 * re-scale the same asset.
 * Missing files never propagate an exception: a single short warning is
 * printed to System.err and null is returned.
 */
public class AssetManager {

    private static final String IMAGE_DIR = "assets/images";

    private final Map<String, BufferedImage> imageCache = new HashMap<>();
    private final Map<String, BufferedImage> derivedCache = new HashMap<>();
    private final Set<String> warnedFiles = new HashSet<>();

    public BufferedImage getImage(String filename) {
        if (filename == null || filename.trim().isEmpty()) {
            return null;
        }
        if (imageCache.containsKey(filename)) {
            return imageCache.get(filename);
        }

        BufferedImage image = null;
        try {
            image = ImageIO.read(new File(IMAGE_DIR, filename));
        } catch (IOException | RuntimeException e) {
            image = null;
        }

        if (image == null) {
            warnOnce(filename);
        }
        imageCache.put(filename, image);
        return image;
    }

    /** Scales to exact width x height with high-quality bicubic interpolation. */
    public BufferedImage getScaledImage(String filename, int width, int height) {
        if (width <= 0 || height <= 0) {
            return null;
        }
        String key = "scale|" + filename + "|" + width + "x" + height;
        if (derivedCache.containsKey(key)) {
            return derivedCache.get(key);
        }

        BufferedImage source = getImage(filename);
        if (source == null) {
            derivedCache.put(key, null);
            return null;
        }

        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        try {
            applyQualityHints(g);
            g.drawImage(source, 0, 0, width, height, null);
        } finally {
            g.dispose();
        }

        derivedCache.put(key, scaled);
        return scaled;
    }

    /** Scales uniformly so the image fits inside the box without distortion. */
    public BufferedImage getScaledImageFit(String filename, int maxWidth, int maxHeight) {
        if (maxWidth <= 0 || maxHeight <= 0) {
            return null;
        }
        String key = "fit|" + filename + "|" + maxWidth + "x" + maxHeight;
        if (derivedCache.containsKey(key)) {
            return derivedCache.get(key);
        }

        BufferedImage source = getImage(filename);
        if (source == null) {
            derivedCache.put(key, null);
            return null;
        }
        int sourceWidth = source.getWidth();
        int sourceHeight = source.getHeight();
        if (sourceWidth <= 0 || sourceHeight <= 0) {
            derivedCache.put(key, null);
            return null;
        }

        double factor = Math.min((double) maxWidth / sourceWidth, (double) maxHeight / sourceHeight);
        int width = Math.max(1, (int) Math.round(sourceWidth * factor));
        int height = Math.max(1, (int) Math.round(sourceHeight * factor));

        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        try {
            applyQualityHints(g);
            g.drawImage(source, 0, 0, width, height, null);
        } finally {
            g.dispose();
        }

        derivedCache.put(key, scaled);
        return scaled;
    }

    /** Returns a memoized horizontally mirrored copy of the fitted image. */
    public BufferedImage getScaledImageFitFlipped(String filename, int maxWidth, int maxHeight,
                                                  boolean flipHorizontal) {
        if (!flipHorizontal) {
            return getScaledImageFit(filename, maxWidth, maxHeight);
        }
        if (maxWidth <= 0 || maxHeight <= 0) {
            return null;
        }
        String key = "fit_flip|" + filename + "|" + maxWidth + "x" + maxHeight;
        if (derivedCache.containsKey(key)) {
            return derivedCache.get(key);
        }

        BufferedImage source = getScaledImageFit(filename, maxWidth, maxHeight);
        if (source == null) {
            derivedCache.put(key, null);
            return null;
        }
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage flipped = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = flipped.createGraphics();
        try {
            applyQualityHints(g);
            g.drawImage(source, width, 0, -width, height, null);
        } finally {
            g.dispose();
        }

        derivedCache.put(key, flipped);
        return flipped;
    }

    /**
     * Builds a tinted copy (e.g. a yellow hover state for play.png).
     * Original alpha values are preserved pixel-for-pixel, so transparent
     * corners stay transparent.
     */
    public BufferedImage createTintedImage(String filename, int maxWidth, int maxHeight,
                                           Color tint, float strength) {
        if (maxWidth <= 0 || maxHeight <= 0) {
            return null;
        }
        Color tintColor = tint == null ? Color.YELLOW : tint;
        float mix = clampUnit(strength);

        String key = "tint|" + filename + "|" + maxWidth + "x" + maxHeight
                + "|" + tintColor.getRGB() + "|" + mix;
        if (derivedCache.containsKey(key)) {
            return derivedCache.get(key);
        }

        BufferedImage base = getScaledImageFit(filename, maxWidth, maxHeight);
        if (base == null) {
            derivedCache.put(key, null);
            return null;
        }
        int width = base.getWidth();
        int height = base.getHeight();
        BufferedImage tinted = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

        int tintRed = tintColor.getRed();
        int tintGreen = tintColor.getGreen();
        int tintBlue = tintColor.getBlue();
        float inverse = 1.0f - mix;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = base.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha == 0) {
                    tinted.setRGB(x, y, 0);
                    continue;
                }
                int red = (argb >> 16) & 0xFF;
                int green = (argb >> 8) & 0xFF;
                int blue = argb & 0xFF;
                int newRed = clampByte(red * inverse + tintRed * mix);
                int newGreen = clampByte(green * inverse + tintGreen * mix);
                int newBlue = clampByte(blue * inverse + tintBlue * mix);
                tinted.setRGB(x, y, (alpha << 24) | (newRed << 16) | (newGreen << 8) | newBlue);
            }
        }

        derivedCache.put(key, tinted);
        return tinted;
    }

    /** Clears every cache; useful if asset files are replaced at runtime. */
    public void clearCache() {
        imageCache.clear();
        derivedCache.clear();
        warnedFiles.clear();
    }

    private void applyQualityHints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    private void warnOnce(String filename) {
        if (warnedFiles.add(filename)) {
            System.err.println("AssetManager: missing or unreadable image '" + filename + "'.");
        }
    }

    private static float clampUnit(float value) {
        if (Float.isNaN(value)) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    private static int clampByte(float value) {
        if (value <= 0.0f) {
            return 0;
        }
        if (value >= 255.0f) {
            return 255;
        }
        return (int) value;
    }
}

import java.io.File;
import javax.swing.SwingUtilities;

/** Application entry point: launches the game on the Swing event thread. */
public final class Main {

    private Main() {
        // Entry point only.
    }

    public static void main(String[] args) {
        File imageDirectory = new File("assets/images");
        if (!imageDirectory.isDirectory()) {
            System.err.println("Warning: assets/images was not found in "
                    + System.getProperty("user.dir")
                    + ". Please run OAK from the project root folder.");
        }
        SwingUtilities.invokeLater(() -> new GameWindow().setVisible(true));
    }
}

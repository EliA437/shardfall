package src.main;

import java.awt.Font;
import java.io.InputStream;

/** Loads the bundled Press Start 2P pixel font (SIL OFL, see src/res/fonts/OFL.txt). */
public class PixelFont {
    private static Font base;

    /** Best looking at multiples of 8. Falls back to a monospaced font if loading fails. */
    public static Font get(float size) {
        if (base == null) {
            try (InputStream is = PixelFont.class.getResourceAsStream("/src/res/fonts/PressStart2P-Regular.ttf")) {
                base = Font.createFont(Font.TRUETYPE_FONT, is);
            } catch (Exception e) {
                e.printStackTrace();
                base = new Font(Font.MONOSPACED, Font.BOLD, 12);
            }
        }
        return base.deriveFont(size);
    }
}

package View;

import javax.swing.SwingUtilities;

/** Standalone manual preview; no game or question database is required. */
public final class HowToPlayPreview {
    private HowToPlayPreview() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> HowToPlayDialog.showGuide(null));
    }
}

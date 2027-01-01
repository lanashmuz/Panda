package View;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import Model.PandaAppearance;

/** Run in Eclipse to check the wardrobe independently of the full game. */
public final class PandaCustomizationPreview {
    private PandaCustomizationPreview() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Panda Customization Preview");
            frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            PandaCustomizationDialog.CustomizationPanel panel =
                    new PandaCustomizationDialog.CustomizationPanel("Player 1",
                            GameTheme.BLUE, PandaAppearance.DEFAULT,
                            selected -> JOptionPane.showMessageDialog(frame,
                                    "Selected: " + selected.outfit().getLabel() + " / "
                                    + selected.headwear().getLabel()
                                    + (selected.glasses() ? " / Round Glasses" : "")
                                    + (selected.bowTie() ? " / Bow Tie" : "")), frame::dispose);
            frame.setContentPane(panel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}

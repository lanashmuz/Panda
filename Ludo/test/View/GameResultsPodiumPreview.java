package View;

import java.util.List;

import javax.swing.SwingUtilities;

import Model.PandaAppearance;
import Model.PandaAppearance.Headwear;
import Model.PandaAppearance.Outfit;
import Model.Player;

public class GameResultsPodiumPreview {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {

            List<Player> players = List.of(
                new Player("Shira", "Blue",
                    new PandaAppearance(Outfit.DENIM,
                        Headwear.CAP, true, true)),

                new Player("Hila", "Red",
                    new PandaAppearance(Outfit.VARSITY,
                        Headwear.CROWN, true, false)),

                new Player("Stav", "Green",
                    new PandaAppearance(Outfit.ADVENTURE,
                        Headwear.NONE, true, true)),

                new Player("Leana", "Yellow",
                    new PandaAppearance(Outfit.HOODIE,
                        Headwear.HEADPHONES, true, true))
            );

            GameResultsDialog.showResults(
                null, players, "Easy", "00:15:42", true
            );
        });
    }
}
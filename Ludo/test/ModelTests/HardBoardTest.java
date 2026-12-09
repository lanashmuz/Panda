package ModelTests;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

import Model.GameConfiguration;
import Model.GameState.BoardPathId;
import Model.HardBoard;
import Model.Player;

public class HardBoardTest {

    @Test
    public void createsThreeSharedPathsWithRequiredLengths() {
        GameConfiguration configuration = new GameConfiguration(
                List.of(new Player("Player 1", "Red"),
                        new Player("Player 2", "Green")),
                "Hard");

        HardBoard board = new HardBoard(configuration);

        assertEquals(3, board.getPaths().size());
        assertEquals(52, board.getPath(BoardPathId.PATH_52).size());
        assertEquals(64, board.getPath(BoardPathId.PATH_64).size());
        assertEquals(72, board.getPath(BoardPathId.PATH_72).size());
    }
}
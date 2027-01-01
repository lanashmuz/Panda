package View;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import Model.GameConfiguration;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.MediumBoard;
import Model.Piece;
import Model.PieceMovement.MovementStep;
import Model.Player;
/** Temporary visual preview with synthetic positions. No history or question data is accessed. */
public final class PandaMovementPreview {
    private final GameState state;
    private final BoardPanel boardPanel;
    private final JLabel status = new JLabel("Choose an animation to preview.");
    private final List<JButton> buttons = new ArrayList<>();
    private PandaMovementPreview() {
        List<Player> players = List.of(new Player("Alice", "Red"), new Player("Ben", "Blue"),
                new Player("Clara", "Green"), new Player("David", "Yellow"));
        GameConfiguration config = new GameConfiguration(players, "Medium");
        MediumBoard board = new MediumBoard(config);
        state = new GameState(config, board.getCastles());
        boardPanel = new BoardPanel(board);
        boardPanel.setGameState(state);
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new PandaMovementPreview().show());
    }
    private void show() {
        JFrame frame = new JFrame("Panda Ludo - Animated Pandas Preview");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(boardPanel, BorderLayout.CENTER);
        content.add(status, BorderLayout.SOUTH);
        JPanel controls = new JPanel(new GridLayout(0, 1, 0, 8));
        addButton(controls, "Red - Hop 5 Squares", () -> hop("Red", 5));
        addButton(controls, "Blue - Hop 5 Squares", () -> hop("Blue", 5));
        addButton(controls, "Green - Hop 5 Squares", () -> hop("Green", 5));
        addButton(controls, "Yellow - Hop 5 Squares", () -> hop("Yellow", 5));
        addButton(controls, "Exit Castle", this::exitCastle);
        addButton(controls, "Capture and Return to Castle", this::capture);
        addButton(controls, "Finish with Stars", this::finish);
        addButton(controls, "Reset Preview", () -> { reset(); status.setText("Preview reset."); });
        content.add(controls, BorderLayout.EAST);
        frame.setContentPane(content);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
    private void addButton(JPanel panel, String label, Runnable action) {
        JButton button = new JButton(label);
        buttons.add(button);
        button.addActionListener(e -> { if (!boardPanel.isAnimating()) action.run(); });
        panel.add(button);
    }
    private Piece piece(String color) {
        return state.getPieces().stream()
                .filter(p -> p.getPlayerColor().equals(color)).findFirst().orElseThrow();
    }
    private void reset() {
        for (Piece p : state.getPieces()) {
            if (state.getPiecePosition(p).getZone() != PieceZone.CASTLE) state.returnToCastle(p);
        }
        for (Player player : state.getConfiguration().getPlayers()) player.setFinishedGame(false);
        boardPanel.repaint();
    }
    private void animate(Piece p, List<MovementStep> route, Map<Piece, MovementStep> before,
            String text) {
        status.setText(text);
        buttons.forEach(b -> b.setEnabled(false));
        boardPanel.animateMovement(p, route, before, () -> {
            status.setText("Animation complete. Choose another scenario.");
            buttons.forEach(b -> b.setEnabled(true));
        });
    }
    private void hop(String color, int steps) {
        reset();
        Piece p = piece(color);
        state.setBoardPathPosition(p, BoardPathId.PATH_64, 4);
        Map<Piece, MovementStep> before = boardPanel.capturePiecePositions();
        List<MovementStep> route = new ArrayList<>();
        for (int i = 1; i <= steps; i++) route.add(new MovementStep(PieceZone.BOARD_PATH, BoardPathId.PATH_64, 4 + i));
        state.setBoardPathPosition(p, BoardPathId.PATH_64, 4 + steps);
        animate(p, route, before, color + " panda is hopping through five squares.");
    }
    private void exitCastle() {
        reset();
        Piece p = piece("Red");
        Map<Piece, MovementStep> before = boardPanel.capturePiecePositions();
        state.setBoardPathPosition(p, BoardPathId.PATH_64, 0);
        animate(p, List.of(new MovementStep(PieceZone.BOARD_PATH, BoardPathId.PATH_64, 0)), before,
                "Red panda exits the castle.");
    }
    private void capture() {
        reset();
        Piece red = piece("Red"), blue = piece("Blue");
        state.setBoardPathPosition(red, BoardPathId.PATH_64, 4);
        state.setBoardPathPosition(blue, BoardPathId.PATH_64, 6);
        Map<Piece, MovementStep> before = boardPanel.capturePiecePositions();
        state.setBoardPathPosition(red, BoardPathId.PATH_64, 6);
        state.capturePiece(blue);
        animate(red, List.of(new MovementStep(PieceZone.BOARD_PATH, BoardPathId.PATH_64, 5),
                new MovementStep(PieceZone.BOARD_PATH, BoardPathId.PATH_64, 6)), before,
                "Red lands on Blue, then the sad Blue panda returns to its castle.");
    }
    private void finish() {
        reset();
        Piece p = piece("Green");
        state.setHomePathPosition(p, 3);
        Map<Piece, MovementStep> before = boardPanel.capturePiecePositions();
        state.markPieceFinished(p);
        animate(p, List.of(new MovementStep(PieceZone.HOME_PATH, null, 4),
                new MovementStep(PieceZone.FINISHED, null, -1)), before,
                "Green panda reaches the finish.");
    }
}
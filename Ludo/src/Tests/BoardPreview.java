package Tests;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

import Model.EasyBoard;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameState;
import Model.MediumBoard;
import Model.Player;
import View.BoardPanel;

/**
 * Manual display check for Easy and Medium boards with 2-4 players.
 * Run main to inspect resizing, random layouts, and piece selection.
 */
public class BoardPreview {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(BoardPreview::showPreview);
    }

    /** Creates the preview window and its testing controls. */
    private static void showPreview() {
        JFrame frame = new JFrame("Panda - Board Preview");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JComboBox<Integer> playerCount =
                new JComboBox<>(new Integer[] {2, 3, 4});

        playerCount.setSelectedItem(4);

        JButton refresh = new JButton("New boards");
        JTabbedPane tabs = new JTabbedPane();

        JLabel selection = new JLabel(
                "Select a panda to check mouse selection.");

        Runnable rebuild = () -> {
            int selectedTab = tabs.getSelectedIndex();

            tabs.removeAll();

            selection.setText(
                    "Select a panda to check mouse selection.");

            String[] colors = {
                "Red", "Green", "Yellow", "Blue"
            };

            List<Player> players = new ArrayList<>();
            int count = (Integer) playerCount.getSelectedItem();

            for (int i = 0; i < count; i++) {
                players.add(
                        new Player("Player " + (i + 1), colors[i]));
            }

            for (String difficulty
                    : new String[] {"Easy", "Medium"}) {

                GameConfiguration configuration =
                        new GameConfiguration(players, difficulty);

                GameBoard board = difficulty.equals("Easy")
                        ? new EasyBoard(configuration)
                        : new MediumBoard(configuration);

                BoardPanel panel = new BoardPanel(board);

                panel.setGameState(
                        new GameState(
                                configuration,
                                board.getCastles()));

                panel.setOnPieceSelected(piece ->
                        selection.setText(
                                "Selected: "
                                + piece.getPlayerColor()
                                + " panda "
                                + (piece.getId() + 1)));

                tabs.addTab(difficulty, panel);
            }

            tabs.setSelectedIndex(
                    selectedTab < 0 ? 1 : selectedTab);
        };

        playerCount.addActionListener(
                event -> rebuild.run());

        refresh.addActionListener(
                event -> rebuild.run());

        JPanel controls = new JPanel();
        controls.add(new JLabel("Players:"));
        controls.add(playerCount);
        controls.add(refresh);

        JPanel footer = new JPanel(new BorderLayout());

        footer.add(
                new JLabel(
                        "  Safe: star | Questions: ? "
                        + "(green/yellow/red) | Surprise: !"),
                BorderLayout.NORTH);

        footer.add(selection, BorderLayout.SOUTH);

        frame.add(controls, BorderLayout.NORTH);
        frame.add(tabs, BorderLayout.CENTER);
        frame.add(footer, BorderLayout.SOUTH);

        frame.setMinimumSize(new Dimension(420, 460));
        frame.setSize(840, 900);
        frame.setLocationRelativeTo(null);

        rebuild.run();
        frame.setVisible(true);
    }
}
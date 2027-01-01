package View;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

import Controller.GameController;
import Model.GameEvent;
import Model.GameObserver;
import Model.Player;

/** Displays dice results and 3D animations without changing gameplay rules. */
public class DicePanel extends JPanel implements GameObserver {

        private static final long serialVersionUID = 1L;

        private static final int ROLL_DURATION_MS = 1100;
        private static final int FRAME_DELAY_MS = 20;

        private final JButton rollButton;
        private final JLabel activePlayerLabel;
        private String activePlayerColor;
        private final JLabel diceResultLabel;
        private final JLabel boostResultLabel;
        private final JLabel boostCaptionLabel;
        private final JPanel boostBox;
        private final JPanel diceRow;
        private final JLabel movementLabel;

        private final GameController gameController;
        private final boolean defaultShowBoost;

        private final DiceFace stepsFace = new DiceFace(new Color(31, 94, 180));

        private final DiceFace boostFace = new DiceFace(new Color(24, 137, 106));

        private boolean ultraBoostDisplayed;
        private Timer rollAnimation;
        private IntConsumer onRoll;

        public DicePanel(GameController controller) {
                this(controller, false);
        }

        public DicePanel(GameController controller, boolean showBoost) {

                this.gameController = controller;
                this.defaultShowBoost = showBoost;

                setOpaque(false);
                setLayout(new GridBagLayout());

                setBorder(
                                BorderFactory.createEmptyBorder(0, 3, 1, 3));

                activePlayerLabel = new JLabel(
                                "Active Player: Waiting...",
                                SwingConstants.CENTER);

                activePlayerLabel.setFont(
                                GameTheme.font(Font.BOLD, 16));

                GameTheme.applyDarkForeground(activePlayerLabel, GameTheme.NAVY);
                activePlayerLabel.setIcon(PlayerColorMarker.activePlayerIcon(() -> activePlayerColor));
                activePlayerLabel.setIconTextGap(0);

                diceResultLabel = new JLabel("-", SwingConstants.CENTER);
                boostResultLabel = new JLabel("-", SwingConstants.CENTER);

                for (JLabel label : new JLabel[] {
                                diceResultLabel, boostResultLabel }) {

                        label.setFont(
                                        GameTheme.font(Font.BOLD, 19));

                        GameTheme.applyDarkForeground(label, GameTheme.TEXT);
                }

                boostCaptionLabel = new JLabel(
                                "BOOST",
                                SwingConstants.CENTER);

                boostCaptionLabel.setFont(
                                GameTheme.font(Font.BOLD, 12));

                GameTheme.applyDarkForeground(boostCaptionLabel, new Color(72, 111, 158));

                boostBox = createDiceBox(
                                boostCaptionLabel,
                                boostResultLabel,
                                boostFace);

                boostBox.setVisible(showBoost);

                diceRow = new JPanel(
                                new GridLayout(1, showBoost ? 2 : 1, 5, 0));

                diceRow.setOpaque(false);

                JLabel stepsCaption = new JLabel(
                                "STEPS",
                                SwingConstants.CENTER);

                stepsCaption.setFont(
                                GameTheme.font(Font.BOLD, 12));

                GameTheme.applyDarkForeground(stepsCaption, new Color(72, 111, 158));

                diceRow.add(createDiceBox(
                                stepsCaption,
                                diceResultLabel,
                                stepsFace));

                if (showBoost) {
                        diceRow.add(boostBox);
                }

                movementLabel = new JLabel(
                                showBoost
                                                ? "<html><center>Shared path: -<br>Home path: -</center></html>"
                                                : "Move: -",
                                SwingConstants.CENTER);

                movementLabel.setFont(
                                GameTheme.font(Font.BOLD, 14));

                GameTheme.applyDarkForeground(movementLabel, GameTheme.TEXT);

                rollButton = new BlueRollButton();

                rollButton.setFont(
                                GameTheme.font(Font.BOLD, 18));


                rollButton.addActionListener(e -> {

                        if (gameController != null
                                        && gameController.getTurnManager() != null
                                        && !isRollAnimating()) {

                                gameController.attemptAnimatedDiceRoll(
                                                gameController.getTurnManager()
                                                                .getActivePlayer());
                        }
                });

                GridBagConstraints c = new GridBagConstraints();

                c.gridx = 0;
                c.weightx = 1;
                c.fill = GridBagConstraints.HORIZONTAL;
                c.insets = new Insets(0, 0, 1, 0);

                c.gridy = 0;
                add(activePlayerLabel, c);

                c.gridy = 1;
                c.fill = GridBagConstraints.NONE;
                add(diceRow, c);

                c.gridy = 2;
                c.fill = GridBagConstraints.HORIZONTAL;
                add(movementLabel, c);

                c.gridy = 3;
                c.insets = new Insets(1, 0, 0, 0);
                add(rollButton, c);
        }

        public void setEnvironment(GameEnvironment environment) {
                stepsFace.setEnvironment(environment);
                boostFace.setEnvironment(environment);
        }

        private JPanel createDiceBox(
                        JLabel caption,
                        JLabel value,
                        DiceFace face) {

                JPanel box = new RoundedDiceBox();

                box.setLayout(new BorderLayout(0, 1));

                box.setBorder(
                                BorderFactory.createEmptyBorder(3, 6, 9, 6));

                // Put the number next to the die, freeing a complete vertical row.
                JPanel result = new JPanel(new BorderLayout(4, 0));
                result.setOpaque(false);
                result.add(face, BorderLayout.CENTER);
                result.add(value, BorderLayout.EAST);
                value.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 4));
                box.add(caption, BorderLayout.NORTH);
                box.add(result, BorderLayout.CENTER);

                return box;
        }

        private void configureDice(
                        boolean showBoost,
                        boolean ultra) {

                ultraBoostDisplayed = ultra;

                boostCaptionLabel.setText(
                                ultra ? "ULTRABOOST" : "BOOST");

                GameTheme.applyDarkForeground(boostCaptionLabel,
                                ultra
                                                ? new Color(142, 45, 185)
                                                : new Color(72, 111, 158));

                boostFace.setPipColor(
                                ultra
                                                ? new Color(142, 45, 185)
                                                : new Color(24, 137, 106));

                if (showBoost && boostBox.getParent() != diceRow) {
                        diceRow.add(boostBox);

                } else if (!showBoost && boostBox.getParent() == diceRow) {
                        diceRow.remove(boostBox);
                }

                boostBox.setVisible(showBoost);

                diceRow.setLayout(
                                new GridLayout(1, showBoost ? 2 : 1, 5, 0));

                revalidate();
                repaint();
        }

        public boolean isRollAnimating() {
                return rollAnimation != null;
        }

        /**
         * Animates an actual game result that has already been
         * generated by the controller.
         */
        public void animateRoll(
                        int stepsResult,
                        Integer boostResult,
                        boolean ultra,
                        Runnable onFinished) {

                if (isRollAnimating()) {
                        return;
                }

                GameSoundEffects.play(GameSoundEffects.Effect.DICE);

                boolean showBoost = boostResult != null;

                configureDice(showBoost, ultra);

                setRollEnabled(false);

                rollButton.setText("ROLLING...");
                movementLabel.setText("Rolling dice...");

                diceResultLabel.setText("-");
                boostResultLabel.setText("-");

                stepsFace.beginRoll(6, stepsResult);

                if (showBoost) {
                        boostFace.beginRoll(
                                        ultra ? 6 : 3,
                                        boostResult);
                }

                // Preserve the real roll and completion callback without spinning the dice.
                if (AccessibilitySettings.isReducedMotionEnabled()) {
                        stopRollAnimation();
                        onFinished.run();
                        return;
                }

                long start = System.nanoTime();

                rollAnimation = new Timer(FRAME_DELAY_MS, e -> {

                        if (rollAnimation != e.getSource()) {
                                return;
                        }

                        double elapsed = (System.nanoTime() - start) / 1_000_000.0;

                        double progress = AccessibilitySettings.isReducedMotionEnabled()
                                        ? 1.0 : Math.min(1.0, elapsed / ROLL_DURATION_MS);

                        stepsFace.updateRoll(progress, false);

                        if (showBoost) {
                                boostFace.updateRoll(progress, true);
                        }

                        if (progress >= 1.0) {

                                // The final visible face matches the actual result.
                                stopRollAnimation();

                                onFinished.run();
                        }
                });

                rollAnimation.setInitialDelay(0);
                rollAnimation.start();
        }

        private void stopRollAnimation() {

                if (rollAnimation != null) {
                        rollAnimation.stop();
                        rollAnimation = null;
                }

                stepsFace.endRoll();
                boostFace.endRoll();

                rollButton.setText("ROLL DICE");
        }

        @Override
        public void removeNotify() {
                stopRollAnimation();
                super.removeNotify();
        }

        public void updateActivePlayerDisplay(String playerName) {

                activePlayerColor = null;
                if (gameController != null && gameController.getTurnManager() != null) {
                        Player player = gameController.getTurnManager().getActivePlayer();
                        if (player != null && player.getName().equals(playerName)) {
                                activePlayerColor = player.getColor();
                        }
                }
                activePlayerLabel.setText(
                                "Active Player: " + playerName);
                activePlayerLabel.setToolTipText(playerName);
                activePlayerLabel.revalidate();
                activePlayerLabel.repaint();
        }

        // Updates the dice panel according to game events.
        @Override
        public void update(GameEvent event) {

                if (event.getType() == GameEvent.Type.TURN_CHANGED) {

                        updateActivePlayerDisplay(
                                        event.getPlayer().getName());
                        activePlayerColor = event.getPlayer().getColor();
                        activePlayerLabel.revalidate();
                        activePlayerLabel.repaint();

                } else if (event.getType() == GameEvent.Type.GAME_ENDED) {

                        stopRollAnimation();
                        setRollEnabled(false);
                }
        }

        public void updateDiceResultDisplay(int result) {
                updateDiceResults(result, null, result);
        }

        public void updateDiceResults(
                        int stepsResult,
                        Integer boostResult,
                        int sharedSteps) {

                configureDice(
                                defaultShowBoost || boostResult != null,
                                false);

                diceResultLabel.setText(
                                String.valueOf(stepsResult));

                boostResultLabel.setText(
                                boostResult == null
                                                ? "-"
                                                : String.valueOf(boostResult));

                stepsFace.setValue(stepsResult);

                boostFace.setValue(
                                boostResult == null ? 0 : boostResult);

                movementLabel.setText(
                                boostResult == null

                                                ? "Move: " + sharedSteps + " steps"

                                                : "<html><center>Shared path: "
                                                                + sharedSteps
                                                                + " steps<br>Home path: "
                                                                + stepsResult
                                                                + " steps</center></html>");

                if (onRoll != null) {
                        onRoll.accept(stepsResult);
                }

                revalidate();
                repaint();
        }

        // Synchronizes the displayed die type before the next roll.
        public void setUltraBoostTurnDisplay(boolean ultra) {
                if (ultraBoostDisplayed == ultra) {
                        return;
                }

                configureDice(defaultShowBoost || ultra, ultra);

                // Clear the previous results only when the die type changes.
                diceResultLabel.setText("-");
                boostResultLabel.setText("-");
                stepsFace.setValue(0);
                boostFace.setValue(0);

                movementLabel.setText(defaultShowBoost || ultra
                                ? "<html><center>Shared path: -<br>Home path: -</center></html>"
                                : "Move: -");

                revalidate();
                repaint();
        }

        public void showUltraBoostCaption() {
                setUltraBoostTurnDisplay(true);
        }

        public void updateUltraBoostResults(
                        int stepsResult,
                        int ultraBoostResult,
                        int sharedSteps) {

                // Special UltraBoost turns do not change game difficulty.
                configureDice(true, true);

                diceResultLabel.setText(
                                String.valueOf(stepsResult));

                boostResultLabel.setText(
                                String.valueOf(ultraBoostResult));

                stepsFace.setValue(stepsResult);
                boostFace.setValue(ultraBoostResult);

                movementLabel.setText(
                                "<html><center>UltraBoost Shared: "
                                                + sharedSteps
                                                + " steps<br>Home path: "
                                                + stepsResult
                                                + " steps</center></html>");

                if (onRoll != null) {
                        onRoll.accept(stepsResult);
                }

                revalidate();
                repaint();
        }

        public void showRollCancelled() {

                movementLabel.setText("Roll cancelled");

                revalidate();
                repaint();
        }

        public void setOnRoll(IntConsumer callback) {
                onRoll = callback;
        }

        public void setRollEnabled(boolean enabled) {

                rollButton.setEnabled(
                                enabled && rollAnimation == null);

                rollButton.repaint();
        }

        /**
         * Draws the resting die and projects a rotating
         * three-dimensional cube during the animation.
         */
        private static final class DiceFace extends JPanel {

                private static final long serialVersionUID = 1L;

                private static final int[][] PIPS = {
                                {},
                                { 4 },
                                { 0, 8 },
                                { 0, 4, 8 },
                                { 0, 2, 6, 8 },
                                { 0, 2, 4, 6, 8 },
                                { 0, 2, 3, 5, 6, 8 }
                };

                // Each face contains a normal and two local axes.
                private static final double[][][] FACES = {
                                { { 0, 0, 1 }, { 1, 0, 0 }, { 0, 1, 0 } },
                                { { 0, 0, -1 }, { -1, 0, 0 }, { 0, 1, 0 } },
                                { { 1, 0, 0 }, { 0, 0, -1 }, { 0, 1, 0 } },
                                { { -1, 0, 0 }, { 0, 0, 1 }, { 0, 1, 0 } },
                                { { 0, -1, 0 }, { 1, 0, 0 }, { 0, 0, 1 } },
                                { { 0, 1, 0 }, { 1, 0, 0 }, { 0, 0, -1 } }
                };

                private static final int[] SIX_SIDED_VALUES = { 1, 6, 3, 4, 2, 5 };

                private static final int[] THREE_SIDED_VALUES = { 1, 1, 2, 2, 3, 3 };

                private int value;
                private Color pipColor;
                private GameEnvironment environment = GameEnvironment.CLASSIC;
                private boolean rolling;

                private int[] faceValues = SIX_SIDED_VALUES;

                private double angleX;
                private double angleY;
                private double angleZ;
                private double lift;

                private double targetX;
                private double targetY;

                private double rollProgress;

                DiceFace(Color color) {

                        pipColor = color;

                        setOpaque(false);

                        setPreferredSize(
                                        new Dimension(52, 48));
                }

                void setValue(int value) {
                        this.value = value;
                        repaint();
                }

                void setPipColor(Color color) {
                        pipColor = color;
                        repaint();
                }

                void setEnvironment(GameEnvironment environment) {
                        this.environment = java.util.Objects.requireNonNull(environment);
                        repaint();
                }

                /**
                 * Determines the final orientation of the cube
                 * according to the actual dice result.
                 */
                void beginRoll(int sides, int result) {

                        if (result < 1
                                        || result > sides
                                        || (sides != 3 && sides != 6)) {

                                throw new IllegalArgumentException(
                                                "Invalid die result.");
                        }

                        rolling = true;
                        value = result;

                        faceValues = sides == 3
                                        ? THREE_SIDED_VALUES
                                        : SIX_SIDED_VALUES;

                        // Keep the face arrangement fixed and rotate
                        // the required face towards the camera.
                        targetX = 0;
                        targetY = 0;

                        if (sides == 3) {

                                if (result == 2) {
                                        targetY = -Math.PI / 2;

                                } else if (result == 3) {
                                        targetX = -Math.PI / 2;
                                }

                        } else {

                                switch (result) {
                                        case 2 -> targetX = -Math.PI / 2;
                                        case 3 -> targetY = -Math.PI / 2;
                                        case 4 -> targetY = Math.PI / 2;
                                        case 5 -> targetX = Math.PI / 2;
                                        case 6 -> targetX = Math.PI;
                                        default -> {
                                        }
                                }
                        }

                        rollProgress = 0;

                        setMotion(0, 0, 0, 0);
                }

                /**
                 * Rotates the cube and gradually slows it down,
                 * landing directly on the actual result.
                 */
                void updateRoll(double progress, boolean reverse) {

                        rollProgress = progress;

                        double eased = 1.0 - Math.pow(1.0 - progress, 2);

                        double direction = reverse ? -1.0 : 1.0;

                        // Complete rotations followed by the target orientation.
                        double x = (direction * Math.PI * 4 + targetX) * eased;

                        double y = (direction * Math.PI * 2 + targetY) * eased;

                        double z = direction * Math.PI * 2 * eased;

                        setMotion(
                                        x,
                                        y,
                                        z,
                                        Math.sin(Math.PI * progress) * 4);
                }

                void setMotion(
                                double x,
                                double y,
                                double z,
                                double lift) {

                        angleX = x;
                        angleY = y;
                        angleZ = z;

                        this.lift = lift;

                        repaint();
                }

                void endRoll() {

                        rolling = false;

                        setMotion(0, 0, 0, 0);
                }

                @Override
                protected void paintComponent(Graphics graphics) {

                        super.paintComponent(graphics);

                        Graphics2D g = (Graphics2D) graphics.create();

                        g.setRenderingHint(
                                        RenderingHints.KEY_ANTIALIASING,
                                        RenderingHints.VALUE_ANTIALIAS_ON);

                        if (rolling) {
                                paintRollingCube(g);

                        } else {
                                paintRestingFace(g);
                        }

                        g.dispose();
                }

                /**
                 * Displays the actual result on the resting dice face.
                 */
                private void paintRestingFace(Graphics2D g) {

                        int size = Math.min(
                                        62,
                                        Math.min(getWidth() - 14, getHeight() - 12));

                        if (size < 12) {
                                return;
                        }

                        double x = (getWidth() - size) / 2.0;
                        double y = (getHeight() - size) / 2.0;

                        // Shadow beneath the die.
                        g.setColor(new Color(30, 63, 111, 44));

                        g.fillOval(
                                        (int) x + 4,
                                        (int) (y + size - 2),
                                        size - 8,
                                        8);

                        g.translate(x, y);

                        // Shaded edge.
                        g.setColor(new Color(174, 193, 215));

                        g.fillRoundRect(
                                        0, 3,
                                        size - 1,
                                        size - 1,
                                        17, 17);

                        // Rounded front face.
                        g.setPaint(new GradientPaint(
                                        0, 0, Color.WHITE,
                                        size, size,
                                        new Color(225, 235, 248)));

                        g.fillRoundRect(
                                        0, 0,
                                        size - 1,
                                        size - 1,
                                        17, 17);

                        g.setColor(new Color(164, 184, 210));

                        g.setStroke(new BasicStroke(1.2f));

                        g.drawRoundRect(
                                        0, 0,
                                        size - 1,
                                        size - 1,
                                        17, 17);
                        if (environment != GameEnvironment.CLASSIC) {
                                EnvironmentDiceSkin.paintResting(g, environment, size);
                        }

                        // Display the pips corresponding to the actual result.
                        if (value >= 1 && value <= 6) {

                                int dot = Math.max(
                                                5, (int) (size * 0.14));

                                for (int position : PIPS[value]) {

                                        int px = (int) (size * (0.23 + (position % 3) * 0.27)
                                                        - dot / 2.0);

                                        int py = (int) (size * (0.23 + (position / 3) * 0.27)
                                                        - dot / 2.0);

                                        g.setColor(pipColor.darker());

                                        g.fillOval(px, py, dot, dot);

                                        g.setColor(pipColor);

                                        g.fillOval(
                                                        px,
                                                        py + 1,
                                                        dot - 1,
                                                        dot - 1);
                                }
                        }
                }

                /**
                 * Draws the visible faces of a rotating cube in perspective.
                 */
                private void paintRollingCube(Graphics2D g) {

                        double scale = (Math.min(getWidth(), getHeight()) - 16) * 0.32;

                        if (scale <= 4) {
                                return;
                        }

                        double cx = getWidth() / 2.0;
                        double cy = getHeight() / 2.0 - lift;

                        double camera = 5.5;

                        // Match the size of the resting dice face at the end.
                        double restingSize = Math.min(
                                        62,
                                        Math.min(getWidth() - 14, getHeight() - 12));

                        double restingScale = restingSize * (camera - 1) / (2 * camera);

                        double settle = Math.max(0, (rollProgress - 0.82) / 0.18);

                        scale += (restingScale - scale) * settle * settle;

                        // Shadow beneath the rotating cube.
                        g.setColor(new Color(30, 63, 111, 35));

                        g.fillOval(
                                        (int) (cx - scale),
                                        (int) (getHeight() / 2.0 + scale),
                                        (int) (scale * 2),
                                        7);

                        // Determine which faces are visible.
                        List<Integer> visible = new ArrayList<>();

                        for (int i = 0; i < FACES.length; i++) {

                                double[] normal = rotate(FACES[i][0]);

                                if (camera * normal[2] > 1.0) {
                                        visible.add(i);
                                }
                        }

                        // Draw faces in depth order.
                        visible.sort(
                                        Comparator.comparingDouble(
                                                        i -> rotate(FACES[i][0])[2]));

                        for (int index : visible) {

                                double[][] face = FACES[index];

                                double[] normal = rotate(face[0]);

                                Path2D.Double polygon = new Path2D.Double();

                                double[][] corners = {
                                                { -1, -1 },
                                                { 1, -1 },
                                                { 1, 1 },
                                                { -1, 1 }
                                };

                                for (int i = 0; i < corners.length; i++) {

                                        double[] point = project(
                                                        facePoint(
                                                                        face,
                                                                        corners[i][0],
                                                                        corners[i][1]),
                                                        cx,
                                                        cy,
                                                        scale,
                                                        camera);

                                        if (i == 0) {
                                                polygon.moveTo(point[0], point[1]);

                                        } else {
                                                polygon.lineTo(point[0], point[1]);
                                        }
                                }

                                polygon.closePath();

                                // Calculate lighting according to face orientation.
                                double light = Math.max(
                                                0,
                                                -0.35 * normal[0]
                                                                - 0.45 * normal[1]
                                                                + 0.75 * normal[2]);

                                int shade = (int) (200 + 52 * Math.min(1, light));

                                g.setColor(new Color(
                                                shade,
                                                Math.min(255, shade + 5),
                                                Math.min(255, shade + 12)));

                                g.fill(polygon);

                                g.setColor(new Color(143, 163, 187));

                                g.setStroke(new BasicStroke(1.1f));

                                g.draw(polygon);

                                if (environment != GameEnvironment.CLASSIC) {
                                        EnvironmentDiceSkin.paintRolling(
                                                        g, environment, polygon, light);
                                }

                                // Project each pip onto its corresponding rotating face.
                                for (int pip : PIPS[faceValues[index]]) {

                                        double u = (pip % 3 - 1) * 0.54;
                                        double v = (pip / 3 - 1) * 0.54;

                                        Path2D.Double dot = new Path2D.Double();

                                        for (int k = 0; k < 18; k++) {

                                                double angle = k * Math.PI * 2 / 18;

                                                double[] point = project(
                                                                facePoint(
                                                                                face,
                                                                                u + 0.17 * Math.cos(angle),
                                                                                v + 0.17 * Math.sin(angle)),
                                                                cx,
                                                                cy,
                                                                scale,
                                                                camera);

                                                if (k == 0) {
                                                        dot.moveTo(point[0], point[1]);

                                                } else {
                                                        dot.lineTo(point[0], point[1]);
                                                }
                                        }

                                        dot.closePath();

                                        g.setColor(pipColor.darker());

                                        g.fill(dot);
                                }
                        }
                }

                /**
                 * Converts a local face coordinate into a 3D point.
                 */
                private double[] facePoint(
                                double[][] face,
                                double u,
                                double v) {

                        return new double[] {

                                        face[0][0]
                                                        + u * face[1][0]
                                                        + v * face[2][0],

                                        face[0][1]
                                                        + u * face[1][1]
                                                        + v * face[2][1],

                                        face[0][2]
                                                        + u * face[1][2]
                                                        + v * face[2][2]
                        };
                }

                /**
                 * Rotates a 3D point around the X, Y and Z axes.
                 */
                private double[] rotate(double[] point) {

                        double x = point[0];
                        double y = point[1];
                        double z = point[2];

                        // Rotation around X.
                        double y1 = y * Math.cos(angleX)
                                        - z * Math.sin(angleX);

                        double z1 = y * Math.sin(angleX)
                                        + z * Math.cos(angleX);

                        // Rotation around Y.
                        double x2 = x * Math.cos(angleY)
                                        + z1 * Math.sin(angleY);

                        double z2 = -x * Math.sin(angleY)
                                        + z1 * Math.cos(angleY);

                        // Rotation around Z.
                        return new double[] {

                                        x2 * Math.cos(angleZ)
                                                        - y1 * Math.sin(angleZ),

                                        x2 * Math.sin(angleZ)
                                                        + y1 * Math.cos(angleZ),

                                        z2
                        };
                }

                /**
                 * Projects a 3D point onto the two-dimensional panel.
                 */
                private double[] project(
                                double[] point,
                                double cx,
                                double cy,
                                double scale,
                                double camera) {

                        double[] rotated = rotate(point);

                        double perspective = camera / (camera - rotated[2]);

                        return new double[] {

                                        cx + rotated[0] * scale * perspective,

                                        cy + rotated[1] * scale * perspective
                        };
                }
        }

        private static final class RoundedDiceBox extends JPanel {

                private static final long serialVersionUID = 1L;

                RoundedDiceBox() {
                        setOpaque(false);
                }

                @Override
                protected void paintComponent(Graphics graphics) {

                        Graphics2D g = (Graphics2D) graphics.create();

                        g.setRenderingHint(
                                        RenderingHints.KEY_ANTIALIASING,
                                        RenderingHints.VALUE_ANTIALIAS_ON);

                        g.setColor(new Color(20, 44, 76, 15));

                        g.fillRoundRect(
                                        4, 6,
                                        getWidth() - 8,
                                        getHeight() - 9,
                                        14, 14);

                        g.setColor(GameTheme.darkSurface(Color.WHITE));

                        g.fillRoundRect(
                                        2, 2,
                                        getWidth() - 7,
                                        getHeight() - 10,
                                        12, 12);

                        g.setColor(GameTheme.darkBorder(GameTheme.BORDER));

                        g.setStroke(new BasicStroke(2));

                        g.drawRoundRect(
                                        2, 2,
                                        getWidth() - 7,
                                        getHeight() - 10,
                                        12, 12);

                        g.dispose();

                        super.paintComponent(graphics);
                }
        }

        private static final class BlueRollButton extends JButton {

                private static final long serialVersionUID = 1L;

                BlueRollButton() {

                        super("ROLL DICE");

                        setOpaque(false);
                        setContentAreaFilled(false);
                        setBorderPainted(false);
                        setFocusPainted(false);
                        setForeground(Color.WHITE);

                        setCursor(
                                        Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                }

                @Override public Dimension getPreferredSize() {
                        return new Dimension(224, Math.max(36, getFontMetrics(getFont()).getHeight() + 9));
                }

                @Override
                protected void paintComponent(Graphics graphics) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        GameTheme.configure(g);
                        int w = getWidth(), h = getHeight();
                        Color base = isEnabled() ? GameTheme.actionColor(GameTheme.displayColor(GameTheme.GREEN)) : new Color(0xDCE3E9);
                        if (isEnabled() && getModel().isPressed())
                                base = GameTheme.shade(base, .84);
                        else if (isEnabled() && getModel().isRollover())
                                base = GameTheme.shade(base, 1.10);
                        g.setColor(GameTheme.shade(base, .78));
                        g.fillRoundRect(0, 3, w, h - 3, 12, 12);
                        g.setColor(GameTheme.contrastColor(base));
                        g.fillRoundRect(0, 0, w, h - 4, 12, 12);
                        g.setFont(getFont());
                        g.setColor(GameTheme.contrastColor(isEnabled() ? GameTheme.foregroundOn(base, Color.WHITE) : GameTheme.MUTED));
                        FontMetrics fm = g.getFontMetrics();
                        String text = getText();
                        g.drawString(text, (w - fm.stringWidth(text)) / 2,
                                        (h + fm.getAscent() - fm.getDescent()) / 2 - 2);
                        if (hasFocus()) {
                                g.setStroke(new BasicStroke(1.5f));
                                g.drawRoundRect(4, 4, w - 9, h - 12, 9, 9);
                        }
                        g.dispose();
                }
        }
}

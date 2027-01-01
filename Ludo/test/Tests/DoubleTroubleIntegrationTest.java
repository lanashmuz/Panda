package Tests;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Predicate;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import Controller.QuestionController;
import Model.Question;
import Model.QuestionService;
import View.GameSoundEffects;
import View.QuestionDialog;
import View.RiskChoiceDialog;

/** Automated dialog/controller test: all 12 difficulty/risk/answer combinations. */
public final class DoubleTroubleIntegrationTest {
    public static void main(String[] args) {
        runOnEdt(() -> {
            JFrame owner = new JFrame("Question integration test");
            owner.setSize(900, 650);
            owner.setLocationRelativeTo(null);
            owner.setVisible(true);
            try {
                for (String difficulty : List.of("Easy", "Medium", "Hard")) {
                    for (int multiplier : new int[] {1, 2}) {
                        for (int answer : new int[] {0, 1}) {
                            exerciseQuestion(owner, difficulty, multiplier, answer);
                        }
                    }
                }
            } finally {
                owner.dispose();
            }
            System.out.println("PASS: All 12 question/risk combinations");
            return null;
        });
    }

    // Reused by EnvironmentDialogIntegrationTest to test real dialogs.
    static void exerciseQuestion(Window owner, String difficulty, int multiplier,
            int answerIndex) throws Exception {
        Question question = new Question("Q01", "What does MVC stand for?",
                List.of("Model View Controller", "Main View Class",
                        "Multiple View Connection", "Model Visual Code"),
                0, "MVC separates the application into three components.",
                difficulty, "Software Design", "Lecture");
        QuestionController controller = new QuestionController(
                new QuestionService(level -> List.of(question)));
        boolean[] risk = {false};
        boolean[] submitted = {false};
        boolean[] continued = {false};

        int result = driveDialogs(owner, () ->
                controller.askQuestion(owner, difficulty, "Test Panda"), dialog -> {
            check(dialog.isModal(), "Question dialogs must be modal");
            if (dialog instanceof RiskChoiceDialog) {
                check(!risk[0], "Risk dialog opened more than once");
                JButton button = namedButton(dialog, "risk." + multiplier);
                check(button != null && button.isShowing() && button.isEnabled(),
                        "Risk option is unavailable: x" + multiplier);
                risk[0] = true;
                button.doClick(0);
            } else if (dialog instanceof QuestionDialog qd) {
                check(risk[0], "Question opened before selecting risk");
                if (qd.getSelectedAnswerIndex() == -1) {
                    Component badge = find(dialog, c -> "question.riskBadge".equals(c.getName()));
                    check(badge instanceof JLabel label
                            && label.getText().contains(multiplier == 2 ? "DOUBLE" : "SAFE"),
                            "Question shows the wrong risk badge");
                    JButton answer = namedButton(dialog, "question.answer." + answerIndex);
                    JButton submit = namedButton(dialog, "question.submit");
                    check(answer != null && answer.isShowing() && answer.isEnabled()
                            && submit != null && submit.isShowing() && !submit.isEnabled(),
                            "Question controls are missing or in the wrong initial state");
                    answer.doClick(0);
                    check(qd.getSelectedAnswerIndex() == -1 && submit.isEnabled(),
                            "Selecting an answer must not submit it");
                    submit.doClick(0);
                    check(qd.getSelectedAnswerIndex() == answerIndex,
                            "Incorrect answer index committed");
                    check(!submit.isEnabled(), "Answer can be submitted twice");
                    Component feedback = find(dialog, c -> "question.feedback".equals(c.getName()));
                    check(feedback instanceof JLabel status
                            && status.getText().equals(answerIndex == 0
                                    ? "Correct answer!" : "Incorrect answer"),
                            "Incorrect answer feedback");
                    submitted[0] = true;
                }
                JButton next = namedButton(dialog, "question.continue");
                if (next != null && next.isShowing() && next.isEnabled()) {
                    continued[0] = true;
                    next.doClick(0);
                }
            } else {
                throw new AssertionError("Unexpected dialog: " + dialog.getTitle());
            }
        });

        int base = switch (difficulty) {
            case "Easy" -> 1;
            case "Medium" -> 2;
            case "Hard" -> 3;
            default -> throw new IllegalArgumentException(difficulty);
        };
        int expected = base * multiplier * (answerIndex == 0 ? 1 : -1);
        check(risk[0] && submitted[0] && continued[0], "Incomplete question flow");
        check(result == expected, "Expected " + expected + " steps, received " + result);
        System.out.println("PASS: " + difficulty + " x" + multiplier + " "
                + (answerIndex == 0 ? "correct" : "incorrect") + " -> " + result);
    }

    /** Polls real owned modal dialogs on the EDT; never clicks unrelated windows. */
    static <T> T driveDialogs(Window owner, Callable<T> action,
            Consumer<JDialog> responder) throws Exception {
        Throwable[] failure = {null};
        long deadline = System.nanoTime() + 20_000_000_000L;
        Timer timer = new Timer(40, event -> {
            try {
                check(System.nanoTime() < deadline, "Dialog interaction timed out");
                for (Window window : Window.getWindows()) {
                    if (window instanceof JDialog dialog && dialog.isShowing()
                            && dialog.getOwner() == owner) {
                        responder.accept(dialog);
                    }
                }
            } catch (Throwable t) {
                failure[0] = t;
                ((Timer) event.getSource()).stop();
                closeDialogs(owner);
            }
        });
        timer.start();
        try {
            T result;
            try {
                result = action.call();
            } catch (Exception e) {
                if (failure[0] != null) throw new AssertionError("Dialog failed", failure[0]);
                throw e;
            }
            if (failure[0] != null) throw new AssertionError("Dialog failed", failure[0]);
            return result;
        } finally {
            timer.stop();
            closeDialogs(owner);
        }
    }

    private static void closeDialogs(Window owner) {
        for (Window window : Window.getWindows()) {
            if (window instanceof JDialog && window.getOwner() == owner) window.dispose();
        }
    }

    static Component find(Component root, Predicate<Component> predicate) {
        if (predicate.test(root)) return root;
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                Component found = find(child, predicate);
                if (found != null) return found;
            }
        }
        return null;
    }

    static JButton namedButton(Component root, String name) {
        return (JButton) find(root, c -> c instanceof JButton && name.equals(c.getName()));
    }

    static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    /** Standalone entry point with a watchdog to avoid leaving a stuck GUI test. */
    static void runOnEdt(Callable<Void> test) {
        if (GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("Run this test with a graphical desktop.");
        }
        java.util.Timer watchdog = new java.util.Timer(true);
        watchdog.schedule(new java.util.TimerTask() {
            @Override public void run() {
                System.err.println("FAIL: GUI test exceeded 120 seconds");
                System.exit(1);
            }
        }, 120_000L);
        Throwable[] failure = {null};
        try {
            SwingUtilities.invokeAndWait(() -> {
                boolean muted = GameSoundEffects.isMuted();
                try {
                    GameSoundEffects.setMuted(true);
                    test.call();
                } catch (Throwable t) {
                    failure[0] = t;
                } finally {
                    for (Window window : Window.getWindows()) window.dispose();
                    GameSoundEffects.setMuted(muted);
                }
            });
        } catch (Exception e) {
            failure[0] = e;
        } finally {
            watchdog.cancel();
        }
        if (failure[0] != null) {
            failure[0].printStackTrace();
            System.exit(1);
        }
        System.exit(0);
    }
}

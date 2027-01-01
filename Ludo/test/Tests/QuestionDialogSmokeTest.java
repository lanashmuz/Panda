package Tests;

import java.util.List;

import javax.swing.SwingUtilities;

import Model.Question;
import Model.QuestionService;
import View.QuestionDialog;

public class QuestionDialogSmokeTest {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            Question question = new Question(
                    "Q01",
                    "What does MVC stand for?",
                    List.of(
                            "Main View Class",
                            "Model View Controller",
                            "Multiple View Connection",
                            "Model Visual Code"),
                    1,
                    "MVC separates the application into three components.",
                    "Easy",
                    "Software Design",
                    "Lecture");

            QuestionDialog dialog =
                    new QuestionDialog(null, question, "Test Player");

            try {
                dialog.setVisible(true);

                int selectedIndex =
                        dialog.getSelectedAnswerIndex();

                if (selectedIndex == -1) {
                    throw new AssertionError(
                            "No answer was submitted.");
                }

                QuestionService service = new QuestionService(
                        difficulty -> List.of(question));

                int steps = service.calculateMovementSteps(
                        question, selectedIndex);

                System.out.println(
                        "Correct: "
                                + question.isCorrectAnswer(selectedIndex)
                                + "; movement adjustment: "
                                + steps);

            } finally {
                dialog.dispose();
            }
        });
    }
}
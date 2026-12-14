
package View;

import java.awt.Dimension;
import java.util.List;

import javax.swing.DefaultListModel;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;

import Model.Question;

/**
 * Displays the question bank to an authenticated administrator.
 */
public final class QuestionManagerDialog {

    private QuestionManagerDialog() {
    }

    public static void showQuestions(
            JFrame parent, List<Question> questions) {

        DefaultListModel<String> listModel =
                new DefaultListModel<>();

        for (Question question : questions) {
            listModel.addElement(
                    question.getQuestionId()
                    + " - "
                    + question.getDifficulty());
        }

        JList<String> questionList = new JList<>(listModel);

        questionList.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        JTextArea detailsArea = new JTextArea();

        detailsArea.setEditable(false);
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);

        questionList.addListSelectionListener(e -> {

            if (!e.getValueIsAdjusting()) {

                int index = questionList.getSelectedIndex();

                if (index >= 0) {
                    detailsArea.setText(
                            formatQuestion(questions.get(index)));

                    detailsArea.setCaretPosition(0);
                }
            }
        });

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(questionList),
                new JScrollPane(detailsArea));

        splitPane.setPreferredSize(new Dimension(850, 500));
        splitPane.setDividerLocation(220);

        if (!questions.isEmpty()) {
            questionList.setSelectedIndex(0);
        } else {
            detailsArea.setText("No questions available.");
        }

        JOptionPane.showMessageDialog(
                parent,
                splitPane,
                "Question Manager - " + questions.size()
                        + " Questions",
                JOptionPane.PLAIN_MESSAGE);
    }

    private static String formatQuestion(Question question) {

        StringBuilder details = new StringBuilder();

        details.append("Question ID: ")
                .append(question.getQuestionId()).append("\n");

        details.append("Difficulty: ")
                .append(question.getDifficulty()).append("\n\n");

        details.append(question.getQuestionText())
                .append("\n\n");

        for (int i = 0; i < question.getOptions().size(); i++) {

            details.append(i + 1).append(". ")
                    .append(question.getOptions().get(i))
                    .append("\n");
        }

        details.append("\nCorrect answer: ")
                .append(question.getCorrectAnswerIndex() + 1);

        details.append("\n\nExplanation: ")
                .append(question.getExplanation());

        details.append("\n\nTopic: ")
                .append(question.getTopic());

        details.append("\nSource: ")
                .append(question.getSource());

        return details.toString();
    }
}

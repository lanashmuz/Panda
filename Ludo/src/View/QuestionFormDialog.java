
package View;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;
import java.util.function.Predicate;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import Model.Question;

/**
 * Displays a form for adding questions to the question bank.
 */
public final class QuestionFormDialog {

    private QuestionFormDialog() {
    }

    public static boolean showAdd(
            Component parent,
            String questionId,
            Predicate<Question> onSave) {

        return showForm(parent, questionId, null, onSave);
    }

    public static boolean showEdit(
            Component parent,
            Question existingQuestion,
            Predicate<Question> onSave) {

        return showForm(
                parent,
                existingQuestion.getQuestionId(),
                existingQuestion,
                onSave);
    }

    private static boolean showForm(
            Component parent,
            String questionId,
            Question existingQuestion,
            Predicate<Question> onSave) {

        JTextArea questionField = new JTextArea(3, 30);
        questionField.setLineWrap(true);
        questionField.setWrapStyleWord(true);

        JTextField option1 = new JTextField(30);
        JTextField option2 = new JTextField(30);
        JTextField option3 = new JTextField(30);
        JTextField option4 = new JTextField(30);

        JComboBox<String> correctAnswerBox =
                new JComboBox<>(new String[] {
                        "Option 1",
                        "Option 2",
                        "Option 3",
                        "Option 4"
                });

        JComboBox<String> difficultyBox =
                new JComboBox<>(new String[] {
                        "Easy",
                        "Medium",
                        "Hard"
                });

        correctAnswerBox.setSelectedIndex(-1);
        difficultyBox.setSelectedIndex(-1);

        JTextArea explanationField = new JTextArea(3, 30);
        explanationField.setLineWrap(true);
        explanationField.setWrapStyleWord(true);

        JTextField topicField = new JTextField(30);
        JTextField sourceField = new JTextField(30);
		
		if (existingQuestion != null) {
		
		    questionField.setText(
		            existingQuestion.getQuestionText());
		
		    option1.setText(existingQuestion.getOptions().get(0));
		    option2.setText(existingQuestion.getOptions().get(1));
		    option3.setText(existingQuestion.getOptions().get(2));
		    option4.setText(existingQuestion.getOptions().get(3));
		
		    correctAnswerBox.setSelectedIndex(
		            existingQuestion.getCorrectAnswerIndex());
		
		    for (int i = 0; i < difficultyBox.getItemCount(); i++) {
		        if (difficultyBox.getItemAt(i).equalsIgnoreCase(
		                existingQuestion.getDifficulty().trim())) {
		            difficultyBox.setSelectedIndex(i);
		            break;
		        }
		    }
		
		    explanationField.setText(
		            existingQuestion.getExplanation());
		
		    topicField.setText(existingQuestion.getTopic());
		
		    sourceField.setText(existingQuestion.getSource());
		}


        JPanel form = new JPanel(
                new GridLayout(0, 1, 5, 5));

        form.add(new JLabel("Question text:"));
        form.add(new JScrollPane(questionField));

        form.add(new JLabel("Option 1:"));
        form.add(option1);

        form.add(new JLabel("Option 2:"));
        form.add(option2);

        form.add(new JLabel("Option 3:"));
        form.add(option3);

        form.add(new JLabel("Option 4:"));
        form.add(option4);

        form.add(new JLabel("Correct answer:"));
        form.add(correctAnswerBox);

        form.add(new JLabel("Difficulty:"));
        form.add(difficultyBox);

        form.add(new JLabel("Explanation:"));
        form.add(new JScrollPane(explanationField));

        form.add(new JLabel("Topic:"));
        form.add(topicField);

        form.add(new JLabel("Source:"));
        form.add(sourceField);

        JScrollPane scrollPane = new JScrollPane(form);
        scrollPane.setPreferredSize(new Dimension(500, 550));

        while (true) {

            int result = JOptionPane.showConfirmDialog(
                    parent,
                    scrollPane,
                    existingQuestion == null ? "Add Question" : "Edit Question",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);

            if (result != JOptionPane.OK_OPTION) {
                return false;
            }

            if (correctAnswerBox.getSelectedIndex() == -1
                    || difficultyBox.getSelectedIndex() == -1) {

                JOptionPane.showMessageDialog(
                        parent,
                        "Please select a correct answer and difficulty.",
                        "Validation Error",
                        JOptionPane.WARNING_MESSAGE);

                continue;
            }

            Question question = new Question(
                    questionId,
                    questionField.getText().strip(),
                    List.of(
                            option1.getText().strip(),
                            option2.getText().strip(),
                            option3.getText().strip(),
                            option4.getText().strip()
                    ),
                    correctAnswerBox.getSelectedIndex(),
                    explanationField.getText().strip(),
                    (String) difficultyBox.getSelectedItem(),
                    topicField.getText().strip(),
                    sourceField.getText().strip()
            );

            if (onSave.test(question)) {
                return true;
            }
        }
    }
}

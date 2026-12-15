package View;

import java.awt.Dimension;
import java.awt.BorderLayout;
import java.awt.Component;
import java.util.List;
import java.util.ArrayList;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.BiPredicate;

import javax.swing.DefaultListModel;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;

import Model.Question;

/**
 * Displays the question bank to an authenticated administrator.
 */
public final class QuestionManagerDialog {

    private QuestionManagerDialog() {
    }
	
    public static void showQuestions(
            JFrame parent,
            Supplier<List<Question>> questionSupplier,
            Predicate<Component> onAdd,
            BiPredicate<Component, Question> onEdit,
            BiPredicate<Component, Question> onDelete) {
	
	    JDialog dialog = new JDialog(
	            parent, "Question Manager", true);
	
	    dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
	
	    List<Question> questions = new ArrayList<>();
	
	    DefaultListModel<String> listModel =
	            new DefaultListModel<>();
	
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
	
	            if (index >= 0 && index < questions.size()) {
	
	                detailsArea.setText(
	                        formatQuestion(questions.get(index)));
	
	                detailsArea.setCaretPosition(0);
	
	            } else {
	                detailsArea.setText("");
	            }
	        }
	    });
	
	    // Reloads questions from the repository.
	    Runnable refreshQuestions = () -> {
	
	        questionList.clearSelection();
	
	        questions.clear();
	        questions.addAll(questionSupplier.get());
	
	        listModel.clear();
	
	        for (Question question : questions) {
	
	            listModel.addElement(
	                    question.getQuestionId()
	                    + " - "
	                    + question.getDifficulty());
	        }
	
	        dialog.setTitle(
	                "Question Manager - "
	                + questions.size()
	                + " Questions");
	
	        if (!questions.isEmpty()) {
	            questionList.setSelectedIndex(0);
	        } else {
	            detailsArea.setText("No questions available.");
	        }
	    };
	
	    JSplitPane splitPane = new JSplitPane(
	            JSplitPane.HORIZONTAL_SPLIT,
	            new JScrollPane(questionList),
	            new JScrollPane(detailsArea));
	
	    splitPane.setDividerLocation(220);
	
	    JButton addButton = new JButton("Add Question");
	    JButton editButton = new JButton("Edit Question");
	    JButton deleteButton = new JButton("Delete Question");
	    deleteButton.setEnabled(false);
	    editButton.setEnabled(false);
	    JButton closeButton = new JButton("Close");
	
	    addButton.addActionListener(e -> {
	
	        if (onAdd.test(dialog)) {
	            refreshQuestions.run();
	        }
	    });
			
		
	    questionList.addListSelectionListener(e -> {

	        int index = questionList.getSelectedIndex();

	        boolean hasSelection =
	                index >= 0 && index < questions.size();

	        editButton.setEnabled(hasSelection);
	        deleteButton.setEnabled(hasSelection);
	    });
		
		editButton.addActionListener(e -> {
		
		    int index = questionList.getSelectedIndex();
		
		    if (index >= 0 && index < questions.size()) {
		
		        Question selectedQuestion = questions.get(index);
		
		        if (onEdit.test(dialog, selectedQuestion)) {
		            refreshQuestions.run();
		        }
		    }
		});

		
		deleteButton.addActionListener(e -> {
		
		    int index = questionList.getSelectedIndex();
		
		    if (index < 0 || index >= questions.size()) {
		        return;
		    }
		
		    Question selectedQuestion = questions.get(index);
		
		    int confirmation = JOptionPane.showConfirmDialog(
		            dialog,
		            "Are you sure you want to delete question "
		                    + selectedQuestion.getQuestionId()
		                    + "?\n\n"
		                    + selectedQuestion.getQuestionText()
		                    + "\n\nThis action cannot be undone.",
		            "Confirm Deletion",
		            JOptionPane.YES_NO_OPTION,
		            JOptionPane.WARNING_MESSAGE);
		
		    if (confirmation != JOptionPane.YES_OPTION) {
		        return;
		    }
		
		    if (onDelete.test(dialog, selectedQuestion)) {
		        refreshQuestions.run();
		    }
		});

		
	    
	    closeButton.addActionListener(e -> dialog.dispose());
	
	    JPanel buttonsPanel = new JPanel();
	
	    buttonsPanel.add(addButton);
	    buttonsPanel.add(editButton);
	    buttonsPanel.add(deleteButton);
	    buttonsPanel.add(closeButton);
	
	    dialog.setLayout(new BorderLayout());
	
	    dialog.add(splitPane, BorderLayout.CENTER);
	    dialog.add(buttonsPanel, BorderLayout.SOUTH);
	
	    refreshQuestions.run();
	
	    dialog.setSize(new Dimension(900, 600));
	    dialog.setLocationRelativeTo(parent);
	    dialog.setVisible(true);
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

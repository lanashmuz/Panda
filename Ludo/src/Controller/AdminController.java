package Controller;

import java.io.IOException;
import java.math.BigInteger;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import java.awt.Component;
import java.security.GeneralSecurityException;
import java.util.Locale;

import Model.AdminAuthenticationService;
import Model.EncryptedQuestionRepository;
import Model.Question;
import View.AdminLoginDialog;
import View.QuestionManagerDialog;
import View.QuestionFormDialog;
import View.AdminMessageDialog;

/**
 * Coordinates administrator authentication
 * and question bank management.
 */
public class AdminController {

    private final JFrame parent;
    private final EncryptedQuestionRepository repository;
    private final AdminAuthenticationService authentication;

    public AdminController(
            JFrame parent,
            EncryptedQuestionRepository repository,
            AdminAuthenticationService authentication) {

        this.parent = parent;
        this.repository = repository;
        this.authentication = authentication;
    }

    public void openQuestionManager() {

    	if (authentication == null) {

    		AdminMessageDialog.showMessageDialog(
    	            parent,
    	            "Administrator configuration is missing or invalid."
    	            + "\nCheck local-config/admin.properties.",
    	            "Configuration Error",
    	            JOptionPane.ERROR_MESSAGE);

    	    return;
    	}

        try {

            boolean loggedIn = AdminLoginDialog.showLogin(
                    parent, authentication::login);

            if (!loggedIn) {
                return;
            }

            authentication.requireAuthenticated();

			QuestionManagerDialog.showQuestions(
			        parent,
			        () -> {
			            authentication.requireAuthenticated();
			            return repository.getAllQuestions();
			        },
			        dialogParent -> openAddQuestion(
			                dialogParent, authentication),
			        (dialogParent, question) -> openEditQuestion(
			                dialogParent, authentication, question),
			        (dialogParent, question) -> deleteQuestion(
			                dialogParent, authentication, question));



        } finally {
            authentication.logout();
        }
    }
    
    // Finds the highest numeric question ID, independent of its zero padding.
    private String generateQuestionId() {

        BigInteger highest = BigInteger.ZERO;

        for (Question question : repository.getAllQuestions()) {

            String id = question.getQuestionId().trim();

            // Include existing IDs such as Q01, Q001 and Q100.
            if (id.matches("(?i)Q[0-9]+")) {

                BigInteger number = new BigInteger(id.substring(1));

                highest = highest.max(number);
            }
        }

        // Preserve the existing Q01 format and continue beyond Q99.
        return String.format(Locale.ROOT, "Q%02d",
                highest.add(BigInteger.ONE));
    }
    
    private boolean openAddQuestion(
            Component dialogParent,
            AdminAuthenticationService authentication) {

        authentication.requireAuthenticated();

        return QuestionFormDialog.showAdd(
                dialogParent,
                generateQuestionId(),
                question -> saveQuestion(
                        dialogParent,
                        authentication,
                        question,
                        false));
    }
	    
	
    private boolean saveQuestion(
            Component dialogParent,
            AdminAuthenticationService authentication,
            Question question,
            boolean editing) {
	
	    try {
	
	        authentication.requireAuthenticated();
	
	        if (editing) {
	            repository.updateQuestion(question);
	        } else {
	            repository.addQuestion(question);
	        }
	
	        AdminMessageDialog.showMessageDialog(
	                dialogParent,
	                editing ? "Question updated successfully."
	                        : "Question added successfully.",
	                "Success",
	                JOptionPane.INFORMATION_MESSAGE);
	
	        return true;
	
	    } catch (SecurityException e) {
	
	    	AdminMessageDialog.showMessageDialog(
	                dialogParent,
	                "Administrator authentication is required.",
	                "Access Denied",
	                JOptionPane.ERROR_MESSAGE);
	
	    } catch (IllegalArgumentException | IllegalStateException e) {
	
	    	AdminMessageDialog.showMessageDialog(
	                dialogParent,
	                e.getMessage(),
	                "Validation Error",
	                JOptionPane.WARNING_MESSAGE);
	
	    } catch (IOException | GeneralSecurityException e) {
	
	    	AdminMessageDialog.showMessageDialog(
	                dialogParent,
	                "The question could not be saved.",
	                "Storage Error",
	                JOptionPane.ERROR_MESSAGE);
	    }
	
	    return false;
	}
	
	
	private boolean openEditQuestion(
	        Component dialogParent,
	        AdminAuthenticationService authentication,
	        Question existingQuestion) {
	
	    authentication.requireAuthenticated();
	
	    return QuestionFormDialog.showEdit(
	            dialogParent,
	            existingQuestion,
	            question -> saveQuestion(
	                    dialogParent,
	                    authentication,
	                    question,
	                    true));
	}
		
	
	private boolean deleteQuestion(
	        Component dialogParent,
	        AdminAuthenticationService authentication,
	        Question question) {
	
	    try {
	
	        authentication.requireAuthenticated();
	
	        repository.deleteQuestion(
	                question.getQuestionId());
	
	        AdminMessageDialog.showMessageDialog(
	                dialogParent,
	                "Question deleted successfully.",
	                "Success",
	                JOptionPane.INFORMATION_MESSAGE);
	
	        return true;
	
	    } catch (SecurityException e) {
	
	    	AdminMessageDialog.showMessageDialog(
	                dialogParent,
	                "Administrator authentication is required.",
	                "Access Denied",
	                JOptionPane.ERROR_MESSAGE);
	
	    } catch (IllegalStateException e) {
	
	    	AdminMessageDialog.showMessageDialog(
	                dialogParent,
	                e.getMessage(),
	                "Deletion Not Allowed",
	                JOptionPane.WARNING_MESSAGE);
	
	    } catch (IllegalArgumentException e) {
	
	    	AdminMessageDialog.showMessageDialog(
	                dialogParent,
	                e.getMessage(),
	                "Question Error",
	                JOptionPane.WARNING_MESSAGE);
	
	    } catch (IOException | GeneralSecurityException e) {
	
	    	AdminMessageDialog.showMessageDialog(
	                dialogParent,
	                "The question could not be deleted.",
	                "Storage Error",
	                JOptionPane.ERROR_MESSAGE);
	    }

	    return false;
	}

	
}

package Controller;

import java.io.IOException;

import javax.swing.JFrame;
import javax.swing.JOptionPane;

import Model.AdminAuthenticationService;
import Model.AdminCredentialsFile;
import Model.EncryptedQuestionRepository;
import View.AdminLoginDialog;
import View.QuestionManagerDialog;

/**
 * Coordinates administrator authentication
 * and question bank management.
 */
public class AdminController {

    private final JFrame parent;
    private final EncryptedQuestionRepository repository;

    public AdminController(
            JFrame parent,
            EncryptedQuestionRepository repository) {

        this.parent = parent;
        this.repository = repository;
    }

    public void openQuestionManager() {

        AdminAuthenticationService authentication;

        try {
            authentication = AdminCredentialsFile.load();

        } catch (IOException | IllegalArgumentException e) {

            JOptionPane.showMessageDialog(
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
                    parent, repository.getAllQuestions());

        } finally {
            authentication.logout();
        }
    }
}

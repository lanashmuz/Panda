
package Tools;

import java.nio.file.FileAlreadyExistsException;
import java.util.Arrays;
import java.awt.GridLayout;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import Model.AdminCredentialsFile;

/**
 * One-time local administrator credentials setup.
 */
public class AdminCredentialsSetup {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            JTextField usernameField = new JTextField("admin");
            JPasswordField passwordField = new JPasswordField();

            JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));

            panel.add(new JLabel("Administrator username:"));
            panel.add(usernameField);

            panel.add(new JLabel("Password (at least 6 characters):"));
            panel.add(passwordField);

            int result = JOptionPane.showConfirmDialog(
                    null,
                    panel,
                    "Administrator Setup",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);

            if (result != JOptionPane.OK_OPTION) {
                return;
            }

            char[] password = passwordField.getPassword();

            try {
                AdminCredentialsFile.create(
                        usernameField.getText(), password);

                JOptionPane.showMessageDialog(
                        null,
                        "Administrator configuration created successfully.");

            } catch (FileAlreadyExistsException e) {

                JOptionPane.showMessageDialog(
                        null,
                        "Administrator configuration already exists.");

            } catch (Exception e) {

                JOptionPane.showMessageDialog(
                        null,
                        e.getMessage(),
                        "Configuration Error",
                        JOptionPane.ERROR_MESSAGE);

            } finally {
                Arrays.fill(password, '\0');
                passwordField.setText("");
            }
        });
    }
}


package View;

import java.awt.GridLayout;
import java.util.Arrays;
import java.util.function.BiPredicate;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/**
 * Displays the administrator login dialog.
 */
public final class AdminLoginDialog {

    private AdminLoginDialog() {
    }

    public static boolean showLogin(
            JFrame parent,
            BiPredicate<String, char[]> authenticate) {

        JTextField usernameField = new JTextField(20);
        JPasswordField passwordField = new JPasswordField(20);

        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));

        panel.add(new JLabel("Username:"));
        panel.add(usernameField);

        panel.add(new JLabel("Password:"));
        panel.add(passwordField);

        while (true) {

            int result = JOptionPane.showConfirmDialog(
                    parent,
                    panel,
                    "Administrator Login",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);

            if (result != JOptionPane.OK_OPTION) {
                passwordField.setText("");
                return false;
            }

            char[] password = passwordField.getPassword();

            try {
                if (authenticate.test(
                        usernameField.getText(), password)) {

                    return true;
                }

            } finally {
                Arrays.fill(password, '\0');
                passwordField.setText("");
            }

            JOptionPane.showMessageDialog(
                    parent,
                    "Invalid username or password.",
                    "Login Failed",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}

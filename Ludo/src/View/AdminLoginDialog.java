package View;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.net.URL;
import java.util.Arrays;
import java.util.function.BiPredicate;

import javax.swing.*;

public final class AdminLoginDialog {

    private AdminLoginDialog() {
    }

    public static boolean showLogin(
            JFrame parent,
            BiPredicate<String, char[]> authenticate) {

        JDialog dialog = new JDialog(
                parent, "Administrator Login", true);

        AdminTheme.applyWindowIcon(dialog);
        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE);

        dialog.setResizable(false);

        boolean[] authenticated = {false};

        // Shared Panda Ludo sky background
        JPanel background = new AdminTheme.SkyPanel(new GridBagLayout());
        background.setBorder(
                BorderFactory.createEmptyBorder(24, 55, 24, 55));

        // Main login card
        JPanel card = new RoundedPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(
                BorderFactory.createEmptyBorder(24, 28, 24, 28));
        // Let pack() determine height from the actual fonts and controls.

        // Existing Panda image
        URL logoUrl = AdminLoginDialog.class.getResource(
                "/View/Images/panda_app_icon.png");

        if (logoUrl != null) {
            Image image = new ImageIcon(logoUrl).getImage()
                    .getScaledInstance(
                            76, 76, Image.SCALE_SMOOTH);

            JLabel logo = new JLabel(new ImageIcon(image));
            logo.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.add(logo);
        }

        card.add(Box.createVerticalStrut(8));

        JLabel title = new JLabel("Admin Login");
        title.setFont(AdminTheme.TITLE_FONT);
        title.setForeground(AdminTheme.TEXT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);

        card.add(Box.createVerticalStrut(5));

        JLabel subtitle = new JLabel(
                "Sign in to manage the question bank.");

        subtitle.setFont(AdminTheme.SMALL_FONT);
        subtitle.setForeground(AdminTheme.MUTED);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(subtitle);

        card.add(Box.createVerticalStrut(20));

        // Login fields
        JTextField usernameField = new JTextField(20);
        JPasswordField passwordField = new JPasswordField(20);

        AdminTheme.styleField(usernameField);
        AdminTheme.styleField(passwordField);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setAlignmentX(Component.CENTER_ALIGNMENT);

        addField(form, "Username", usernameField);
        form.add(Box.createVerticalStrut(12));

        addField(form, "Password", passwordField);

        card.add(form);
        card.add(Box.createVerticalStrut(6));

        // Inline authentication error
        JLabel errorLabel = new JLabel(" ");
        errorLabel.setForeground(AdminTheme.DANGER);
        errorLabel.setFont(AdminTheme.SMALL_FONT);
        errorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(errorLabel);
        card.add(Box.createVerticalStrut(10));

        // Action buttons
        JButton cancelButton = new JButton("Cancel");
        JButton loginButton = new JButton("Sign in");

        AdminTheme.styleSecondaryButton(cancelButton);
        AdminTheme.stylePrimaryButton(loginButton);

        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        buttons.setAlignmentX(Component.CENTER_ALIGNMENT);

        buttons.add(cancelButton);
        buttons.add(loginButton);

        card.add(buttons);
        card.add(Box.createVerticalStrut(12));

        JLabel footer = new JLabel("Administrator access only");
        footer.setFont(AdminTheme.SMALL_FONT);
        footer.setForeground(AdminTheme.MUTED);
        footer.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(footer);

        // Authentication logic
        loginButton.addActionListener(e -> {

            char[] password = passwordField.getPassword();

            try {
                authenticated[0] = authenticate.test(
                        usernameField.getText(), password);

            } finally {
                Arrays.fill(password, '\0');
                passwordField.setText("");
            }

            if (authenticated[0]) {
                dialog.dispose();
            } else {
                errorLabel.setText(
                        "Invalid username or password.");

                passwordField.requestFocusInWindow();
            }
        });

        cancelButton.addActionListener(e -> {
            passwordField.setText("");
            dialog.dispose();
        });

        // Enter submits the login form
        dialog.getRootPane().setDefaultButton(loginButton);

        // Escape closes the dialog
        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        background.add(card);
        dialog.setContentPane(background);

        dialog.pack();
        dialog.setLocationRelativeTo(parent);

        try {
            dialog.setVisible(true);
        } finally {
            passwordField.setText("");
        }

        return authenticated[0];
    }

    // Shared field layout
    private static void addField(
            JPanel panel,
            String text,
            JTextField field) {

        JLabel label = new JLabel(text);
        label.setFont(AdminTheme.LABEL_FONT);
        label.setForeground(AdminTheme.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 40));

        panel.add(label);
        panel.add(Box.createVerticalStrut(5));
        panel.add(field);
    }

    // Rounded login card
    private static class RoundedPanel extends JPanel {

        RoundedPanel() {
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension preferred = super.getPreferredSize();
            return new Dimension(Math.max(370, preferred.width), preferred.height);
        }

        @Override
        protected void paintComponent(Graphics g) {

            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(AdminTheme.PANEL);
            g2.fillRoundRect(
                    0, 0, getWidth() - 1,
                    getHeight() - 1, 28, 28);

            g2.setColor(AdminTheme.BORDER);
            g2.drawRoundRect(
                    0, 0, getWidth() - 1,
                    getHeight() - 1, 28, 28);

            g2.dispose();
        }
    }

}
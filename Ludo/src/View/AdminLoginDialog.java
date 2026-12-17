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

        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE);

        dialog.setResizable(false);

        boolean[] authenticated = {false};

        // Bamboo background
        JPanel background = new BambooPanel();
        background.setLayout(new GridBagLayout());
        background.setBorder(
                BorderFactory.createEmptyBorder(24, 55, 24, 55));

        // Main login card
        JPanel card = new RoundedPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(
                BorderFactory.createEmptyBorder(24, 28, 24, 28));
        card.setPreferredSize(new Dimension(340, 440));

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

        JLabel brand = new JLabel("PANDA LUDO");
        brand.setFont(AdminTheme.LABEL_FONT);
        brand.setForeground(AdminTheme.ACCENT);
        brand.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(brand);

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
        JTextField usernameField = new JTextField();
        JPasswordField passwordField = new JPasswordField();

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
        buttons.setMaximumSize(new Dimension(400, 42));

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

    // Decorative bamboo background
    private static class BambooPanel extends JPanel {

        BambooPanel() {
            setBackground(AdminTheme.BACKGROUND);
        }

        @Override
        protected void paintComponent(Graphics g) {

            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, 0.24f));

            int[] positions = {
                    16, 40, getWidth() - 40, getWidth() - 16
            };

            for (int x : positions) {

                g2.setColor(AdminTheme.ACCENT);
                g2.fillRoundRect(
                        x, -10, 8, getHeight() + 20, 5, 5);

                for (int y = 35; y < getHeight(); y += 65) {

                    g2.setColor(AdminTheme.PRIMARY);
                    g2.fillRoundRect(x - 2, y, 12, 4, 3, 3);

                    g2.setColor(AdminTheme.ACCENT);

                    g2.fillOval(x - 22, y - 15, 25, 9);
                    g2.fillOval(x + 5, y - 25, 25, 9);
                }
            }

            g2.dispose();
        }
    }
}

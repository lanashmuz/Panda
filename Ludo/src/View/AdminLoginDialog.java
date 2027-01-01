package View;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.util.Arrays;
import java.util.function.BiPredicate;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;

/** Presents the administrator sign-in form without owning authentication logic. */
public final class AdminLoginDialog {

    private static final Color ERROR_TEXT = new Color(0xA72D3B);
    private static final Color ERROR_BG = new Color(0xFDECEF);

    private AdminLoginDialog() {
    }

    public static boolean showLogin(
            JFrame parent,
            BiPredicate<String, char[]> authenticate) {

        JDialog dialog = new JDialog(parent, "Administrator Login", true);
        AdminTheme.applyWindowIcon(dialog);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);

        boolean[] authenticated = {false};
        LoginForm form = new LoginForm(authenticate, authenticated, dialog::dispose);
        dialog.setContentPane(TextSizeSupport.content(form));
        dialog.getRootPane().setDefaultButton(form.loginButton);

        // Keep the original Escape/cancel semantics and clear the password.
        dialog.getRootPane().registerKeyboardAction(
                e -> {
                    form.clearPassword();
                    dialog.dispose();
                },
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        dialog.pack();
        TextSizeSupport.limitToScreen(dialog);
        dialog.setLocationRelativeTo(parent);
        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent event) {
                form.usernameField.requestFocusInWindow();
            }
        });

        try {
            dialog.setVisible(true);
        } finally {
            form.clearPassword();
        }

        return authenticated[0];
    }

    /** The same form can be rendered independently for UI previews and tests. */
    static final class LoginForm extends JPanel {
        private final JTextField usernameField = new JTextField(20);
        private final JPasswordField passwordField = new JPasswordField(20);
        private final JLabel errorLabel = new JLabel(" ");
        private final JPanel feedback = new JPanel(new BorderLayout());
        private final JButton cancelButton = new LoginButton("Cancel", false);
        private final JButton loginButton = new LoginButton("Sign in", true);

        LoginForm(BiPredicate<String, char[]> authenticate,
                boolean[] authenticated, Runnable close) {
            super(new BorderLayout(0, 12));
            setBackground(GameTheme.BACKGROUND);
            setBorder(BorderFactory.createEmptyBorder(16, 16, 18, 16));

            add(createHeader(), BorderLayout.NORTH);

            JPanel card = new RoundedCard();
            card.setLayout(new BorderLayout(0, 17));
            card.setBorder(BorderFactory.createEmptyBorder(24, 25, 20, 25));

            JPanel fields = new JPanel(new GridBagLayout());
            fields.setOpaque(false);
            styleField(usernameField);
            styleField(passwordField);
            addField(fields, "Username", usernameField, 0);
            addField(fields, "Password", passwordField, 2);
            card.add(fields, BorderLayout.NORTH);

            errorLabel.setFont(GameTheme.font(Font.PLAIN, 13));
            GameTheme.applyForeground(errorLabel, ERROR_TEXT);
            feedback.setOpaque(false);
            feedback.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
            feedback.add(errorLabel, BorderLayout.CENTER);
            card.add(feedback, BorderLayout.CENTER);

            JPanel actions = new JPanel(new BorderLayout(0, 13));
            actions.setOpaque(false);
            JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
            buttons.setOpaque(false);
            buttons.add(cancelButton);
            buttons.add(loginButton);
            actions.add(buttons, BorderLayout.NORTH);

            JLabel footer = new JLabel("Administrator access only", SwingConstants.CENTER);
            footer.setFont(GameTheme.font(Font.PLAIN, 12));
            footer.setForeground(GameTheme.MUTED);
            actions.add(footer, BorderLayout.SOUTH);
            card.add(actions, BorderLayout.SOUTH);
            add(card, BorderLayout.CENTER);

            // Preserve the original authentication callback and password handling.
            loginButton.addActionListener(e -> {
                char[] password = passwordField.getPassword();
                try {
                    authenticated[0] = authenticate.test(usernameField.getText(), password);
                } finally {
                    Arrays.fill(password, '\0');
                    clearPassword();
                }

                if (authenticated[0]) {
                    close.run();
                } else {
                    errorLabel.setText("Invalid username or password.");
                    GameTheme.applyBackground(feedback, ERROR_BG);
                    feedback.setOpaque(true);
                    feedback.repaint();
                    passwordField.requestFocusInWindow();
                }
            });
            cancelButton.addActionListener(e -> {
                clearPassword();
                close.run();
            });
        }

        void clearPassword() {
            passwordField.setText("");
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension preferred = super.getPreferredSize();
            return new Dimension(Math.max(460, preferred.width), preferred.height);
        }
    }

    private static JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(15, 0)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                int w = getWidth(), h = getHeight();
                g.setPaint(new GradientPaint(0, 0, GameTheme.contrastColor(GameTheme.NAVY), w, h, GameTheme.contrastColor(GameTheme.NAVY_LIGHT)));
                g.fillRoundRect(0, 0, w, h, 20, 20);
                g.clip(new RoundRectangle2D.Double(0, 0, w, h, 20, 20));
                g.setColor(new Color(255, 255, 255, 18));
                for (int i = 0; i < 4; i++) {
                    g.drawOval(w - 125 - i * 33, -10 - i * 18, 140 + i * 65, 140 + i * 65);
                }
                for (int i = 0; i < 4; i++) {
                    g.setColor(GameTheme.displayColor(GameTheme.PLAYER_COLORS.get(i)));
                    int start = i * w / 4;
                    g.fillRect(start, h - 5, (i + 1) * w / 4 - start, 5);
                }
                g.dispose();
            }
        };
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(22, 20, 26, 20));

        URL icon = AdminLoginDialog.class.getResource("/View/Images/panda_app_icon.png");
        if (icon != null) {
            Image image = new ImageIcon(icon).getImage().getScaledInstance(64, 64, Image.SCALE_SMOOTH);
            header.add(new JLabel(new ImageIcon(image)), BorderLayout.WEST);
        }

        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Admin Login");
        title.setForeground(Color.WHITE);
        title.setFont(GameTheme.font(Font.BOLD, 26));
        JLabel subtitle = new JLabel("Sign in to manage the question bank.");
        subtitle.setForeground(new Color(0xDDE9FA));
        subtitle.setFont(GameTheme.font(Font.PLAIN, 13));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        copy.add(Box.createVerticalGlue());
        copy.add(title);
        copy.add(Box.createVerticalStrut(5));
        copy.add(subtitle);
        copy.add(Box.createVerticalGlue());
        header.add(copy, BorderLayout.CENTER);
        return header;
    }

    private static void styleField(JTextField field) {
        field.setFont(GameTheme.font(Font.PLAIN, 15));
        field.setForeground(GameTheme.TEXT);
        field.setCaretColor(GameTheme.NAVY);
        field.setBackground(new Color(0xF7F9FC));
        field.setSelectionColor(new Color(0xD6E6FC));
        field.setSelectedTextColor(GameTheme.TEXT);
        field.setBorder(fieldBorder(false));
        field.setPreferredSize(new Dimension(300, 44));
        field.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent event) {
                field.setBorder(fieldBorder(true));
            }
            @Override public void focusLost(FocusEvent event) {
                field.setBorder(fieldBorder(false));
            }
        });
    }

    private static javax.swing.border.Border fieldBorder(boolean focused) {
        return BorderFactory.createCompoundBorder(
                GameTheme.lineBorder(focused ? GameTheme.displayColor(GameTheme.BLUE) : GameTheme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(8, 12, 8, 12));
    }

    private static void addField(JPanel panel, String text, JTextField field, int row) {
        JLabel label = new JLabel(text);
        label.setFont(GameTheme.font(Font.BOLD, 14));
        label.setForeground(GameTheme.TEXT);
        label.setLabelFor(field);
        field.getAccessibleContext().setAccessibleName(text);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(row == 0 ? 0 : 16, 0, 6, 0);
        panel.add(label, c);
        c.gridy = row + 1;
        c.insets = new Insets(0, 0, 0, 0);
        panel.add(field, c);
    }

    private static final class RoundedCard extends JPanel {
        RoundedCard() {
            setOpaque(false);
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(20, 44, 76, 28));
            g.fillRoundRect(2, 4, w - 4, h - 4, 20, 20);
            g.setColor(Color.WHITE);
            g.fillRoundRect(0, 0, w - 3, h - 4, 20, 20);
            g.setColor(GameTheme.contrastColor(GameTheme.BORDER));
            g.drawRoundRect(0, 0, w - 4, h - 5, 20, 20);
            g.dispose();
        }
    }

    private static final class LoginButton extends JButton {
        private final boolean primary;

        LoginButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setFont(GameTheme.font(Font.BOLD, 15));
            setForeground(primary ? Color.WHITE : GameTheme.NAVY);
            setPreferredSize(new Dimension(180, 46));
            setOpaque(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            Color fill = primary ? GameTheme.displayColor(GameTheme.BLUE) : new Color(0xF4F7FB);
            if (!isEnabled()) fill = GameTheme.BORDER;
            else if (getModel().isPressed()) fill = GameTheme.shade(fill, 0.88);
            else if (getModel().isRollover()) fill = GameTheme.shade(fill, 0.95);
            g.setColor(GameTheme.contrastColor(primary ? GameTheme.PRIMARY : GameTheme.BORDER));
            g.fillRoundRect(1, 4, w - 2, h - 4, 12, 12);
            g.setColor(GameTheme.contrastColor(fill));
            g.fillRoundRect(1, 1, w - 2, h - 5, 12, 12);
            if (!primary) {
                g.setColor(GameTheme.contrastColor(GameTheme.BORDER));
                g.drawRoundRect(1, 1, w - 3, h - 6, 12, 12);
            }
            if (isFocusOwner()) {
                g.setColor(primary ? GameTheme.foregroundOn(fill, Color.WHITE)
                        : (GameTheme.highContrast() ? Color.BLACK : GameTheme.displayColor(GameTheme.BLUE)));
                g.drawRoundRect(5, 5, w - 11, h - 13, 8, 8);
            }
            g.setColor(GameTheme.contrastColor(isEnabled()
                    ? (primary ? GameTheme.foregroundOn(fill, getForeground()) : getForeground())
                    : GameTheme.MUTED));
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                    (h - 4 - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }
}

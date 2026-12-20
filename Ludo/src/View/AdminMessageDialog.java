package View;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;

import javax.swing.*;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

public final class AdminMessageDialog {

    private AdminMessageDialog() {
    }

    public static boolean confirmDelete(
            Component parent,
            String questionId,
            String questionText) {

        Window owner = parent instanceof Window
                ? (Window) parent
                : parent == null
                    ? null
                    : SwingUtilities.getWindowAncestor(parent);

        JDialog dialog = new JDialog(
                owner,
                "Confirm Deletion",
                Dialog.ModalityType.APPLICATION_MODAL);

        AdminTheme.applyWindowIcon(dialog);
        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE);

        dialog.setResizable(false);

        boolean[] confirmed = {false};

        JPanel root = new JPanel(
                new BorderLayout(0, 14));

        root.setBackground(AdminTheme.PANEL);

        root.setBorder(
                BorderFactory.createEmptyBorder(
                        24, 24, 24, 24));

        // Header
        JPanel header = new JPanel();
        header.setOpaque(false);

        header.setLayout(
                new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Delete Question?");

        title.setFont(AdminTheme.TITLE_FONT);
        title.setForeground(AdminTheme.TEXT);

        JLabel subtitle = new JLabel(
                "Are you sure you want to delete this question?");

        subtitle.setFont(AdminTheme.SMALL_FONT);
        subtitle.setForeground(AdminTheme.MUTED);

        header.add(title);
        header.add(Box.createVerticalStrut(8));
        header.add(subtitle);

        root.add(header, BorderLayout.NORTH);

        // Question preview
        JPanel questionPanel = new JPanel(
                new BorderLayout(0, 8));

        questionPanel.setBackground(AdminTheme.FIELD);

        questionPanel.setBorder(
                AdminTheme.panelBorder(12));

        JLabel idLabel = new JLabel(
                "QUESTION " + questionId);

        idLabel.putClientProperty(
                "html.disable", Boolean.TRUE);

        idLabel.setFont(AdminTheme.LABEL_FONT);
        idLabel.setForeground(AdminTheme.PRIMARY);

        JTextArea questionArea = new JTextArea(
                questionText, 4, 30);

        questionArea.setEditable(false);
        questionArea.setLineWrap(true);
        questionArea.setWrapStyleWord(true);
        questionArea.setFont(AdminTheme.BODY_FONT);
        questionArea.setForeground(AdminTheme.TEXT);
        questionArea.setBackground(AdminTheme.FIELD);

        JScrollPane scroll = new JScrollPane(questionArea);

        scroll.setBorder(
                BorderFactory.createEmptyBorder());

        scroll.setHorizontalScrollBarPolicy(
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        questionPanel.add(idLabel, BorderLayout.NORTH);
        questionPanel.add(scroll, BorderLayout.CENTER);

        root.add(questionPanel, BorderLayout.CENTER);

        // Warning and buttons
        JPanel footer = new JPanel(
                new BorderLayout(0, 16));

        footer.setOpaque(false);

        JLabel warning = new JLabel(
                "This action cannot be undone.");

        warning.setFont(AdminTheme.LABEL_FONT);
        warning.setForeground(AdminTheme.DANGER);

        footer.add(warning, BorderLayout.NORTH);

        JButton cancelButton = new JButton("Cancel");

        JButton deleteButton = new JButton(
                "Delete Question");

        AdminTheme.styleSecondaryButton(cancelButton);
        AdminTheme.styleDangerButton(deleteButton);

        JPanel buttons = new JPanel(
                new GridLayout(1, 2, 10, 0));

        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(deleteButton);

        footer.add(buttons, BorderLayout.CENTER);

        root.add(footer, BorderLayout.SOUTH);

        // Cancel
        cancelButton.addActionListener(
                e -> dialog.dispose());

        // Confirm deletion
        deleteButton.addActionListener(e -> {

            confirmed[0] = true;
            dialog.dispose();
        });

        // Cancel is the safe default action.
        dialog.getRootPane().setDefaultButton(
                cancelButton);

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(
                        KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        dialog.setContentPane(root);

        dialog.pack();
        dialog.setLocationRelativeTo(parent);

        SwingUtilities.invokeLater(
                () -> cancelButton.requestFocusInWindow());

        dialog.setVisible(true);

        return confirmed[0];
    }
    
    public static void showMessageDialog(
            Component parent,
            String message,
            String title,
            int messageType) {

        Color background = AdminTheme.PANEL;
        Color textColor = AdminTheme.TEXT;

        Color accentColor;

        if (messageType == JOptionPane.ERROR_MESSAGE) {
            accentColor = AdminTheme.DANGER;
        } else if (messageType == JOptionPane.WARNING_MESSAGE) {
            accentColor = AdminTheme.MEDIUM;
        } else if ("Success".equals(title)) {
            accentColor = AdminTheme.SUCCESS;
        } else {
            accentColor = AdminTheme.PRIMARY;
        }

        Window owner = parent instanceof Window
                ? (Window) parent
                : parent == null
                    ? null
                    : SwingUtilities.getWindowAncestor(parent);

        JDialog dialog = new JDialog(
                owner,
                title,
                Dialog.ModalityType.APPLICATION_MODAL);

        AdminTheme.applyWindowIcon(dialog);
        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE);

        JPanel mainPanel = new JPanel(
                new BorderLayout(0, 16));

        mainPanel.setBackground(background);
        mainPanel.setBorder(
                BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(
                new Font("SansSerif", Font.BOLD, 22));
        titleLabel.setForeground(textColor);

        JPanel headerPanel = new JPanel(
                new BorderLayout(12, 0));

        headerPanel.setOpaque(false);

        JPanel accentPanel = new JPanel();
        accentPanel.setBackground(accentColor);
        accentPanel.setPreferredSize(new Dimension(5, 30));

        headerPanel.add(accentPanel, BorderLayout.WEST);
        headerPanel.add(titleLabel, BorderLayout.CENTER);

        JTextArea messageArea = new JTextArea(message);

        messageArea.setEditable(false);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setBackground(background);
        messageArea.setForeground(textColor);
        messageArea.setFont(
                new Font("SansSerif", Font.PLAIN, 15));
        messageArea.setBorder(null);
        messageArea.setCaretPosition(0);

        JScrollPane scrollPane = new JScrollPane(messageArea);
        scrollPane.setBorder(null);
        scrollPane.setPreferredSize(new Dimension(400, 90));

        JButton okButton = new JButton("OK");

        AdminTheme.stylePrimaryButton(okButton);

        okButton.setPreferredSize(new Dimension(110, 36));
        okButton.addActionListener(e -> dialog.dispose());

        JPanel buttonsPanel = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 0, 0));

        buttonsPanel.setOpaque(false);
        buttonsPanel.add(okButton);

        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(buttonsPanel, BorderLayout.SOUTH);

        dialog.setContentPane(mainPanel);
        dialog.getRootPane().setDefaultButton(okButton);

        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }
}
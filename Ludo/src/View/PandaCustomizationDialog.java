package View;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.Window;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;

import Model.PandaAppearance;
import Model.PandaAppearance.Headwear;
import Model.PandaAppearance.Outfit;

/** Cosmetic-only dialog opened from a player's setup card. */
public final class PandaCustomizationDialog {
    private static final Color NAVY = new Color(0x101F37);
    private static final Color PANEL = new Color(0x1B3150);
    private static final Color LIGHT = new Color(0xE8EEF8);
    private static final Color MUTED = new Color(0xB6C5DA);
    private static final Color GOLD = new Color(0xF5CB6C);

    private PandaCustomizationDialog() {}

    public static PandaAppearance showDialog(Component parent, String name, Color color,
            PandaAppearance initial) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Customize Panda", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        PandaAppearance[] result = {initial};
        CustomizationPanel panel = new CustomizationPanel(name, color, initial,
                selected -> { result[0] = selected; dialog.dispose(); }, dialog::dispose);
        dialog.setContentPane(TextSizeSupport.content(panel));
        dialog.getRootPane().setDefaultButton(panel.applyButton);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        TextSizeSupport.limitToScreen(dialog);
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return result[0];
    }

    static final class CustomizationPanel extends JPanel {
        private PandaAppearance selection;
        private final Color playerColor;
        private final Map<Outfit, Choice> outfits = new EnumMap<>(Outfit.class);
        private final Map<Headwear, Choice> headwearChoices = new EnumMap<>(Headwear.class);
        private final Choice glassesChoice;
        private final Choice bowTieChoice;
        private final JPanel preview;
        final JButton applyButton;
        final JButton resetButton;
        final JButton cancelButton;

        CustomizationPanel(String name, Color color, PandaAppearance initial,
                Consumer<PandaAppearance> onApply, Runnable onCancel) {
            playerColor = color;
            selection = initial;
            setLayout(new BorderLayout(18, 14));
            setBackground(NAVY);
            setBorder(new EmptyBorder(20, 22, 18, 22));
            setPreferredSize(new Dimension(850, 610));

            JPanel header = transparent(new BorderLayout());
            JLabel title = label("Customize your panda", 25, Font.BOLD, GOLD);
            header.add(title, BorderLayout.NORTH);
            JLabel subtitle = label(name + "  •  Your style, your four pandas", 14, Font.PLAIN, LIGHT);
            header.add(subtitle, BorderLayout.SOUTH);
            add(header, BorderLayout.NORTH);

            preview = new JPanel() {
                @Override protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    GameTheme.configure(g);
                    g.setColor(PANEL);
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                    g.setColor(new Color(0x344D6A));
                    g.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 20, 20);
                    drawCentered(g, "PREVIEW", getWidth()/2, 28, 13, GOLD);
                    int big = Math.min(182, Math.min(getWidth()-34, getHeight()-145));
                    PandaTokenRenderer.draw(g, playerColor, (getWidth()-big)/2.0, 44, big,
                            0, 0, false, selection);
                    int lineY = 57 + big;
                    drawCentered(g, selection.outfit().getLabel(), getWidth()/2, lineY+8, 15, LIGHT);
                    drawCentered(g, selection.headwear() == Headwear.NONE ? "No headwear" :
                            selection.headwear().getLabel(), getWidth()/2, lineY+25, 12, MUTED);
                    String extras = selection.glasses() && selection.bowTie() ? "Round glasses + Bow tie" :
                            selection.glasses() ? "Round glasses" : selection.bowTie() ? "Bow tie" : "No extras";
                    drawCentered(g, extras, getWidth()/2, lineY+42, 12, MUTED);
                    g.setColor(new Color(0x3E5673));
                    g.drawLine(16, getHeight()-88, getWidth()-16, getHeight()-88);
                    int tokenSize = Math.min(48, (getWidth()-22)/4);
                    int start = (getWidth()-tokenSize*4)/2;
                    for (int i=0; i<4; i++)
                        PandaTokenRenderer.draw(g, playerColor, start+i*tokenSize,
                                getHeight()-78, tokenSize, 0, 0, false, selection);
                    drawCentered(g, "All 4 game pieces", getWidth()/2, getHeight()-12, 12, MUTED);
                    g.dispose();
                }
            };
            preview.setOpaque(false);
            preview.setPreferredSize(new Dimension(240, 390));
            add(preview, BorderLayout.WEST);

            JPanel wardrobe = transparent(new GridLayout(2, 1, 0, 10));
            JPanel outfitGrid = transparent(new GridLayout(2, 3, 7, 7));
            ButtonGroup outfitGroup = new ButtonGroup();
            for (Outfit outfit : Outfit.values()) {
                Choice choice = new Choice(outfit.getLabel(),
                        PandaAppearance.DEFAULT.withOutfit(outfit), color);
                choice.addActionListener(e -> select(selection.withOutfit(outfit)));
                outfitGroup.add(choice);
                outfits.put(outfit, choice);
                outfitGrid.add(choice);
            }
            wardrobe.add(section("Outfits", outfitGrid));
            JPanel accessories = transparent(new GridLayout(2, 1, 0, 7));
            JPanel headwearGrid = transparent(new GridLayout(1, 4, 7, 7));
            ButtonGroup headwearGroup = new ButtonGroup();
            for (Headwear headwear : Headwear.values()) {
                Choice choice = new Choice(headwear.getLabel(),
                        PandaAppearance.DEFAULT.withHeadwear(headwear), color);
                choice.addActionListener(e -> select(selection.withHeadwear(headwear)));
                headwearGroup.add(choice);
                headwearChoices.put(headwear, choice);
                headwearGrid.add(choice);
            }
            accessories.add(section("Headwear · choose one", headwearGrid));

            JPanel extraGrid = transparent(new GridLayout(1, 2, 7, 7));
            glassesChoice = new Choice("Round Glasses", PandaAppearance.DEFAULT.withGlasses(true), color);
            glassesChoice.addActionListener(e -> select(selection.withGlasses(glassesChoice.isSelected())));
            extraGrid.add(glassesChoice);
            bowTieChoice = new Choice("Bow Tie", PandaAppearance.DEFAULT.withBowTie(true), color);
            bowTieChoice.addActionListener(e -> select(selection.withBowTie(bowTieChoice.isSelected())));
            extraGrid.add(bowTieChoice);
            accessories.add(section("Extras · choose any", extraGrid));
            wardrobe.add(accessories);
            add(wardrobe, BorderLayout.CENTER);

            JPanel footer = transparent(new BorderLayout());
            JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            resetButton = createAction("Reset to Classic", false);
            resetButton.addActionListener(e -> select(PandaAppearance.DEFAULT));
            cancelButton = createAction("Cancel", false);
            cancelButton.addActionListener(e -> onCancel.run());
            applyButton = createAction("Apply style", true);
            applyButton.addActionListener(e -> onApply.accept(selection));
            footer.add(resetButton, BorderLayout.WEST);
            actions.add(cancelButton);
            actions.add(applyButton);
            footer.add(actions, BorderLayout.EAST);
            add(footer, BorderLayout.SOUTH);
            select(initial);
        }

        PandaAppearance getSelection() { return selection; }
        void select(PandaAppearance next) {
            selection = next;
            outfits.get(next.outfit()).setSelected(true);
            headwearChoices.get(next.headwear()).setSelected(true);
            glassesChoice.setSelected(next.glasses());
            bowTieChoice.setSelected(next.bowTie());
            preview.repaint();
        }
        JToggleButton outfitButton(Outfit outfit) { return outfits.get(outfit); }
        JToggleButton headwearButton(Headwear headwear) { return headwearChoices.get(headwear); }
        JToggleButton glassesButton() { return glassesChoice; }
        JToggleButton bowTieButton() { return bowTieChoice; }
    }

    private static JPanel section(String title, JPanel grid) {
        JPanel p = transparent(new BorderLayout(0, 4));
        p.add(label(title, 16, Font.BOLD, LIGHT), BorderLayout.NORTH);
        p.add(grid, BorderLayout.CENTER);
        return p;
    }

    private static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private static JLabel label(String text, int size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(GameTheme.font(style, size));
        label.setForeground(color);
        return label;
    }

    private static JButton createAction(String name, boolean primary) {
        JButton b = new JButton(name) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                Color fill = primary ? GOLD : PANEL;
                g.setColor(getModel().isRollover() ? GameTheme.shade(fill, 1.12) : fill);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g.setColor(hasFocus() ? Color.WHITE : new Color(0x496280));
                g.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 10, 10);
                drawCentered(g, getText(), getWidth()/2,
                        (getHeight()+g.getFontMetrics(GameTheme.font(Font.BOLD, 13)).getAscent())/2-2,
                        13, primary ? NAVY : LIGHT);
                g.dispose();
            }
        };
        b.setPreferredSize(new Dimension(primary ? 145 : name.equals("Cancel") ? 90 : 145, 37));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private static final class Choice extends JToggleButton {
        private final PandaAppearance appearance;
        private final Color playerColor;
        Choice(String name, PandaAppearance appearance, Color playerColor) {
            super(name);
            this.appearance = appearance;
            this.playerColor = playerColor;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(name);
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            g.setColor(isSelected() ? new Color(0x3B4960) :
                    getModel().isRollover() ? new Color(0x29476A) : PANEL);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g.setStroke(new BasicStroke(isSelected() ? 2f : 1f));
            g.setColor(isSelected() ? GOLD : hasFocus() ? LIGHT : new Color(0x3A5270));
            g.drawRoundRect(1, 1, getWidth()-3, getHeight()-3, 12, 12);
            int size = Math.max(1, Math.min(65, getHeight()-(22)));
            PandaTokenRenderer.draw(g, playerColor, (getWidth()-size)/2.0, 2, size,
                    0, 0, false, appearance);
            drawCentered(g, getText(), getWidth()/2, getHeight()-6, 12, isSelected() ? GOLD : LIGHT);
            if (isSelected()) {
                g.setColor(GOLD); g.fillOval(getWidth()-16, 7, 7, 7);
            }
            g.dispose();
        }
    }

    private static void drawCentered(Graphics2D g, String text, int x, int y, int size, Color color) {
        g.setFont(GameTheme.font(Font.BOLD, size));
        g.setColor(GameTheme.contrastColor(color));
        g.drawString(text, x-g.getFontMetrics().stringWidth(text)/2, y);
    }
}

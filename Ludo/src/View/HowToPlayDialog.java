package View;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;

import Model.BoardCreator;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.PandaAppearance;
import Model.PieceMovement;
import Model.Player;
import Model.Question;
import Model.SquareType;
import Model.SurpriseManager;
import Model.SurpriseStrategy;

/** Optional, isolated guide. It never connects to the active game or the question repository. */
public final class HowToPlayDialog {
    private static final Color NAVY = new Color(0x142C4C);
    private static final Color DARK = new Color(0x101F37);
    private static final Color GOLD = new Color(0xF5CB6C);
    private static final Color WHITE = Color.WHITE;
    private static final Color INK = GameTheme.TEXT;
    private static final Color PALE = new Color(0xECF1F7);

    private HowToPlayDialog() {}

    public static void showGuide(Component parent) {
        Window owner = parent instanceof Window w ? w : parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Panda Ludo - How to Play", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        GuidePanel guide = new GuidePanel(dialog::dispose);
        // Each topic already has its own scroll pane. Keep navigation and footer fixed.
        TextSizeSupport.refresh(guide);
        dialog.setContentPane(guide);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        dialog.setSize(Math.min(dialog.getWidth(), usable.width-30), Math.min(dialog.getHeight(), usable.height-45));
        dialog.setLocationRelativeTo(parent);
        dialog.addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent e) {
                guide.resetPageScroll();
            }
        });
        dialog.setVisible(true);
    }

    enum Topic {
        OBJECTIVE("Game objective"), MOVEMENT("Dice & movement"), SQUARES("Special squares"),
        QUESTIONS("Questions"), SURPRISES("Surprises"), DIFFICULTY("Difficulty levels"),
        CUSTOMIZE("Customize your panda"), WINNING("Winning the game");

        final String title;
        Topic(String title) { this.title = title; }
    }

    static final class GuidePanel extends JPanel {
        private final JPanel main = new JPanel(new BorderLayout(0, 10));
        private final Map<Topic, JToggleButton> topics = new EnumMap<>(Topic.class);
        private final JLabel pageName = heading("", 25);
        private final JButton previous = makeButton("Previous", false);
        private final JButton next = makeButton("Next", true);
        private final JLabel pageNumber = new JLabel("", SwingConstants.CENTER);
        private Topic activeTopic;
        private JPanel activePage;
        private JScrollPane pageScroll;

        GuidePanel(Runnable close) {
            setLayout(new BorderLayout());
            setBackground(PALE);
            setPreferredSize(new Dimension(1080, 680));
            JPanel sidebar = new JPanel(new BorderLayout(0, 16));
            sidebar.setBackground(NAVY);
            sidebar.setBorder(new EmptyBorder(22, 16, 18, 16));
            // Leave room for enlarged navigation labels while retaining the original layout.
            sidebar.setPreferredSize(new Dimension(260, 680));
            JLabel brand = new JLabel("PANDA LUDO");
            brand.setForeground(GOLD);
            brand.setFont(GameTheme.font(Font.BOLD, 21));
            sidebar.add(brand, BorderLayout.NORTH);
            JPanel navigation = new JPanel(new GridLayout(8, 1, 0, 7));
            navigation.setOpaque(false);
            ButtonGroup group = new ButtonGroup();
            for (Topic topic : Topic.values()) {
                JToggleButton b = new JToggleButton(topic.title) {
                    @Override protected void paintComponent(Graphics graphics) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        GameTheme.configure(g);
                        g.setColor(isSelected() ? GameTheme.actionColor(GOLD) : GameTheme.darkSurface(getModel().isRollover() ? new Color(0x34516F) : new Color(0x203955)));
                        g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                        g.setColor(isSelected() ? DARK : GameTheme.darkText(WHITE));
                        g.setFont(TextSizeSupport.fitFont(g, GameTheme.font(Font.BOLD, 14),
                                getText(), getWidth()-26, getHeight()-8));
                        g.drawString(getText(), 13, (getHeight()+g.getFontMetrics().getAscent()-g.getFontMetrics().getDescent())/2);
                        if (hasFocus()) {
                            g.setColor(GameTheme.contrastColor(isSelected() ? NAVY : GOLD));
                            g.drawRoundRect(1, 1, getWidth()-3, getHeight()-3, 12, 12);
                        }
                        g.dispose();
                    }
                };
                b.setContentAreaFilled(false);
                b.setBorderPainted(false);
                b.setFocusPainted(false);
                b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                b.addActionListener(e -> showTopic(topic));
                group.add(b);
                topics.put(topic, b);
                navigation.add(b);
            }
            sidebar.add(navigation, BorderLayout.CENTER);
            JButton back = makeButton("Back to main menu", false);
            back.addActionListener(e -> close.run());
            sidebar.add(back, BorderLayout.SOUTH);
            add(sidebar, BorderLayout.WEST);

            JPanel right = new JPanel(new BorderLayout(0, 12));
            right.setOpaque(false);
            right.setBorder(new EmptyBorder(20, 24, 16, 24));
            JPanel header = transparent(new BorderLayout());
            JLabel guideTitle = new JLabel("HOW TO PLAY");
            guideTitle.setFont(GameTheme.font(Font.BOLD, 12));
            guideTitle.setForeground(GameTheme.MUTED);
            JPanel headerText = transparent(new BorderLayout());
            headerText.add(guideTitle, BorderLayout.NORTH);
            headerText.add(pageName, BorderLayout.CENTER);
            header.add(headerText, BorderLayout.CENTER);

            JPanel headerActions = transparent(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            JButton accessibility = new AccessibilityButton();
            accessibility.setPreferredSize(new Dimension(36, 36));
            headerActions.add(accessibility);
            header.add(headerActions, BorderLayout.EAST);
            right.add(header, BorderLayout.NORTH);

            main.setOpaque(false);
            right.add(main, BorderLayout.CENTER);
            JPanel footer = transparent(new BorderLayout(10, 0));
            previous.addActionListener(e -> showTopic(Topic.values()[activeTopic.ordinal()-1]));
            next.addActionListener(e -> showTopic(Topic.values()[activeTopic.ordinal()+1]));
            previous.setPreferredSize(new Dimension(126, 38));
            next.setPreferredSize(new Dimension(126, 38));
            pageNumber.setForeground(GameTheme.MUTED);
            pageNumber.setFont(GameTheme.font(Font.PLAIN, 13));
            footer.add(previous, BorderLayout.WEST);
            footer.add(pageNumber, BorderLayout.CENTER);
            footer.add(next, BorderLayout.EAST);
            right.add(footer, BorderLayout.SOUTH);
            add(right, BorderLayout.CENTER);
            showTopic(Topic.OBJECTIVE);
            GameTheme.refreshColors(this);
        }

        void showTopic(Topic topic) {
            if (activePage != null) stopDemos(activePage);
            activeTopic = topic;
            topics.get(topic).setSelected(true);
            pageName.setText(topic.title);
            activePage = switch (topic) {
                case OBJECTIVE -> objectivePage();
                case MOVEMENT -> movementPage();
                case SQUARES -> squaresPage();
                case QUESTIONS -> questionPage();
                case SURPRISES -> surprisePage();
                case DIFFICULTY -> difficultyPage();
                case CUSTOMIZE -> customizePage();
                case WINNING -> winningPage();
            };
            TextSizeSupport.refresh(activePage);
            GameTheme.refreshColors(activePage);
            JScrollPane scroll = new JScrollPane(activePage);
            scroll.setBorder(null);
            scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            scroll.getViewport().setBackground(PALE);
            scroll.getVerticalScrollBar().setUnitIncrement(18);
            main.removeAll();
            main.add(scroll, BorderLayout.CENTER);
            pageScroll = scroll;
            resetPageScroll();
            main.revalidate();
            main.repaint();
            previous.setEnabled(topic.ordinal() > 0);
            next.setEnabled(topic.ordinal() < Topic.values().length-1);
            pageNumber.setText((topic.ordinal()+1) + " / " + Topic.values().length);
        }

        /** Start each newly opened topic at its beginning, after Swing finishes layout. */
        void resetPageScroll() {
            JScrollPane current = pageScroll;
            if (current == null) return;
            current.getViewport().setViewPosition(new Point(0, 0));
            SwingUtilities.invokeLater(() -> {
                if (pageScroll == current) {
                    current.getViewport().setViewPosition(new Point(0, 0));
                }
            });
        }

        Topic activeTopic() { return activeTopic; }
        JToggleButton topicButton(Topic topic) { return topics.get(topic); }
        JButton nextButton() { return next; }
        JButton previousButton() { return previous; }

        @Override public void removeNotify() {
            if (activePage != null) stopDemos(activePage);
            super.removeNotify();
        }
    }

    private static void stopDemos(Container container) {
        if (container instanceof DicePractice dice) dice.stop();
        if (container instanceof DiceTrack track) track.stop();
        if (container instanceof SquarePractice squares) squares.stop();
        for (Component child : container.getComponents())
            if (child instanceof Container nested) stopDemos(nested);
    }

    private static JPanel objectivePage() {
        JPanel p = page();
        add(p, paragraph("Play with 2 to 4 players. Each player has four pandas and a unique color. Guide all four from their castle to the Finish home in the center."));
        add(p, illustration(220, (g,w,h) -> {
            int size = Math.min(84, (w-110)/7);
            int x = 24, y = 45;
            for (int i=0; i<4; i++)
                PandaTokenRenderer.draw(g, GameTheme.BLUE, x+(i%2)*size*.65,
                        y+(i/2)*size*.65, size*.65, 0, 0, false);
            int castleEnd = x+(int)(size*1.5);
            for (int i=0; i<5; i++) {
                int left=castleEnd+30+i*(w-castleEnd-104)/5;
                g.setColor(i==4 ? GOLD : new Color(0xDCE9F5));
                g.fillRoundRect(left,h/2-22,38,44,9,9);
                g.setColor(GameTheme.contrastColor(NAVY));
                centered(g, i==4 ? "HOME" : Integer.toString(i+1), left+19,h/2+4, i==4?9:12,NAVY);
            }
            arrow(g,castleEnd+5,h/2,castleEnd+28,h/2);
            centered(g,"CASTLE",x+size/2, h-25,13,WHITE);
            centered(g,"SHARED PATH  →  HOME PATH",castleEnd+(w-castleEnd)/2,h-25,13,GOLD);
        }));
        add(p, rule("Set up", "Enter player names, choose unique colors, and select Easy, Medium or Hard."));
        add(p, rule("Take turns", "Roll the dice and select one legal panda. If no panda can move, the game advances automatically unless an extra roll is due."));
        add(p, rule("Finish", "Move clockwise along the shared paths, follow your colored arrows inward and reach your exact finishing square."));
        add(p, rule("Environment", "Choose a board design in Game Setup to preview its scenery. You can also switch environments during gameplay. The environment never changes the game rules."));
        add(p, environmentGallery());
        add(p, rule("Game controls", "Use Board Legend to check board symbols, Sound to turn audio on or off, and the accessibility button to adjust text size, enable colorblind-friendly or high contrast mode, or reduce animations."));
        return p;
    }

    /** Previews use the same scenery assets as Game Setup, without changing its selection. */
    static JPanel environmentGallery() {
        JPanel gallery = transparent(new GridLayout(2, 2, 8, 8));
        for (GameEnvironment environment : GameEnvironment.values()) {
            JPanel tile = new JPanel(new BorderLayout(0, 5));
            GameTheme.applyDarkBackground(tile, WHITE);
            tile.setBorder(BorderFactory.createCompoundBorder(
                    GameTheme.lineBorder(GameTheme.BORDER, 1, true), new EmptyBorder(6, 6, 6, 6)));
            JLabel label = heading(environment.toString(), 14);
            GameTheme.applyDarkForeground(label, INK);
            label.setHorizontalAlignment(SwingConstants.CENTER);
            JPanel thumbnail = new JPanel() {
                @Override protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    GameTheme.configure(g);
                    int w = getWidth(), h = getHeight();
                    if (w > 0 && h > 0) {
                        g.clip(new java.awt.geom.RoundRectangle2D.Double(0, 0, w, h, 10, 10));
                        g.setPaint(new GradientPaint(0, 0, environment.backgroundTop,
                                w, h, environment.backgroundBottom));
                        g.fillRect(0, 0, w, h);
                        if (environment == GameEnvironment.CLASSIC) {
                            int size = Math.min(w, h) - 12;
                            int x = (w-size)/2, y = (h-size)/2;
                            g.setColor(NAVY);
                            g.fillRoundRect(x, y, size, size, 8, 8);
                            Color[] colors = {GameTheme.GREEN, GameTheme.YELLOW, GameTheme.RED, GameTheme.BLUE};
                            for (int i = 0; i < colors.length; i++) {
                                g.setColor(GameTheme.displayColor(colors[i]));
                                g.fillRect(x+3+i%2*(size/2), y+3+i/2*(size/2),
                                        Math.max(1,size/2-6), Math.max(1,size/2-6));
                            }
                        } else {
                            EnvironmentBackground.draw(g, environment, w, h);
                        }
                    }
                    g.dispose();
                }
            };
            thumbnail.setOpaque(false);
            thumbnail.setPreferredSize(new Dimension(280, 92));
            thumbnail.getAccessibleContext().setAccessibleName(environment + " preview");
            tile.add(thumbnail, BorderLayout.CENTER);
            tile.add(label, BorderLayout.SOUTH);
            gallery.add(tile);
        }
        return gallery;
    }

    enum Level {
        EASY("Easy", 0), MEDIUM("Medium", 3), HARD("Hard", 6);
        final String title; final int multiplierFaces;
        Level(String title, int multiplierFaces) { this.title=title; this.multiplierFaces=multiplierFaces; }
        @Override public String toString() { return title; }
    }

    record DemoRoll(Level level, int steps, int boost, int sharedSteps) {
        boolean castleExitAvailable() { return steps == 6; }
    }

    static DemoRoll exampleRoll(Level level, int steps, int boost) {
        PieceMovement movement = new PieceMovement();
        int total = switch (level) {
            case EASY -> movement.calculateEasySteps(steps);
            case MEDIUM -> movement.calculateMediumSteps(steps, boost);
            case HARD -> movement.calculateUltraBoostSteps(steps, boost);
        };
        return new DemoRoll(level, steps, level==Level.EASY?0:boost, total);
    }

    private static JPanel movementPage() {
        JPanel p = page();
        add(p, paragraph("At the start of your turn, roll the dice. A Steps Die result of 6 lets you bring a panda out of its castle to #, or move a panda already on the board."));
        add(p, new DicePractice());
        add(p, rule("Extra turn", "A Steps Die roll of 6 gives an extra roll, even when no legal move is available, unless a game effect cancels it. A third consecutive 6 cancels that roll without undoing earlier moves."));
        add(p, rule("Move preview", "After rolling, hover over a panda that has a legal move to preview its route and destination. Click the panda to confirm the move."));
        add(p, rule("Home path", "Only the Steps Die is used once a panda is already in its home path. You must roll the exact number needed to finish; an overshoot is not a legal move."));
        return p;
    }

    static final class DicePractice extends JPanel {
        final JComboBox<Level> level = guideSelector(Level.values());
        final JButton roll = makeButton("Roll demo dice", true);
        final DiceTrack track = new DiceTrack();
        final DiceDisplay dice = new DiceDisplay();
        final JLabel outcome = new JLabel("Roll to preview a move along a shared path.", SwingConstants.CENTER);
        final JLabel detail = new JLabel("This demonstration uses an open path, with no obstacles.", SwingConstants.CENTER);
        private final Random random = new Random();
        private final Timer rolling;
        private DemoRoll pending;
        private int frames;
        DicePractice() {
            setLayout(new BorderLayout(0, 5));
            setBackground(WHITE);
            setBorder(new EmptyBorder(9, 10, 9, 10));
            JPanel controls = transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
            level.setFont(GameTheme.font(Font.BOLD, 14));
            level.getAccessibleContext().setAccessibleName("Practice level");
            controls.add(new JLabel("Practice level:")); controls.add(level); controls.add(roll);
            add(controls, BorderLayout.NORTH);
            JPanel demo = transparent(new BorderLayout(0, 3));
            demo.add(dice, BorderLayout.NORTH);
            outcome.setFont(GameTheme.font(Font.BOLD, 15));
            outcome.setForeground(INK);
            JPanel path = transparent(new BorderLayout(0, 3));
            path.add(outcome, BorderLayout.NORTH); path.add(track, BorderLayout.CENTER);
            demo.add(path, BorderLayout.CENTER);
            add(demo, BorderLayout.CENTER);
            detail.setFont(GameTheme.font(Font.PLAIN, 12));
            detail.setForeground(GameTheme.MUTED);
            add(detail, BorderLayout.SOUTH);
            rolling = new Timer(85, e -> advanceRollFrame());
            roll.addActionListener(e -> {
                Level chosen = (Level) level.getSelectedItem();
                int steps = 1 + random.nextInt(6);
                int boost = chosen.multiplierFaces == 0 ? 0 : 1 + random.nextInt(chosen.multiplierFaces);
                startRoll(exampleRoll(chosen, steps, boost));
            });
            level.addActionListener(e -> reset());
            track.onFinished = () -> roll.setEnabled(true);
        }
        void startRoll(DemoRoll result) {
            stop();
            track.reset();
            pending = result;
            frames = 0;
            roll.setEnabled(false);
            if (AccessibilitySettings.isReducedMotionEnabled()) {
                finishRoll();
                return;
            }
            outcome.setText("Rolling the dice...");
            detail.setText("Wait for the result, then watch the panda move.");
            dice.setRolling(true);
            dice.display(result.level, 1, result.level.multiplierFaces == 0 ? 0 : 1);
            rolling.start();
        }
        void advanceRollFrame() {
            if (pending == null) return;
            if (!AccessibilitySettings.isReducedMotionEnabled() && ++frames < 12) {
                dice.display(pending.level, 1 + random.nextInt(6),
                        pending.level.multiplierFaces == 0 ? 0 : 1 + random.nextInt(pending.level.multiplierFaces));
                return;
            }
            finishRoll();
        }
        private void finishRoll() {
            if (pending == null) return;
            rolling.stop();
            DemoRoll result = pending;
            pending = null;
            dice.setRolling(false);
            dice.display(result.level, result.steps, result.boost);
            outcome.setText(result.level == Level.EASY
                    ? "Steps Die: " + result.steps + "  →  " + result.sharedSteps + " steps"
                    : result.steps + "  ×  (" + result.boost + " − 1)  =  " + result.sharedSteps + " steps");
            detail.setText(result.castleExitAvailable() ? "A 6 also allows a castle exit, separately from the multiplier."
                    : result.sharedSteps == 0 ? "Multiplier zero: no shared-path movement."
                    : "The blue route shows the legal move in this open-path example.");
            track.animate(result.sharedSteps);
        }
        boolean isRolling() { return rolling.isRunning(); }
        void reset() {
            stop(); track.reset();
            dice.display((Level) level.getSelectedItem(), 0, 0);
            outcome.setText("Roll to preview a move along a shared path.");
            detail.setText("This demonstration uses an open path, with no obstacles.");
            roll.setEnabled(true);
        }
        void stop() { rolling.stop(); pending = null; dice.setRolling(false); track.stop(); }
        @Override public void removeNotify() { stop(); super.removeNotify(); }
    }

    static final class DiceDisplay extends JPanel {
        private Level level = Level.EASY;
        private int steps, boost, phase;
        private boolean rolling;
        DiceDisplay() {
            setOpaque(false); setPreferredSize(new Dimension(650, 93));
        }
        void setRolling(boolean rolling) { this.rolling=rolling; phase=0; repaint(); }
        void display(Level level, int steps, int boost) {
            this.level = level; this.steps = steps; this.boost = boost;
            if(rolling) phase++;
            repaint();
        }
        int stepsFace() { return steps; }
        int boostFace() { return boost; }
        int diceCount() { return level == Level.EASY ? 1 : 2; }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            GameTheme.configure(g);
            int cx = getWidth()/2;
            int size = 55;
            if (level == Level.EASY) drawDie(g,cx, 5, size, steps, WHITE, NAVY, "Steps Die");
            else {
                drawDie(g,cx-83, 5, size, steps, WHITE, NAVY, "Steps Die");
                centered(g,"×",cx,39,22,INK);
                drawDie(g,cx+83, 5, size, boost, GOLD, new Color(0x775012),
                        level == Level.MEDIUM ? "Boost Die" : "UltraBoost Die");
            }
            g.dispose();
        }
        private void drawDie(Graphics2D canvas, int cx, int y, int size, int value,
                                    Color face, Color pips, String label) {
            Graphics2D g=(Graphics2D)canvas.create();
            if(rolling)g.rotate(Math.toRadians(Math.sin(phase*1.7)*10),cx,y+size/2.0);
            int x = cx-size/2;
            g.setColor(new Color(0xB7C3D0)); g.fillRoundRect(x,y+4,size,size,11,11);
            g.setColor(face); g.fillRoundRect(x,y,size,size,11,11);
            g.setColor(new Color(0xA0AEBF)); g.drawRoundRect(x,y,size,size,11,11);
            if (value == 0) centered(g,"?",cx,y+36,23,pips);
            else {
                g.setColor(pips);
                int a=x+14,b=x+size/2,c=x+size-14, t=y+14,m=y+size/2, d=y+size-14;
                if(value%2==1) pip(g,b,m);
                if(value>=2){pip(g,a,t); pip(g,c,d);}
                if(value>=4){pip(g,c,t); pip(g,a,d);}
                if(value==6){pip(g,a,m); pip(g,c,m);}
            }
            g.dispose();
            centered(canvas,label,cx,y+size+18,12,INK);
        }
        private static void pip(Graphics2D g,int cx,int cy){g.fillOval(cx-4,cy-4,8,8);}
    }

    static final class DiceTrack extends JPanel {
        private int target, frame;
        private double position;
        private final Timer timer;
        Runnable onFinished = () -> {};
        DiceTrack() {
            setOpaque(false);
            setPreferredSize(new Dimension(650, 147));
            timer = new Timer(30, e -> advanceFrame());
        }
        void animate(int steps) {
            stop(); position=0; frame=0;
            target=Math.max(0, Math.min(30,steps));
            if (target > 0 && !AccessibilitySettings.isReducedMotionEnabled()) {
                timer.start();
            } else {
                position = target;
                onFinished.run();
            }
            repaint();
        }
        void advanceFrame() {
            if (position >= target) return;
            position = AccessibilitySettings.isReducedMotionEnabled()
                    ? target : Math.min(target, ++frame / 5.0);
            if (position >= target) { stop(); onFinished.run(); }
            repaint();
        }
        void reset() { stop(); position=0; target=frame=0; repaint(); }
        void stop() { timer.stop(); }
        int target() { return target; }
        double position() { return position; }
        boolean isRunning() { return timer.isRunning(); }
        @Override public void removeNotify() { stop(); super.removeNotify(); }
        private static int col(int i){int c=i%11;return i/11%2==1?10-c:c;}
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g=(Graphics2D) graphics.create();
            GameTheme.configure(g);
            int width = getWidth(), height = getHeight();
            int cell=Math.max(8,Math.min(46,Math.min((width-16)/11,(height-10)/3)));
            int start=(width-cell*11)/2;
            for(int i=0;i<=30;i++){
                int x=start+col(i)*cell,y=5+i/11*cell;
                g.setColor(i==target && target>0?GOLD:i>0&&i<=target?new Color(0xC2E9F7):new Color(0xDDE5ED));
                g.fillRoundRect(x+2,y+2,cell-4,cell-4,8,8);
                centered(g,Integer.toString(i),x+cell/2,y+cell/2+4,11,INK);
            }
            int from=(int)Math.floor(position), to=Math.min(30,from+1);
            double progress=position-from;
            double x=start+(col(from)+(col(to)-col(from))*progress)*cell;
            double y=5+(from/11+(to/11-from/11)*progress)*cell - Math.sin(progress*Math.PI)*5;
            PandaTokenRenderer.draw(g,GameTheme.BLUE,x+2,y+2,cell-4,0,0,false);
            g.dispose();
        }
    }

    enum Scenario {
        CAPTURE("Regular square"), SAFE("Safe square"), BLOCK("Double block");
        final String label;
        Scenario(String label) { this.label=label; }
        @Override public String toString() {return label;}
    }

    static final class SquarePractice extends JPanel {
        final JComboBox<Scenario> scenarios = guideSelector(Scenario.values());
        final JButton tryMove = makeButton("Try the move", true);
        final JButton reset = makeButton("Reset", false);
        final JLabel feedback = new JLabel("Choose a scenario, then try the same 3-step move.");
        final JPanel art;
        private boolean attempted, finished;
        private double blueProgress, captureProgress;
        private final Timer timer;
        SquarePractice() {
            setLayout(new BorderLayout(0, 7));
            setBackground(WHITE);
            setBorder(new EmptyBorder(10,12,10,12));
            JPanel controls=transparent(new FlowLayout(FlowLayout.LEFT,8,0));
            scenarios.getAccessibleContext().setAccessibleName("Practice scenario");
            controls.add(scenarios); controls.add(tryMove); controls.add(reset);
            add(controls,BorderLayout.NORTH);
            art=illustration(157,this::paintScenario);
            add(art,BorderLayout.CENTER);
            feedback.setFont(GameTheme.font(Font.BOLD,13));
            feedback.setBorder(new EmptyBorder(3,0,0,0));
            // BorderLayout spans the full width. Status text cannot reposition the board.
            add(feedback,BorderLayout.SOUTH);
            timer=new Timer(35,e->advanceFrame());
            scenarios.addActionListener(e->resetScenario());
            reset.addActionListener(e->resetScenario());
            tryMove.addActionListener(e->startScenario());
            reset.setEnabled(false);
        }
        void resetScenario(){
            stop(); attempted=finished=false; blueProgress=captureProgress=0;
            feedback.setForeground(INK);
            feedback.setText("Ready for the 3-step example.");
            tryMove.setEnabled(true);
            reset.setEnabled(false);
            art.repaint();
        }
        void startScenario(){
            resetScenario();
            attempted=true; reset.setEnabled(true);
            Scenario scenario=(Scenario)scenarios.getSelectedItem();
            if(scenario==Scenario.BLOCK || AccessibilitySettings.isReducedMotionEnabled()){
                finishScenario();
            } else {
                tryMove.setEnabled(false);
                feedback.setText("Blue is moving toward the highlighted square...");
                timer.start();
            }
            art.repaint();
        }
        void advanceFrame(){
            if(!attempted || finished)return;
            if (AccessibilitySettings.isReducedMotionEnabled()) {
                finishScenario();
                return;
            }
            Scenario scenario=(Scenario)scenarios.getSelectedItem();
            if(blueProgress<3){
                blueProgress=Math.min(3,blueProgress+.2);
                if(blueProgress>=3 && scenario==Scenario.SAFE)finishScenario();
            }else if(scenario==Scenario.CAPTURE){
                captureProgress=Math.min(1,captureProgress+.075);
                if(captureProgress>=1)finishScenario();
            }
            art.repaint();
        }
        void finishScenario(){
            stop(); finished=true; tryMove.setEnabled(true);
            Scenario scenario=(Scenario)scenarios.getSelectedItem();
            if (scenario != Scenario.BLOCK) blueProgress = 3;
            if (scenario == Scenario.CAPTURE) captureProgress = 1;
            GameTheme.applyForeground(feedback, scenario==Scenario.BLOCK?new Color(0xAC3040):new Color(0x147347));
            feedback.setText(scenarioOutcome(scenario));
            art.repaint();
        }
        void stop(){timer.stop();}
        boolean isRunning(){return timer.isRunning();}
        double bluePosition(){return blueProgress;}
        double capturePosition(){return captureProgress;}
        @Override public void removeNotify(){stop();super.removeNotify();}
        private void paintScenario(Graphics2D g,int w,int h) {
            Scenario scenario=(Scenario)scenarios.getSelectedItem();
            int cell=Math.min(65,(w-64)/7), total=6*cell+28, x=(w-total)/2, y=39;
            int castleX=x+5*cell+28;
            double size=cell-10;
            for(int i=0;i<5;i++){
                Color fill=i==3&&scenario==Scenario.SAFE?GOLD
                        :i==3&&attempted&&scenario==Scenario.BLOCK?GameTheme.displayColor(new Color(0xF4B7BE))
                        :attempted&&i>0&&i<=3?new Color(0xB7E5F4):new Color(0xDCE5EF);
                g.setColor(GameTheme.contrastColor(fill));g.fillRoundRect(x+i*cell,y,cell-5,cell-5,8,8);
                if(i==3&&scenario==Scenario.SAFE)centered(g,"★",x+i*cell+cell/2,y+cell-8,15,NAVY);
            }
            // The castle occupies a separate, fixed area, never a path square.
            g.setColor(GameTheme.displayColor(new Color(0x583544)));
            g.fillRoundRect(castleX,y,cell-5,cell-5,9,9);
            g.setColor(GameTheme.displayColor(new Color(0xE89BA6)));
            g.drawRoundRect(castleX,y,cell-5,cell-5,9,9);
            PlayerColorMarker.drawBadge(g, "Red", castleX+3, y+3, Math.max(9,cell*.23));
            centered(g,"RED CASTLE",castleX+(cell-5)/2,y+cell+15,10,WHITE);
            centered(g,"START",x+(cell-5)/2,y+cell+15,10,WHITE);
            centered(g,"TARGET",x+3*cell+(cell-5)/2,y+cell+15,10,WHITE);

            if(attempted){
                int from=x+(cell-5)/2,to=x+3*cell+(cell-5)/2;
                g.setColor(GameTheme.displayColor(scenario==Scenario.BLOCK?new Color(0xF6C1C7):GOLD));
                g.setStroke(new BasicStroke(2.5f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND,1,new float[]{6,5},0));
                g.drawLine(from,24,to-5,24);
                g.setStroke(new BasicStroke(2.5f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                g.drawLine(to-12,19,to-4,24);g.drawLine(to-12,29,to-4,24);
                if(scenario==Scenario.BLOCK){
                    g.setColor(GameTheme.displayColor(new Color(0xDB4F60)));g.fillOval(to-10,14,20,20);
                    g.setColor(WHITE);g.drawLine(to-4,20,to+4,28);g.drawLine(to+4,20,to-4,28);
                }
            }
            if(scenario==Scenario.BLOCK){
                PandaTokenRenderer.draw(g,GameTheme.RED,x+3*cell+2,y+2,size*.58,0,0,false);
                PandaTokenRenderer.draw(g,GameTheme.RED,x+3*cell+size*.43,y+size*.40,size*.58,0,0,false);
            }else if(scenario==Scenario.SAFE && finished){
                PandaTokenRenderer.draw(g,GameTheme.RED,x+3*cell+2,y+2,size*.63,0,0,false);
            }else if(scenario==Scenario.CAPTURE && blueProgress>=3){
                double redX=x+3*cell+2+(castleX+2-(x+3*cell+2))*captureProgress;
                double redY=y+2-Math.sin(captureProgress*Math.PI)*12;
                PandaTokenRenderer.draw(g,GameTheme.RED,redX,redY,size*.86,0,0,true);
            }else{
                PandaTokenRenderer.draw(g,GameTheme.RED,x+3*cell+2,y+2,size,0,0,false);
            }
            boolean shared=scenario==Scenario.SAFE && finished;
            double blueX=x+blueProgress*cell+2+(shared?size*.39:0);
            double blueY=y+2+(shared?size*.36:-Math.sin((blueProgress%1)*Math.PI)*6);
            PandaTokenRenderer.draw(g,GameTheme.BLUE,blueX,blueY,shared?size*.63:size,0,0,false);
            centered(g,"Blue attempts to move three squares",w/2,h-9,12,WHITE);
        }
    }

    static String scenarioOutcome(Scenario scenario) {
        return switch(scenario){
            case CAPTURE -> "Capture! Red returns to its castle and blue takes the square.";
            case SAFE -> "Safe square: both pandas remain protected from capture.";
            case BLOCK -> "Blocked! Blue cannot land on or pass the opponent's double block.";
        };
    }

    private static JPanel squaresPage() {
        JPanel p=page();
        JPanel legend=transparent(new GridLayout(2,4,6,6));
        legend.add(tile("Regular","Move or capture",new Color(0xF8FAFC)));
        legend.add(tile("★ Safe","Protected",new Color(0xFFE9AA)));
        legend.add(tile("# Start","Protected",new Color(0xBFD5F6)));
        legend.add(tile("→ Arrow","Follow your color",new Color(0xBFD5F6)));
        legend.add(questionTile("Easy", SquareType.QUESTION_EASY));
        legend.add(questionTile("Medium", SquareType.QUESTION_MEDIUM));
        legend.add(questionTile("Hard", SquareType.QUESTION_HARD));
        legend.add(tile("! Surprise","Protected",new Color(0xDCC6F6)));
        add(p,legend);
        add(p,paragraph("Home-path squares are protected too. Question squares are not protected. Two pandas of the same color on one square form a double block and prevent opponents from landing on or crossing it."));
        add(p,new SquarePractice());
        add(p,rule("Partial movement","If no panda can complete a full legal move, a panda blocked by opponents may stop on the last available square before the block. A full legal move always takes priority."));
        add(p,rule("Break a block","Move one of its two pandas away to release the blocked square."));
        return p;
    }

    private static JPanel questionTile(String title, SquareType type) {
        // Read the current setting when painting, without resetting a running demo.
        JLabel heading = new JLabel("? " + title, SwingConstants.CENTER) {
            @Override public String getText() {
                return type == null ? super.getText() : BoardPanel.questionSymbol(type) + " " + title;
            }
        };
        return tile(heading, "Question", BoardPanel.squareBackground(type));
    }

    private static JPanel tile(String title,String subtitle,Color background){
        return tile(new JLabel(title,SwingConstants.CENTER),subtitle,background);
    }

    private static JPanel tile(JLabel h,String subtitle,Color background){
        JPanel p=new JPanel(new BorderLayout(0,4));GameTheme.applyBackground(p, background);p.setBorder(new EmptyBorder(9,8,9,8));
        h.setFont(GameTheme.font(Font.BOLD,14));
        JLabel s=new JLabel(subtitle,SwingConstants.CENTER);s.setFont(GameTheme.font(Font.PLAIN,11));
        p.add(h,BorderLayout.NORTH);p.add(s,BorderLayout.CENTER);return p;
    }

    static final Question PRACTICE_QUESTION = new Question("GUIDE_ONLY",
            "Which activity checks whether existing features still work after a software change?",
            List.of("Regression testing", "Changing the color theme", "Deleting the test suite", "Creating a new username"),
            0,"Regression testing checks that existing functionality has not been broken.","Medium","Testing","Guide example");

 // Default feedback for regular movement.
    static String questionFeedback(int answer) {
        return questionFeedback(answer, 1);
    }

    // Practice feedback based on the selected risk multiplier.
    static String questionFeedback(int answer, int multiplier) {

        int steps = 2 * multiplier;

        if (PRACTICE_QUESTION.isCorrectAnswer(answer)) {

            return "Correct! Your panda moves "
                    + steps + " steps forward.";
        }

        return "Incorrect! Regression testing is correct. "
                + "Move " + steps + " steps backward.";
    }

    static final class QuestionPractice extends JPanel {
        final JButton[] answers=new JButton[4];
        final JLabel feedback=new JLabel("Choose an answer, then submit when ready.");
        final JButton retry=makeButton("Try again",false);
        final JButton submit=makeButton("Submit Answer",true);
        private int selected=-1;
        private boolean submitted;
        private int multiplier = 1; // Selected multiplier for the practice question.
        QuestionPractice(){
            setLayout(new BorderLayout(0,8));setBackground(WHITE);setBorder(new EmptyBorder(12,12,12,12));
            add(paragraph(PRACTICE_QUESTION.getQuestionText()),BorderLayout.NORTH);
            JPanel choices=transparent(new GridLayout(2,2,8,8));
            for(int i=0;i<4;i++){
                int index=i;
                answers[i]=makeButton(PRACTICE_QUESTION.getOptions().get(i),false);
                answers[i].addActionListener(e->{
                    if(submitted)return;
                    selected=index;
                    for(int j=0;j<answers.length;j++){answers[j].setSelected(j==index);answers[j].repaint();}
                    submit.setEnabled(true);
                    feedback.setForeground(INK);
                    feedback.setText("Answer selected. You can change it before submitting.");
                });
                choices.add(answers[i]);
            }
            add(choices,BorderLayout.CENTER);
            feedback.setFont(GameTheme.font(Font.BOLD,12));
            feedback.setBorder(new EmptyBorder(3,0,3,0));
            JPanel footer=transparent(new BorderLayout(0,5));
            footer.add(feedback,BorderLayout.NORTH);
            submit.setEnabled(false);retry.setEnabled(false);
            submit.addActionListener(e->{
                if(selected<0||submitted)return;
                submitted=true;
                feedback.setText(questionFeedback(selected, multiplier));
                GameTheme.applyForeground(feedback, PRACTICE_QUESTION.isCorrectAnswer(selected)?new Color(0x147347):new Color(0xAC3040));
                for(int j=0;j<answers.length;j++){
                    answers[j].putClientProperty("guide.answer.result",PRACTICE_QUESTION.isCorrectAnswer(j)?"correct":j==selected?"incorrect":null);
                    answers[j].setEnabled(false);answers[j].repaint();
                }
                submit.setEnabled(false); retry.setEnabled(true);
            });
            retry.addActionListener(e->{
                selected=-1;submitted=false;
                for(JButton b:answers){b.setSelected(false);b.putClientProperty("guide.answer.result",null);b.setEnabled(true);b.repaint();}
                feedback.setText("Choose an answer, then submit when ready.");feedback.setForeground(INK);
                retry.setEnabled(false);submit.setEnabled(false);
            });
            JPanel actions=transparent(new FlowLayout(FlowLayout.RIGHT,8,0));
            actions.add(retry);actions.add(submit);footer.add(actions,BorderLayout.SOUTH);add(footer,BorderLayout.SOUTH);
        }
        int selectedAnswer(){return selected;}
        boolean isSubmitted(){return submitted;}
    }

    /**
     * Interactive Double Trouble practice.
     * Allows players to select their risk level
     * before revealing the practice question.
     */
    private static JPanel riskPractice() {

    	CardLayout layout = new CardLayout();

    	// Adjust the container height to the visible card.
    	JPanel container = new JPanel(layout) {

    	    private static final long serialVersionUID = 1L;

    	    @Override
    	    public Dimension getPreferredSize() {

    	        Dimension size = super.getPreferredSize();

    	        for (Component component : getComponents()) {

    	            if (component.isVisible()) {

    	                size.height =
    	                        component.getPreferredSize().height;

    	                break;
    	            }
    	        }

    	        return size;
    	    }
    	};

    	container.setOpaque(false);

        // Risk selection screen
        JPanel selection = new JPanel(
                new BorderLayout(0, 12));

        selection.setBackground(WHITE);

        selection.setBorder(
                new EmptyBorder(16, 16, 16, 16));

        JPanel instructions = transparent(
                new GridLayout(0, 1, 0, 5));

        JLabel title = new JLabel(
                "Try it yourself!",
                SwingConstants.CENTER);

        title.setFont(
                GameTheme.font(Font.BOLD, 18));

        title.setForeground(GameTheme.NAVY);

        JLabel description = new JLabel(
                "Medium question - Choose your risk level",
                SwingConstants.CENTER);

        description.setFont(
                GameTheme.font(Font.PLAIN, 14));

        description.setForeground(INK);

        instructions.add(title);
        instructions.add(description);

        selection.add(
                instructions,
                BorderLayout.NORTH);

        // Risk options
        JPanel options = transparent(
                new GridLayout(1, 2, 12, 0));

        JButton safeButton = makeButton(
                "Play It Safe ×1", false);

        JButton doubleButton = makeButton(
                "Double It! ×2", true);

        safeButton.setName("guide.risk.safe");
        doubleButton.setName("guide.risk.double");

        options.add(safeButton);
        options.add(doubleButton);

        selection.add(
                options,
                BorderLayout.CENTER);

        // Existing practice question
        QuestionPractice practice =
                new QuestionPractice();

        JPanel questionScreen = transparent(
                new BorderLayout(0, 6));

        JLabel riskLabel = new JLabel(
                "",
                SwingConstants.CENTER);

        riskLabel.setFont(
                GameTheme.font(Font.BOLD, 14));

        riskLabel.setOpaque(true);

        riskLabel.setBorder(
                new EmptyBorder(7, 10, 7, 10));

        questionScreen.add(
                riskLabel,
                BorderLayout.NORTH);

        questionScreen.add(
                practice,
                BorderLayout.CENTER);

        // Register both screens
        container.add(selection, "RISK");
        container.add(questionScreen, "QUESTION");

        // Regular movement
        safeButton.addActionListener(e -> {

            practice.multiplier = 1;

            riskLabel.setText(
                    "PLAY IT SAFE ×1  |  +2 / −2 steps");

            riskLabel.setBackground(
                    new Color(0xE3F6EB));

            riskLabel.setForeground(
                    new Color(0x147044));

            layout.show(container, "QUESTION");
            container.revalidate();
            container.repaint();
        });

        // Double movement
        doubleButton.addActionListener(e -> {

            practice.multiplier = 2;

            riskLabel.setText(
                    "DOUBLE IT! ×2  |  +4 / −4 steps");

            riskLabel.setBackground(
                    new Color(0xFFF0D6));

            riskLabel.setForeground(
                    new Color(0xAF4714));

            layout.show(container, "QUESTION");
            container.revalidate();
            container.repaint();
        });

        // Return to risk selection after retry
        practice.retry.addActionListener(e -> {

            practice.multiplier = 1;

            layout.show(container, "RISK");
            container.revalidate();
            container.repaint();
        });

        // Always start with risk selection
        layout.show(container, "RISK");

        return container;
    }
    
    private static JPanel questionPage() {

        JPanel p = page();

        add(p, paragraph(
                "In Medium and Hard games, landing on a question "
                + "square triggers a multiple-choice question "
                + "based on the square's difficulty."));

        // Double Trouble feature
        add(p, rule(
                "Double Trouble",
                "Before seeing the question, choose your risk level. "
                + "Your choice is final and applies only to the "
                + "current question."));

        // Risk selection options
        JPanel riskOptions = transparent(
                new GridLayout(1, 2, 8, 8));

        riskOptions.add(tile(
                "Play It Safe ×1",
                "Regular rewards and penalties",
                new Color(0xE3F6EB)));

        riskOptions.add(tile(
                "Double It! ×2",
                "Double rewards and penalties",
                new Color(0xFFF0D6)));

        add(p, riskOptions);

        add(p, paragraph(
                "Select one of the four answers and click "
                + "Submit Answer. A correct answer moves your "
                + "panda forward, while an incorrect answer "
                + "moves it backward."));

        // Movement values for each difficulty
        JPanel levels = transparent(
                new GridLayout(1, 3, 8, 8));

        levels.add(tile(
                "Easy",
                "<html><center>"
                + "×1: +1 / −1<br>"
                + "×2: +2 / −2"
                + "</center></html>",
                new Color(0xBCE8CB)));

        levels.add(tile(
                "Medium",
                "<html><center>"
                + "×1: +2 / −2<br>"
                + "×2: +4 / −4"
                + "</center></html>",
                new Color(0xFFD985)));

        levels.add(tile(
                "Hard",
                "<html><center>"
                + "×1: +3 / −3<br>"
                + "×2: +6 / −6"
                + "</center></html>",
                new Color(0xF4B5C0)));

        add(p, levels);

        // Interactive practice question
        add(p, riskPractice());

        // Existing movement restrictions
        add(p, rule(
                "Legal movement",
                "All movement rules still apply. Pandas cannot "
                + "cross an opponent's double block, move backward "
                + "past their starting square or bypass home "
                + "entry restrictions."));

        return p;
    }

    static String surpriseDescription(String name){
        return switch(name){
            case "Instant Finish" -> "Send your panda directly to its Finish home.";
            case "Push Opponent Back" -> "Roll, then move an eligible opponent back half the die result (rounded up).";
            case "Return to Castle" -> "Send the panda that landed here back to its castle.";
            case "Move Back 3 Steps" -> "Move the panda three steps backward, subject to legal movement.";
            case "Lose Next Turn" -> "Lose an immediate bonus roll if available; otherwise skip your next turn.";
            case "Special UltraBoost Turn" -> "Take a special extra roll with Steps and UltraBoost dice.";
            default -> "Special surprise effect.";
        };
    }

    private static JPanel surprisePage(){
        JPanel p=page();
        add(p,paragraph("Surprise squares are protected and appear in Medium and Hard. Pick a mystery gift to reveal the outcome. Choosing a different gift does not change the game's probabilities."));
        SurpriseManager demoManager=new SurpriseManager();
        for(SurpriseManager.WeightedStrategy entry:demoManager.getRegisteredStrategies()){
            String name=entry.getStrategy().getName();
            JPanel row=new JPanel(new BorderLayout(13,3));
            row.setBackground(WHITE);row.setBorder(new EmptyBorder(6,10,6,10));
            JLabel percent=new JLabel(Math.round(entry.getProbability()*100)+"%",SwingConstants.CENTER);
            percent.setPreferredSize(new Dimension(58,32));percent.setOpaque(true);percent.setBackground(NAVY);percent.setForeground(GOLD);percent.setFont(GameTheme.font(Font.BOLD,16));
            row.add(percent,BorderLayout.WEST);
            JPanel text=transparent(new BorderLayout(0,2));
            text.add(heading(name,13),BorderLayout.NORTH);
            text.add(paragraph(surpriseDescription(name), 550),BorderLayout.CENTER);
            row.add(text,BorderLayout.CENTER);add(p,row);
        }
        JButton gift=makeButton("Open a practice gift",true);
        gift.addActionListener(e->{
            SurpriseStrategy selected=demoManager.selectStrategy();
            SurpriseDialog.showMessage(gift,"Surprise! "+selected.getName(), "Practice only: "+surpriseDescription(selected.getName()));
        });
        add(p,buttonRow(gift));
        return p;
    }

    private static JPanel difficultyPage(){
        JPanel p=page();
        add(p,paragraph("Select the level when setting up your game. Longer paths, additional dice and more special squares increase the challenge."));
        JPanel columns=transparent(new GridLayout(1,3,8,0));
        for(Level level:Level.values()){
            JPanel column=card();
            JLabel name=heading(level.title,18);name.setAlignmentX(Component.LEFT_ALIGNMENT);column.add(name);
            GameConfiguration config=new GameConfiguration(List.of(new Player("Blue","Blue"),new Player("Red","Red"),new Player("Green","Green"),new Player("Yellow","Yellow")),level.title);
            GameBoard board=BoardCreator.forDifficulty(level.title).createBoard(config);
            BoardPanel miniature=new BoardPanel(board);
            miniature.setPreferredSize(new Dimension(210,210));
            miniature.setMaximumSize(new Dimension(Integer.MAX_VALUE,225));
            miniature.setAlignmentX(Component.LEFT_ALIGNMENT);
            column.add(miniature);
            column.add(paragraph(switch(level){
                case EASY -> "52-square shared path\nSteps Die only\n4 safe squares\nNo questions or surprises";
                case MEDIUM -> "52 + 64 shared squares\nSteps + Boost (1–3)\n8 safe, 6 question squares\n2 surprises";
                case HARD -> "52 + 64 + 72 shared squares\nSteps + UltraBoost (1–6)\n12 safe, 9 question squares\n3 surprises";
            }, 190));
            columns.add(column);
        }
        add(p,columns);
        add(p,rule("Multipliers","On shared paths, Medium uses Steps × (Boost − 1) and Hard uses Steps × (UltraBoost − 1). Each color has its own 6-square home path."));
        add(p,paragraph("Safe, question and surprise square locations vary between games."));
        return p;
    }

    private static JPanel customizePage(){
        JPanel p=page();
        add(p,paragraph("In Game Setup, click Customize on your player card. Pick a style for all four pandas without changing your assigned color or any game rule."));
        PandaAppearance[] look={ PandaAppearance.DEFAULT.withOutfit(PandaAppearance.Outfit.DENIM).withHeadwear(PandaAppearance.Headwear.CAP).withGlasses(true).withBowTie(true) };
        JPanel preview=illustration(230,(g,w,h)->{
            double size=Math.min(132,(w-28)/5.0);
            for(int i=0;i<4;i++)PandaTokenRenderer.draw(g,GameTheme.BLUE,(w-4*size)/2+i*size,(h-size)/2-12,size,0,0,false,look[0]);
            centered(g,"YOUR FOUR PANDAS",w/2,h-24,15,GOLD);
        });
        add(p,preview);
        add(p,rule("Choose a look","Six outfits × four headwear choices × optional glasses × optional bow tie = 96 possible styles."));
        add(p,rule("Apply or cancel","Apply the look, reset to Classic, or cancel. All four pandas keep the same outfit in movement, captures and the victory ceremony."));
        JButton customize=makeButton("Try customization",true);
        customize.addActionListener(e->{
            look[0]=PandaCustomizationDialog.showDialog(customize,"Practice Panda",GameTheme.BLUE,look[0]); preview.repaint();
        });
        add(p,buttonRow(customize));
        return p;
    }

    private static JPanel winningPage(){
        JPanel p=page();
        add(p,paragraph("The first player to bring all four pandas into Finish home ranks first. The game continues until all but one player have finished, so the remaining rankings can be determined."));
        add(p,illustration(245,(g,w,h)->{
            int base=h-24;
            int[] ranks={2,1,3};
            int[] pillar={76,106,50};
            Color[] metal={new Color(0xB8C8D5),GOLD,new Color(0xC78A52)};
            Color[] colors={GameTheme.RED,GameTheme.BLUE,GameTheme.GREEN};
            int step=Math.min(135,(w-48)/3);
            for(int i=0;i<3;i++){
                int x=w/2+(i-1)*step-step/2;
                g.setColor(metal[i]);g.fillRoundRect(x,base-pillar[i],step-7,pillar[i],9,9);
                PandaTokenRenderer.draw(g,colors[i],x+(step-74)/2.0,base-pillar[i]-69,67,0,0,false);
                centered(g,Integer.toString(ranks[i]),x+(step-7)/2,base-14,22,NAVY);
            }
        }));
        add(p,rule("Exact finish","If the roll is greater than the remaining distance, choose another legal panda. If none can move, the game advances automatically unless an extra roll is due."));
        add(p,rule("Results","The victory ceremony reveals the rankings, followed by the winner and confetti. Completed games are available in Game History."));
        return p;
    }

    @FunctionalInterface private interface Painter{void paint(Graphics2D g,int width,int height);}
    private static JPanel illustration(int height,Painter painter){
        JPanel p=new JPanel(){
            @Override protected void paintComponent(Graphics graphics){
                Graphics2D g=(Graphics2D)graphics.create();GameTheme.configure(g);
                g.setColor(GameTheme.contrastColor(NAVY));g.fillRoundRect(0,0,getWidth(),getHeight(),18,18);
                painter.paint(g, getWidth(), getHeight());g.dispose();
            }
        };
        p.setOpaque(false);p.setPreferredSize(new Dimension(680,height));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE,height));p.setAlignmentX(Component.LEFT_ALIGNMENT);return p;
    }
    private static void centered(Graphics2D g,String s,int x,int y,int size,Color color){
        g.setFont(GameTheme.designFont(Font.BOLD,size));g.setColor(GameTheme.contrastColor(color));
        g.drawString(s,x-g.getFontMetrics().stringWidth(s)/2,y);
    }
    private static void arrow(Graphics2D g,int x,int y,int x2,int y2){
        g.setColor(GOLD);g.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.drawLine(x,y,x2,y2);
        g.drawLine(x2-7,y2-5,x2,y2);g.drawLine(x2-7,y2+5,x2,y2);
    }
    private static final class GuidePage extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize(){return getPreferredSize();}
        @Override public int getScrollableUnitIncrement(Rectangle visible,int orientation,int direction){return 18;}
        @Override public int getScrollableBlockIncrement(Rectangle visible,int orientation,int direction){return Math.max(18,(orientation==SwingConstants.VERTICAL?visible.height:visible.width)-18);}
        @Override public boolean getScrollableTracksViewportWidth(){return getParent()!=null && getParent().getWidth()>=(700);}
        @Override public boolean getScrollableTracksViewportHeight(){return false;}
        @Override public Dimension getPreferredSize(){Dimension d=super.getPreferredSize();return new Dimension((700),d.height);}
    }
    private static JPanel page(){
        JPanel p=new GuidePage();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setBackground(PALE);
        p.setBorder(new EmptyBorder(0,0,2,6));return p;
    }
    private static JPanel card(){
        JPanel p=new JPanel();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setBackground(WHITE);p.setBorder(new EmptyBorder(9,10,9,10));return p;
    }
    private static JPanel transparent(LayoutManager manager){JPanel p=new JPanel(manager);p.setOpaque(false);return p;}
    private static void add(JPanel p,JComponent c){
        // A section must grow when text size changes while the guide is open.
        JPanel section = new JPanel(new BorderLayout()) {
            @Override public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        section.setOpaque(false);
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.add(c, BorderLayout.CENTER);
        p.add(section);p.add(Box.createVerticalStrut(8));
    }
    private static JLabel heading(String text,int size){
        JLabel l=new JLabel(text);l.setForeground(INK);l.setFont(GameTheme.font(Font.BOLD,size));return l;
    }
    private static JTextArea paragraph(String text){return paragraph(text, 640);}
    private static JTextArea paragraph(String text,int width){
        JTextArea a=new JTextArea(text) {
            @Override public void scrollRectToVisible(Rectangle rect) {
                // Static guide text must not scroll the whole page when its caret/layout updates.
                // The surrounding scroll pane still handles mouse-wheel and scrollbar navigation.
            }
        };
        a.setLineWrap(true);a.setWrapStyleWord(true);a.setEditable(false);
        if (a.getCaret() instanceof javax.swing.text.DefaultCaret caret) {
            caret.setUpdatePolicy(javax.swing.text.DefaultCaret.NEVER_UPDATE);
        }
        a.setCaretPosition(0);
        a.setFocusable(false);a.setOpaque(false);a.setForeground(INK);a.setFont(GameTheme.font(Font.PLAIN,14));
        a.setBorder(new EmptyBorder(1,0,1,0));
        // Reserve the wrapped height at the minimum supported page width.
        sizeParagraph(a, width);
        a.addPropertyChangeListener("font", e -> sizeParagraph(a, width));
        return a;
    }
    private static void sizeParagraph(JTextArea a, int width) {
        a.setPreferredSize(null);
        a.setMinimumSize(null);
        a.setMaximumSize(null);
        a.setSize(width, Short.MAX_VALUE);
        Dimension natural=a.getPreferredSize();
        a.setPreferredSize(new Dimension(width,natural.height));
        a.setMinimumSize(new Dimension(20,natural.height));
        a.setMaximumSize(new Dimension(Integer.MAX_VALUE,natural.height));
        a.revalidate();
    }
    private static JPanel rule(String name,String text){
        JPanel p=new JPanel(new BorderLayout(0,4));p.setBackground(WHITE);p.setBorder(new EmptyBorder(9,12,9,12));
        p.add(heading(name,15),BorderLayout.NORTH);p.add(paragraph(text),BorderLayout.CENTER);return p;
    }
    private static JPanel buttonRow(JButton b){JPanel p=transparent(new FlowLayout(FlowLayout.LEFT,0,1));p.add(b);return p;}
    /** Same visual language as the environment selector; standard Swing keyboard navigation. */
    private static <T> JComboBox<T> guideSelector(T[] values) {
        JComboBox<T> combo = new JComboBox<>(values) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                GameTheme.configure(g);
                g.setColor(GameTheme.darkSurface(WHITE));
                g.fillRoundRect(1, 1, getWidth()-2, getHeight()-2, 12, 12);
                boolean focused = hasFocus() || isPopupVisible();
                g.setColor(focused ? GameTheme.focusColor(GameTheme.BLUE) : GameTheme.darkBorder(GameTheme.BORDER));
                g.setStroke(new BasicStroke(focused ? 2f : 1.2f));
                g.drawRoundRect(1, 1, getWidth()-3, getHeight()-3, 12, 12);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        combo.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton arrow = new JButton() {
                    @Override protected void paintComponent(Graphics graphics) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        GameTheme.configure(g);
                        int x=getWidth()/2, y=getHeight()/2;
                        g.setColor(GameTheme.darkBorder(GameTheme.BORDER));
                        g.drawLine(0, 5, 0, getHeight()-6);
                        g.setColor(GameTheme.darkText(NAVY));
                        g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        int direction = combo.isPopupVisible() ? -1 : 1;
                        g.drawPolyline(new int[]{x-4,x,x+4}, new int[]{y-2*direction,y+2*direction,y-2*direction},3);
                        g.dispose();
                    }
                };
                arrow.setContentAreaFilled(false);
                arrow.setBorderPainted(false);
                arrow.setFocusable(false);
                return arrow;
            }
            @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean focus) { }
            @Override public void paintCurrentValue(Graphics g, Rectangle bounds, boolean focus) {
                Component cell = comboBox.getRenderer().getListCellRendererComponent(
                        listBox, combo.getSelectedItem(), -1, false, false);
                currentValuePane.paintComponent(g, cell, combo, bounds.x, bounds.y, bounds.width, bounds.height, true);
            }
        });
        combo.setOpaque(false);
        combo.setBorder(new EmptyBorder(3, 7, 3, 4));
        combo.setFont(GameTheme.font(Font.BOLD, 14));
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean selected, boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                setFont(combo.getFont());
                setOpaque(index >= 0);
                setBorder(new EmptyBorder(index >= 0 ? 6 : 0, 5, index >= 0 ? 6 : 0, 5));
                setBackground(selected ? GameTheme.actionColor(NAVY) : GameTheme.darkSurface(WHITE));
                setForeground(selected && GameTheme.highContrast() ? Color.BLACK
                        : GameTheme.darkText(selected ? WHITE : INK));
                return this;
            }
        });
        return combo;
    }

    private static JButton makeButton(String name,boolean primary){
        JButton b=new JButton(name){
            @Override protected void paintComponent(Graphics graphics){
                Graphics2D g=(Graphics2D)graphics.create();GameTheme.configure(g);
                Color base=primary?NAVY:WHITE;
                if(!isEnabled())base=new Color(0xDEE5ED);
                else if(getModel().isRollover())base=primary?new Color(0x284A70):new Color(0xF1E7CC);
                Color outline=hasFocus()?GameTheme.YELLOW:new Color(0xC5D3E2);
                Object result=getClientProperty("guide.answer.result");
                if(isSelected() && isEnabled()){base=new Color(0xFFF1CC);outline=new Color(0xBD912A);}
                if("correct".equals(result)){base=new Color(0xDFF4E8);outline=new Color(0x29975C);}
                if("incorrect".equals(result)){base=new Color(0xFBE4E4);outline=new Color(0xCF4444);}
                g.setColor(GameTheme.displayColor(base));g.fillRoundRect(0,0,getWidth(),getHeight(),10,10);
                g.setColor(GameTheme.displayColor(outline));g.drawRoundRect(1,1,getWidth()-3,getHeight()-3,10,10);
                String displayText = getText();
                boolean showFeedbackMarkers = AccessibilitySettings.isColorblindModeEnabled()
                        || AccessibilitySettings.isHighContrastModeEnabled();
                if (showFeedbackMarkers) {
                    if ("correct".equals(result)) displayText = "✓ " + displayText;
                    else if ("incorrect".equals(result)) displayText = "× " + displayText;
                    else if (isSelected() && isEnabled()) displayText = "✓ " + displayText;
                }
                g.setFont(TextSizeSupport.fitFont(g, GameTheme.font(Font.BOLD, 13),
                        displayText, getWidth()-12, getHeight()-8));
                FontMetrics metrics = g.getFontMetrics();
                g.setColor(GameTheme.contrastColor(primary&&isEnabled()?WHITE:INK));
                g.drawString(displayText,(getWidth()-metrics.stringWidth(displayText))/2,
                        (getHeight()+metrics.getAscent()-metrics.getDescent())/2);
                g.dispose();
            }
        };
        b.setFont(GameTheme.font(Font.BOLD,13));b.setPreferredSize(new Dimension(Math.max(110,b.getPreferredSize().width+22),36));
        b.setContentAreaFilled(false);b.setBorderPainted(false);b.setFocusPainted(false);b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));return b;
    }
}

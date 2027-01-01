package View;

import java.awt.Dimension;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;

/** Optional presentation sounds. Playback never waits on the Swing thread. */
public final class GameSoundEffects {
    public enum Effect {
        DICE("dice_roll.wav"),
        HOP("panda_hop.wav"),
        CAPTURE("capture.wav"),
        CORRECT("answer_correct.wav"),
        WRONG("answer_wrong.wav"),
        SURPRISE("surprise.wav"),
        VICTORY("victory.wav");

        private final String fileName;

        Effect(String fileName) {
            this.fileName = fileName;
        }
    }

    private static final ExecutorService PLAYER =
            Executors.newSingleThreadExecutor(task -> {
                Thread thread = new Thread(task, "panda-sound");
                thread.setDaemon(true);
                return thread;
            });

    // Access to clips and unavailable is confined to PLAYER.
    private static final Map<Effect, Clip> clips = new EnumMap<>(Effect.class);
    private static final Set<Effect> unavailable = EnumSet.noneOf(Effect.class);
    private static final AtomicLong generation = new AtomicLong();
    private static final PropertyChangeSupport changes =
            new PropertyChangeSupport(GameSoundEffects.class);
    private static volatile boolean muted;

    private GameSoundEffects() { }

    public static boolean isMuted() {
        return muted;
    }

    public static void setMuted(boolean selected) {
        if (muted == selected) {
            return;
        }
        boolean previous = muted;
        muted = selected;
        stopAll();
        changes.firePropertyChange("muted", previous, selected);
    }

    public static void preload() {
        PLAYER.execute(() -> {
            for (Effect effect : Effect.values()) {
                if (muted) {
                    return;
                }
                clipFor(effect);
            }
        });
    }

    public static void play(Effect effect) {
        if (muted) {
            return;
        }
        long requestedGeneration = generation.get();
        PLAYER.execute(() -> {
            if (muted || requestedGeneration != generation.get()) {
                return;
            }
            Clip clip = clipFor(effect);
            if (clip == null || muted
                    || requestedGeneration != generation.get()) {
                return;
            }
            try {
                clip.stop();
                clip.setFramePosition(0);
                clip.start();
            } catch (RuntimeException exception) {
                clips.remove(effect);
                unavailable.add(effect);
                clip.close();
            }
        });
    }

    public static void stopAll() {
        generation.incrementAndGet();
        PLAYER.execute(() -> {
            for (Clip clip : clips.values()) {
                clip.stop();
            }
        });
    }

    private static Clip clipFor(Effect effect) {
        if (unavailable.contains(effect)) {
            return null;
        }
        Clip cached = clips.get(effect);
        if (cached != null) {
            return cached;
        }

        Clip loaded = null;
        try {
            var resource = GameSoundEffects.class.getResourceAsStream(
                    "/View/Sounds/" + effect.fileName);
            if (resource == null) {
                throw new IOException("Missing sound: " + effect.fileName);
            }
            try (var input = new BufferedInputStream(resource);
                    AudioInputStream audio = AudioSystem.getAudioInputStream(input)) {
                loaded = AudioSystem.getClip();
                loaded.open(audio);
            }
            clips.put(effect, loaded);
            return loaded;
        } catch (Exception exception) {
            if (loaded != null) {
                loaded.close();
            }
            unavailable.add(effect);
            System.err.println("Sound unavailable: " + effect.fileName);
            return null;
        }
    }

    public static JToggleButton createMuteButton() {
        return new SoundButton();
    }

    private static final class SoundButton extends JToggleButton {
        private static final long serialVersionUID = 1L;
        private final PropertyChangeListener listener = event -> {
            if (SwingUtilities.isEventDispatchThread()) {
                refresh();
            } else {
                SwingUtilities.invokeLater(this::refresh);
            }
        };

        SoundButton() {
            setName("game.sound");
            setPreferredSize(new Dimension(135, 32));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            setFont(GameTheme.font(java.awt.Font.BOLD, 12));
            refresh();
            addActionListener(event -> setMuted(isSelected()));
        }

        @Override protected void paintComponent(java.awt.Graphics graphics) {
            java.awt.Graphics2D g = (java.awt.Graphics2D) graphics.create();
            GameTheme.configure(g);
            int w = getWidth(), h = getHeight();
            boolean muted = isSelected();
            java.awt.Color fill = muted
                    ? GameTheme.darkSurface(getModel().isRollover() ? new java.awt.Color(0xE3EAF2) : GameTheme.SURFACE)
                    : GameTheme.darkSurface(getModel().isRollover() ? new java.awt.Color(0x28517D) : GameTheme.PRIMARY);
            g.setColor(fill);
            g.fillRoundRect(1, 1, w - 2, h - 2, 12, 12);
            g.setColor(hasFocus() ? GameTheme.focusColor(GameTheme.BLUE)
                    : GameTheme.darkBorder(muted ? GameTheme.BORDER : new java.awt.Color(0x7599BC)));
            g.setStroke(new java.awt.BasicStroke(hasFocus() ? 2f : 1.2f));
            g.drawRoundRect(1, 1, w - 3, h - 3, 12, 12);
            g.setFont(TextSizeSupport.fitFont(g, getFont(), getText(), w - 14, h - 8));
            g.setColor(GameTheme.darkText(muted ? GameTheme.TEXT : java.awt.Color.WHITE));
            java.awt.FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                    (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }

        private void refresh() {
            setSelected(isMuted());
            setText(isMuted() ? "Sound: OFF" : "Sound: ON");
            setToolTipText(isMuted()
                    ? "Enable sound effects" : "Mute sound effects");
            getAccessibleContext().setAccessibleName(getText());
            getAccessibleContext().setAccessibleDescription(getToolTipText());
        }

        @Override public void addNotify() {
            super.addNotify();
            changes.addPropertyChangeListener("muted", listener);
            refresh();
        }

        @Override public void removeNotify() {
            changes.removePropertyChangeListener("muted", listener);
            super.removeNotify();
        }
    }
}
